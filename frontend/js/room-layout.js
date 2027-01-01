/* Quy tắc xếp đồ: phân biệt món treo tường với món đặt sàn, tự sắp đồ cho phòng mẫu.
   Đơn vị là mét, gốc tọa độ ở giữa sàn. Bốn bức tường đánh số 0 sau, 1 trái, 2 trước, 3 phải.
   turn là số lần xoay 90 độ, món có turn bằng số của tường nào thì quay lưng vào tường đó */

export const isWallItem = product => product.type === "MIRROR" || /treo tường|^tranh /i.test(product.name.normalize("NFC"));

export const sizeOf = product => ({ x: product.lengthCm / 100, y: product.heightCm / 100, z: product.widthCm / 100 });

// Phần sàn món đồ chiếm sau khi xoay
export function footprint(item) {
  const { x, z } = sizeOf(item.product);
  return item.turn % 2 ? { x: z, z: x } : { x, z };
}

export const wallLength = (wall, room) => wall % 2 ? room.width : room.length;

// Vị trí của một món dày depth, áp lưng vào tường, cách giữa tường một đoạn along
export function againstWall(wall, along, depth, room) {
  const side = ((wall % 2 ? room.length : room.width) - depth) / 2 * (wall < 2 ? -1 : 1);
  return wall % 2 ? { x: side, z: along } : { x: along, z: side };
}

const clamp = (value, limit) => Math.min(Math.max(value, -limit), limit);

// Món treo luôn nằm gọn trong bức tường. y là độ cao của tâm món đồ
export function clampOnWall(item, room) {
  const size = sizeOf(item.product);
  item.along = clamp(item.along, Math.max((wallLength(item.wall, room) - size.x) / 2, 0));
  item.y = room.height / 2 + clamp(item.y - room.height / 2, Math.max((room.height - size.y) / 2, 0));
}

// Món đặt sàn nằm gọn trong phòng, món lớn hơn phòng thì ở giữa
export function clampOnFloor(item, room) {
  const area = footprint(item);
  return { x: clamp(item.x, Math.max((room.length - area.x) / 2, 0)), z: clamp(item.z, Math.max((room.width - area.z) / 2, 0)) };
}

const overlaps = (a, b) => Math.abs(a.x - b.x) < (a.w + b.w) / 2 - .001 && Math.abs(a.z - b.z) < (a.d + b.d) / 2 - .001;
const rectOf = item => { const area = footprint(item); return { x: item.x, z: item.z, w: area.x, d: area.z }; };

// Các điểm cách đều 10 cm, gần chỗ mong muốn nhất đứng trước
function spots(wanted, limit) {
  const result = [clamp(wanted, limit)];
  for (let value = -limit; value <= limit; value += .1) result.push(value);
  return result.sort((a, b) => Math.abs(a - wanted) - Math.abs(b - wanted));
}

// Treo vào chỗ trống đầu tiên, tránh món treo khác và đồ cao đứng sát tường
export function hang(item, others, room, walls = [0, 1, 3, 2]) {
  const size = sizeOf(item.product);
  for (const wall of walls) {
    const limit = (wallLength(wall, room) - size.x) / 2;
    if (limit < 0) continue;
    for (const along of spots(0, limit)) {
      Object.assign(item, { wall, along, y: 1.55 });
      clampOnWall(item, room);
      const area = { ...againstWall(wall, along, .3, room), w: wall % 2 ? .3 : size.x + .1, d: wall % 2 ? size.x + .1 : .3 };
      const blocked = others.some(other => isWallItem(other.product)
        ? other.wall === wall && Math.abs(other.along - along) < (sizeOf(other.product).x + size.x) / 2 + .1
        : sizeOf(other.product).y > item.y - size.y / 2 && overlaps(area, rectOf(other)));
      if (!blocked) return;
    }
  }
  Object.assign(item, { wall: 0, along: 0, y: 1.55 });
  clampOnWall(item, room);
}

// Tìm chỗ trống đầu tiên, không còn chỗ thì đặt giữa phòng
export function findPlace(item, others, room) {
  if (isWallItem(item.product)) { hang(item, others, room); return; }
  const used = others.filter(other => !isWallItem(other.product)).map(rectOf);
  for (const turn of [0, 1]) {
    item.turn = turn;
    const area = footprint(item);
    for (let z = -room.width / 2 + area.z / 2; z <= room.width / 2 - area.z / 2 + .001; z += .25) {
      for (let x = -room.length / 2 + area.x / 2; x <= room.length / 2 - area.x / 2 + .001; x += .25) {
        Object.assign(item, { x, z });
        if (!used.some(other => overlaps(rectOf(item), other))) return;
      }
    }
  }
  Object.assign(item, { x: 0, z: 0, turn: 0 });
}

/* ----- Phòng mẫu do quản trị viên sắp ----- */

const round = value => Math.round(value * 1000) / 1000;

export const toLayout = items => items.map(item => isWallItem(item.product)
  ? { productId: item.product.id, wall: item.wall, along: round(item.along), y: round(item.y) }
  : { productId: item.product.id, x: round(item.x), z: round(item.z), turn: item.turn });

// Đặt đồ theo cách đã lưu, chưa lưu lần nào thì tự sắp. Món mới thêm vào gói sau khi lưu thì tìm chỗ trống
export function applyLayout(items, layout, room) {
  if (!layout?.length) { arrange(items, room); return; }
  const saved = [...layout];
  const done = [];
  const added = [];
  items.forEach(item => {
    const onWall = isWallItem(item.product);
    const index = saved.findIndex(place => place.productId === item.product.id && (onWall ? place.wall : place.turn) != null);
    if (index < 0) { added.push(item); return; }
    const { x, z, turn, wall, along, y } = saved.splice(index, 1)[0];
    if (onWall) { Object.assign(item, { wall, along, y }); clampOnWall(item, room); }
    else { Object.assign(item, { x, z, turn }); Object.assign(item, clampOnFloor(item, room)); }
    done.push(item);
  });
  added.forEach(item => { findPlace(item, done, room); done.push(item); });
}

/* ----- Tự sắp phòng mẫu ----- */

export function arrange(items, room) {
  const done = [];
  const used = [];      // phần sàn đã có đồ hoặc cần chừa lối đi
  const rest = [...items];
  const take = test => {
    const found = rest.filter(item => test(item.product));
    found.forEach(item => rest.splice(rest.indexOf(item), 1));
    return found;
  };
  const typed = type => take(product => product.type === type);
  const finish = (item, area = rectOf(item)) => { done.push(item); used.push(area); };

  // Đặt sát tường ở chỗ trống gần wanted nhất, chừa khoảng trống front phía trước
  function putAtWall(item, walls, wanted, front = 0) {
    const size = sizeOf(item.product);
    for (const space of [front, 0]) {
      for (const wall of walls) {
        const limit = (wallLength(wall, room) - size.x) / 2;
        if (limit < 0) continue;
        for (const along of spots(wanted, limit)) {
          const center = againstWall(wall, along, size.z + space, room);
          const area = { ...center, w: wall % 2 ? size.z + space : size.x, d: wall % 2 ? size.x : size.z + space };
          if (used.some(other => overlaps(area, other))) continue;
          Object.assign(item, { turn: wall, ...againstWall(wall, along, size.z, room) });
          finish(item, area);
          return true;
        }
      }
    }
    // Phòng quá chật thì đặt giữa phòng, khách tự kéo đi
    Object.assign(item, { x: 0, z: 0, turn: 0 });
    finish(item);
    return false;
  }

  const hung = take(isWallItem);
  const rugs = take(product => /^thảm /i.test(product.name.normalize("NFC")));
  const beds = typed("BED"), sofas = typed("SOFA"), tables = typed("DINING_TABLE"), desks = typed("DESK"), wardrobes = typed("WARDROBE");
  const officeChairs = take(product => product.type === "CHAIR" && /văn phòng|xoay/i.test(product.name.normalize("NFC")));
  let diningChairs = tables.length ? take(product => product.type === "CHAIR" && /ghế ăn/i.test(product.name.normalize("NFC"))) : [];
  if (tables.length && !diningChairs.length) diningChairs = typed("CHAIR");
  const armchairs = typed("CHAIR");
  const shared = beds.length && sofas.length || (beds.length || sofas.length) && tables.length;

  // Giường và ghế sofa dựa vào tường sau, phòng có nhiều khu thì dồn về bên trái
  beds.forEach(item => putAtWall(item, [0, 1, 3], shared ? -room.length / 2 : 0, .5));
  sofas.forEach(item => putAtWall(item, [0, 1, 3], beds.length ? room.length / 2 : shared ? -room.length / 4 : 0, .7));

  // Bàn ăn đứng ở nửa phòng còn lại, ghế chia đều hai cạnh dài, dư thì ngồi hai đầu
  tables.forEach((table, index) => {
    const size = sizeOf(table.product);
    const chairs = index ? [] : diningChairs;
    const seat = chairs.length ? sizeOf(chairs[0].product) : { x: 0, z: 0 };
    const perSide = Math.min(Math.ceil(chairs.length / 2), Math.max(Math.floor(size.x / (seat.x || 1)), 1));
    const reach = seat.z * .75;      // ghế đẩy vào gầm bàn một phần
    const ends = chairs.length > perSide * 2;
    const area = { w: size.z + reach * 2, d: size.x + (ends ? reach * 2 : 0) };
    let best = null;
    for (const x of spots(shared || beds.length ? room.length / 4 : 0, (room.length - area.w) / 2)) {
      for (const z of spots(room.width / 8, (room.width - area.d) / 2)) {
        if (!best && !used.some(other => overlaps({ x, z, ...area }, other))) best = { x, z };
      }
    }
    best ||= { x: room.length / 4, z: 0 };
    Object.assign(table, best, { turn: 1 });
    finish(table, { ...best, ...area });
    chairs.forEach((chair, i) => {
      if (i < perSide * 2) {
        const left = i % 2 === 0;
        const place = Math.floor(i / 2);
        const count = Math.ceil((Math.min(chairs.length, perSide * 2) - (left ? 0 : 1)) / 2);
        Object.assign(chair, {
          x: best.x + (left ? -1 : 1) * (size.z / 2 + reach - seat.z / 2),
          z: best.z + (place - (count - 1) / 2) * size.x / count, turn: left ? 1 : 3
        });
      } else {
        const back = i % 2 === 0;
        Object.assign(chair, { x: best.x, z: best.z + (back ? -1 : 1) * (size.x / 2 + reach - seat.z / 2), turn: back ? 0 : 2 });
      }
      done.push(chair);
    });
  });

  // Bàn làm việc sát tường, ghế quay mặt vào bàn
  desks.forEach(item => {
    putAtWall(item, beds.length || sofas.length ? [1, 3, 0, 2] : [0, 1, 3], beds.length ? room.width / 2 : 0, .8);
    const chair = officeChairs.shift() || (tables.length ? null : armchairs.shift());
    if (!chair) return;
    const away = sizeOf(item.product).z / 2 + sizeOf(chair.product).z * .3;
    const [dx, dz] = [[0, 1], [1, 0], [0, -1], [-1, 0]][item.turn];
    Object.assign(chair, { x: item.x + dx * away, z: item.z + dz * away, turn: (item.turn + 2) % 4 });
    done.push(chair);
  });

  wardrobes.forEach(item => putAtWall(item, [1, 0, 3, 2], beds.length ? room.width / 2 : 0, .5));
  [...armchairs, ...officeChairs].forEach(item => putAtWall(item, [1, 3, 2, 0], sofas.length ? 0 : room.width / 2));
  typed("SHELF").forEach(item => putAtWall(item, [0, 1, 3, 2], room.length / 2, .3));

  // Đèn và đồ trang trí đứng hai bên giường hoặc sofa, không có thì ở góc phòng
  const anchor = beds[0] || sofas[0];
  rest.forEach((item, i) => {
    const gap = anchor ? (footprint(anchor).x + sizeOf(item.product).x) / 2 + .05 : 0;
    const wanted = anchor ? anchor.x + (i % 2 ? gap : -gap) : room.length / 2;
    putAtWall(item, [0, 1, 3, 2], wanted);
  });

  // Thảm nằm dưới, không tính là vướng
  const center = sofas[0] || beds[0];
  rugs.forEach(item => {
    item.turn = 0;
    const size = footprint(item);
    const front = center ? center.z + footprint(center).z / 2 + size.z / 2 - .4 : 0;
    item.x = clamp(center ? center.x : 0, Math.max((room.length - size.x) / 2, 0));
    item.z = clamp(front, Math.max((room.width - size.z) / 2, 0));
    done.push(item);
  });
  hung.forEach(item => { hang(item, done, room, [1, 0, 3, 2]); done.push(item); });
}

/* Quản trị viên sắp phòng mẫu của gói: thêm, bỏ phòng và món, đổi kích thước, đặt vị trí từng món.
   Địa chỉ: package-rooms.html?id=ma-goi&room=ma-phong */
import { applyLayout, arrange, clampOnWall, findPlace, isWallItem, toLayout } from "../room-layout.js";
import { createStage } from "../room-stage.js";

staff.start(async () => {
  const byId = id => document.getElementById(id);
  const esc = api.escapeHtml;
  const params = new URLSearchParams(location.search);
  const LIMITS = { length: [1, 20], width: [1, 20], height: [2, 6] };
  const [pack, products] = await Promise.all([
    api.get("/api/admin/packages/" + Number(params.get("id"))), staff.loadAll("/api/admin/products")
  ]);
  const productById = new Map(products.map(product => [product.id, product]));
  let current = null;
  let changed = false;

  // Phòng đang sửa: { id, name, size, items }. Phòng mới chưa có id
  const rooms = pack.rooms.map(room => {
    const size = { length: (room.lengthCm || 400) / 100, width: (room.widthCm || 300) / 100, height: (room.heightCm || 280) / 100 };
    const items = room.items.flatMap(item => Array.from({ length: item.quantity }, () => ({ product: productById.get(item.productId) })));
    applyLayout(items, room.layout, size);
    return { id: room.id, name: room.name, size, items };
  });

  byId("packageName").textContent = "Sắp phòng mẫu: " + pack.name;
  const stage = createStage({
    view: byId("roomView"), list: byId("placedList"), canRemove: true, keepInside: true,
    onRefresh: showTotals, onMove: markChanged
  });
  if (!stage) return;

  /* ----- Các phòng của gói ----- */

  const priceOf = items => items.reduce((sum, item) => sum + Number(item.product.price), 0);

  function showTotals() {
    if (!current) return;
    current.items = stage.placed;
    byId("roomList").innerHTML = rooms.map((room, i) =>
      `<button type="button" data-index="${i}" aria-pressed="${room === current}">${esc(room.name) || "Phòng chưa đặt tên"} (${room.items.length} món)</button>`).join("");
    byId("roomTotal").textContent = `Phòng này: ${current.items.length} món, ${ui.money(priceOf(current.items))}. `
      + `Cả gói: ${ui.money(priceOf(rooms.flatMap(room => room.items)))} nếu mua lẻ, giá gói ${ui.money(pack.packagePrice)}.`;
    byId("saveRooms").disabled = !changed;
    byId("saveRooms").textContent = changed ? "Lưu thay đổi" : "Đã lưu";
    byId("removeRoom").disabled = rooms.length < 2;
  }

  function markChanged() {
    changed = true;
    showTotals();
  }

  function showRoom(room) {
    current = room;
    stage.room = room.size;
    stage.showItems(room.items);
    stage.buildRoom();
    stage.resetCamera();
    stage.refresh();
    const fields = byId("roomForm").elements;
    fields.roomName.value = room.name;
    // elements.length là số ô của form nên phải lấy ô theo tên bằng namedItem
    Object.keys(LIMITS).forEach(name => { fields.namedItem(name).value = room.size[name]; });
    if (room.id) params.set("room", room.id);
    else params.delete("room");
    history.replaceState(null, "", "package-rooms.html?" + params);
  }

  function addRoom(name) {
    const room = { id: null, name, size: { length: 4, width: 3, height: 2.8 }, items: [] };
    rooms.push(room);
    changed = true;
    showRoom(room);
  }

  byId("roomList").addEventListener("click", event => {
    const room = rooms[event.target.closest("[data-index]")?.dataset.index];
    if (room && room !== current) showRoom(room);
  });
  byId("addRoom").addEventListener("click", () => {
    addRoom("Phòng mới");
    byId("roomForm").elements.roomName.select();
  });
  byId("removeRoom").addEventListener("click", () => {
    if (current.items.length && !confirm(`Bỏ ${current.name} cùng ${current.items.length} món trong phòng?`)) return;
    const index = rooms.indexOf(current);
    rooms.splice(index, 1);
    changed = true;
    showRoom(rooms[Math.max(index - 1, 0)]);
  });

  byId("roomForm").addEventListener("submit", event => event.preventDefault());
  byId("roomForm").elements.roomName.addEventListener("input", event => {
    current.name = event.target.value.trim();
    markChanged();
  });
  byId("roomForm").addEventListener("change", event => {
    const limit = LIMITS[event.target.name];
    if (!limit) return;
    const value = Math.round(Number(event.target.value) * 100) / 100;
    if (value) current.size[event.target.name] = Math.min(Math.max(value, limit[0]), limit[1]);
    event.target.value = current.size[event.target.name];
    // Phòng nhỏ lại thì kéo các món vào trong
    stage.placed.forEach(item => {
      if (isWallItem(item.product)) clampOnWall(item, stage.room);
      else Object.assign(item, stage.clampPoint(item, item));
      stage.moveObject(item);
    });
    stage.buildRoom();
    stage.resetCamera();
    changed = true;
    stage.refresh();
  });

  byId("resetView").addEventListener("click", stage.resetCamera);
  byId("autoArrange").addEventListener("click", () => {
    arrange(stage.placed, stage.room);
    stage.placed.forEach(stage.moveObject);
    changed = true;
    stage.refresh();
  });

  /* ----- Thêm món vào phòng ----- */

  const filterForm = byId("roomFilter");
  filterForm.elements.type.innerHTML = ui.options(ui.TYPE_NAMES, "Mọi loại");
  const plain = text => text.normalize("NFD").replace(/\p{M}/gu, "").replace(/đ/gi, "d").toLowerCase();

  function paintCatalog() {
    const keyword = plain(filterForm.elements.keyword.value.trim());
    const type = filterForm.elements.type.value;
    byId("roomCatalog").innerHTML = products
      .filter(product => product.active && (!type || product.type === type) && plain(product.name).includes(keyword))
      .map(product => `<li draggable="true" data-id="${product.id}">
        <img src="${esc(product.imageUrls[0])}" alt="" loading="lazy" draggable="false" />
        <div><strong>${esc(product.name)}</strong>
          <span>${Number(product.lengthCm)} × ${Number(product.widthCm)} × ${Number(product.heightCm)} cm${isWallItem(product) ? ", treo tường" : ""}</span>
          <span>${ui.money(product.price)}, còn ${product.stockQty}</span></div>
        <button type="button" aria-label="Đặt ${esc(product.name)} vào phòng">+</button></li>`)
      .join("") || "<li>Không có sản phẩm phù hợp.</li>";
  }

  function addProduct(product, point) {
    const item = { product, x: 0, z: 0, turn: 0 };
    if (!point) findPlace(item, stage.placed, stage.room);
    else if (isWallItem(product)) { Object.assign(item, point); clampOnWall(item, stage.room); }
    else Object.assign(item, stage.clampPoint(point, item));
    stage.placed.push(item);
    stage.addObject(item);
    stage.selected = item;
    changed = true;
    stage.refresh();
  }

  filterForm.addEventListener("input", paintCatalog);
  filterForm.addEventListener("submit", event => event.preventDefault());
  byId("roomCatalog").addEventListener("click", event => {
    const button = event.target.closest("button");
    if (button) addProduct(productById.get(Number(button.closest("li").dataset.id)));
  });
  byId("roomCatalog").addEventListener("dragstart", event => {
    event.dataTransfer.setData("text/plain", event.target.closest("li").dataset.id);
  });
  byId("roomView").addEventListener("dragover", event => event.preventDefault());
  byId("roomView").addEventListener("drop", event => {
    event.preventDefault();
    const product = productById.get(Number(event.dataTransfer.getData("text/plain")));
    if (!product) return;
    const point = isWallItem(product) ? stage.wallPoint(event, 0) : stage.groundPoint(event);
    if (point) addProduct(product, point);
  });

  /* ----- Lưu ----- */

  const cm = meters => Math.round(meters * 100);

  byId("saveRooms").addEventListener("click", event => ui.busy(event.currentTarget, async () => {
    const wrong = rooms.find(room => !room.name || !room.items.length);
    if (wrong) {
      showRoom(wrong);
      ui.toast(wrong.name ? `${wrong.name} chưa có món nào. Thêm món hoặc bỏ phòng này rồi lưu.` : "Phòng này chưa có tên.", "error");
      return;
    }
    try {
      const saved = await api.put(`/api/admin/packages/${pack.id}/rooms`, {
        rooms: rooms.map(({ id, name, size, items }) => ({
          id, name, lengthCm: cm(size.length), widthCm: cm(size.width), heightCm: cm(size.height), layout: toLayout(items)
        }))
      });
      // Phòng mới nhận mã theo đúng thứ tự đã gửi
      rooms.forEach((room, i) => { room.id = saved.rooms[i].id; });
      changed = false;
      ui.toast(pack.active ? "Đã lưu phòng mẫu." : "Đã lưu phòng mẫu. Gói đang ngừng bán, bấm Bán lại ở danh sách gói để bán.");
    } catch (e) { staff.fail(e); }
  }).finally(showTotals));

  // Nhắc khi rời trang mà chưa lưu
  window.addEventListener("beforeunload", event => { if (changed) event.preventDefault(); });

  paintCatalog();
  if (rooms.length) showRoom(rooms.find(room => room.id === Number(params.get("room"))) || rooms[0]);
  else addRoom("Phòng khách");
});

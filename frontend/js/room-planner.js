/* Xếp thử đồ vào phòng 3D bằng Three.js. Kích thước trong cảnh tính bằng mét, gốc tọa độ ở giữa sàn.
   Địa chỉ có ?package=ten-goi&room=ma-phong thì mở phòng mẫu của gói đó */
import * as THREE from "three";
import { GLTFLoader } from "three/addons/loaders/GLTFLoader.js";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { RoomEnvironment } from "three/addons/environments/RoomEnvironment.js";
import { againstWall, arrange, clampOnWall, footprint, hang, isWallItem, sizeOf, wallLength } from "./room-layout.js";

const byId = id => document.getElementById(id);
const esc = api.escapeHtml;
const session = api.getSession();

if (session) start();
else api.goLogin();

function start() {
  const storageKey = "room:" + session.username;
  const params = new URLSearchParams(location.search);
  const packageSlug = params.get("package");
  // elements.length là số ô của form nên phải lấy ô theo tên bằng namedItem
  const sizeInput = name => byId("roomSize").elements.namedItem(name);
  const LIMITS = { length: [1, 20], width: [1, 20], height: [2, 6] };
  let room = { length: 5, width: 4, height: 2.8 };
  // Món đặt sàn: { product, x, z, turn, inCart, object }. Món treo có wall, along, y thay cho x, z, turn
  let placed = [];
  let selected = null;
  let catalog = [];

  /* ----- Cảnh 3D ----- */

  const view = byId("roomView");
  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ antialias: true });
  } catch (e) {
    view.textContent = "Trình duyệt này không hỗ trợ hiển thị 3D.";
    return;
  }
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
  view.append(renderer.domElement);
  const scene = new THREE.Scene();
  scene.background = new THREE.Color("#f5f1eb");
  scene.environment = new THREE.PMREMGenerator(renderer).fromScene(new RoomEnvironment(), .04).texture;
  const camera = new THREE.PerspectiveCamera(45, 1, .1, 200);
  const controls = new OrbitControls(camera, renderer.domElement);
  controls.maxPolarAngle = Math.PI / 2 - .05;
  controls.addEventListener("change", draw);
  const walls = new THREE.Group();
  scene.add(walls);

  // Chỉ vẽ lại khi có thay đổi để đỡ tốn pin
  let waiting = false;
  function draw() {
    if (waiting) return;
    waiting = true;
    requestAnimationFrame(() => {
      waiting = false;
      // Tường nào đang ẩn thì món treo trên tường đó cũng ẩn
      placed.forEach(item => { if (item.object) item.object.visible = !isWallItem(item.product) || wallShown(item.wall); });
      renderer.render(scene, camera);
    });
  }

  // Tường chỉ hiện khi camera ở phía trong của nó
  const wallShown = wall => [
    camera.position.z > -room.width / 2, camera.position.x > -room.length / 2,
    camera.position.z < room.width / 2, camera.position.x < room.length / 2
  ][wall];

  new ResizeObserver(() => {
    renderer.setSize(view.clientWidth, view.clientHeight);
    camera.aspect = view.clientWidth / view.clientHeight;
    camera.updateProjectionMatrix();
    draw();
  }).observe(view);

  function buildRoom() {
    walls.traverse(object => { object.geometry?.dispose(); object.material?.dispose(); });
    walls.clear();
    // Hộp chỉ vẽ mặt trong, nên bức tường nằm giữa camera và phòng tự biến mất
    const box = new THREE.Mesh(new THREE.BoxGeometry(room.length, room.height, room.width),
      new THREE.MeshStandardMaterial({ color: "#e4ddd0", side: THREE.BackSide, roughness: 1 }));
    box.position.y = room.height / 2;
    const floor = new THREE.Mesh(new THREE.PlaneGeometry(room.length, room.width),
      new THREE.MeshStandardMaterial({ color: "#c4a783", roughness: .9 }));
    floor.rotation.x = -Math.PI / 2;
    floor.position.y = .002;
    // Đường kẻ cách nhau 1 mét
    const points = [];
    for (let x = -room.length / 2 + 1; x < room.length / 2; x++) points.push(x, .006, -room.width / 2, x, .006, room.width / 2);
    for (let z = -room.width / 2 + 1; z < room.width / 2; z++) points.push(-room.length / 2, .006, z, room.length / 2, .006, z);
    const lines = new THREE.LineSegments(
      new THREE.BufferGeometry().setAttribute("position", new THREE.Float32BufferAttribute(points, 3)),
      new THREE.LineBasicMaterial({ color: "#a98c69" }));
    walls.add(box, floor, lines);
  }

  function resetCamera() {
    const size = Math.max(room.length, room.width, room.height);
    camera.position.set(size * .75, size * 1.05, size * 1.35);
    controls.target.set(0, room.height * .2, 0);
    controls.minDistance = 1;
    controls.maxDistance = size * 4;
    controls.update();
    draw();
  }

  /* ----- Mô hình sản phẩm ----- */

  const loader = new GLTFLoader();
  const models = new Map();

  function boxModel(size) {
    const mesh = new THREE.Mesh(new THREE.BoxGeometry(size.x, size.y, size.z),
      new THREE.MeshStandardMaterial({ color: "#8d9b86", roughness: .8 }));
    mesh.position.y = size.y / 2;
    return mesh;
  }

  // Kéo mô hình về đúng kích thước ghi trên sản phẩm, đáy nằm trên sàn
  function fitModel(model, size) {
    const measure = () => new THREE.Box3().setFromObject(model);
    let real = measure().getSize(new THREE.Vector3());
    // Có mô hình quay ngang so với số đo, xoay lại trước khi chỉnh kích thước
    if (Math.abs(size.x - size.z) > .05 && (size.x > size.z) !== (real.x > real.z)) {
      model.rotation.y += Math.PI / 2;
      real = measure().getSize(new THREE.Vector3());
    }
    const holder = new THREE.Group();
    holder.add(model);
    holder.scale.set(size.x / (real.x || 1), size.y / (real.y || 1), size.z / (real.z || 1));
    const box = new THREE.Box3().setFromObject(holder);
    const center = box.getCenter(new THREE.Vector3());
    holder.position.set(-center.x, -box.min.y, -center.z);
    return holder;
  }

  // Mỗi mô hình chỉ tải một lần, các món giống nhau dùng bản sao
  function loadModel(product) {
    if (!models.has(product.id)) {
      models.set(product.id, loader.loadAsync(product.modelUrl).then(file => fitModel(file.scene, sizeOf(product))));
    }
    return models.get(product.id);
  }

  function addObject(item) {
    const size = sizeOf(item.product);
    const group = new THREE.Group();
    const box = boxModel(size);
    group.add(box);
    group.userData.item = item;
    const frame = new THREE.LineSegments(
      new THREE.EdgesGeometry(new THREE.BoxGeometry(size.x + .02, size.y + .02, size.z + .02)),
      new THREE.LineBasicMaterial({ color: "#b86b4b" }));
    frame.position.y = size.y / 2;
    group.add(frame);
    group.userData.frame = frame;
    item.object = group;
    scene.add(group);
    if (item.product.modelUrl) {
      // Trong lúc tải, hoặc tải lỗi, khối hộp đúng kích thước đứng thay
      loadModel(item.product).then(model => { group.remove(box); group.add(model.clone()); draw(); }).catch(() => {});
    }
    moveObject(item);
  }

  function moveObject(item) {
    if (isWallItem(item.product)) {
      const size = sizeOf(item.product);
      const { x, z } = againstWall(item.wall, item.along, size.z, room);
      item.object.position.set(x, item.y - size.y / 2, z);
      item.object.rotation.y = item.wall * Math.PI / 2;
      return;
    }
    item.object.position.set(item.x, 0, item.z);
    item.object.rotation.y = item.turn * Math.PI / 2;
  }

  /* ----- Kiểm tra vừa phòng ----- */

  function problems(item) {
    const size = sizeOf(item.product);
    if (isWallItem(item.product)) {
      return size.x > wallLength(item.wall, room) || size.y > room.height ? ["lớn hơn bức tường"] : [];
    }
    const result = [];
    if (size.y > room.height) result.push("cao hơn trần");
    const fits = (size.x <= room.length && size.z <= room.width) || (size.z <= room.length && size.x <= room.width);
    if (!fits) result.push("dài hoặc rộng hơn phòng");
    else {
      const area = footprint(item);
      const outside = Math.abs(item.x) + area.x / 2 > room.length / 2 + .001 || Math.abs(item.z) + area.z / 2 > room.width / 2 + .001;
      if (outside) result.push("nằm ra ngoài phòng");
    }
    return result;
  }

  function overlaps(item, others) {
    const a = footprint(item);
    return others.some(other => {
      if (isWallItem(other.product)) return false;
      const b = footprint(other);
      return Math.abs(item.x - other.x) < (a.x + b.x) / 2 && Math.abs(item.z - other.z) < (a.z + b.z) / 2;
    });
  }

  // Tìm chỗ trống đầu tiên, không còn chỗ thì đặt giữa phòng
  function findPlace(item) {
    if (isWallItem(item.product)) { hang(item, placed, room); return; }
    for (const turn of [0, 1]) {
      item.turn = turn;
      const area = footprint(item);
      for (let z = -room.width / 2 + area.z / 2; z <= room.width / 2 - area.z / 2 + .001; z += .25) {
        for (let x = -room.length / 2 + area.x / 2; x <= room.length / 2 - area.x / 2 + .001; x += .25) {
          Object.assign(item, { x, z });
          if (!overlaps(item, placed)) return;
        }
      }
    }
    Object.assign(item, { x: 0, z: 0, turn: 0 });
  }

  /* ----- Danh sách đồ trong phòng ----- */

  function save() {
    if (packageSlug) return;      // phòng mẫu không ghi đè phòng khách tự xếp
    localStorage.setItem(storageKey, JSON.stringify({
      room, items: placed.map(({ object, ...item }) => item)
    }));
  }

  function refresh() {
    placed.forEach(item => {
      const bad = problems(item).length > 0;
      const frame = item.object.userData.frame;
      frame.visible = bad || item === selected;
      frame.material.color.set(bad ? "#c0392b" : "#b86b4b");
    });
    byId("placedList").innerHTML = placed.map((item, i) => {
      const errors = problems(item);
      return `<li class="${item === selected ? "selected" : ""}" data-index="${i}">
        <button type="button" class="placed-name" data-act="select">${esc(item.product.name)}
          ${errors.length ? `<small>Cảnh báo: ${errors.join(", ")}</small>` : ""}</button>
        ${isWallItem(item.product) ? '<small class="wall-note">Treo tường</small>'
          : `<button type="button" data-act="turn" title="Xoay 90 độ" aria-label="Xoay ${esc(item.product.name)}"><i class="fa-solid fa-rotate-right"></i></button>`}
        ${packageSlug ? "" : `<button type="button" data-act="remove" title="Bỏ khỏi phòng" aria-label="Bỏ ${esc(item.product.name)}"><i class="fa-solid fa-trash-can"></i></button>`}</li>`;
    }).join("") || "<li>Chưa có món nào trong phòng.</li>";
    draw();
    if (packageSlug) return;
    const total = placed.reduce((sum, item) => sum + Number(item.product.salePrice), 0);
    byId("placedTotal").textContent = `${placed.length} món, ${ui.money(total)}`;
    byId("roomToCart").disabled = !placed.length;
    paintCatalog();
    save();
  }

  const countOf = id => placed.filter(item => item.product.id === id).length;

  function addProduct(product, point) {
    if (countOf(product.id) >= product.stockQty) {
      ui.toast(product.stockQty ? `Kho chỉ còn ${product.stockQty} sản phẩm này.` : "Sản phẩm này đã hết hàng.", "error");
      return;
    }
    const item = { product, x: 0, z: 0, turn: 0, inCart: false };
    if (!point) findPlace(item);
    else if (isWallItem(product)) { Object.assign(item, point); clampOnWall(item, room); }
    else Object.assign(item, clampPoint(point));
    placed.push(item);
    addObject(item);
    selected = item;
    refresh();
  }

  function removeItem(item) {
    scene.remove(item.object);
    placed = placed.filter(other => other !== item);
    if (selected === item) selected = null;
  }

  byId("placedList").addEventListener("click", event => {
    const button = event.target.closest("[data-act]");
    if (!button) return;
    const item = placed[button.closest("[data-index]").dataset.index];
    selected = item;
    if (button.dataset.act === "turn") { item.turn = (item.turn + 1) % 4; moveObject(item); }
    if (button.dataset.act === "remove") removeItem(item);
    refresh();
  });

  /* ----- Kéo đồ trong phòng ----- */

  const raycaster = new THREE.Raycaster();
  const ground = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
  let drag = null;

  function aim(event) {
    const area = renderer.domElement.getBoundingClientRect();
    raycaster.setFromCamera(new THREE.Vector2(
      (event.clientX - area.left) / area.width * 2 - 1, 1 - (event.clientY - area.top) / area.height * 2), camera);
  }
  // Chỗ tia nhìn chạm tường. Chạm sàn hoặc trần thì tính theo tường current, để món đồ trượt sát mép tường đó
  function wallPoint(event, current) {
    aim(event);
    const { origin, direction } = raycaster.ray;
    const hitWall = wall => {
      const side = (wall % 2 ? room.length : room.width) / 2 * (wall < 2 ? -1 : 1);
      const distance = wall % 2 ? (side - origin.x) / direction.x : (side - origin.z) / direction.z;
      if (!(distance > 0 && distance < 1000)) return null;
      const point = origin.clone().addScaledVector(direction, distance);
      return { wall, along: wall % 2 ? point.z : point.x, y: point.y };
    };
    const shown = [0, 1, 2, 3].filter(wallShown).map(hitWall).filter(Boolean);
    const inside = shown.find(hit => Math.abs(hit.along) <= wallLength(hit.wall, room) / 2 && hit.y >= 0 && hit.y <= room.height);
    return inside || shown.find(hit => hit.wall === current) || shown[0] || null;
  }

  const groundPoint = event => { aim(event); return raycaster.ray.intersectPlane(ground, new THREE.Vector3()); };
  // Tâm món đồ luôn ở trong phòng để không bị kéo mất khỏi màn hình
  const clampPoint = point => ({
    x: THREE.MathUtils.clamp(point.x, -room.length / 2, room.length / 2),
    z: THREE.MathUtils.clamp(point.z, -room.width / 2, room.width / 2)
  });

  function findItem(object) {
    let current = object;
    while (current && !current.userData.item) current = current.parent;
    return current?.userData.item || null;
  }

  renderer.domElement.addEventListener("pointerdown", event => {
    aim(event);
    const hit = raycaster.intersectObjects(placed.filter(item => item.object.visible).map(item => item.object), true).find(result => result.object.isMesh);
    selected = hit ? findItem(hit.object) : null;
    if (selected && isWallItem(selected.product)) {
      const point = wallPoint(event, selected.wall);
      const same = point?.wall === selected.wall;
      drag = { item: selected, along: same ? selected.along - point.along : 0, y: same ? selected.y - point.y : 0 };
    } else if (selected) {
      const point = raycaster.ray.intersectPlane(ground, new THREE.Vector3());
      drag = { item: selected, dx: point ? selected.x - point.x : 0, dz: point ? selected.z - point.z : 0 };
    }
    if (selected) {
      controls.enabled = false;
      renderer.domElement.setPointerCapture(event.pointerId);
    }
    refresh();
  }, true);
  renderer.domElement.addEventListener("pointermove", event => {
    if (!drag) return;
    const { item } = drag;
    if (isWallItem(item.product)) {
      const point = wallPoint(event, item.wall);
      if (!point) return;
      if (point.wall !== item.wall) drag.along = 0;      // sang tường khác thì bám theo con trỏ
      Object.assign(item, { wall: point.wall, along: point.along + drag.along, y: point.y + drag.y });
      clampOnWall(item, room);
      moveObject(item);
      draw();
      return;
    }
    const point = groundPoint(event);
    if (!point) return;
    Object.assign(item, clampPoint({ x: point.x + drag.dx, z: point.z + drag.dz }));
    moveObject(item);
    draw();
  });
  function endDrag() {
    if (!drag) return;
    drag = null;
    controls.enabled = true;
    refresh();
  }
  renderer.domElement.addEventListener("pointerup", endDrag);
  renderer.domElement.addEventListener("pointercancel", endDrag);

  /* ----- Danh sách sản phẩm để chọn ----- */

  const filterForm = byId("roomFilter");
  filterForm.elements.type.innerHTML = ui.options(ui.TYPE_NAMES, "Mọi loại");
  let searchNo = 0;

  function paintCatalog() {
    byId("roomCatalog").innerHTML = catalog.map(product => {
      const full = countOf(product.id) >= product.stockQty;
      return `<li draggable="${!full}" data-id="${product.id}" class="${full ? "full" : ""}">
        <img src="${esc(product.imageUrl)}" alt="" loading="lazy" draggable="false" />
        <div><strong>${esc(product.name)}</strong>
          <span>${Number(product.lengthCm)} × ${Number(product.widthCm)} × ${Number(product.heightCm)} cm${isWallItem(product) ? ", treo tường" : ""}</span>
          <span>${ui.money(product.salePrice)}, ${product.stockQty ? `còn ${product.stockQty}` : "hết hàng"}</span></div>
        <button type="button" aria-label="Đặt ${esc(product.name)} vào phòng" ${full ? "disabled" : ""}>+</button></li>`;
    }).join("") || "<li>Không có sản phẩm phù hợp.</li>";
  }

  async function search(page) {
    const current = ++searchNo;
    const values = {
      keyword: filterForm.elements.keyword.value.trim(), type: filterForm.elements.type.value, page
    };
    // Chỉ hiện món vừa phòng: cạnh nào cũng không dài hơn cạnh dài nhất của phòng
    if (filterForm.elements.fit.checked) {
      const longest = Math.round(Math.max(room.length, room.width) * 100);
      Object.assign(values, { maxLengthCm: longest, maxWidthCm: longest, maxHeightCm: Math.round(room.height * 100) });
    }
    try {
      const result = await api.get("/api/customer/room-plan/products?" + ui.query(values));
      if (current !== searchNo) return;
      catalog = result.content;
      paintCatalog();
      ui.renderPages(byId("roomPages"), result, search);
    } catch (e) {
      if (e.status === 401) api.goLogin();
      else ui.showError(e);
    }
  }
  let timer;
  filterForm.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(() => search(0), 300); });
  filterForm.addEventListener("submit", event => event.preventDefault());

  const productById = id => catalog.find(product => product.id === Number(id));
  byId("roomCatalog").addEventListener("click", event => {
    const button = event.target.closest("button");
    if (button) addProduct(productById(button.closest("li").dataset.id));
  });
  byId("roomCatalog").addEventListener("dragstart", event => {
    event.dataTransfer.setData("text/plain", event.target.closest("li").dataset.id);
  });
  view.addEventListener("dragover", event => event.preventDefault());
  view.addEventListener("drop", event => {
    event.preventDefault();
    const product = productById(event.dataTransfer.getData("text/plain"));
    if (!product) return;
    const point = isWallItem(product) ? wallPoint(event, 0) : groundPoint(event);
    if (point) addProduct(product, point);
  });

  /* ----- Kích thước phòng và giỏ hàng ----- */

  const sizeForm = byId("roomSize");
  sizeForm.addEventListener("submit", event => event.preventDefault());
  sizeForm.addEventListener("change", () => {
    Object.entries(LIMITS).forEach(([name, [min, max]]) => {
      const input = sizeInput(name);
      const value = Number(input.value);
      if (value) room[name] = Math.min(Math.max(value, min), max);
      input.value = room[name];
    });
    buildRoom();
    placed.filter(item => isWallItem(item.product)).forEach(item => { clampOnWall(item, room); moveObject(item); });
    resetCamera();
    refresh();
    if (filterForm.elements.fit.checked) search(0);
  });
  byId("resetView").addEventListener("click", resetCamera);
  byId("clearRoom").addEventListener("click", () => {
    if (packageSlug) return;
    [...placed].forEach(removeItem);
    refresh();
  });

  if (!packageSlug) byId("roomToCart").addEventListener("click", event => ui.busy(event.currentTarget, async () => {
    const counts = new Map();
    placed.forEach(item => counts.set(item.product.id, (counts.get(item.product.id) || 0) + 1));
    try {
      await api.post("/api/customer/room-plan/cart", {
        items: [...counts].map(([productId, quantity]) => ({ productId, quantity }))
      });
      placed.forEach(item => { item.inCart = true; });
      save();
      location.href = "cart.html";
    } catch (e) {
      if (e.status === 401) api.goLogin();
      else ui.showError(e);
    }
  }));

  // Món đã vào giỏ rồi bị khách bỏ khỏi giỏ thì cũng bỏ khỏi phòng
  async function syncWithCart() {
    if (!placed.some(item => item.inCart)) return;
    const { items } = await api.get("/api/customer/cart");
    const left = new Map(items.filter(item => item.productId).map(item => [item.productId, item.quantity]));
    placed.filter(item => item.inCart).forEach(item => {
      const count = left.get(item.product.id) || 0;
      if (count > 0) left.set(item.product.id, count - 1);
      else removeItem(item);
    });
    refresh();
  }

  function restore() {
    try {
      const saved = JSON.parse(localStorage.getItem(storageKey));
      if (!saved) return;
      room = saved.room;
      placed = saved.items;
      // Phòng lưu từ bản trước chưa có số lần xoay và vị trí treo
      placed.forEach(item => {
        item.turn ??= item.turned ? 1 : 0;
        if (isWallItem(item.product) && item.wall === undefined) hang(item, placed.filter(other => other !== item && other.wall !== undefined), room);
      });
    } catch (e) { localStorage.removeItem(storageKey); }
  }

  /* ----- Phòng mẫu của gói căn hộ ----- */

  async function showPackageList() {
    const names = {};
    for (let page = 0, pages = 1; page < pages; page++) {
      const result = await api.get("/api/packages?page=" + page);
      pages = result.totalPages;
      result.content.forEach(pack => { names[pack.slug] = pack.name; });
    }
    byId("roomSource").innerHTML = ui.options(names, "Phòng của tôi", packageSlug);
  }
  byId("roomSource").addEventListener("change", event => {
    location.href = "room-planner.html" + (event.target.value ? "?package=" + encodeURIComponent(event.target.value) : "");
  });

  async function openPackageRoom() {
    const pack = await api.get("/api/packages/" + encodeURIComponent(packageSlug));
    const rooms = pack.rooms.filter(item => item.lengthCm && item.widthCm && item.heightCm);
    const current = rooms.find(item => item.id === Number(params.get("room"))) || rooms[0];
    if (!current) { ui.toast("Gói này chưa có kích thước phòng.", "error"); return; }
    room = { length: current.lengthCm / 100, width: current.widthCm / 100, height: current.heightCm / 100 };
    byId("sampleInfo").innerHTML = `<div class="sample-rooms">${rooms.map(item =>
        `<a href="room-planner.html?package=${encodeURIComponent(packageSlug)}&room=${item.id}" ${item === current ? 'aria-current="true"' : ""}>${esc(item.name)}</a>`).join("")}</div>
      <p class="small mt-3 mb-2">${esc(current.name)}, ${room.length} × ${room.width} m, trần cao ${room.height} m. Có thể kéo và xoay đồ để xem thử. Gói bán trọn bộ nên không bỏ bớt hoặc đổi món.</p>
      <a class="text-link" href="packages/${encodeURIComponent(packageSlug)}">Xem chi tiết gói</a>`;
    byId("placedTotal").textContent = `Cả gói ${pack.rooms.length} phòng: ${ui.money(pack.salePrice)}`;
    const button = byId("roomToCart");
    button.textContent = pack.inStock ? "Thêm cả gói vào giỏ" : "Gói đã hết hàng";
    button.disabled = !pack.inStock;
    button.addEventListener("click", () => cart.add({ packageId: pack.id, quantity: 1 }, button));

    // Gói chỉ có tên sản phẩm, kích thước và mô hình 3D lấy từ trang chi tiết của từng món
    const products = await Promise.all(current.items.map(item =>
      api.get("/api/products/" + encodeURIComponent(item.productSlug)).catch(() => null)));
    if (products.includes(null)) ui.toast("Có món trong gói đã ngừng bán nên không hiện được.", "error");
    const layOut = () => {
      [...placed].forEach(removeItem);
      placed = current.items.flatMap((item, i) => products[i] ? Array.from({ length: item.quantity }, () => ({ product: products[i] })) : []);
      arrange(placed, room);
      placed.forEach(addObject);
      refresh();
    };
    buildRoom();
    resetCamera();
    layOut();
    byId("clearRoom").addEventListener("click", layOut);
  }

  showPackageList().catch(() => { byId("roomSource").closest("div").hidden = true; });
  if (packageSlug) {
    byId("ownRoom").hidden = true;
    byId("sampleInfo").hidden = false;
    byId("clearRoom").textContent = "Sắp lại như đầu";
    buildRoom();
    openPackageRoom().catch(e => ui.showError(e));
    return;
  }

  restore();
  Object.keys(LIMITS).forEach(name => { sizeInput(name).value = room[name]; });
  buildRoom();
  placed.forEach(addObject);
  resetCamera();
  refresh();
  search(0);
  syncWithCart().catch(() => { /* chưa đọc được giỏ thì giữ nguyên phòng */ });
}

/* Phòng 3D dùng chung cho trang xếp phòng của khách và trang sắp phòng mẫu của quản trị viên:
   dựng phòng, tải mô hình, kéo và xoay đồ. Kích thước tính bằng mét, gốc tọa độ ở giữa sàn */
import * as THREE from "three";
import { GLTFLoader } from "three/addons/loaders/GLTFLoader.js";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { RoomEnvironment } from "three/addons/environments/RoomEnvironment.js";
import { againstWall, clampOnFloor, clampOnWall, footprint, isWallItem, sizeOf, wallLength } from "./room-layout.js";

/* view là khung vẽ, list là danh sách đồ bên dưới. onRefresh chạy mỗi lần vẽ lại danh sách,
   onMove chạy sau khi người dùng kéo, xoay hoặc bỏ một món. Trình duyệt không có WebGL thì trả về null */
export function createStage({ view, list, canRemove = false, keepInside = false, onRefresh = () => {}, onMove = () => {} }) {
  const esc = api.escapeHtml;
  // Món đặt sàn: { product, x, z, turn, inCart, object }. Món treo có wall, along, y thay cho x, z, turn
  const stage = { room: { length: 5, width: 4, height: 2.8 }, placed: [], selected: null };

  /* ----- Cảnh 3D ----- */

  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ antialias: true });
  } catch (e) {
    view.textContent = "Trình duyệt này không hỗ trợ hiển thị 3D.";
    return null;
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
      stage.placed.forEach(item => { if (item.object) item.object.visible = !isWallItem(item.product) || wallShown(item.wall); });
      renderer.render(scene, camera);
    });
  }

  // Tường chỉ hiện khi camera ở phía trong của nó
  const wallShown = wall => [
    camera.position.z > -stage.room.width / 2, camera.position.x > -stage.room.length / 2,
    camera.position.z < stage.room.width / 2, camera.position.x < stage.room.length / 2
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
    const box = new THREE.Mesh(new THREE.BoxGeometry(stage.room.length, stage.room.height, stage.room.width),
      new THREE.MeshStandardMaterial({ color: "#e4ddd0", side: THREE.BackSide, roughness: 1 }));
    box.position.y = stage.room.height / 2;
    const floor = new THREE.Mesh(new THREE.PlaneGeometry(stage.room.length, stage.room.width),
      new THREE.MeshStandardMaterial({ color: "#c4a783", roughness: .9 }));
    floor.rotation.x = -Math.PI / 2;
    floor.position.y = .002;
    // Đường kẻ cách nhau 1 mét
    const points = [];
    for (let x = -stage.room.length / 2 + 1; x < stage.room.length / 2; x++) points.push(x, .006, -stage.room.width / 2, x, .006, stage.room.width / 2);
    for (let z = -stage.room.width / 2 + 1; z < stage.room.width / 2; z++) points.push(-stage.room.length / 2, .006, z, stage.room.length / 2, .006, z);
    const lines = new THREE.LineSegments(
      new THREE.BufferGeometry().setAttribute("position", new THREE.Float32BufferAttribute(points, 3)),
      new THREE.LineBasicMaterial({ color: "#a98c69" }));
    walls.add(box, floor, lines);
  }

  function resetCamera() {
    const size = Math.max(stage.room.length, stage.room.width, stage.room.height);
    camera.position.set(size * .75, size * 1.05, size * 1.35);
    controls.target.set(0, stage.room.height * .2, 0);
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
      const { x, z } = againstWall(item.wall, item.along, size.z, stage.room);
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
      return size.x > wallLength(item.wall, stage.room) || size.y > stage.room.height ? ["lớn hơn bức tường"] : [];
    }
    const result = [];
    if (size.y > stage.room.height) result.push("cao hơn trần");
    const fits = (size.x <= stage.room.length && size.z <= stage.room.width) || (size.z <= stage.room.length && size.x <= stage.room.width);
    if (!fits) result.push("dài hoặc rộng hơn phòng");
    else {
      const area = footprint(item);
      const outside = Math.abs(item.x) + area.x / 2 > stage.room.length / 2 + .001 || Math.abs(item.z) + area.z / 2 > stage.room.width / 2 + .001;
      if (outside) result.push("nằm ra ngoài phòng");
    }
    return result;
  }

  /* ----- Danh sách đồ trong phòng ----- */

  function refresh() {
    stage.placed.forEach(item => {
      const bad = problems(item).length > 0;
      const frame = item.object.userData.frame;
      frame.visible = bad || item === stage.selected;
      frame.material.color.set(bad ? "#c0392b" : "#b86b4b");
    });
    list.innerHTML = stage.placed.map((item, i) => {
      const errors = problems(item);
      return `<li class="${item === stage.selected ? "selected" : ""}" data-index="${i}">
        <button type="button" class="placed-name" data-act="select">${esc(item.product.name)}
          ${errors.length ? `<small>Cảnh báo: ${errors.join(", ")}</small>` : ""}</button>
        ${isWallItem(item.product) ? '<small class="wall-note">Treo tường</small>'
          : `<button type="button" data-act="turn" title="Xoay 90 độ" aria-label="Xoay ${esc(item.product.name)}"><i class="fa-solid fa-rotate-right"></i></button>`}
        ${canRemove ? `<button type="button" data-act="remove" title="Bỏ khỏi phòng" aria-label="Bỏ ${esc(item.product.name)}"><i class="fa-solid fa-trash-can"></i></button>` : ""}</li>`;
    }).join("") || "<li>Chưa có món nào trong phòng.</li>";
    draw();
    onRefresh();
  }

  function removeItem(item) {
    scene.remove(item.object);
    stage.placed = stage.placed.filter(other => other !== item);
    if (stage.selected === item) stage.selected = null;
  }

  // Thay toàn bộ đồ trong phòng. Món đã dựng rồi thì dùng lại
  function showItems(items) {
    stage.placed.forEach(item => scene.remove(item.object));
    stage.selected = null;
    stage.placed = items;
    items.forEach(item => {
      if (!item.object) addObject(item);
      else { scene.add(item.object); moveObject(item); }
    });
  }

  list.addEventListener("click", event => {
    const button = event.target.closest("[data-act]");
    if (!button) return;
    const item = stage.placed[button.closest("[data-index]").dataset.index];
    stage.selected = item;
    if (button.dataset.act === "turn") {
      item.turn = (item.turn + 1) % 4;
      Object.assign(item, clampPoint(item, item));
      moveObject(item);
      onMove();
    }
    if (button.dataset.act === "remove") { removeItem(item); onMove(); }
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
      const side = (wall % 2 ? stage.room.length : stage.room.width) / 2 * (wall < 2 ? -1 : 1);
      const distance = wall % 2 ? (side - origin.x) / direction.x : (side - origin.z) / direction.z;
      if (!(distance > 0 && distance < 1000)) return null;
      const point = origin.clone().addScaledVector(direction, distance);
      return { wall, along: wall % 2 ? point.z : point.x, y: point.y };
    };
    const shown = [0, 1, 2, 3].filter(wallShown).map(hitWall).filter(Boolean);
    const inside = shown.find(hit => Math.abs(hit.along) <= wallLength(hit.wall, stage.room) / 2 && hit.y >= 0 && hit.y <= stage.room.height);
    return inside || shown.find(hit => hit.wall === current) || shown[0] || null;
  }

  const groundPoint = event => { aim(event); return raycaster.ray.intersectPlane(ground, new THREE.Vector3()); };
  // Tâm món đồ luôn ở trong phòng để không bị kéo mất khỏi màn hình. Có keepInside thì cả món đồ phải nằm trong
  const clampPoint = (point, item) => keepInside ? clampOnFloor({ ...item, x: point.x, z: point.z }, stage.room) : {
    x: THREE.MathUtils.clamp(point.x, -stage.room.length / 2, stage.room.length / 2),
    z: THREE.MathUtils.clamp(point.z, -stage.room.width / 2, stage.room.width / 2)
  };

  function findItem(object) {
    let current = object;
    while (current && !current.userData.item) current = current.parent;
    return current?.userData.item || null;
  }

  renderer.domElement.addEventListener("pointerdown", event => {
    aim(event);
    const hit = raycaster.intersectObjects(stage.placed.filter(item => item.object.visible).map(item => item.object), true).find(result => result.object.isMesh);
    stage.selected = hit ? findItem(hit.object) : null;
    if (stage.selected && isWallItem(stage.selected.product)) {
      const point = wallPoint(event, stage.selected.wall);
      const same = point?.wall === stage.selected.wall;
      drag = { item: stage.selected, along: same ? stage.selected.along - point.along : 0, y: same ? stage.selected.y - point.y : 0 };
    } else if (stage.selected) {
      const point = raycaster.ray.intersectPlane(ground, new THREE.Vector3());
      drag = { item: stage.selected, dx: point ? stage.selected.x - point.x : 0, dz: point ? stage.selected.z - point.z : 0 };
    }
    if (stage.selected) {
      controls.enabled = false;
      renderer.domElement.setPointerCapture(event.pointerId);
    }
    refresh();
  }, true);
  renderer.domElement.addEventListener("pointermove", event => {
    if (!drag) return;
    const { item } = drag;
    drag.moved = true;
    if (isWallItem(item.product)) {
      const point = wallPoint(event, item.wall);
      if (!point) return;
      if (point.wall !== item.wall) drag.along = 0;      // sang tường khác thì bám theo con trỏ
      Object.assign(item, { wall: point.wall, along: point.along + drag.along, y: point.y + drag.y });
      clampOnWall(item, stage.room);
      moveObject(item);
      draw();
      return;
    }
    const point = groundPoint(event);
    if (!point) return;
    Object.assign(item, clampPoint({ x: point.x + drag.dx, z: point.z + drag.dz }, item));
    moveObject(item);
    draw();
  });
  function endDrag() {
    if (!drag) return;
    const { moved } = drag;
    drag = null;
    controls.enabled = true;
    refresh();
    if (moved) onMove();
  }
  renderer.domElement.addEventListener("pointerup", endDrag);
  renderer.domElement.addEventListener("pointercancel", endDrag);

  return Object.assign(stage, {
    draw, buildRoom, resetCamera, loadModel, addObject, moveObject, removeItem, showItems, refresh, wallPoint, groundPoint, clampPoint
  });
}

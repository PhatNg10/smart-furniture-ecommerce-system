/* Trang xếp thử đồ vào phòng 3D của khách.
   Địa chỉ có ?package=ten-goi&room=ma-phong thì mở phòng mẫu của gói đó */
import { applyLayout, clampOnWall, findPlace, hang, isWallItem } from "./room-layout.js";
import { createStage } from "./room-stage.js";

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
  let catalog = [];

  const view = byId("roomView");
  const stage = createStage({ view, list: byId("placedList"), canRemove: !packageSlug, onRefresh: showTotal });
  if (!stage) return;

  /* ----- Danh sách đồ trong phòng ----- */

  function save() {
    if (packageSlug) return;      // phòng mẫu không ghi đè phòng khách tự xếp
    localStorage.setItem(storageKey, JSON.stringify({
      room: stage.room, items: stage.placed.map(({ object, ...item }) => item)
    }));
  }

  function showTotal() {
    if (packageSlug) return;
    const total = stage.placed.reduce((sum, item) => sum + Number(item.product.salePrice), 0);
    byId("placedTotal").textContent = `${stage.placed.length} món, ${ui.money(total)}`;
    byId("roomToCart").disabled = !stage.placed.length;
    paintCatalog();
    save();
  }

  const countOf = id => stage.placed.filter(item => item.product.id === id).length;

  function addProduct(product, point) {
    if (countOf(product.id) >= product.stockQty) {
      ui.toast(product.stockQty ? `Kho chỉ còn ${product.stockQty} sản phẩm này.` : "Sản phẩm này đã hết hàng.", "error");
      return;
    }
    const item = { product, x: 0, z: 0, turn: 0, inCart: false };
    if (!point) findPlace(item, stage.placed, stage.room);
    else if (isWallItem(product)) { Object.assign(item, point); clampOnWall(item, stage.room); }
    else Object.assign(item, stage.clampPoint(point));
    stage.placed.push(item);
    stage.addObject(item);
    stage.selected = item;
    stage.refresh();
  }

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
      const longest = Math.round(Math.max(stage.room.length, stage.room.width) * 100);
      Object.assign(values, { maxLengthCm: longest, maxWidthCm: longest, maxHeightCm: Math.round(stage.room.height * 100) });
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
    const point = isWallItem(product) ? stage.wallPoint(event, 0) : stage.groundPoint(event);
    if (point) addProduct(product, point);
  });

  /* ----- Kích thước phòng và giỏ hàng ----- */

  const sizeForm = byId("roomSize");
  sizeForm.addEventListener("submit", event => event.preventDefault());
  sizeForm.addEventListener("change", () => {
    Object.entries(LIMITS).forEach(([name, [min, max]]) => {
      const input = sizeInput(name);
      const value = Number(input.value);
      if (value) stage.room[name] = Math.min(Math.max(value, min), max);
      input.value = stage.room[name];
    });
    stage.buildRoom();
    stage.placed.filter(item => isWallItem(item.product)).forEach(item => { clampOnWall(item, stage.room); stage.moveObject(item); });
    stage.resetCamera();
    stage.refresh();
    if (filterForm.elements.fit.checked) search(0);
  });
  byId("resetView").addEventListener("click", stage.resetCamera);
  byId("clearRoom").addEventListener("click", () => {
    if (packageSlug) return;
    [...stage.placed].forEach(stage.removeItem);
    stage.refresh();
  });

  if (!packageSlug) byId("roomToCart").addEventListener("click", event => ui.busy(event.currentTarget, async () => {
    const counts = new Map();
    stage.placed.forEach(item => counts.set(item.product.id, (counts.get(item.product.id) || 0) + 1));
    try {
      await api.post("/api/customer/room-plan/cart", {
        items: [...counts].map(([productId, quantity]) => ({ productId, quantity }))
      });
      stage.placed.forEach(item => { item.inCart = true; });
      save();
      location.href = "cart.html";
    } catch (e) {
      if (e.status === 401) api.goLogin();
      else ui.showError(e);
    }
  }));

  // Món đã vào giỏ rồi bị khách bỏ khỏi giỏ thì cũng bỏ khỏi phòng
  async function syncWithCart() {
    if (!stage.placed.some(item => item.inCart)) return;
    const { items } = await api.get("/api/customer/cart");
    const left = new Map(items.filter(item => item.productId).map(item => [item.productId, item.quantity]));
    stage.placed.filter(item => item.inCart).forEach(item => {
      const count = left.get(item.product.id) || 0;
      if (count > 0) left.set(item.product.id, count - 1);
      else stage.removeItem(item);
    });
    stage.refresh();
  }

  function restore() {
    try {
      const saved = JSON.parse(localStorage.getItem(storageKey));
      if (!saved) return;
      stage.room = saved.room;
      stage.placed = saved.items;
      // Phòng lưu từ bản trước chưa có số lần xoay và vị trí treo
      stage.placed.forEach(item => {
        item.turn ??= item.turned ? 1 : 0;
        if (isWallItem(item.product) && item.wall === undefined) hang(item, stage.placed.filter(other => other !== item && other.wall !== undefined), stage.room);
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

  async function openPackage() {
    const pack = await api.get("/api/packages/" + encodeURIComponent(packageSlug));
    const rooms = pack.rooms.filter(item => item.lengthCm && item.widthCm && item.heightCm);
    if (!rooms.length) { ui.toast("Gói này chưa có kích thước phòng.", "error"); return; }
    byId("sampleInfo").innerHTML = `<div class="sample-rooms">${rooms.map(item =>
        `<button type="button" data-room="${item.id}">${esc(item.name)}</button>`).join("")}</div>
      <p class="small mt-3 mb-2"><span id="sampleSize"></span> Có thể kéo và xoay đồ để xem thử. Gói bán trọn bộ nên không bỏ bớt hoặc đổi món.</p>
      <a class="text-link" href="packages/${encodeURIComponent(packageSlug)}">Xem chi tiết gói</a>`;
    byId("placedTotal").textContent = `Cả gói ${pack.rooms.length} phòng: ${ui.money(pack.salePrice)}`;
    const cartButton = byId("roomToCart");
    cartButton.textContent = pack.inStock ? "Thêm cả gói vào giỏ" : "Gói đã hết hàng";
    cartButton.disabled = !pack.inStock;
    cartButton.addEventListener("click", () => cart.add({ packageId: pack.id, quantity: 1 }, cartButton));

    // Gói chỉ có tên sản phẩm, kích thước và mô hình 3D lấy từ trang chi tiết. Món có ở nhiều phòng chỉ tải một lần
    const products = new Map();
    const loadProduct = slug => {
      if (!products.has(slug)) products.set(slug, api.get("/api/products/" + encodeURIComponent(slug)).catch(() => null));
      return products.get(slug);
    };
    const loadProducts = sample => Promise.all(sample.items.map(item => loadProduct(item.productSlug)));

    const layouts = new Map();      // đồ của từng phòng, giữ chỗ khách đã kéo khi chuyển qua lại
    let current = null;

    async function showRoom(sample, again) {
      current = sample;
      const found = await loadProducts(sample);
      if (current !== sample) return;      // khách đã bấm sang phòng khác
      if (found.includes(null)) ui.toast("Có món trong gói đã ngừng bán nên không hiện được.", "error");
      stage.room = { length: sample.lengthCm / 100, width: sample.widthCm / 100, height: sample.heightCm / 100 };
      if (again || !layouts.has(sample.id)) {
        const items = sample.items.flatMap((item, i) => found[i] ? Array.from({ length: item.quantity }, () => ({ product: found[i] })) : []);
        applyLayout(items, sample.layout, stage.room);
        layouts.set(sample.id, items);
      }
      stage.showItems(layouts.get(sample.id));
      byId("sampleInfo").querySelectorAll("[data-room]").forEach(button =>
        button.setAttribute("aria-pressed", Number(button.dataset.room) === sample.id));
      byId("sampleSize").textContent = `${sample.name}, ${stage.room.length} × ${stage.room.width} m, trần cao ${stage.room.height} m.`;
      params.set("room", sample.id);
      history.replaceState(null, "", "room-planner.html?" + params);
      stage.buildRoom();
      if (!again) stage.resetCamera();
      stage.refresh();
    }

    byId("sampleInfo").addEventListener("click", event => {
      const id = Number(event.target.closest("[data-room]")?.dataset.room);
      if (id && id !== current.id) showRoom(rooms.find(item => item.id === id));
    });
    byId("clearRoom").addEventListener("click", () => showRoom(current, true));

    await showRoom(rooms.find(item => item.id === Number(params.get("room"))) || rooms[0]);
    // Phòng đang xem tải trước, xong mới tải sẵn các phòng còn lại
    const ready = found => Promise.all(found.filter(product => product?.modelUrl).map(product => stage.loadModel(product).catch(() => null)));
    await ready(await loadProducts(current));
    for (const sample of rooms) await ready(await loadProducts(sample));
  }

  showPackageList().catch(() => { byId("roomSource").closest("div").hidden = true; });
  if (packageSlug) {
    byId("ownRoom").hidden = true;
    byId("sampleInfo").hidden = false;
    byId("clearRoom").textContent = "Sắp lại như đầu";
    stage.buildRoom();
    openPackage().catch(e => ui.showError(e));
    return;
  }

  restore();
  Object.keys(LIMITS).forEach(name => { sizeInput(name).value = stage.room[name]; });
  stage.buildRoom();
  stage.placed.forEach(stage.addObject);
  stage.resetCamera();
  stage.refresh();
  search(0);
  syncWithCart().catch(() => { /* chưa đọc được giỏ thì giữ nguyên phòng */ });
}

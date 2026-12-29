/* Trang chi tiết gói căn hộ, mở bằng đường dẫn /packages/ten-goi */
(async function () {
  "use strict";

  const esc = api.escapeHtml;
  const byId = id => document.getElementById(id);
  const root = byId("pkgRoot");

  function roomHtml(room, index, slug) {
    const hasSize = [room.lengthCm, room.widthCm, room.heightCm].every(Boolean);
    const size = hasSize
      ? `${room.lengthCm / 100} × ${room.widthCm / 100} m, trần cao ${room.heightCm / 100} m` : "";
    return `<details class="room-block" ${index === 0 ? "open" : ""}>
      <summary><strong>${esc(room.name)}</strong><span>${size}</span></summary>
      <ul>${room.items.map(item => `<li><a href="products/${encodeURIComponent(item.productSlug)}">
        <img src="${esc(item.imageUrl)}" alt="" loading="lazy" /><span>${esc(item.productName)}</span></a>
        <strong>× ${item.quantity}</strong></li>`).join("")}</ul>
      ${hasSize ? `<a class="btn btn-outline-custom btn-sm mb-3" href="room-planner.html?package=${encodeURIComponent(slug)}&room=${room.id}"><i class="fa-solid fa-cube me-2"></i>Xem trong phòng 3D</a>` : ""}</details>`;
  }

  try {
    const slug = decodeURIComponent(location.pathname.split("/")[2] || "");
    const pack = await api.get("/api/packages/" + encodeURIComponent(slug));
    document.title = pack.name + " – Furnora";
    byId("breadcrumbName").textContent = pack.name;
    byId("pkgName").textContent = pack.name;
    byId("pkgInfo").textContent = `${ui.APARTMENT_NAMES[pack.apartmentType]}, ${Number(pack.areaM2)} m²`;
    root.innerHTML = `<div class="row g-4 g-lg-5">
        <div class="col-lg-7">
          <img class="pkg-photo" src="${esc(pack.imageUrl)}" alt="${esc(pack.name)}" />
          <h2 class="pkg-rooms-title">Trong gói có gì</h2>
          ${pack.rooms.map((room, i) => roomHtml(room, i, pack.slug)).join("")}
        </div>
        <div class="col-lg-5"><aside class="pkg-side">
          <div class="pkg-price">${ui.money(pack.salePrice)}
            ${pack.discountPercent ? `<del>${ui.money(pack.packagePrice)}</del><span class="badge-soft accent position-static">-${pack.discountPercent}%</span>` : ""}</div>
          <span class="stock-badge ${pack.inStock ? "stock-ok" : "stock-out"}">${pack.inStock ? `Còn ${pack.stockQty} gói` : "Hết hàng"}</span>
          <p class="mt-3">${esc(pack.description)}</p>
          <button type="button" class="btn btn-primary-custom w-100" id="addToCartBtn" ${pack.inStock ? "" : "disabled"}>Thêm vào giỏ</button>
          <button type="button" class="btn btn-outline-custom w-100 mt-2" id="chatBtn">Chat tư vấn về gói này</button>
          <ul class="pkg-notes"><li>Giá trọn gói, đã gồm công lắp đặt.</li>
            <li>Không bỏ bớt hoặc đổi sản phẩm trong gói.</li>
            <li>Giao và lắp từ thứ Ba đến Chủ nhật, 7 giờ đến 18 giờ.</li></ul>
        </aside></div></div>`;
    byId("addToCartBtn").addEventListener("click", event => cart.add({ packageId: pack.id, quantity: 1 }, event.currentTarget));
    byId("chatBtn").addEventListener("click", () => chat.open({ packageId: pack.id, name: pack.name }));
    tracking.packageView(pack.id);
  } catch (e) {
    byId("breadcrumbName").textContent = "Không mở được gói";
    root.innerHTML = `<div class="empty-cart"><h3>${e.status === 404 ? "Không tìm thấy gói này, có thể gói đã ngừng bán." : esc(e.message)}</h3>
      <a href="packages.html" class="btn btn-primary-custom mt-2">Xem tất cả gói</a></div>`;
  }
})();

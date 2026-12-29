/* Sản phẩm yêu thích: nút trái tim ở mọi trang và trang danh sách yêu thích */
(function () {
  "use strict";

  let ids = new Set();

  function paint() {
    document.querySelectorAll(".heart-btn[data-id]").forEach(button => {
      const liked = ids.has(Number(button.dataset.id));
      button.querySelector("i").className = `${liked ? "fa-solid" : "fa-regular"} fa-heart`;
      button.setAttribute("aria-label", liked ? "Bỏ khỏi yêu thích" : "Thêm vào yêu thích");
      button.setAttribute("aria-pressed", liked);
    });
  }

  async function toggle(id, button) {
    if (!api.getSession()) { api.goLogin(); return; }
    await ui.busy(button, async () => {
      try {
        if (ids.has(id)) {
          await api.delete("/api/customer/wishlist/" + id);
          ids.delete(id);
        } else {
          await api.put("/api/customer/wishlist/" + id);
          ids.add(id);
        }
        paint();
      } catch (e) {
        if (e.status === 401) api.goLogin();
        else ui.showError(e);
      }
    });
  }

  document.addEventListener("click", event => {
    const button = event.target.closest(".heart-btn[data-id]");
    if (!button) return;
    // Trái tim nằm trong thẻ link của sản phẩm, chặn để không mở trang chi tiết
    event.preventDefault();
    toggle(Number(button.dataset.id), button);
  });
  document.addEventListener("shop:rendered", paint);

  /* Trang wishlist.html */
  const grid = document.getElementById("wishlistGrid");

  function renderPage(list) {
    const esc = api.escapeHtml;
    document.getElementById("wishlistCountBadge").textContent = list.length + " sản phẩm";
    document.getElementById("wishlistEmpty").classList.toggle("d-none", list.length > 0);
    grid.classList.toggle("d-none", !list.length);
    grid.innerHTML = list.map(p => `<div class="col-6 col-md-4">
        <article class="product-card">
          <a href="products/${encodeURIComponent(p.slug)}">
            <div class="product-media product-photo">
              ${p.discountPercent ? `<span class="badge-soft accent">-${p.discountPercent}%</span>` : ""}
              <img src="${esc(p.imageUrl)}" alt="${esc(p.name)}" loading="lazy" />
            </div>
            <div class="product-info">
              <p>${esc(ui.TYPE_NAMES[p.type])}</p>
              <h3>${esc(p.name)}</h3>
              <div class="price">${ui.money(p.salePrice)}${p.discountPercent ? ` <del>${ui.money(p.price)}</del>` : ""}</div>
            </div>
          </a>
          <div class="d-flex gap-2 mt-2">
            <button type="button" class="btn btn-primary-custom btn-sm flex-grow-1" data-add="${p.id}" ${p.stockQty > 0 ? "" : "disabled"}>
              ${p.stockQty > 0 ? "Thêm vào giỏ" : "Hết hàng"}</button>
            <button type="button" class="btn btn-outline-custom btn-sm" data-remove="${p.id}" aria-label="Bỏ ${esc(p.name)} khỏi yêu thích">
              <i class="fa-solid fa-trash-can"></i></button>
          </div>
        </article>
      </div>`).join("");
  }

  async function startPage() {
    const optIn = document.getElementById("emailOptInBtn");
    const showOptIn = on => {
      optIn.disabled = on;
      optIn.textContent = on ? "Đã đăng ký" : "Đồng ý nhận email";
    };
    let list = await api.get("/api/customer/wishlist");
    ids = new Set(list.map(p => p.id));
    renderPage(list);
    showOptIn((await api.get("/api/customer/profile")).emailOptIn);

    optIn.addEventListener("click", async () => {
      optIn.disabled = true;
      try {
        await api.patch("/api/customer/profile", { emailOptIn: true });
        showOptIn(true);
      } catch (e) {
        showOptIn(false);
        ui.showError(e);
      }
    });
    grid.addEventListener("click", event => {
      const add = event.target.closest("[data-add]");
      if (add) cart.add({ productId: Number(add.dataset.add), quantity: 1 }, add);
      const remove = event.target.closest("[data-remove]");
      if (remove) ui.busy(remove, async () => {
        const id = Number(remove.dataset.remove);
        try {
          await api.delete("/api/customer/wishlist/" + id);
          list = list.filter(p => p.id !== id);
          renderPage(list);
        } catch (e) { ui.showError(e); }
      });
    });
  }

  if (grid) {
    if (api.getSession()) startPage().catch(ui.showError);
    else api.goLogin();
  } else if (api.getSession()) {
    api.get("/api/customer/wishlist").then(list => {
      ids = new Set(list.map(p => p.id));
      paint();
    }).catch(() => { /* không tải được thì trái tim để trống */ });
  }
})();

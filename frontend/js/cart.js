/* Trang giỏ hàng */
(function () {
  "use strict";

  if (!api.getSession()) { api.goLogin(); return; }

  const esc = api.escapeHtml;
  const wrap = document.getElementById("cartTableWrap");
  const checkoutLink = document.getElementById("checkoutLink");
  let current = null;

  const itemLink = item => (item.packageId ? "packages/" : "products/") + encodeURIComponent(item.slug);

  // Hết hàng hoặc không đủ số lượng thì báo ngay ở dòng đó
  function warning(item) {
    if (item.available) return "";
    return `<small class="cart-warning">${item.stockQty > 0
      ? `Chỉ còn ${item.stockQty}, hãy giảm số lượng` : "Đã hết hàng hoặc ngừng bán, hãy bỏ món này"}</small>`;
  }

  function render(next) {
    current = next;
    cart.showCount(next);
    const canOrder = next.items.length > 0 && next.items.every(item => item.available);
    checkoutLink.classList.toggle("disabled", !canOrder);
    checkoutLink.setAttribute("aria-disabled", !canOrder);
    document.getElementById("cartTotal").textContent = ui.money(next.totalAmount);

    if (!next.items.length) {
      wrap.innerHTML = `<div class="empty-cart"><i class="fa-solid fa-bag-shopping"></i>
        <h3>Giỏ hàng trống</h3><p>Hãy chọn sản phẩm ở cửa hàng hoặc một gói căn hộ.</p>
        <a href="shop.html" class="btn btn-primary-custom">Tới cửa hàng</a></div>`;
      return;
    }
    wrap.innerHTML = `<table class="table cart-table">
      <thead><tr><th>Sản phẩm</th><th>Đơn giá</th><th>Số lượng</th><th>Thành tiền</th><th></th></tr></thead>
      <tbody>${next.items.map(item => `<tr class="${item.available ? "" : "cart-unavailable"}" data-item="${item.id}">
        <td><div class="cart-product"><img src="${esc(item.imageUrl)}" alt="" />
          <div><small>${item.packageId ? "Gói căn hộ" : "Sản phẩm"}</small>
            <a href="${itemLink(item)}"><strong>${esc(item.name)}</strong></a>${warning(item)}</div></div></td>
        <td>${ui.money(item.salePrice)}${item.discountPercent ? `<br /><del class="text-muted small">${ui.money(item.unitPrice)}</del>` : ""}</td>
        <td><div class="qty-control">
          <button type="button" data-step="-1" aria-label="Giảm số lượng" ${item.quantity <= 1 ? "disabled" : ""}>−</button>
          <input value="${item.quantity}" inputmode="numeric" aria-label="Số lượng ${esc(item.name)}" />
          <button type="button" data-step="1" aria-label="Tăng số lượng" ${item.quantity >= item.stockQty ? "disabled" : ""}>+</button></div></td>
        <td><strong>${ui.money(item.lineTotal)}</strong></td>
        <td><button type="button" class="remove-item" aria-label="Xóa ${esc(item.name)}"><i class="fa-solid fa-xmark"></i></button></td>
      </tr>`).join("")}</tbody></table>`;
  }

  // Khóa cả bảng trong lúc chờ để hai lần bấm liền nhau không ghi đè lên nhau
  async function change(request) {
    if (wrap.inert) return;
    wrap.inert = true;
    try {
      render(await request());
    } catch (e) {
      if (e.status === 401) { api.goLogin(); return; }
      ui.showError(e);
      render(current);
    } finally {
      wrap.inert = false;
    }
  }

  const rowItem = element => {
    const id = Number(element.closest("[data-item]").dataset.item);
    return current.items.find(item => item.id === id);
  };
  const setQuantity = (item, quantity) =>
    change(() => api.patch("/api/customer/cart/items/" + item.id, { quantity }));

  wrap.addEventListener("click", event => {
    const step = event.target.closest("[data-step]");
    if (step) {
      const item = rowItem(step);
      setQuantity(item, item.quantity + Number(step.dataset.step));
    }
    const remove = event.target.closest(".remove-item");
    if (remove) {
      const item = rowItem(remove);
      change(() => api.delete("/api/customer/cart/items/" + item.id));
    }
  });
  wrap.addEventListener("change", event => {
    const item = rowItem(event.target);
    const quantity = Number(event.target.value);
    if (Number.isInteger(quantity) && quantity > 0) setQuantity(item, quantity);
    else render(current);
  });
  checkoutLink.addEventListener("click", event => {
    if (checkoutLink.classList.contains("disabled")) event.preventDefault();
  });

  api.get("/api/customer/cart").then(render).catch(e => {
    if (e.status === 401) api.goLogin();
    else wrap.innerHTML = `<div class="empty-cart"><p>${esc(e.message)}</p></div>`;
  });
})();

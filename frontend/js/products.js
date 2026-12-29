/* Hiện sản phẩm lấy từ backend, dùng chung cho trang chủ, cửa hàng và chi tiết sản phẩm */
(function () {
  "use strict";

  const esc = api.escapeHtml;

  const TYPE_NAMES = {
    SOFA: "Sofa",
    BED: "Giường",
    DINING_TABLE: "Bàn ăn",
    DESK: "Bàn làm việc",
    CHAIR: "Ghế",
    WARDROBE: "Tủ quần áo",
    SHELF: "Kệ",
    MIRROR: "Gương",
    LAMP: "Đèn",
    DECOR: "Trang trí"
  };

  const formatVND = value => Number(value).toLocaleString("vi-VN") + "\u00a0₫";

  // Giá bán, kèm giá gốc gạch ngang nếu đang giảm
  const priceHtml = p => formatVND(p.salePrice) + (p.discountPercent ? ` <del>${formatVND(p.price)}</del>` : "");

  function cardHtml(p, columnClass) {
    const type = TYPE_NAMES[p.type] || "";
    let badge = "";
    if (!p.inStock) badge = '<span class="badge-soft">Hết hàng</span>';
    else if (p.discountPercent) badge = `<span class="badge-soft accent">-${p.discountPercent}%</span>`;

    return `<div class="${columnClass} reveal">
      <article class="product-card">
        <a href="products/${encodeURIComponent(p.slug)}" aria-label="Xem chi tiết ${esc(p.name)}">
          <div class="product-media product-photo">
            ${badge}
            <button type="button" class="heart-btn" aria-label="Thêm vào yêu thích"
              data-id="${esc(p.slug)}" data-name="${esc(p.name)}" data-price="${p.salePrice}"
              data-image="${esc(p.imageUrl)}" data-category="${esc(type)}"><i class="fa-regular fa-heart"></i></button>
            <img src="${esc(p.imageUrl)}" alt="${esc(p.name)}" loading="lazy" />
          </div>
          <div class="product-info">
            <p>${esc(type)}</p>
            <h3>${esc(p.name)}</h3>
            <div class="price">${priceHtml(p)}</div>
          </div>
        </a>
      </article>
    </div>`;
  }

  function renderCards(container, products, columnClass) {
    container.innerHTML = products.map(p => cardHtml(p, columnClass)).join("");

    // main.js chỉ gắn hiệu ứng cho phần có sẵn khi mở trang, thẻ thêm sau phải tự gắn
    container.querySelectorAll(".heart-btn").forEach(button => button.addEventListener("click", event => {
      event.preventDefault();
      const icon = button.querySelector("i");
      icon.classList.toggle("fa-regular");
      icon.classList.toggle("fa-solid");
    }));
    const observer = new IntersectionObserver(entries => entries.forEach(entry => {
      if (!entry.isIntersecting) return;
      entry.target.classList.add("visible");
      observer.unobserve(entry.target);
    }), { threshold: .08 });
    container.querySelectorAll(".reveal").forEach(el => observer.observe(el));

    // Báo cho wishlist.js tô lại các trái tim đã chọn
    document.dispatchEvent(new CustomEvent("shop:rendered"));
  }

  window.products = { TYPE_NAMES, formatVND, priceHtml, renderCards };
})();

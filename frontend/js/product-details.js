/* Trang chi tiết sản phẩm: thông tin, ảnh, mô hình 3D, đánh giá và sản phẩm liên quan */
(async function () {
  "use strict";

  const esc = api.escapeHtml;
  const byId = id => document.getElementById(id);
  const setText = (id, text) => { byId(id).textContent = text; };

  // Đường dẫn chính là /products/ten-san-pham
  const pathParts = location.pathname.split("/");
  const slug = pathParts[1] === "products" ? decodeURIComponent(pathParts[2]) : "";

  let product;
  try {
    product = await api.get("/api/products/" + encodeURIComponent(slug));
  } catch (e) {
    const message = e.status === 404 ? "Không tìm thấy sản phẩm này, có thể sản phẩm đã ngừng bán." : e.message;
    document.querySelector("main").innerHTML = `<section class="page-hero"><div class="container">
      <h1>Không mở được sản phẩm.</h1><p>${esc(message)}</p>
      <a href="shop.html" class="btn btn-primary-custom">Về cửa hàng</a></div></section>`;
    return;
  }

  const typeName = products.TYPE_NAMES[product.type] || "";
  const size = [product.lengthCm, product.widthCm, product.heightCm].map(Number).join(" × ") + " cm";

  /* Thông tin chung */
  document.title = product.name + " – Furnora";
  document.querySelector('meta[name="description"]').content = product.description || product.name;
  setText("breadcrumbCat", typeName);
  byId("breadcrumbCat").href = "shop.html?type=" + product.type;
  setText("breadcrumbName", product.name);
  setText("detailCategory", typeName);
  setText("detailTitle", product.name);
  setText("detailDesc", product.description || "");
  byId("detailPrice").innerHTML = products.priceHtml(product);
  setText("metaMaterial", product.material || "Đang cập nhật");
  setText("metaDims", size);
  setText("metaColor", product.color || "Đang cập nhật");
  setText("tabMaterialText", `Chất liệu: ${product.material || "đang cập nhật"}. Màu sắc: ${product.color || "đang cập nhật"}. Kích thước dài × rộng × cao: ${size}.`);

  const stockBadge = byId("stockBadge");
  stockBadge.className = "stock-badge " + (product.inStock ? "stock-ok" : "stock-out");
  stockBadge.innerHTML = product.inStock
    ? `<i class="fa-solid fa-circle-check"></i> Còn ${product.stockQty} sản phẩm`
    : '<i class="fa-solid fa-circle-xmark"></i> Hết hàng';
  byId("wishlistBtn").dataset.id = product.id;
  byId("chatBtn").addEventListener("click", () => chat.open({ productId: product.id, name: product.name }));
  tracking.productView(product.id);

  /* Số lượng không vượt quá hàng còn trong kho */
  const quantity = byId("productQty");
  const minus = document.querySelector(".qty-minus");
  const plus = document.querySelector(".qty-plus");

  function setQuantity(value) {
    const next = Math.min(Math.max(Math.floor(value) || 1, 1), Math.max(product.stockQty, 1));
    quantity.value = next;
    minus.disabled = next <= 1;
    plus.disabled = next >= product.stockQty;
  }
  minus.addEventListener("click", () => setQuantity(Number(quantity.value) - 1));
  plus.addEventListener("click", () => setQuantity(Number(quantity.value) + 1));
  quantity.addEventListener("change", () => setQuantity(Number(quantity.value)));
  quantity.disabled = !product.inStock;
  setQuantity(1);

  const addButton = byId("addToCartBtn");
  addButton.disabled = !product.inStock;
  addButton.addEventListener("click", () => {
    setQuantity(Number(quantity.value));
    cart.add({ productId: product.id, quantity: Number(quantity.value) }, addButton);
  });

  /* Ảnh */
  const mainImage = byId("mainProductImage");
  mainImage.src = product.imageUrls[0] || "";
  mainImage.alt = product.name;
  byId("productThumbs").innerHTML = product.imageUrls.map((url, i) =>
    `<button type="button" class="product-thumb ${i === 0 ? "active" : ""}" data-image="${esc(url)}" aria-label="Ảnh ${i + 1}">
      <img src="${esc(url)}" alt="${esc(product.name)}, ảnh ${i + 1}" loading="lazy" /></button>`).join("");

  /* Mô hình 3D */
  const viewer = byId("product3d");
  const button3d = byId("view3dBtn");
  let close3d = null;

  function hide3d() {
    close3d?.();
    close3d = null;
    viewer.hidden = true;
    mainImage.hidden = false;
    button3d.innerHTML = '<i class="fa-solid fa-cube me-2"></i>Xem 3D';
  }

  button3d.hidden = !product.modelUrl;
  button3d.addEventListener("click", async () => {
    if (close3d) { hide3d(); return; }
    button3d.disabled = true;
    button3d.textContent = "Đang tải mô hình...";
    mainImage.hidden = true;
    viewer.hidden = false;
    try {
      const { show3d } = await import("./product-3d.js");
      close3d = await show3d(viewer, product.modelUrl);
      button3d.innerHTML = '<i class="fa-regular fa-image me-2"></i>Xem ảnh';
    } catch (e) {
      hide3d();
      button3d.textContent = "Không mở được mô hình 3D, bấm để thử lại";
    }
    button3d.disabled = false;
  });
  byId("productThumbs").addEventListener("click", event => {
    const thumb = event.target.closest(".product-thumb");
    if (!thumb) return;
    if (close3d) hide3d();
    mainImage.src = thumb.dataset.image;
    byId("productThumbs").querySelectorAll(".product-thumb").forEach(el => el.classList.toggle("active", el === thumb));
  });

  /* Đánh giá */
  let reviewPage = 0;

  function showSummary(summary) {
    const total = summary.positiveCount + summary.negativeCount;
    setText("detailRatingText", total ? `${summary.rating} · ${total} đánh giá` : "Chưa có đánh giá");
    setText("overallRating", summary.rating || "Chưa có đánh giá");
    setText("overallCount", total ? `${summary.positiveCount} hài lòng, ${summary.negativeCount} chưa hài lòng` : "");
  }

  const thumbHtml = positive => positive
    ? '<i class="fa-solid fa-thumbs-up review-thumb-icon good" title="Hài lòng"></i>'
    : '<i class="fa-solid fa-thumbs-down review-thumb-icon bad" title="Chưa hài lòng"></i>';

  const reviewHtml = review => `<div class="review-card">
      <div class="review-avatar">${esc(review.reviewerName.charAt(0).toUpperCase())}</div>
      <div class="review-body">
        <div class="review-header">
          <span class="review-name">${esc(review.reviewerName)}</span>
          <div class="d-flex align-items-center gap-2">${thumbHtml(review.positive)}
            <span class="review-date">${ui.date(review.createdAt)}</span></div>
        </div>
        <p class="review-comment">${esc(review.comment)}</p>
      </div>
    </div>`;

  async function loadReviews(page) {
    const result = await api.get(`/api/products/${product.id}/reviews?page=${page}`);
    const html = result.content.map(reviewHtml).join("");
    if (page === 0) byId("reviewsList").innerHTML = html;
    else byId("reviewsList").insertAdjacentHTML("beforeend", html);
    reviewPage = page;
    byId("moreReviewsBtn").hidden = page + 1 >= result.totalPages;
  }
  const showReviewError = e => { byId("reviewsList").textContent = e.message; };
  byId("moreReviewsBtn").addEventListener("click", () => loadReviews(reviewPage + 1).catch(showReviewError));

  function showReviewForm(mine) {
    byId("reviewFormArea").innerHTML = `<form class="review-form-card" id="reviewForm">
        <h5>${mine ? "Sửa đánh giá của bạn" : "Viết đánh giá"}</h5>
        <div class="thumb-row">
          <button type="button" class="thumb-btn good" data-positive="true" aria-label="Hài lòng" title="Hài lòng"><i class="fa-solid fa-thumbs-up"></i></button>
          <button type="button" class="thumb-btn bad" data-positive="false" aria-label="Chưa hài lòng" title="Chưa hài lòng"><i class="fa-solid fa-thumbs-down"></i></button>
        </div>
        <textarea class="review-textarea" id="reviewComment" maxlength="2000" placeholder="Chia sẻ trải nghiệm của bạn (không bắt buộc)">${esc(mine?.comment)}</textarea>
        <p id="reviewMessage" class="small mt-2 mb-0" role="status"></p>
        <button type="submit" class="btn btn-primary-custom mt-3">${mine ? "Cập nhật đánh giá" : "Gửi đánh giá"}</button>
      </form>`;

    const form = byId("reviewForm");
    let positive = mine ? mine.positive : null;
    const paint = () => form.querySelectorAll(".thumb-btn").forEach(button =>
      button.classList.toggle("active", button.dataset.positive === String(positive)));
    paint();
    form.querySelectorAll(".thumb-btn").forEach(button => button.addEventListener("click", () => {
      positive = button.dataset.positive === "true";
      paint();
    }));

    form.addEventListener("submit", async event => {
      event.preventDefault();
      if (positive === null) { setText("reviewMessage", "Hãy chọn hài lòng hoặc chưa hài lòng."); return; }
      const submit = form.querySelector('[type="submit"]');
      submit.disabled = true;
      try {
        const saved = await api.put(`/api/customer/products/${product.id}/review`,
          { positive, comment: byId("reviewComment").value.trim() });
        showSummary((await api.get("/api/products/" + encodeURIComponent(product.slug))).reviewSummary);
        await loadReviews(0);
        showReviewForm(saved);
        setText("reviewMessage", "Đã lưu đánh giá.");
      } catch (e) {
        // Backend báo nếu khách chưa mua sản phẩm này
        setText("reviewMessage", e.message);
        submit.disabled = false;
      }
    });
  }

  async function prepareReviewForm() {
    if (!api.getSession()) {
      byId("reviewFormArea").innerHTML = `<div class="review-login-notice"><i class="fa-regular fa-user"></i>
        <span><a href="login.html?redirect=${encodeURIComponent(location.pathname)}">Đăng nhập</a> để đánh giá sản phẩm đã mua.</span></div>`;
      return;
    }
    try {
      showReviewForm(await api.get(`/api/customer/products/${product.id}/review`));
    } catch (e) {
      // 404 nghĩa là khách chưa đánh giá sản phẩm này
      if (e.status === 404) showReviewForm(null);
    }
  }

  showSummary(product.reviewSummary);
  loadReviews(0).catch(showReviewError);
  prepareReviewForm();

  /* Sản phẩm liên quan: bốn sản phẩm khác cùng loại */
  api.get("/api/products?type=" + product.type).then(result => {
    products.renderCards(byId("relatedGrid"), result.content.filter(p => p.id !== product.id).slice(0, 4), "col-6 col-lg-3");
  }).catch(() => { document.querySelector(".related-section").hidden = true; });
})();

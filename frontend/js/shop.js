/* Trang cửa hàng: tìm, lọc, sắp xếp và chuyển trang. Việc lọc do backend làm */
(function () {
  "use strict";

  const byId = id => document.getElementById(id);
  const PRICE_LIMIT = 40000; // nghìn đồng, kéo thanh giá tới đây nghĩa là không giới hạn
  let page = 0;
  let requestNo = 0;

  const typeParam = new URLSearchParams(location.search).get("type");
  byId("filterTypes").innerHTML = [["", "Tất cả"], ...Object.entries(products.TYPE_NAMES)].map(([value, name]) =>
    `<li><label><input type="radio" name="type" value="${value}" ${value === (typeParam || "") ? "checked" : ""} /> ${name}</label></li>`
  ).join("");

  const checked = name => document.querySelector(`input[name="${name}"]:checked`)?.value || "";

  function buildQuery() {
    const minPrice = Number(byId("filterPriceMin").value) || 0;
    const maxPrice = Number(byId("filterPriceMax").value) || 0;
    const values = {
      keyword: byId("filterSearch").value.trim(),
      type: checked("type"),
      material: checked("material"),
      color: document.querySelector(".color-swatch-btn.active")?.dataset.color,
      minPrice: minPrice > 0 ? minPrice * 1000 : "",
      maxPrice: maxPrice > 0 && maxPrice < PRICE_LIMIT ? maxPrice * 1000 : "",
      maxLengthCm: byId("filterLength").value,
      maxWidthCm: byId("filterWidth").value,
      maxHeightCm: byId("filterHeight").value,
      sort: byId("sortSelect").value,
      page
    };
    const query = new URLSearchParams();
    Object.entries(values).forEach(([key, value]) => {
      if (value !== "" && value !== undefined) query.set(key, value);
    });
    return query;
  }

  function showMessage(message) {
    byId("productGrid").innerHTML = `<div class="col-12 no-results">
      <i class="fa-regular fa-face-frown-open d-block mb-3"></i><p>${api.escapeHtml(message)}</p></div>`;
    byId("pagination").innerHTML = "";
  }

  async function load() {
    const current = ++requestNo;
    let result;
    try {
      result = await api.get("/api/products?" + buildQuery());
    } catch (e) {
      if (current !== requestNo) return;
      byId("resultsCount").textContent = "";
      showMessage(e.message);
      return;
    }
    // Đã có lần lọc mới hơn thì bỏ kết quả này
    if (current !== requestNo) return;

    byId("resultsCount").textContent = `Tìm thấy ${result.totalElements} sản phẩm`;
    if (!result.content.length) {
      showMessage("Không tìm thấy sản phẩm phù hợp. Hãy thử điều chỉnh bộ lọc.");
      return;
    }
    products.renderCards(byId("productGrid"), result.content, "col-6 col-md-4");
    byId("pagination").innerHTML = result.totalPages < 2 ? "" : Array.from({ length: result.totalPages }, (_, i) =>
      `<li class="page-item ${i === result.page ? "active" : ""}">
        <button type="button" class="page-link" data-page="${i}" aria-label="Trang ${i + 1}">${i + 1}</button></li>`).join("");
  }

  function reload() {
    page = 0;
    load();
  }

  let timer;
  function reloadSoon() {
    clearTimeout(timer);
    timer = setTimeout(reload, 300);
  }

  function showPriceHint() {
    const value = Number(byId("filterPriceRange").value);
    byId("priceRangeHint").textContent = value >= PRICE_LIMIT
      ? "Không giới hạn" : `Đến: ${value.toLocaleString("vi-VN")} nghìn ₫`;
  }

  byId("filterPriceRange").addEventListener("input", () => {
    byId("filterPriceMax").value = byId("filterPriceRange").value;
    showPriceHint();
    reloadSoon();
  });
  byId("filterPriceMax").addEventListener("input", () => {
    byId("filterPriceRange").value = byId("filterPriceMax").value || PRICE_LIMIT;
    showPriceHint();
    reloadSoon();
  });
  ["filterSearch", "filterPriceMin", "filterLength", "filterWidth", "filterHeight"]
    .forEach(id => byId(id).addEventListener("input", reloadSoon));
  ["filterTypes", "filterMaterials", "sortSelect"].forEach(id => byId(id).addEventListener("change", reload));

  byId("filterColors").addEventListener("click", event => {
    const button = event.target.closest(".color-swatch-btn");
    if (!button) return;
    const wasActive = button.classList.contains("active");
    document.querySelectorAll(".color-swatch-btn").forEach(el => el.classList.remove("active"));
    // Bấm lại màu đang chọn thì bỏ lọc theo màu
    if (!wasActive) button.classList.add("active");
    reload();
  });

  byId("pagination").addEventListener("click", event => {
    const button = event.target.closest("[data-page]");
    if (!button) return;
    page = Number(button.dataset.page);
    load();
    document.querySelector(".shop-section").scrollIntoView({ behavior: "smooth" });
  });

  byId("filterReset").addEventListener("click", () => {
    ["filterSearch", "filterLength", "filterWidth", "filterHeight"].forEach(id => { byId(id).value = ""; });
    byId("filterPriceMin").value = 0;
    byId("filterPriceMax").value = PRICE_LIMIT;
    byId("filterPriceRange").value = PRICE_LIMIT;
    document.querySelector('input[name="type"][value=""]').checked = true;
    document.querySelector('input[name="material"][value=""]').checked = true;
    document.querySelectorAll(".color-swatch-btn").forEach(el => el.classList.remove("active"));
    byId("sortSelect").value = "NEWEST";
    showPriceHint();
    reload();
  });

  showPriceHint();
  load();
})();

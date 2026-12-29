/* Trang danh sách gói căn hộ, lọc theo loại căn hộ */
(function () {
  "use strict";

  const esc = api.escapeHtml;
  const grid = document.getElementById("packageGrid");
  const filter = document.getElementById("packageTypes");
  let type = new URLSearchParams(location.search).get("type") || "";
  if (!ui.APARTMENT_NAMES[type]) type = "";

  function paintFilter() {
    filter.innerHTML = [["", "Tất cả"], ...Object.entries(ui.APARTMENT_NAMES)].map(([value, name]) =>
      `<button type="button" class="btn btn-sm ${value === type ? "btn-primary-custom" : "btn-outline-custom"}"
        data-type="${value}" aria-pressed="${value === type}">${name}</button>`).join("");
  }

  const cardHtml = item => `<div class="col-md-6 col-lg-4"><a class="pkg-card" href="packages/${encodeURIComponent(item.slug)}">
      <div class="pkg-card-img"><img src="${esc(item.imageUrl)}" alt="${esc(item.name)}" loading="lazy" />
        <span class="pkg-badge">${Number(item.areaM2)} m²</span></div>
      <div class="pkg-card-body"><small>${esc(ui.APARTMENT_NAMES[item.apartmentType])}</small>
        <h3>${esc(item.name)}</h3>
        <div class="pkg-price">${ui.money(item.salePrice)}
          ${item.discountPercent ? `<del>${ui.money(item.packagePrice)}</del><span class="badge-soft accent position-static">-${item.discountPercent}%</span>` : ""}</div></div></a></div>`;

  async function load(page) {
    const chosen = type;
    try {
      const result = await api.get("/api/packages?" + ui.query({ type, page }));
      if (chosen !== type) return;
      grid.innerHTML = result.content.map(cardHtml).join("")
        || '<p class="text-center py-5">Chưa có gói nào cho loại căn hộ này.</p>';
      ui.renderPages(document.getElementById("packagePages"), result, load);
    } catch (e) {
      grid.innerHTML = `<p class="text-center py-5">${esc(e.message)}</p>`;
    }
  }

  filter.addEventListener("click", event => {
    const button = event.target.closest("[data-type]");
    if (!button) return;
    type = button.dataset.type;
    paintFilter();
    load(0);
  });
  paintFilter();
  load(0);
})();

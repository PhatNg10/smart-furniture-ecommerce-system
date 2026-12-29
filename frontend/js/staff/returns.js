/* Trang duyệt yêu cầu hoàn trả */
staff.start(() => {
  const esc = api.escapeHtml;
  const NAMES = { PENDING: "Chờ duyệt", APPROVED: "Đã chấp nhận", REJECTED: "Đã từ chối" };
  const tabs = document.getElementById("returnTabs");
  const box = document.getElementById("returnList");
  const pages = document.getElementById("returnPages");
  let status = new URLSearchParams(location.search).get("status");
  if (!NAMES[status]) status = "PENDING";
  let page = 0;
  let items = [];

  function paintTabs() {
    tabs.innerHTML = Object.entries(NAMES).map(([value, name]) =>
      `<button type="button" data-status="${value}" aria-pressed="${value === status}">${name}</button>`).join("");
  }

  const cardHtml = item => `<article class="staff-card">
      <div class="staff-head"><h2 class="mb-0">Đơn <a class="text-link" href="order-detail.html?id=${item.orderId}">${esc(item.orderCode)}</a></h2>
        <span class="small">Gửi lúc ${ui.dateTime(item.createdAt)}</span></div>
      <dl class="facts"><dt>Lý do</dt><dd>${esc(item.reasonLabel)}</dd>
        ${item.note ? `<dt>Ghi chú</dt><dd>${esc(item.note)}</dd>` : ""}
        <dt>Tiền hoàn</dt><dd>${ui.money(item.refundAmount)}</dd>
        ${item.rejectReason ? `<dt>Lý do từ chối</dt><dd>${esc(item.rejectReason)}</dd>` : ""}
        ${item.resolvedAt ? `<dt>Duyệt lúc</dt><dd>${ui.dateTime(item.resolvedAt)}</dd>` : ""}</dl>
      <div class="return-media">${item.media.map(media => media.type === "IMAGE"
        ? `<a href="${esc(media.url)}" target="_blank"><img src="${esc(media.url)}" alt="Ảnh khách gửi" loading="lazy" /></a>`
        : `<video src="${esc(media.url)}" controls preload="metadata"></video>`).join("")}</div>
      ${item.status === "PENDING" ? `<div class="row-actions mt-3">${staff.actionButton("approve", item.id, "Chấp nhận", "primary-custom")}
        ${staff.actionButton("reject", item.id, "Từ chối", "outline-danger")}</div>` : ""}</article>`;

  async function show(next) {
    const chosen = status;
    const result = await api.get("/api/staff/returns?" + ui.query({ status, page: next }));
    if (chosen !== status) return;
    page = next;
    items = result.content;
    box.innerHTML = items.map(cardHtml).join("") || '<p class="staff-card table-empty">Không có yêu cầu nào.</p>';
    ui.renderPages(pages, result, value => show(value).catch(staff.fail));
  }

  tabs.addEventListener("click", event => {
    const button = event.target.closest("[data-status]");
    if (!button) return;
    status = button.dataset.status;
    paintTabs();
    show(0).catch(staff.fail);
  });

  staff.onAction(box, {
    approve(id) {
      const item = items.find(entry => entry.id === id);
      staff.confirmAction("Chấp nhận hoàn trả", `Đơn ${item.orderCode} chuyển sang đã hoàn trả, cửa hàng phải hoàn ${ui.money(item.refundAmount)} cho khách. Hàng không tự cộng lại kho.`, "Chấp nhận", async () => {
        await api.post(`/api/staff/returns/${id}/approve`);
        ui.toast("Đã chấp nhận. Mở đơn để ghi nhận hoàn tiền.");
        await show(page);
      });
    },
    reject(id) {
      staff.openForm({
        title: "Từ chối hoàn trả",
        submitLabel: "Từ chối",
        danger: true,
        body: `<div class="row">${staff.field("rejectReason", "Lý do từ chối, khách sẽ đọc được", { kind: "textarea", col: "col-12", attrs: 'maxlength="255"' })}</div>`,
        async send(form) {
          await api.post(`/api/staff/returns/${id}/reject`, staff.values(form, "rejectReason"));
          ui.toast("Đã từ chối yêu cầu.");
          await show(page);
        }
      });
    }
  });

  paintTabs();
  return show(0);
});

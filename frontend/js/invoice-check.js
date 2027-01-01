/* Trang kiểm tra hóa đơn. Quét mã QR trên hóa đơn sẽ mở /invoices/ma-xac-thuc và tự tra cứu */
(function () {
  "use strict";

  const esc = api.escapeHtml;
  const form = document.getElementById("invoiceForm");
  const box = document.getElementById("invoiceResult");

  const line = (label, value, className = "") => `<div class="summary-line ${className}"><span>${label}</span><strong>${value}</strong></div>`;

  // Đơn đã hủy hoặc hoàn trả vẫn là hóa đơn thật, nhưng phải báo rõ để không ai dùng lại hóa đơn đó
  function show(invoice) {
    const closed = ["CANCELLED", "RETURNED", "EXPIRED"].includes(invoice.status);
    box.className = "invoice-result " + (closed ? "warning" : "valid");
    box.innerHTML = `<h2>${closed ? `Hóa đơn thật, nhưng đơn ${ui.statusName(invoice.status).toLowerCase()}` : "Hóa đơn hợp lệ"}</h2>
      ${line("Mã đơn", esc(invoice.orderCode))}
      ${line("Ngày lập", ui.date(invoice.createdAt))}
      ${line("Trạng thái", ui.statusBadge(invoice.status))}
      <ul>${invoice.items.map(item => `<li><span>${esc(item.name)} × ${item.quantity}${item.packageItems.length ? `<small class="d-block">Mỗi gói gồm: ${item.packageItems.map(part => esc(part.name) + (part.quantity > 1 ? " × " + part.quantity : "")).join(", ")}</small>` : ""}</span><strong>${ui.money(item.lineTotal)}</strong></li>`).join("")}</ul>
      ${line("Tiền hàng", ui.money(invoice.itemsTotal))}
      ${Number(invoice.voucherDiscount) > 0 ? line("Voucher", "−" + ui.money(invoice.voucherDiscount)) : ""}
      ${line("Phí giao hàng", ui.money(invoice.shippingFee))}
      ${line("Tổng cộng", ui.money(invoice.totalAmount), "total")}
      <p>Hãy so các số trên với hóa đơn đang cầm. Nếu khác nhau thì hóa đơn đã bị sửa.</p>`;
  }

  async function check() {
    // Mã in trên hóa đơn bị ngắt dòng nên khi chép có thể lẫn khoảng trắng
    const code = form.elements.code.value.replace(/\s/g, "");
    if (!code) { form.elements.code.focus(); return; }
    await ui.busy(form.querySelector('[type="submit"]'), async () => {
      try {
        show(await api.get("/api/invoices/" + encodeURIComponent(code)));
      } catch (e) {
        box.className = "invoice-result invalid";
        box.innerHTML = e.status === 404
          ? "<h2>Không tìm thấy hóa đơn</h2><p>Mã sai hoặc hóa đơn không do cửa hàng phát hành.</p>"
          : `<h2>Chưa kiểm tra được</h2><p>${esc(e.message)}</p>`;
      }
      box.hidden = false;
    });
  }

  form.addEventListener("submit", event => { event.preventDefault(); check(); });
  const fromPath = location.pathname.match(/^\/invoices\/([^/]+)/);
  if (fromPath) {
    form.elements.code.value = decodeURIComponent(fromPath[1]);
    check();
  }
})();

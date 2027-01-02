/* Trang danh sách đơn hàng của nhân viên */
staff.start(() => {
  const esc = api.escapeHtml;
  const form = document.getElementById("orderFilter");
  form.elements.status.innerHTML = ui.options(ui.STATUS_NAMES, "Tất cả");

  const orders = staff.list(document.getElementById("orderList"), {
    load: page => api.get("/api/staff/orders?" + ui.query({
      ...staff.values(form, "keyword", "status", "fromDate", "toDate", "needsRefund"), page
    })),
    headers: ["Mã đơn", "Khách", "Ngày đặt", "Ngày lắp", "Tổng tiền", "Trạng thái", "Phải hoàn"],
    row: order => [
      `<a class="text-link" href="order-detail.html?id=${order.id}">${esc(order.orderCode)}</a>`,
      esc(order.customerName), ui.dateTime(order.createdAt), ui.date(order.installDate), ui.money(order.totalAmount),
      ui.statusBadge(order.status),
      Number(order.refundDue) > 0 ? `<strong class="text-danger">${ui.money(order.refundDue)}</strong>` : "—"
    ],
    emptyText: "Không có đơn nào khớp bộ lọc.",
    after: result => { document.getElementById("orderCount").textContent = `${result.totalElements} đơn`; }
  });

  let timer;
  form.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(() => orders.show(0), 300); });
  form.addEventListener("submit", event => event.preventDefault());
  return orders.show(0);
});

/* Trang chi tiết đơn của nhân viên: đổi trạng thái, hủy, ghi nhận tiền hoàn */
staff.start(async () => {
  const esc = api.escapeHtml;
  const root = document.getElementById("orderRoot");
  const id = Number(new URLSearchParams(location.search).get("id"));
  const url = "/api/staff/orders/" + id;

  const NEXT = {
    DEPOSITED: ["CONFIRMED", "Xác nhận đơn"],
    CONFIRMED: ["DELIVERING", "Bắt đầu giao"],
    DELIVERING: ["COMPLETED", "Hoàn tất đơn"]
  };
  const PAYMENT_TYPES = { DEPOSIT: "Trả trước", FINAL: "Phần còn lại", REFUND: "Hoàn tiền" };
  const PAYMENT_METHODS = { VIETQR: "VietQR", CASH: "Tiền mặt", BANK_TRANSFER: "Chuyển khoản" };
  const PAYMENT_STATUSES = { PENDING: "Đang chờ", PAID: "Đã trả", EXPIRED: "Hết hạn", FAILED: "Lỗi" };
  const HAND_METHODS = { CASH: PAYMENT_METHODS.CASH, BANK_TRANSFER: PAYMENT_METHODS.BANK_TRANSFER };

  const facts = rows => `<dl class="facts">${rows.filter(Boolean).map(([label, value]) => `<dt>${label}</dt><dd>${value}</dd>`).join("")}</dl>`;

  function render(detail) {
    const { order, customer } = detail;
    const next = NEXT[order.status];
    const canCancel = ["PENDING_PAYMENT", "DEPOSITED", "CONFIRMED", "DELIVERING"].includes(order.status);
    const refundDue = Number(detail.refundDue);
    const phone = esc(customer.phone || order.receiverPhone);
    const cancel = order.cancellation;

    root.innerHTML = `<div class="staff-head"><h1>${esc(order.orderCode)}</h1>${ui.statusBadge(order.status, order)}
        <div class="row-actions ms-auto">
          ${next ? staff.actionButton("next", id, next[1], "primary-custom") : ""}
          ${refundDue > 0 ? staff.actionButton("refund", id, "Ghi nhận đã hoàn tiền", "primary-custom") : ""}
          ${order.invoiceAvailable ? `<a class="btn btn-sm btn-outline-custom" href="${url}/invoice" download>Tải hóa đơn</a>` : ""}
          ${canCancel ? staff.actionButton("cancel", id, "Hủy đơn", "outline-danger") : ""}</div></div>
      ${order.status === "PENDING_PAYMENT" ? '<div id="qrBox" class="mb-4"></div>' : ""}
      ${refundDue > 0 ? `<div class="staff-card border-danger"><h2>Phải hoàn cho khách ${ui.money(refundDue)}</h2>
        <p class="mb-0">Gọi <a href="tel:${phone}">${phone}</a> để hỏi khách số tài khoản nhận tiền, chuyển xong thì bấm Ghi nhận đã hoàn tiền.</p></div>` : ""}
      ${cancel ? `<div class="staff-card"><h2>Đơn đã hủy</h2>${facts([
        ["Người hủy", cancel.cancelledBy === "CUSTOMER" ? "Khách" : "Cửa hàng"], ["Lúc", ui.dateTime(cancel.createdAt)],
        ["Lý do", esc(cancel.reasonLabel || "Không chọn")], cancel.note && ["Ghi chú", esc(cancel.note)]])}</div>` : ""}
      <div class="row g-3">
        <div class="col-lg-6"><div class="staff-card h-100"><h2>Khách đặt</h2>${facts([
          ["Họ tên", esc(customer.fullName)], ["Điện thoại", `<a href="tel:${esc(customer.phone)}">${esc(customer.phone)}</a>`],
          ["Email", esc(customer.email)], ["Đặt lúc", ui.dateTime(order.createdAt)],
          ["Nơi đặt", detail.staffName ? `Tại cửa hàng, ${esc(detail.staffName)} lập` : "Trên website"]])}</div></div>
        <div class="col-lg-6"><div class="staff-card h-100"><h2>Giao và lắp</h2>${facts([
          ["Người nhận", `${esc(order.receiverName)}, <a href="tel:${esc(order.receiverPhone)}">${esc(order.receiverPhone)}</a>`],
          ["Địa chỉ", `${esc(order.address)} <a class="text-link" target="_blank" rel="noopener"
            href="https://www.openstreetmap.org/?mlat=${detail.lat}&mlon=${detail.lng}#map=17/${detail.lat}/${detail.lng}">Bản đồ</a>`],
          ["Ngày lắp", ui.date(order.installDate)], order.estimatedArrivalAt && ["Dự kiến tới", ui.time(order.estimatedArrivalAt)],
          ["Đội lắp", esc(detail.installTeamName || "Chưa có")], order.note && ["Lời dặn", esc(order.note)]])}</div></div>
      </div>
      <div class="staff-card mt-3"><h2>Sản phẩm</h2>
        ${staff.table(["", "Tên", "Đơn giá", "Số lượng", "Thành tiền"], order.items.map(item => [
          `<img src="${esc(item.imageUrl)}" alt="" />`, esc(item.name) + (item.packageItems.length ? `<small>Mỗi gói gồm: ${item.packageItems.map(part => esc(part.name) + (part.quantity > 1 ? " × " + part.quantity : "")).join(", ")}</small>` : ""),
          ui.money(item.unitPrice) + (item.discountPercent ? `<small>Giảm ${item.discountPercent}%</small>` : ""), item.quantity, ui.money(item.lineTotal)]))}
        <div class="mt-3">${facts([["Tiền hàng", ui.money(order.itemsTotal)],
          Number(order.voucherDiscount) > 0 && [`Voucher ${esc(order.voucherCode)}`, "−" + ui.money(order.voucherDiscount)],
          ["Phí giao hàng", ui.money(order.shippingFee)], ["Tổng cộng", ui.money(order.totalAmount)],
          ["Cách thanh toán", order.checkoutMethod === "QR" ? "Chuyển khoản toàn bộ" : "Khi nhận hàng (COD)"],
          ["Đã trả", ui.money(order.paidAmount)], ["Còn phải trả", ui.money(order.remainingAmount)]])}</div></div>
      <div class="staff-card"><h2>Các khoản tiền</h2>
        ${staff.table(["Loại", "Cách trả", "Số tiền", "Trạng thái", "Lúc"], detail.payments.map(payment => [
          PAYMENT_TYPES[payment.type], PAYMENT_METHODS[payment.method], ui.money(payment.amount), PAYMENT_STATUSES[payment.status],
          ui.dateTime(payment.paidAt || payment.createdAt)]), "Chưa có khoản nào.")}</div>
      ${order.returnRequests.map(item => `<div class="staff-card"><h2>Yêu cầu hoàn trả ngày ${ui.date(item.createdAt)}</h2>
        <p class="mb-2">${esc(item.reasonLabel)}${item.note ? `, ${esc(item.note)}` : ""}</p>
        <a class="text-link small" href="returns.html?status=${item.status}">${{ PENDING: "Đang chờ duyệt", APPROVED: "Đã chấp nhận", REJECTED: "Đã từ chối" }[item.status]}</a></div>`).join("")}`;

    if (order.status === "PENDING_PAYMENT") {
      showPaymentQr(document.getElementById("qrBox"), url, result => result.order.status, load).catch(staff.fail);
    }
    current = detail;
  }

  let current;
  const load = async () => render(await api.get(url));

  staff.onAction(root, {
    next() {
      const { order } = current;
      const [status, label] = NEXT[order.status];
      const collect = status === "COMPLETED" && Number(order.remainingAmount) > 0;
      staff.openForm({
        title: label,
        submitLabel: label,
        body: collect ? `<p>Khách còn phải trả <strong>${ui.money(order.remainingAmount)}</strong>.</p>
            <div class="row">${staff.field("collectedBy", "Khách trả bằng", { kind: "select", col: "col-12", options: ui.options(HAND_METHODS, "Chọn cách trả") })}</div>`
          : `<p>Đơn ${esc(order.orderCode)} chuyển sang trạng thái ${ui.statusName(status).toLowerCase()}.</p>`,
        async send(form) {
          const { collectedBy } = collect ? staff.values(form, "collectedBy") : { collectedBy: null };
          if (collect && !collectedBy) throw { message: "", fieldErrors: { collectedBy: "Hãy chọn cách khách trả" } };
          render(await api.patch(url + "/status", { status, collectedBy }));
          ui.toast("Đã cập nhật đơn.");
        }
      });
    },
    async cancel() {
      const reasons = await api.get("/api/cancel-reasons");
      const paid = Number(current.order.paidAmount);
      staff.openForm({
        title: "Hủy đơn " + current.order.orderCode,
        submitLabel: "Hủy đơn",
        danger: true,
        body: `<p>${paid > 0 ? `Cửa hàng phải hoàn ${ui.money(paid)} cho khách.` : "Khách chưa trả tiền."} Không thể khôi phục đơn sau khi hủy.</p>
          <div class="row g-3">${staff.field("reason", "Lý do", { kind: "select", col: "col-12",
            options: ui.options(Object.fromEntries(reasons.map(item => [item.value, item.label])), "Không chọn") })}
          ${staff.field("note", "Ghi chú", { kind: "textarea", col: "col-12", attrs: 'maxlength="255"' })}</div>`,
        async send(form) {
          const data = staff.values(form, "reason", "note");
          if (data.reason === "OTHER" && !data.note) throw { message: "", fieldErrors: { note: "Hãy ghi rõ lý do" } };
          render(await api.post(url + "/cancel", data));
          ui.toast("Đã hủy đơn.");
        }
      });
    },
    refund() {
      staff.openForm({
        title: "Ghi nhận đã hoàn tiền",
        submitLabel: "Đã hoàn " + ui.money(current.refundDue),
        body: `<p>Chỉ bấm sau khi đã chuyển đủ <strong>${ui.money(current.refundDue)}</strong> cho khách.</p>
          <div class="row g-3">${staff.field("method", "Cách hoàn", { kind: "select", col: "col-12", options: ui.options(HAND_METHODS, undefined, "BANK_TRANSFER") })}
          ${staff.field("bankTxnId", "Mã giao dịch ngân hàng", { col: "col-12", attrs: 'maxlength="100"', hint: "Để trống nếu hoàn bằng tiền mặt" })}</div>`,
        async send(form) {
          const data = staff.values(form, "method", "bankTxnId");
          if (data.method === "BANK_TRANSFER" && !data.bankTxnId) throw { message: "", fieldErrors: { bankTxnId: "Hãy nhập mã giao dịch" } };
          render(await api.post(url + "/refund", data));
          ui.toast("Đã ghi nhận hoàn tiền.");
        }
      });
    }
  });

  if (!id) { root.innerHTML = '<p>Thiếu mã đơn. <a class="text-link" href="orders.html">Về danh sách đơn</a></p>'; return; }
  try {
    await load();
  } catch (e) {
    if (e.status !== 404) throw e;
    root.innerHTML = '<p>Không tìm thấy đơn này. <a class="text-link" href="orders.html">Về danh sách đơn</a></p>';
  }
});

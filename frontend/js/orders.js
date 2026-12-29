/* Trang đơn hàng của khách: danh sách, chi tiết, thanh toán, hủy, tài khoản nhận hoàn và yêu cầu hoàn trả */
(function () {
  "use strict";

  if (!api.getSession()) { api.goLogin(); return; }

  const RETURN_DAYS = 14;
  const MAX_IMAGES = 5;
  const MAX_VIDEO_MB = 100;
  const MAX_IMAGE_MB = 5;
  const CANCELLABLE = ["PENDING_PAYMENT", "DEPOSITED", "CONFIRMED", "DELIVERING"];
  const esc = api.escapeHtml;
  const root = document.getElementById("ordersRoot");
  const params = new URLSearchParams(location.search);
  const handleError = e => { if (e.status === 401) api.goLogin(); else ui.showError(e); };

  /* ----- Danh sách ----- */

  async function showList(page) {
    const result = await api.get("/api/customer/orders?page=" + page);
    if (!result.totalElements) {
      root.innerHTML = `<div class="empty-cart"><i class="fa-solid fa-box-open"></i><h3>Chưa có đơn hàng nào</h3>
        <a href="shop.html" class="btn btn-primary-custom mt-2">Tới cửa hàng</a></div>`;
      return;
    }
    root.innerHTML = result.content.map(order => `<a class="order-card" href="orders.html?id=${order.id}">
        <div class="order-card-head"><strong>${esc(order.orderCode)}</strong>${ui.statusBadge(order.status)}
          <span>Đặt ngày ${ui.date(order.createdAt)}</span></div>
        <div class="order-card-body">
          <img src="${esc(order.items[0]?.imageUrl)}" alt="" />
          <div><strong>${esc(order.items[0]?.name)}</strong>
            <span>${order.items.length > 1 ? `và ${order.items.length - 1} món khác` : `Số lượng: ${order.items[0]?.quantity}`}</span>
            <span>Ngày lắp: ${ui.date(order.installDate)}</span>
            ${Number(order.refundDue) > 0 ? `<span class="text-danger">Cửa hàng còn hoàn ${ui.money(order.refundDue)}</span>` : ""}</div>
          <strong class="order-card-total">${ui.money(order.totalAmount)}</strong>
        </div></a>`).join("") + '<div id="orderPages"></div>';
    ui.renderPages(document.getElementById("orderPages"), result, next => {
      showList(next).then(() => root.scrollIntoView({ block: "start" })).catch(handleError);
    });
  }

  /* ----- Chi tiết ----- */

  function timeline(order) {
    const steps = ["DEPOSITED", "CONFIRMED", "DELIVERING", "COMPLETED"];
    const now = order.status === "RETURNED" ? 3 : steps.indexOf(order.status);
    if (["CANCELLED", "EXPIRED"].includes(order.status)) return "";
    return `<ol class="order-steps">${steps.map((step, i) =>
      `<li class="${i <= now ? "done" : ""}">${esc(ui.statusName(step, order))}</li>`).join("")}</ol>`;
  }

  const line = (label, value, className = "") => `<div class="summary-line ${className}"><span>${label}</span><strong>${value}</strong></div>`;

  function itemsHtml(order) {
    return order.items.map(item => {
      const url = (item.packageId ? "packages/" : "products/") + encodeURIComponent(item.slug);
      return `<div class="checkout-item"><img src="${esc(item.imageUrl)}" alt="" />
        <div class="checkout-item-info"><a href="${url}"><strong>${esc(item.name)}</strong></a><span>Số lượng: ${item.quantity}</span>
          ${order.status === "COMPLETED" && item.productId ? `<a class="text-link small" href="${url}">Đánh giá sản phẩm</a>` : ""}</div>
        <div class="checkout-item-price">${ui.money(item.lineTotal)}</div></div>`;
    }).join("");
  }

  function returnsHtml(order) {
    const names = { PENDING: "Đang chờ duyệt", APPROVED: "Đã chấp nhận", REJECTED: "Bị từ chối" };
    return order.returnRequests.map(item => `<div class="order-box"><h3>Yêu cầu hoàn trả: ${names[item.status]}</h3>
        <p>Gửi lúc ${ui.dateTime(item.createdAt)}. Lý do: ${esc(item.reasonLabel)}${item.note ? `, ${esc(item.note)}` : ""}</p>
        ${item.status === "APPROVED" ? `<p>Số tiền hoàn: <strong>${ui.money(item.refundAmount)}</strong></p>` : ""}
        ${item.rejectReason ? `<p>Lý do từ chối: ${esc(item.rejectReason)}</p>` : ""}
        <div class="return-media">${item.media.map(media => media.type === "IMAGE"
          ? `<a href="${esc(media.url)}" target="_blank"><img src="${esc(media.url)}" alt="Ảnh hàng lỗi" /></a>`
          : `<video src="${esc(media.url)}" controls preload="metadata"></video>`).join("")}</div></div>`).join("");
  }

  // Tính theo ngày, không tính giờ: hoàn tất ngày 1/12 thì gửi được đến hết 15/12
  function canReturn(order) {
    if (order.status !== "COMPLETED" || order.returnRequests.some(item => item.status === "PENDING")) return false;
    const lastDay = new Date(ui.toDate(order.completedAt.slice(0, 10)).getTime() + (RETURN_DAYS + 1) * 86400000);
    return Date.now() < lastDay.getTime();
  }

  function refundHtml(order) {
    const account = order.refundAccount;
    const waiting = Number(order.refundDue) > 0 || order.returnRequests.some(item => item.status === "PENDING");
    if (!waiting && !account) return "";
    if (!order.refundAccountEditable) {
      return account && Number(order.refundDue) > 0 ? `<div class="order-box"><h3>Tài khoản nhận tiền hoàn</h3>
        <p>${esc(account.bank)}, ${esc(account.accountNumber)}, ${esc(account.accountName)}</p></div>` : "";
    }
    return `<div class="order-box" id="refundBox"><h3>Tài khoản nhận tiền hoàn</h3>
      ${Number(order.refundDue) > 0 ? `<p>Cửa hàng sẽ hoàn <strong>${ui.money(order.refundDue)}</strong> vào tài khoản này.</p>`
        : "<p>Nếu yêu cầu hoàn trả được chấp nhận, tiền sẽ chuyển vào tài khoản này.</p>"}
      <form id="refundForm" class="row g-3" novalidate>
        <div class="col-md-4"><label class="form-label" for="bank">Ngân hàng</label>
          <input id="bank" name="bank" class="form-control" maxlength="100" value="${esc(account?.bank)}" /></div>
        <div class="col-md-4"><label class="form-label" for="accountNumber">Số tài khoản</label>
          <input id="accountNumber" name="accountNumber" class="form-control" maxlength="30" value="${esc(account?.accountNumber)}" /></div>
        <div class="col-md-4"><label class="form-label" for="accountName">Chủ tài khoản</label>
          <input id="accountName" name="accountName" class="form-control" maxlength="100" value="${esc(account?.accountName)}" /></div>
        <div class="col-12"><button type="submit" class="btn btn-primary-custom">${account ? "Cập nhật tài khoản" : "Lưu tài khoản"}</button></div>
      </form></div>`;
  }

  function render(order) {
    const cancelled = order.cancellation;
    const notices = [];
    if (params.get("new") && order.status !== "EXPIRED") {
      notices.push(order.status === "PENDING_PAYMENT"
        ? "Đã tạo đơn. Hàng và ngày lắp được giữ trong 15 phút, hãy chuyển khoản trước khi hết giờ." : "Đặt hàng thành công.");
    }
    if (order.status === "EXPIRED") notices.push("Đơn đã hết hạn vì chưa nhận được tiền trong 15 phút. Hàng và ngày lắp đã được trả lại.");
    if (cancelled) {
      notices.push(`Đơn đã hủy lúc ${ui.dateTime(cancelled.createdAt)} bởi ${cancelled.cancelledBy === "CUSTOMER" ? "khách" : "cửa hàng"}.`
        + (cancelled.reasonLabel ? ` Lý do: ${cancelled.reasonLabel}.` : "") + (cancelled.note ? ` ${cancelled.note}` : ""));
    }

    root.innerHTML = `<a href="orders.html" class="text-link small">Tất cả đơn hàng</a>
      <div class="order-title"><h2>${esc(order.orderCode)}</h2>${ui.statusBadge(order.status, order)}</div>
      ${notices.map(text => `<p class="order-notice">${esc(text)}</p>`).join("")}
      ${order.status === "PENDING_PAYMENT" ? '<div id="qrBox" class="mb-4"></div>' : timeline(order)}
      <div class="order-box"><h3>Sản phẩm</h3><div class="checkout-items">${itemsHtml(order)}</div>
        ${line("Tiền hàng", ui.money(order.itemsTotal))}
        ${Number(order.voucherDiscount) > 0 ? line(`Voucher ${esc(order.voucherCode)}`, "−" + ui.money(order.voucherDiscount)) : ""}
        ${line("Phí giao hàng", ui.money(order.shippingFee))}
        ${line("Tổng cộng", ui.money(order.totalAmount), "total")}
        ${line("Đã trả", ui.money(order.paidAmount))}
        ${Number(order.remainingAmount) > 0 && !cancelled && order.status !== "EXPIRED" ? line("Còn phải trả", ui.money(order.remainingAmount)) : ""}</div>
      <div class="order-box"><h3>Giao và lắp đặt</h3>
        <p><strong>${esc(order.receiverName)}</strong>, ${esc(order.receiverPhone)}</p>
        <p>${esc(order.address)}</p>
        <p>Ngày lắp: ${ui.date(order.installDate)}${order.estimatedArrivalAt ? `, dự kiến tới lúc ${ui.time(order.estimatedArrivalAt)}` : ""}</p>
        ${order.note ? `<p>Lời dặn: ${esc(order.note)}</p>` : ""}
        <p>Thanh toán: ${order.checkoutMethod === "QR" ? "chuyển khoản toàn bộ" : "khi nhận hàng (COD)"}</p></div>
      ${refundHtml(order)}
      ${returnsHtml(order)}
      <div id="actionBox"></div>
      <div class="d-flex flex-wrap gap-2">
        ${order.invoiceAvailable ? `<a class="btn btn-outline-custom" href="/api/customer/orders/${order.id}/invoice" download>Tải hóa đơn</a>
          <a class="btn btn-outline-custom" href="invoices/${esc(order.verifyCode)}">Xác minh hóa đơn</a>` : ""}
        ${canReturn(order) ? '<button type="button" class="btn btn-outline-custom" id="returnBtn">Yêu cầu hoàn trả</button>' : ""}
        ${CANCELLABLE.includes(order.status) ? '<button type="button" class="btn btn-outline-danger" id="cancelBtn">Hủy đơn</button>' : ""}
      </div>`;

    const url = "/api/customer/orders/" + order.id;
    const reload = () => showDetail(order.id).catch(handleError);
    if (order.status === "PENDING_PAYMENT") {
      showPaymentQr(document.getElementById("qrBox"), url, result => result.status, status => {
        if (status !== "EXPIRED") ui.toast("Đã nhận được tiền, cảm ơn quý khách.");
        reload();
      }).catch(handleError);
    }
    document.getElementById("cancelBtn")?.addEventListener("click", () => openCancel(order, url, reload).catch(handleError));
    document.getElementById("returnBtn")?.addEventListener("click", () => openReturn(url, reload).catch(handleError));

    const refundForm = document.getElementById("refundForm");
    refundForm?.addEventListener("submit", event => {
      event.preventDefault();
      ui.busy(refundForm.querySelector('[type="submit"]'), async () => {
        try {
          const value = name => refundForm.elements[name].value.trim();
          await api.put(url + "/refund-account", {
            bank: value("bank"), accountNumber: value("accountNumber").replace(/\s/g, ""), accountName: value("accountName")
          });
          ui.toast("Đã lưu tài khoản nhận tiền hoàn.");
          await showDetail(order.id);
        } catch (e) { ui.showFormErrors(refundForm, e); }
      });
    });
  }

  async function showDetail(id) {
    render(await api.get("/api/customer/orders/" + id));
  }

  /* ----- Hủy đơn và hoàn trả ----- */

  function openForm(html) {
    const box = document.getElementById("actionBox");
    box.innerHTML = `<div class="order-box">${html}</div>`;
    const form = box.querySelector("form");
    form.querySelector(".form-cancel").addEventListener("click", () => { box.innerHTML = ""; });
    box.scrollIntoView({ block: "center", behavior: "smooth" });
    return form;
  }

  // Chọn lý do khác thì bắt buộc ghi rõ
  function checkNote(form) {
    ui.clearFormErrors(form);
    if (form.elements.reason.value !== "OTHER" || form.elements.note.value.trim()) return true;
    ui.showFormErrors(form, { message: "", fieldErrors: { note: "Hãy ghi rõ lý do" } });
    return false;
  }

  const reasonField = reasons => `<div class="mb-3"><label class="form-label" for="reason">Lý do</label>
      <select id="reason" name="reason" class="form-select"><option value="">Chọn lý do</option>
      ${reasons.map(item => `<option value="${esc(item.value)}">${esc(item.label)}</option>`).join("")}</select></div>
    <div class="mb-3"><label class="form-label" for="reasonNote">Ghi chú</label>
      <textarea id="reasonNote" name="note" class="form-control" rows="2" maxlength="255"></textarea></div>`;

  async function openCancel(order, url, reload) {
    // Lý do không liên lạc được với khách chỉ dành cho nhân viên
    const reasons = (await api.get("/api/cancel-reasons")).filter(item => item.value !== "UNREACHABLE");
    const form = openForm(`<h3>Hủy đơn hàng</h3>
      <p>${Number(order.paidAmount) > 0 ? `Cửa hàng sẽ hoàn toàn bộ ${ui.money(order.paidAmount)} đã trả.` : "Đơn này chưa trả tiền."} Không thể khôi phục đơn sau khi hủy.</p>
      <form novalidate>${reasonField(reasons)}
        <button type="submit" class="btn btn-danger">Xác nhận hủy đơn</button>
        <button type="button" class="btn btn-outline-custom form-cancel">Không hủy nữa</button></form>`);
    form.addEventListener("submit", event => {
      event.preventDefault();
      if (!checkNote(form)) return;
      ui.busy(form.querySelector('[type="submit"]'), async () => {
        try {
          await api.post(url + "/cancel", { reason: form.elements.reason.value || null, note: form.elements.note.value.trim() || null });
          ui.toast("Đã hủy đơn.");
          await reload();
          document.getElementById("refundBox")?.scrollIntoView({ block: "center" });
        } catch (e) { ui.showFormErrors(form, e); }
      });
    });
  }

  function fileError(files) {
    const videos = files.filter(file => file.type.startsWith("video/"));
    const images = files.filter(file => file.type.startsWith("image/"));
    if (!files.length) return "Hãy chọn ít nhất một ảnh hoặc video";
    if (videos.length + images.length !== files.length) return "Chỉ gửi được ảnh và video";
    if (images.length > MAX_IMAGES) return `Chỉ gửi được tối đa ${MAX_IMAGES} ảnh`;
    if (videos.length > 1) return "Chỉ gửi được một video";
    if (images.some(file => file.size > MAX_IMAGE_MB * 1024 * 1024)) return `Mỗi ảnh không được quá ${MAX_IMAGE_MB} MB`;
    if (videos.some(file => file.size > MAX_VIDEO_MB * 1024 * 1024)) return `Video không được quá ${MAX_VIDEO_MB} MB`;
    return "";
  }

  async function openReturn(url, reload) {
    const reasons = await api.get("/api/return-reasons");
    const form = openForm(`<h3>Yêu cầu hoàn trả</h3>
      <p>Hoàn trả áp dụng cho cả đơn. Số tiền hoàn là tổng tiền đơn trừ phí giao hàng.</p>
      <form novalidate>${reasonField(reasons)}
        <div class="mb-3"><label class="form-label" for="returnFiles">Ảnh hoặc video hàng lỗi (tối đa 5 ảnh và 1 video)</label>
          <input id="returnFiles" name="files" type="file" class="form-control" multiple
            accept="image/jpeg,image/png,image/webp,video/mp4,video/quicktime,video/webm" /></div>
        <button type="submit" class="btn btn-primary-custom">Gửi yêu cầu</button>
        <button type="button" class="btn btn-outline-custom form-cancel">Đóng</button></form>`);
    form.addEventListener("submit", event => {
      event.preventDefault();
      if (!checkNote(form)) return;
      const files = [...form.elements.files.files];
      const errors = {};
      if (!form.elements.reason.value) errors.reason = "Hãy chọn lý do";
      if (fileError(files)) errors.files = fileError(files);
      if (Object.keys(errors).length) { ui.showFormErrors(form, { message: "", fieldErrors: errors }); return; }
      const data = new FormData();
      data.append("reason", form.elements.reason.value);
      if (form.elements.note.value.trim()) data.append("note", form.elements.note.value.trim());
      files.forEach(file => data.append("files", file));
      ui.busy(form.querySelector('[type="submit"]'), async () => {
        try {
          await api.post(url + "/returns", data);
          ui.toast("Đã gửi yêu cầu hoàn trả.");
          await reload();
          document.getElementById("refundBox")?.scrollIntoView({ block: "center" });
        } catch (e) { ui.showFormErrors(form, e); }
      });
    });
  }

  const id = Number(params.get("id"));
  (id ? showDetail(id) : showList(0)).catch(e => {
    if (e.status === 401) api.goLogin();
    else root.innerHTML = `<div class="empty-cart"><h3>${esc(e.message)}</h3><a href="orders.html" class="btn btn-primary-custom mt-2">Tất cả đơn hàng</a></div>`;
  });
})();

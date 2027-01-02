/* Trang đặt hàng: địa chỉ, vị trí trên bản đồ, ngày lắp, voucher và cách thanh toán. Mọi số tiền do backend tính */
(async function () {
  "use strict";

  if (!api.getSession()) { api.goLogin(); return; }

  const byId = id => document.getElementById(id);
  const esc = api.escapeHtml;
  const form = byId("checkoutForm");
  const placeButton = byId("placeOrder");
  let voucher = null;       // mã đã được backend nhận
  let previewNo = 0;

  const delivery = deliveryForm(form, { onChange: preview, onClear: clearTotals });
  const show = (id, visible) => { byId(id).hidden = !visible; };

  /* ----- Tóm tắt đơn ----- */

  function showItems(items) {
    byId("checkoutItems").innerHTML = items.map(item => `<div class="checkout-item">
        <img src="${esc(item.imageUrl)}" alt="" />
        <div class="checkout-item-info"><strong>${esc(item.name)}</strong><span>Số lượng: ${item.quantity}</span></div>
        <div class="checkout-item-price">${ui.money(item.lineTotal)}</div></div>`).join("");
  }

  function showVoucher(message, isError) {
    byId("voucherMsg").textContent = message;
    byId("voucherMsg").classList.toggle("text-danger", !!isError);
  }

  const paymentMethod = () => form.querySelector('[name="checkoutMethod"]:checked').value;

  function showPreview(result) {
    showItems(result.items);
    byId("sumItems").textContent = ui.money(result.itemsTotal);
    show("voucherLine", Number(result.voucherDiscount) > 0);
    byId("sumVoucher").textContent = "−" + ui.money(result.voucherDiscount);
    byId("sumShipping").textContent = ui.money(result.shippingFee);
    byId("sumTotal").textContent = ui.money(result.totalAmount);
    show("arrivalLine", !!result.estimatedArrivalAt);
    byId("sumArrival").textContent = ui.dateTime(result.estimatedArrivalAt);

    const deposit = Number(result.depositAmount);
    byId("codNote").textContent = deposit > 0
      ? `Đặt cọc ${ui.money(deposit)}, trả ${ui.money(result.totalAmount - deposit)} khi nhận hàng`
      : "Không phải đặt cọc, trả toàn bộ khi nhận hàng";
    const now = paymentMethod() === "QR" ? result.totalAmount : deposit;
    byId("sumNow").textContent = ui.money(now);
    show("nowLine", true);
  }

  // Đổi phường thì vị trí cũ không còn đúng, tiền giao phải tính lại
  function clearTotals() {
    previewNo++;
    byId("sumShipping").textContent = "Chọn vị trí để tính";
    byId("sumTotal").textContent = "—";
    show("nowLine", false);
    show("arrivalLine", false);
  }

  async function preview() {
    const position = delivery.getPosition();
    if (!position) {
      if (voucher) showVoucher("Mã sẽ được kiểm tra sau khi chọn vị trí giao hàng trên bản đồ.");
      return;
    }
    const current = ++previewNo;
    const code = voucher;
    try {
      const result = await api.post("/api/customer/orders/preview", {
        ...position, installDate: form.elements.installDate.value || null, voucherCode: code
      });
      if (current !== previewNo) return;
      showPreview(result);
      if (result.voucherError) {
        voucher = null;
        showVoucher(result.voucherError, true);
      } else if (code) {
        showVoucher(`Đã áp dụng mã ${code}, giảm ${ui.money(result.voucherDiscount)}.`);
      }
    } catch (e) {
      if (current !== previewNo) return;
      if (e.status === 401) api.goLogin();
      else ui.showError(e);
    }
  }

  form.elements.installDate.addEventListener("change", preview);
  form.querySelectorAll('[name="checkoutMethod"]').forEach(input => input.addEventListener("change", preview));
  byId("otherReceiver").addEventListener("change", event => show("receiverFields", event.target.checked));

  function applyVoucher() {
    const code = form.elements.voucherCode.value.trim().toUpperCase();
    form.elements.voucherCode.value = code;
    voucher = code || null;
    showVoucher("");
    preview();
  }
  byId("applyVoucher").addEventListener("click", applyVoucher);
  form.elements.voucherCode.addEventListener("keydown", event => {
    if (event.key === "Enter") { event.preventDefault(); applyVoucher(); }
  });

  /* ----- Đặt hàng ----- */

  const value = name => form.elements[name].value.trim();

  // Kiểm các ô bắt buộc trước khi gọi backend, trả về lỗi theo tên ô
  function findMissing(needName, needPhone) {
    const errors = {};
    const need = (name, message) => { if (!value(name)) errors[name] = message; };
    if (needName) need("customerName", "Hãy nhập họ tên");
    if (needPhone) need("customerPhone", "Hãy nhập số điện thoại");
    if (byId("otherReceiver").checked) {
      need("receiverName", "Hãy nhập họ tên người nhận");
      need("receiverPhone", "Hãy nhập số điện thoại người nhận");
    }
    return { ...errors, ...delivery.findMissing() };
  }

  async function placeOrder(needName, needPhone) {
    ui.clearFormErrors(form);
    const errors = findMissing(needName, needPhone);
    if (Object.keys(errors).length) { ui.showFormErrors(form, { message: "", fieldErrors: errors }); return; }
    if (!delivery.checkPosition()) return;
    // Gõ mã mà quên bấm áp dụng thì kiểm tra mã trước, để khách thấy đúng số tiền rồi mới đặt
    const typed = value("voucherCode").toUpperCase();
    if (typed && typed !== voucher) {
      applyVoucher();
      ui.toast("Đã kiểm tra mã giảm giá, hãy xem lại số tiền rồi bấm đặt hàng.");
      return;
    }
    const other = byId("otherReceiver").checked;
    try {
      const order = await api.post("/api/customer/orders", {
        customerName: needName ? value("customerName") : null,
        customerPhone: needPhone ? value("customerPhone") : null,
        receiverName: other ? value("receiverName") : null,
        receiverPhone: other ? value("receiverPhone") : null,
        addressText: value("addressText"),
        wardCode: value("wardCode"),
        ...delivery.getPosition(),
        installDate: value("installDate"),
        checkoutMethod: paymentMethod(),
        voucherCode: voucher,
        note: value("note") || null
      });
      // Mã QR và trạng thái nằm ở trang chi tiết đơn, tải lại trang vẫn còn
      location.replace(`orders.html?id=${order.id}&new=1`);
    } catch (e) {
      if (e.status === 401) { api.goLogin(); return; }
      ui.showFormErrors(form, e);
      if (e.fieldErrors.installDate) delivery.loadDates().catch(() => {});
    }
  }

  /* ----- Mở trang ----- */

  function stop(message) {
    byId("checkoutContent").innerHTML = `<div class="empty-cart"><i class="fa-solid fa-bag-shopping"></i>
      <h3>${esc(message)}</h3><a href="cart.html" class="btn btn-primary-custom">Về giỏ hàng</a></div>`;
  }

  try {
    const [items, profile] = await Promise.all([
      api.get("/api/customer/cart"), api.get("/api/customer/profile"), delivery.start()
    ]);
    if (!items.items.length) { stop("Giỏ hàng đang trống."); return; }
    if (items.items.some(item => !item.available)) { stop("Có món đã hết hàng hoặc không đủ số lượng."); return; }

    showItems(items.items);
    byId("sumItems").textContent = ui.money(items.totalAmount);
    const needName = !profile.fullName;
    const needPhone = !profile.phone;
    show("contactFields", needName || needPhone);
    show("nameField", needName);
    show("phoneField", needPhone);
    byId("contactInfo").textContent = [profile.fullName, profile.phone].filter(Boolean).join(", ") || "Tài khoản chưa có họ tên và số điện thoại";
    delivery.startMap();
    placeButton.disabled = false;
    form.addEventListener("submit", event => {
      event.preventDefault();
      ui.busy(placeButton, () => placeOrder(needName, needPhone));
    });
    window.tracking?.beginCheckout();
  } catch (e) {
    if (e.status === 401) api.goLogin();
    else stop(e.message);
  }
})();

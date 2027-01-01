/* Mã QR chuyển khoản có đồng hồ đếm ngược, tự hỏi lại trạng thái đơn. Dùng cho trang đơn hàng của khách và của nhân viên */
(function () {
  "use strict";

  const CHECK_EVERY = 4000;

  // orderUrl là đường dẫn API của đơn. getStatus đọc trạng thái từ kết quả. onChange được gọi khi đơn không còn chờ tiền
  async function showPaymentQr(container, orderUrl, getStatus, onChange) {
    const qr = await api.get(orderUrl + "/payment-qr");
    // Khi demo, mã QR chỉ chuyển một số tiền nhỏ thay cho khoản phải trả
    const transfer = qr.transferAmount ?? qr.amount;
    const isDemo = Number(transfer) !== Number(qr.amount);
    container.innerHTML = `<div class="payment-qr">
        <img src="${api.escapeHtml(qr.qrImageUrl)}" alt="Mã VietQR để chuyển khoản" />
        <div>
          <dl>${isDemo ? `<dt>Phải trả</dt><dd>${ui.money(qr.amount)}</dd>` : ""}
            <dt>${isDemo ? "Chuyển thử" : "Số tiền"}</dt><dd>${ui.money(transfer)}</dd>
            <dt>Nội dung</dt><dd>${api.escapeHtml(qr.transferContent)}</dd>
            <dt>Còn lại</dt><dd class="qr-time"></dd></dl>
          <p>Quét mã bằng ứng dụng ngân hàng và giữ nguyên số tiền, nội dung chuyển khoản. Trang tự cập nhật khi nhận được tiền.</p>
          ${isDemo ? `<p>Đây là bản demo: chỉ cần chuyển ${ui.money(transfer)}, đơn vẫn được ghi nhận đã trả đủ ${ui.money(qr.amount)}.</p>` : ""}
        </div></div>`;

    const end = ui.toDate(qr.expiresAt).getTime();
    const clock = container.querySelector(".qr-time");
    function tick() {
      // Trang đã vẽ lại phần khác thì ngừng đếm
      if (!clock.isConnected) { clearInterval(timer); clearInterval(checker); return; }
      const seconds = Math.max(0, Math.round((end - Date.now()) / 1000));
      clock.textContent = seconds
        ? `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}` : "Đã hết giờ, đang kiểm tra";
    }
    const timer = setInterval(tick, 1000);
    const checker = setInterval(async () => {
      try {
        const status = getStatus(await api.get(orderUrl));
        if (status !== "PENDING_PAYMENT" && clock.isConnected) {
          clearInterval(timer);
          clearInterval(checker);
          onChange(status);
        }
      } catch (e) { /* mất mạng thoáng qua thì lần sau hỏi lại */ }
    }, CHECK_EVERY);
    tick();
  }

  window.showPaymentQr = showPaymentQr;
})();

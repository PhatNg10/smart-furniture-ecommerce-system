/* Hàm hiển thị dùng chung cho mọi trang: tiền, ngày, trạng thái đơn, thông báo, phân trang. Nạp sau api.js */
(function () {
  "use strict";

  const esc = api.escapeHtml;

  const TYPE_NAMES = {
    SOFA: "Sofa",
    BED: "Giường",
    DINING_TABLE: "Bàn ăn",
    DESK: "Bàn làm việc",
    CHAIR: "Ghế",
    WARDROBE: "Tủ quần áo",
    SHELF: "Kệ",
    MIRROR: "Gương",
    LAMP: "Đèn",
    DECOR: "Trang trí"
  };

  const APARTMENT_NAMES = {
    STUDIO: "Studio",
    ONE_BEDROOM: "Căn hộ 1 phòng ngủ",
    TWO_BEDROOM: "Căn hộ 2 phòng ngủ",
    THREE_BEDROOM: "Căn hộ 3 phòng ngủ"
  };

  const CHANNEL_NAMES = { GOOGLE_ADS: "Google Ads", FACEBOOK: "Facebook", PINTEREST: "Pinterest", EMAIL: "Email" };

  const STATUS_NAMES = {
    PENDING_PAYMENT: "Chờ thanh toán",
    DEPOSITED: "Đã cọc",
    CONFIRMED: "Đã xác nhận",
    DELIVERING: "Đang giao",
    COMPLETED: "Hoàn tất",
    CANCELLED: "Đã hủy",
    EXPIRED: "Hết hạn",
    RETURNED: "Đã hoàn trả"
  };

  const money = value => Number(value ?? 0).toLocaleString("vi-VN") + "\u00a0₫";

  // Backend gửi giờ Việt Nam không kèm múi giờ, phải ghi rõ để máy ở múi giờ khác vẫn hiện đúng
  const toDate = text => new Date(text.length === 10 ? text + "T00:00:00+07:00" : text + "+07:00");
  const format = (text, options) => text
    ? new Intl.DateTimeFormat("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", ...options }).format(toDate(text)) : "—";
  const date = text => format(text, { day: "2-digit", month: "2-digit", year: "numeric" });
  const dayName = text => format(text, { weekday: "long" });
  const time = text => format(text, { hour: "2-digit", minute: "2-digit" });
  const dateTime = text => text ? `${time(text)} ${date(text)}` : "—";

  // Ngày hôm nay theo giờ Việt Nam, cộng thêm số ngày nếu có, dạng 2026-12-31
  const isoDay = (addDays = 0) => new Date(Date.now() + (7 * 60 + addDays * 24 * 60) * 60000).toISOString().slice(0, 10);

  // Đơn QR đã trả đủ, đơn COD chỉ có hàng nhỏ thì không phải cọc, nên chữ hiện ra khác nhau
  function statusName(status, order) {
    if (status === "DEPOSITED" && order?.checkoutMethod) {
      if (order.checkoutMethod === "QR") return "Đã thanh toán";
      if (!Number(order.paidAmount)) return "Đã đặt";
    }
    return STATUS_NAMES[status] || status;
  }

  const statusBadge = (status, order) =>
    `<span class="status-badge status-${esc(status)}">${esc(statusName(status, order))}</span>`;

  /* Thông báo nhỏ ở góc màn hình */
  let toastBox = null;
  function toast(message, kind = "success") {
    if (!toastBox) {
      toastBox = document.createElement("div");
      toastBox.id = "toastBox";
      toastBox.setAttribute("role", "status");
    }
    // Hộp thoại đang mở nằm trên mọi thứ khác, nên thông báo phải ở trong hộp thoại mới thấy được
    const place = document.querySelector("dialog[open]") || document.body;
    if (toastBox.parentElement !== place) place.append(toastBox);
    const item = document.createElement("div");
    item.className = "toast-item " + kind;
    item.textContent = message;
    toastBox.append(item);
    setTimeout(() => item.remove(), kind === "error" ? 6000 : 3500);
  }

  // Gộp lời báo chung với lỗi của từng ô, dùng khi trang không có chỗ hiện lỗi dưới ô nhập
  function errorText(error) {
    const details = [...new Set(Object.values(error.fieldErrors || {}))];
    return details.length ? details.join(". ") : error.message;
  }
  const showError = error => toast(errorText(error), "error");

  /* Hiện lỗi dưới từng ô của form. Ô nhập có name trùng tên trường của backend. Trả về các lỗi không có ô nào nhận */
  function clearFormErrors(form) {
    form.querySelectorAll(".is-invalid").forEach(el => el.classList.remove("is-invalid"));
    form.querySelectorAll(".field-error").forEach(el => el.remove());
  }
  function showFormErrors(form, error) {
    clearFormErrors(form);
    const rest = [];
    Object.entries(error.fieldErrors || {}).forEach(([name, message]) => {
      const input = form.querySelector(`[name="${CSS.escape(name)}"]`);
      if (!input || input.type === "hidden") { rest.push(message); return; }
      input.classList.add("is-invalid");
      const line = document.createElement("div");
      line.className = "field-error";
      line.textContent = message;
      (input.closest(".input-group") || input).after(line);
    });
    const first = form.querySelector(".is-invalid");
    first?.scrollIntoView({ block: "center", behavior: "smooth" });
    if (rest.length || !first) toast(rest.join(". ") || error.message, "error");
  }

  // Khóa nút trong lúc chờ backend để không bấm hai lần
  async function busy(button, action) {
    if (button.disabled) return undefined;
    button.disabled = true;
    try {
      return await action();
    } finally {
      button.disabled = false;
    }
  }

  /* Nút chuyển trang. result là một trang danh sách của backend */
  function renderPages(container, result, onChange) {
    const last = result.totalPages - 1;
    if (last < 1) { container.innerHTML = ""; return; }
    const pages = [...new Set([0, result.page - 1, result.page, result.page + 1, last])]
      .filter(page => page >= 0 && page <= last).sort((a, b) => a - b);
    let previous = -1;
    container.innerHTML = `<ul class="pagination justify-content-center mb-0">${pages.map(page => {
      const gap = page - previous > 1 ? '<li class="page-item disabled"><span class="page-link">…</span></li>' : "";
      previous = page;
      return `${gap}<li class="page-item ${page === result.page ? "active" : ""}">
        <button type="button" class="page-link" data-page="${page}" aria-label="Trang ${page + 1}">${page + 1}</button></li>`;
    }).join("")}</ul>`;
    container.onclick = event => {
      const button = event.target.closest("[data-page]");
      if (button) onChange(Number(button.dataset.page));
    };
  }

  // Các dòng <option> từ một bảng tên, dòng đầu là lựa chọn trống nếu có
  const options = (names, emptyLabel, selected) =>
    (emptyLabel === undefined ? "" : `<option value="">${esc(emptyLabel)}</option>`)
    + Object.entries(names).map(([value, label]) =>
      `<option value="${esc(value)}" ${value === String(selected ?? "") ? "selected" : ""}>${esc(label)}</option>`).join("");

  // Bỏ các ô trống rồi ghép thành phần sau dấu ? của đường dẫn
  function query(values) {
    const result = new URLSearchParams();
    Object.entries(values).forEach(([key, value]) => {
      if (value !== "" && value !== null && value !== undefined && value !== false) result.set(key, value);
    });
    return result.toString();
  }

  /* Nạp thư viện chỉ khi cần tới */
  const loaded = {};
  function loadScript(url) {
    loaded[url] ??= new Promise((resolve, reject) => {
      const script = document.createElement("script");
      script.src = url;
      script.onload = resolve;
      script.onerror = () => {
        delete loaded[url];
        reject(Object.assign(new Error("Không tải được thư viện, hãy kiểm tra kết nối mạng."), { status: 0 }));
      };
      document.head.append(script);
    });
    return loaded[url];
  }

  window.ui = {
    TYPE_NAMES, APARTMENT_NAMES, CHANNEL_NAMES, STATUS_NAMES, money, date, dayName, time, dateTime, toDate, isoDay, statusName, statusBadge,
    toast, errorText, showError, clearFormErrors, showFormErrors, busy, renderPages, options, query, loadScript
  };
})();

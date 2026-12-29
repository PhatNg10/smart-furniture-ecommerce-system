/* Giám sát an toàn: các cảnh báo và nhật ký thao tác */
staff.start(async () => {
  const esc = api.escapeHtml;
  const ALERTS = {
    PAYMENT_ERROR: ["fa-credit-card", "Lỗi thanh toán", "7 ngày qua"],
    ABNORMAL_LOGIN: ["fa-key", "Đăng nhập sai nhiều lần", "24 giờ qua, từ 5 lần"],
    ABNORMAL_CANCEL: ["fa-ban", "Hủy đơn nhiều lần", "30 ngày qua, từ 3 lần"],
    ABNORMAL_CLICK: ["fa-arrow-pointer", "Bấm quảng cáo quá nhiều", "24 giờ qua, từ 20 lần"]
  };
  const ACTIONS = {
    LOGIN: "Đăng nhập", LOGIN_FAILED: "Đăng nhập sai", CHANGE_PASSWORD: "Đổi mật khẩu", RESET_PASSWORD: "Đặt lại mật khẩu",
    CREATE_CUSTOMER: "Tạo khách", CREATE_STAFF: "Tạo nhân viên", UPDATE_STAFF: "Sửa nhân viên", LOCK_ACCOUNT: "Khóa tài khoản",
    UNLOCK_ACCOUNT: "Mở khóa tài khoản", CREATE_PRODUCT: "Thêm sản phẩm", UPDATE_PRODUCT: "Sửa sản phẩm", CHANGE_STOCK: "Đổi tồn kho",
    CREATE_PACKAGE: "Thêm gói", UPDATE_PACKAGE: "Sửa gói", CREATE_SALE: "Tạo giảm giá", STOP_SALE: "Dừng giảm giá",
    CREATE_VOUCHER: "Tạo voucher", UPDATE_VOUCHER: "Bật, tắt voucher", CREATE_CAMPAIGN: "Tạo chiến dịch", CREATE_STORE_ORDER: "Lập đơn tại cửa hàng",
    UPDATE_ORDER_STATUS: "Đổi trạng thái đơn", CANCEL_ORDER: "Hủy đơn", APPROVE_RETURN: "Chấp nhận hoàn trả", REJECT_RETURN: "Từ chối hoàn trả",
    UPDATE_REFUND_ACCOUNT: "Sửa tài khoản nhận hoàn", RECORD_REFUND: "Ghi nhận hoàn tiền", PAYMENT_ERROR: "Lỗi thanh toán"
  };

  const form = document.getElementById("logFilter");
  form.elements.action.innerHTML = ui.options(ACTIONS, "Tất cả");
  form.elements.fromDate.value = ui.isoDay(-7);
  form.elements.toDate.value = ui.isoDay();

  const logs = staff.list(document.getElementById("logList"), {
    load: page => api.get("/api/admin/audit-logs?" + ui.query({ ...staff.values(form, "action", "fromDate", "toDate"), page })),
    headers: ["Lúc", "Người làm", "Thao tác", "Đối tượng", "Chi tiết", "Địa chỉ IP"],
    row: item => [ui.dateTime(item.createdAt), esc(item.actor || "Không xác định"), esc(ACTIONS[item.action] || item.action),
      item.targetType ? `${esc(item.targetType)} ${item.targetId ?? ""}` : "—",
      item.detail ? `<span class="link-text">${Object.entries(item.detail).map(([key, value]) =>
        `${esc(key)}: ${esc(value !== null && typeof value === "object" ? JSON.stringify(value) : value)}`).join("<br />")}</span>` : "—", esc(item.ipAddress || "—")],
    emptyText: "Không có thao tác nào trong khoảng này."
  });
  form.addEventListener("change", () => {
    if (!form.elements.fromDate.value || !form.elements.toDate.value) return;
    logs.show(0);
  });
  form.addEventListener("submit", event => event.preventDefault());

  const [alerts] = await Promise.all([api.get("/api/admin/alerts"), logs.show(0)]);
  document.getElementById("alertList").innerHTML = Object.entries(ALERTS).map(([type, [icon, name, period]]) => {
    const found = alerts.filter(item => item.type === type);
    return `<div class="col-md-6"><div class="staff-card h-100 ${found.length ? "border-danger" : ""}">
      <h2><i class="fa-solid ${icon} me-2"></i>${name} <small class="text-muted">${period}</small></h2>
      ${found.length ? staff.table(["Đối tượng", "Số lần", "Gần nhất"], found.map(item => [esc(item.subject), item.count, ui.dateTime(item.lastAt)]))
        : '<p class="mb-0">Không có gì bất thường.</p>'}</div></div>`;
  }).join("");
});

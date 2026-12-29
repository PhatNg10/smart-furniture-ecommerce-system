/* Quản lý tài khoản nhân viên và khách hàng */
staff.start(user => {
  const esc = api.escapeHtml;
  const STAFF_TYPES = { STAFF: "Nhân viên", ADMIN: "Quản trị viên" };
  const tabs = document.getElementById("accountTabs");
  const box = document.getElementById("accountList");
  const search = document.getElementById("customerSearch");
  const addButton = document.getElementById("addStaff");
  let shown = [];
  let tab = "staff";
  let list;

  const stateText = item => item.active ? "Hoạt động" : '<strong class="text-danger">Đã khóa</strong>';
  const TABS = {
    staff: {
      label: "Nhân viên",
      load: page => api.get("/api/admin/staff?page=" + page),
      headers: ["Họ tên", "Tên đăng nhập", "Liên hệ", "Quyền", "Tình trạng", ""],
      row: item => [esc(item.fullName), esc(item.username), `${esc(item.phone)}<small>${esc(item.email)}</small>`, STAFF_TYPES[item.type], stateText(item),
        `<div class="row-actions">${staff.actionButton("edit", item.id, "Sửa")}
          ${item.id === user.id ? "" : staff.actionButton("password", item.id, "Đặt lại mật khẩu") + staff.actionButton("active", item.id, item.active ? "Khóa" : "Mở khóa", item.active ? "outline-danger" : "outline-custom")}</div>`]
    },
    customers: {
      label: "Khách hàng",
      load: page => api.get("/api/staff/customers?" + ui.query({ keyword: search.value.trim(), page })),
      headers: ["Họ tên", "Tên đăng nhập", "Liên hệ", "Ngày tạo", "Tình trạng", ""],
      row: item => [esc(item.fullName || "Chưa có"), esc(item.username), `${esc(item.phone || "—")}<small>${esc(item.email)}</small>`, ui.date(item.createdAt), stateText(item),
        staff.actionButton("active", item.id, item.active ? "Khóa" : "Mở khóa", item.active ? "outline-danger" : "outline-custom")]
    }
  };

  function openTab(name) {
    tab = name;
    tabs.innerHTML = Object.entries(TABS).map(([key, item]) => `<button type="button" data-tab="${key}" aria-pressed="${key === tab}">${item.label}</button>`).join("");
    addButton.hidden = tab !== "staff";
    search.hidden = tab !== "customers";
    const place = document.createElement("div");
    box.replaceChildren(place);
    list = staff.list(place, { ...TABS[tab], after: result => { shown = result.content; } });
    return list.show(0);
  }

  const infoFields = item => staff.field("fullName", "Họ tên", { value: item?.fullName, attrs: 'maxlength="100"' })
    + staff.field("phone", "Số điện thoại", { kind: "tel", value: item?.phone, attrs: 'maxlength="10"' })
    + staff.field("address", "Địa chỉ", { col: "col-12", value: item?.address, attrs: 'maxlength="255"' })
    + staff.field("type", "Quyền", { kind: "select", col: "col-12", options: ui.options(STAFF_TYPES, undefined, item?.type || "STAFF") });

  addButton.addEventListener("click", () => staff.openForm({
    title: "Thêm nhân viên", submitLabel: "Tạo tài khoản",
    body: `<div class="row g-3">${infoFields(null)}${staff.field("email", "Email", { kind: "email" })}${staff.field("username", "Tên đăng nhập")}
      ${staff.field("password", "Mật khẩu ban đầu", { col: "col-12", hint: "Từ 8 ký tự, không dấu. Nhắc nhân viên đổi lại sau khi đăng nhập." })}</div>`,
    async send(form) {
      await api.post("/api/admin/staff", staff.values(form, "fullName", "phone", "address", "type", "email", "username", "password"));
      ui.toast("Đã tạo tài khoản nhân viên.");
      await list.show(0);
    }
  }));

  staff.onAction(box, {
    edit(id) {
      staff.openForm({
        title: "Sửa nhân viên",
        body: `<div class="row g-3">${infoFields(shown.find(item => item.id === id))}</div>`,
        async send(form) {
          await api.put("/api/admin/staff/" + id, staff.values(form, "fullName", "phone", "address", "type"));
          ui.toast("Đã lưu.");
          await list.reload();
        }
      });
    },
    password(id) {
      const item = shown.find(entry => entry.id === id);
      staff.openForm({
        title: "Đặt lại mật khẩu",
        body: `<p>Đặt mật khẩu mới cho ${esc(item.fullName)}. Người này sẽ bị đăng xuất khỏi mọi thiết bị.</p>
          <div class="row">${staff.field("password", "Mật khẩu mới", { col: "col-12", hint: "Từ 8 đến 72 ký tự, không dùng chữ có dấu" })}</div>`,
        async send(form) {
          await api.put(`/api/admin/staff/${id}/password`, staff.values(form, "password"));
          ui.toast("Đã đặt lại mật khẩu.");
        }
      });
    },
    active(id) {
      const item = shown.find(entry => entry.id === id);
      const url = `/api/admin/${tab === "staff" ? "staff" : "customers"}/${id}/active`;
      const send = async () => {
        await api.patch(url, { active: !item.active });
        ui.toast(item.active ? "Đã khóa tài khoản." : "Đã mở khóa tài khoản.");
        await list.reload();
      };
      if (!item.active) return send();
      return staff.confirmAction("Khóa tài khoản", `${item.fullName || item.username} sẽ bị đăng xuất ngay và không đăng nhập được cho tới khi mở khóa.`, "Khóa", send);
    }
  });

  let timer;
  search.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(() => list.show(0), 300); });
  tabs.addEventListener("click", event => {
    const button = event.target.closest("[data-tab]");
    if (button) openTab(button.dataset.tab);
  });
  return openTab(tab);
});

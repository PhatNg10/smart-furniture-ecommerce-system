/* Khung chung của các trang nhân viên và quản trị: kiểm tra quyền, menu, đăng xuất, đổi mật khẩu, hộp thoại */
(function () {
  "use strict";

  const esc = api.escapeHtml;
  const LOGIN_PAGE = "/login.html";
  const STAFF_MENU = [
    ["/staff/orders.html", "fa-box", "Đơn hàng"],
    ["/staff/create-order.html", "fa-circle-plus", "Lập đơn tại cửa hàng"],
    ["/staff/schedule.html", "fa-calendar-days", "Lịch lắp đặt"],
    ["/staff/returns.html", "fa-rotate-left", "Yêu cầu hoàn trả"]
  ];
  const CHAT_MENU = ["/staff/chat.html", "fa-comments", "Chat tư vấn"];
  const ADMIN_MENU = [
    ["/admin/index.html", "fa-chart-line", "Báo cáo"],
    ["/admin/products.html", "fa-couch", "Sản phẩm và kho"],
    ["/admin/packages.html", "fa-layer-group", "Gói căn hộ"],
    ["/admin/promotions.html", "fa-tags", "Giảm giá và voucher"],
    ["/admin/campaigns.html", "fa-bullhorn", "Chiến dịch"],
    ["/admin/accounts.html", "fa-users", "Tài khoản"],
    ["/admin/chats.html", "fa-comments", "Lịch sử chat"],
    ["/admin/safety.html", "fa-shield-halved", "Giám sát an toàn"]
  ];

  /* ----- Hộp thoại ----- */

  // Mở một form trong hộp thoại. send nhận form, chạy xong thì đóng, lỗi thì hiện dưới ô nhập.
  // Bỏ trống send thì hộp thoại chỉ để xem
  function openForm({ title, body, submitLabel = "Lưu", danger = false, wide = false, send, ready }) {
    const dialog = document.createElement("dialog");
    dialog.className = "staff-dialog" + (wide ? " wide" : "");
    dialog.setAttribute("aria-label", title);
    dialog.innerHTML = `<form novalidate>
        <header><h2>${esc(title)}</h2><button type="button" class="dialog-close" aria-label="Đóng"><i class="fa-solid fa-xmark"></i></button></header>
        <div class="dialog-body">${body}</div>
        <footer><button type="button" class="btn btn-outline-custom dialog-close">Đóng</button>
          ${send ? `<button type="submit" class="btn ${danger ? "btn-danger" : "btn-primary-custom"}">${esc(submitLabel)}</button>` : ""}</footer></form>`;
    document.body.append(dialog);
    const form = dialog.querySelector("form");
    dialog.querySelectorAll(".dialog-close").forEach(button => button.addEventListener("click", () => dialog.close()));
    dialog.addEventListener("close", () => {
      // Thông báo vừa hiện trong hộp thoại phải còn lại sau khi hộp thoại đóng
      const toasts = dialog.querySelector("#toastBox");
      if (toasts) document.body.append(toasts);
      dialog.remove();
    });
    form.addEventListener("submit", event => {
      event.preventDefault();
      if (!send) return;
      ui.clearFormErrors(form);
      ui.busy(form.querySelector('footer [type="submit"]'), async () => {
        try {
          await send(form);
          dialog.close();
        } catch (e) {
          if (e.status === 401) location.href = LOGIN_PAGE;
          else ui.showFormErrors(form, e);
        }
      });
    });
    ready?.(form);
    dialog.showModal();
  }

  // Hỏi lại trước một thao tác không lấy lại được
  const confirmAction = (title, text, submitLabel, send) =>
    openForm({ title, body: `<p>${esc(text)}</p>`, submitLabel, danger: true, send });

  /* ----- Ô nhập ----- */

  // kind là select, textarea, checkbox, hoặc kiểu của input. attrs là các thuộc tính khác của ô
  function field(name, label, { kind = "text", value = "", options = "", attrs = "", hint = "", col = "col-md-6" } = {}) {
    const id = "f_" + name;
    const common = `id="${id}" name="${name}" ${attrs}`;
    if (kind === "checkbox") {
      return `<div class="${col}"><div class="form-check"><input type="checkbox" class="form-check-input" ${common} ${value ? "checked" : ""} />
        <label class="form-check-label" for="${id}">${esc(label)}</label></div></div>`;
    }
    const input = kind === "select" ? `<select class="form-select" ${common}>${options}</select>`
      : kind === "textarea" ? `<textarea class="form-control" rows="3" ${common}>${esc(value)}</textarea>`
        : `<input type="${kind}" class="form-control" ${common} value="${esc(value)}" />`;
    return `<div class="${col}"><label class="form-label" for="${id}">${esc(label)}</label>${input}${hint ? `<small>${esc(hint)}</small>` : ""}</div>`;
  }

  // Đọc các ô của form. Ô trống thành null, ô số thành số, ô đánh dấu thành đúng hoặc sai
  function values(form, ...names) {
    return Object.fromEntries(names.map(name => {
      const input = form.elements.namedItem(name);
      if (input.type === "checkbox") return [name, input.checked];
      // Mật khẩu giữ nguyên từng ký tự
      const text = input.type === "password" ? input.value : input.value.trim();
      if (text === "") return [name, null];
      return [name, input.type === "number" ? Number(text) : text];
    }));
  }

  function changePassword() {
    openForm({
      title: "Đổi mật khẩu",
      body: `<div class="row g-3">
        ${field("currentPassword", "Mật khẩu hiện tại", { kind: "password", col: "col-12", attrs: 'autocomplete="current-password"' })}
        ${field("newPassword", "Mật khẩu mới", { kind: "password", col: "col-12", attrs: 'autocomplete="new-password"', hint: "Từ 8 đến 72 ký tự, không dùng chữ có dấu" })}
        ${field("confirmPassword", "Nhập lại mật khẩu mới", { kind: "password", col: "col-12", attrs: 'autocomplete="new-password"' })}</div>`,
      submitLabel: "Đổi mật khẩu",
      async send(form) {
        const { currentPassword, newPassword, confirmPassword } = values(form, "currentPassword", "newPassword", "confirmPassword");
        if (newPassword !== confirmPassword) throw { message: "", fieldErrors: { confirmPassword: "Hai mật khẩu không khớp" } };
        await api.put("/api/auth/password", { currentPassword, newPassword });
        ui.toast("Đã đổi mật khẩu.");
      }
    });
  }

  /* ----- Bảng và trang danh sách ----- */

  function table(headers, rows, emptyText = "Không có dữ liệu.") {
    if (!rows.length) return `<p class="table-empty">${esc(emptyText)}</p>`;
    return `<div class="table-responsive"><table class="table staff-table"><thead><tr>${headers.map(text => `<th>${text}</th>`).join("")}</tr></thead>
      <tbody>${rows.map(cells => `<tr>${cells.map(cell => `<td>${cell ?? "—"}</td>`).join("")}</tr>`).join("")}</tbody></table></div>`;
  }

  // Danh sách có chuyển trang. load gọi API theo số trang, row trả về các ô của một dòng
  function list(container, { load, headers, row, emptyText, after }) {
    container.innerHTML = '<div class="list-table"></div><div class="list-pages"></div>';
    const [box, pages] = container.children;
    let current = 0;
    let requestNo = 0;
    async function show(page = 0) {
      const number = ++requestNo;
      try {
        const result = await load(page);
        if (number !== requestNo) return;
        // Dòng cuối của trang cuối vừa bị bỏ thì lùi về trang trước
        if (!result.content.length && page > 0) { await show(result.totalPages - 1); return; }
        current = page;
        box.innerHTML = table(headers, result.content.map(row), emptyText);
        ui.renderPages(pages, result, show);
        after?.(result);
      } catch (e) {
        if (number !== requestNo) return;
        box.innerHTML = `<p class="table-empty">${esc(ui.errorText(e))}</p>`;
        if (e.status === 401) location.href = LOGIN_PAGE;
      }
    }
    return { show, reload: () => show(current) };
  }

  // Lấy hết các trang của một danh sách, dùng cho ô chọn
  async function loadAll(url) {
    const first = await api.get(url);
    const mark = url.includes("?") ? "&" : "?";
    const rest = await Promise.all(Array.from({ length: Math.max(first.totalPages - 1, 0) }, (_, i) => api.get(`${url}${mark}page=${i + 1}`)));
    return [first, ...rest].flatMap(result => result.content);
  }

  const actionButton = (action, id, label, kind = "outline-custom") =>
    `<button type="button" class="btn btn-sm btn-${kind}" data-action="${action}" data-id="${id}">${esc(label)}</button>`;

  // Gắn các nút trong bảng với hàm xử lý theo tên
  function onAction(container, handlers) {
    container.addEventListener("click", event => {
      const button = event.target.closest("[data-action]");
      if (!button || !handlers[button.dataset.action]) return;
      ui.busy(button, async () => {
        try { await handlers[button.dataset.action](Number(button.dataset.id), button); } catch (e) { fail(e); }
      });
    });
  }

  function fail(e) {
    if (e.status === 401) location.href = LOGIN_PAGE;
    else ui.showError(e);
  }

  /* ----- Khung trang ----- */

  function buildShell(user) {
    const main = document.querySelector("main");
    const isAdmin = user.role === "ADMIN";
    const menu = items => items.map(([url, icon, label]) =>
      `<li><a href="${url}" class="${location.pathname === url ? "active" : ""}"><i class="fa-solid ${icon}"></i>${label}</a></li>`).join("");
    const nav = document.createElement("nav");
    nav.className = "staff-navbar";
    nav.innerHTML = `<button type="button" class="menu-toggle" aria-label="Mở menu" aria-expanded="false"><i class="fa-solid fa-bars"></i></button>
      <a href="${isAdmin ? "/admin/index.html" : "/staff/orders.html"}" class="brand"><span class="brand-mark">F</span>Furnora</a>
      <span class="staff-name">${esc(user.fullName)}, ${isAdmin ? "quản trị viên" : "nhân viên"}</span>
      <button type="button" class="nav-button" id="passwordBtn">Đổi mật khẩu</button>
      <button type="button" class="nav-button" id="logoutBtn">Đăng xuất</button>`;
    const side = document.createElement("aside");
    side.className = "staff-sidebar";
    side.innerHTML = isAdmin
      ? `<h2>Quản trị</h2><ul>${menu(ADMIN_MENU)}</ul><h2>Bán hàng</h2><ul>${menu(STAFF_MENU)}</ul>`
      : `<ul>${menu([...STAFF_MENU, CHAT_MENU])}</ul>`;
    const layout = document.createElement("div");
    layout.className = "staff-layout";
    main.before(nav, layout);
    layout.append(side, main);

    const toggle = nav.querySelector(".menu-toggle");
    toggle.addEventListener("click", () => toggle.setAttribute("aria-expanded", side.classList.toggle("open")));
    nav.querySelector("#passwordBtn").addEventListener("click", changePassword);
    nav.querySelector("#logoutBtn").addEventListener("click", async () => {
      try {
        await api.post("/api/auth/logout");
      } catch (e) {
        if (e.status !== 401) { ui.showError(e); return; }
      }
      location.href = LOGIN_PAGE;
    });
  }

  // Mỗi trang gọi staff.start với phần việc của trang. Trang trong /admin/ chỉ dành cho quản trị viên
  async function start(run) {
    let user;
    try {
      user = await api.get("/api/auth/me");
    } catch (e) {
      if (e.status === 401) location.replace(LOGIN_PAGE);
      else document.querySelector("main").textContent = e.message;
      return;
    }
    if (user.role === "CUSTOMER") { location.replace(LOGIN_PAGE); return; }
    if (location.pathname.startsWith("/admin/") && user.role !== "ADMIN") { location.replace("/staff/orders.html"); return; }
    buildShell(user);
    document.querySelector("main").hidden = false;
    try { await run(user); } catch (e) { fail(e); }
  }

  window.staff = { start, openForm, confirmAction, field, values, table, list, loadAll, actionButton, onAction, fail };
})();

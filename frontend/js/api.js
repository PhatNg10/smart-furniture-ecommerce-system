/* Gọi API của backend và quản lý phiên đăng nhập. Mọi trang đều nạp file này trước main.js */
(function () {
  "use strict";

  const SESSION_KEY = "furnoraSession";

  // Bản cũ của trang đăng nhập lưu cả mật khẩu vào trình duyệt, xóa đi nếu còn sót
  localStorage.removeItem("furnoraUser");

  function readCookie(name) {
    const row = document.cookie.split("; ").find(item => item.startsWith(name + "="));
    return row ? decodeURIComponent(row.slice(name.length + 1)) : "";
  }

  // Lỗi có thêm status (mã HTTP, 0 nếu không gọi được backend) và fieldErrors (lỗi của từng ô nhập)
  function apiError(status, message, fieldErrors) {
    return Object.assign(new Error(message), { status, fieldErrors: fieldErrors || {} });
  }

  async function request(method, url, body) {
    const headers = { Accept: "application/json" };
    const isForm = body instanceof FormData;
    if (body !== undefined && !isForm) headers["Content-Type"] = "application/json";
    if (method !== "GET") {
      // Backend gửi mã chống giả mạo trong cookie, chưa có thì gọi một yêu cầu GET để lấy
      if (!readCookie("XSRF-TOKEN")) await fetch("/api/auth/me");
      headers["X-XSRF-TOKEN"] = readCookie("XSRF-TOKEN");
    }

    let response;
    try {
      response = await fetch(url, { method, headers, body: body === undefined ? undefined : isForm ? body : JSON.stringify(body) });
    } catch (e) {
      throw apiError(0, "Không kết nối được máy chủ, hãy thử lại sau.");
    }

    const text = await response.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch (e) { /* không phải JSON */ }
    if (!response.ok) {
      throw apiError(response.status, data?.message || "Có lỗi xảy ra, hãy thử lại sau.", data?.fieldErrors);
    }
    return data;
  }

  /* Phiên thật nằm ở cookie do backend quản lý. Bản lưu ở đây chỉ để hiện tên ngay khi mở trang */
  function getSession() {
    try { return JSON.parse(localStorage.getItem(SESSION_KEY)); } catch (e) { return null; }
  }

  function saveSession(user) {
    if (user && user.role === "CUSTOMER") {
      localStorage.setItem(SESSION_KEY, JSON.stringify({
        id: user.id,
        username: user.username,
        name: user.fullName || user.username
      }));
    } else {
      localStorage.removeItem(SESSION_KEY);
    }
  }

  // Hỏi backend xem còn đăng nhập không, khác với bản đang lưu thì tải lại trang
  async function checkSession() {
    const before = localStorage.getItem(SESSION_KEY);
    let user = null;
    try {
      user = await request("GET", "/api/auth/me");
    } catch (e) {
      if (e.status !== 401) return;
    }
    // Vừa đăng nhập hoặc đăng xuất trong lúc chờ thì bỏ qua kết quả cũ
    if (localStorage.getItem(SESSION_KEY) !== before) return;
    saveSession(user);
    if (localStorage.getItem(SESSION_KEY) !== before) location.reload();
  }

  async function login(username, password) {
    const user = await request("POST", "/api/auth/login", { login: username, password });
    saveSession(user);
    return user;
  }

  async function logout() {
    try {
      await request("POST", "/api/auth/logout");
    } catch (e) {
      if (e.status !== 401) { alert(e.message); return; }
    }
    saveSession(null);
    location.href = "/index.html";
  }

  // Tới trang đăng nhập, đăng nhập xong thì quay lại đúng trang đang xem
  function goLogin() {
    location.href = "/login.html?redirect=" + encodeURIComponent(location.pathname + location.search);
  }

  function escapeHtml(value) {
    return String(value ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  window.api = {
    get: url => request("GET", url),
    post: (url, body) => request("POST", url, body),
    put: (url, body) => request("PUT", url, body),
    patch: (url, body) => request("PATCH", url, body),
    delete: url => request("DELETE", url),
    getSession, login, logout, goLogin, escapeHtml
  };

  document.addEventListener("DOMContentLoaded", () => {
    // Trang nhân viên và quản trị tự kiểm tra quyền trong staff-common.js
    if (/^\/(staff|admin)\//.test(location.pathname)) return;

    // Đã đăng nhập thì biểu tượng tài khoản dẫn tới trang hồ sơ
    const session = getSession();
    if (session) {
      document.querySelectorAll('.nav-actions a.icon-btn[href="login.html"]').forEach(link => {
        link.href = "account.html";
        link.setAttribute("aria-label", "Tài khoản của " + session.name);
        link.title = session.name;
      });
    }
    checkSession();
  });
})();

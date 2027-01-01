/* Chat tư vấn của khách. Gửi tin bằng API, nhận tin qua WebSocket */
(function () {
  "use strict";

  const STOMP_URL = "https://cdn.jsdelivr.net/npm/@stomp/stompjs@7.0.0/bundles/stomp.umd.min.js";
  const MISSED_TEXT = "Hiện chưa có nhân viên trực tuyến, hãy quay lại sau.";
  const esc = api.escapeHtml;

  let session = null;     // cuộc chat đang chờ hoặc đang diễn ra
  let item = {};          // sản phẩm hoặc gói khách muốn hỏi
  let client = null;
  let isOpen = false;
  const messages = new Map();  // mọi tin của khách theo mã, vì một tin có thể đến từ cả API và WebSocket

  const bubble = document.createElement("button");
  bubble.type = "button";
  bubble.id = "chatBubble";
  bubble.setAttribute("aria-label", "Mở chat tư vấn");
  bubble.innerHTML = '<i class="fa-solid fa-comments"></i><span id="chatBadge" hidden></span>';

  const panel = document.createElement("section");
  panel.id = "chatPanel";
  panel.setAttribute("aria-label", "Tư vấn trực tuyến");
  panel.hidden = true;
  panel.innerHTML = `<header><strong>Tư vấn trực tuyến</strong>
      <button type="button" class="chat-close" aria-label="Thu nhỏ chat"><i class="fa-solid fa-xmark"></i></button></header>
    <div class="chat-top"></div>
    <div class="chat-messages" aria-live="polite" hidden></div>
    <div class="chat-body"></div>`;
  document.body.append(bubble, panel);
  const top = panel.querySelector(".chat-top");
  const list = panel.querySelector(".chat-messages");
  const body = panel.querySelector(".chat-body");
  const badge = bubble.querySelector("#chatBadge");

  /* ----- Nội dung chat, giữ nguyên cả khi cuộc chat đã kết thúc ----- */

  function addMessages(items) {
    const before = messages.size;
    items.forEach(message => messages.set(message.id, message));
    if (messages.size === before) return;
    let lastSession = null;
    list.replaceChildren(...[...messages.values()]
      .sort((a, b) => ui.toDate(a.createdAt) - ui.toDate(b.createdAt) || a.id - b.id)
      .flatMap(message => {
        const line = document.createElement("div");
        line.className = "chat-message " + (message.sender === "CUSTOMER" ? "mine" : "theirs");
        line.textContent = message.content;
        line.title = ui.dateTime(message.createdAt);
        if (message.sessionId === lastSession) return [line];
        lastSession = message.sessionId;
        const day = document.createElement("div");
        day.className = "chat-divider";
        day.textContent = ui.dateTime(message.createdAt);
        return [day, line];
      }));
    list.hidden = false;
    panel.classList.add("has-messages");
    scrollToEnd();
  }

  function scrollToEnd() {
    list.scrollTop = list.scrollHeight;
  }

  const loadMessages = async () => addMessages(await api.get("/api/customer/chat/messages"));

  /* ----- Các màn hình ----- */

  function showStart(notice) {
    session = null;
    top.innerHTML = "";
    body.innerHTML = `<form class="chat-start">
        ${notice ? `<p class="chat-notice">${esc(notice)}</p>` : ""}
        ${item.name ? `<p class="chat-item">Hỏi về: <strong>${esc(item.name)}</strong>
          <button type="button" class="chat-drop-item" aria-label="Hỏi chung, không kèm sản phẩm"><i class="fa-solid fa-xmark"></i></button></p>` : ""}
        <label for="chatQuestion">${messages.size ? "Chat mới" : "Nội dung cần tư vấn"}</label>
        <textarea id="chatQuestion" class="form-control" rows="${messages.size ? 2 : 4}" maxlength="2000" required
          placeholder="Ví dụ: phòng khách 4 × 5 m nên chọn sofa dài bao nhiêu?"></textarea>
        <button type="submit" class="btn btn-primary-custom w-100">Gặp nhân viên tư vấn</button>
      </form>`;
    body.querySelector(".chat-drop-item")?.addEventListener("click", () => { item = {}; showStart(); });
    body.querySelector("form").addEventListener("submit", start);
    scrollToEnd();
  }

  // Phần nhập câu hỏi thu gọn lại để thấy rõ nội dung vừa chat
  function showEnded() {
    session = null;
    top.innerHTML = "";
    body.innerHTML = `<div class="chat-center"><p class="chat-notice">Cuộc chat đã kết thúc.</p>
        <button type="button" class="btn btn-outline-custom">Chat mới</button></div>`;
    body.querySelector("button").addEventListener("click", () => showStart());
    scrollToEnd();
  }

  function showWaiting() {
    top.innerHTML = "";
    body.innerHTML = `<div class="chat-center"><div class="spinner-border" role="status"></div>
        <p>Đang tìm nhân viên tư vấn. Thời gian chờ tối đa là 2 phút.</p>
        <button type="button" class="btn btn-outline-custom chat-end">Thôi chờ</button></div>`;
    body.querySelector(".chat-end").addEventListener("click", end);
    scrollToEnd();
  }

  function showConversation() {
    top.innerHTML = `<p class="chat-agent">Nhân viên: <strong>${esc(session.staffName)}</strong>
        ${session.itemName ? `<span>Đang hỏi: ${esc(session.itemName)}</span>` : ""}</p>`;
    body.innerHTML = `<form class="chat-send"><input class="form-control" maxlength="2000" autocomplete="off" placeholder="Nhập tin nhắn" aria-label="Tin nhắn" />
        <button type="submit" class="btn btn-primary-custom" aria-label="Gửi"><i class="fa-solid fa-paper-plane"></i></button></form>
      <button type="button" class="chat-end chat-end-link">Kết thúc chat</button>`;
    body.querySelector(".chat-send").addEventListener("submit", sendMessage);
    body.querySelector(".chat-end").addEventListener("click", end);
  }

  function showSession(next) {
    const changed = session?.id !== next.id || session.status !== next.status;
    session = next;
    if (!changed) return;
    if (next.status === "ACTIVE") showConversation();
    else showWaiting();
    loadMessages().catch(ui.showError);
  }

  /* ----- Thao tác ----- */

  async function start(event) {
    event.preventDefault();
    const question = body.querySelector("#chatQuestion").value.trim();
    if (!question) return;
    await ui.busy(event.target.querySelector('[type="submit"]'), async () => {
      try {
        // Phải nối xong mới gửi yêu cầu, nếu không có thể lỡ thông báo có người nhận
        await connect();
        const created = await api.post("/api/customer/chat", { question, productId: item.productId, packageId: item.packageId });
        // Không có ai trực thì backend trả lời ngay là không có người nhận
        if (created.status === "MISSED") {
          await loadMessages();
          showStart(MISSED_TEXT);
        } else {
          showSession(created);
          await refresh();
        }
      } catch (e) {
        if (e.status === 401) api.goLogin();
        else if (e.status === 409) refresh().catch(ui.showError);
        else ui.showError(e);
      }
    });
  }

  async function sendMessage(event) {
    event.preventDefault();
    const input = event.target.querySelector("input");
    const content = input.value.trim();
    if (!content) return;
    await ui.busy(event.target.querySelector("button"), async () => {
      try {
        addMessages([await api.post(`/api/customer/chat/${session.id}/messages`, { content })]);
        input.value = "";
      } catch (e) { ui.showError(e); }
    });
    input.focus();
  }

  async function end(event) {
    const waiting = session.status === "WAITING";
    await ui.busy(event.target, async () => {
      try {
        await api.post(`/api/customer/chat/${session.id}/close`);
        if (waiting) showStart();
        else showEnded();
      } catch (e) { ui.showError(e); }
    });
  }

  // Hỏi lại trạng thái thật ở backend, dùng khi mở trang và mỗi lần nối lại sau khi rớt mạng
  async function refresh() {
    const before = session;
    const current = await api.get("/api/customer/chat/current");
    if (current) {
      const same = before?.id === current.id && before.status === current.status;
      showSession(current);
      if (same && current.status === "ACTIVE") await loadMessages();
    } else if (before) {
      await loadMessages();
      if (before.status === "WAITING") showStart(MISSED_TEXT);
      else showEnded();
    }
  }

  function receive(event) {
    if (event.type === "MESSAGE") {
      addMessages([event.message]);
      if (!isOpen && event.message.sender === "STAFF") badge.hidden = false;
      return;
    }
    if (event.type === "ACCEPTED") {
      showSession(event.session);
      if (!isOpen) badge.hidden = false;
    } else if (session && event.sessionId === session.id) {
      if (event.type === "MISSED") showStart(MISSED_TEXT);
      if (event.type === "CLOSED") showEnded();
    }
  }

  let connecting = null;
  function connect() {
    connecting ??= ui.loadScript(STOMP_URL).then(() => new Promise((resolve, reject) => {
      const timer = setTimeout(() => {
        client.deactivate();
        reject(Object.assign(new Error("Không kết nối được chat, hãy thử lại sau."), { status: 0 }));
      }, 10000);
      client = new StompJs.Client({
        brokerURL: `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/ws`,
        reconnectDelay: 3000,
        onConnect: () => {
          client.subscribe("/user/queue/chat", message => receive(JSON.parse(message.body)));
          clearTimeout(timer);
          resolve();
          if (session) refresh().catch(() => {});
        }
      });
      client.activate();
    })).catch(error => { connecting = null; throw error; });
    return connecting;
  }

  /* ----- Mở và đóng khung chat ----- */

  function toggle(open) {
    isOpen = open;
    panel.hidden = !open;
    bubble.setAttribute("aria-expanded", open);
    if (open) {
      badge.hidden = true;
      scrollToEnd();
      panel.querySelector("textarea, .chat-send input")?.focus();
    }
  }

  // target gồm productId hoặc packageId, và name. Bỏ trống nếu hỏi chung
  function open(target) {
    if (!api.getSession()) { api.goLogin(); return; }
    if (target) item = target;
    if (!session) {
      showStart();
      // Lần mở đầu tiên trên trang thì lấy lại nội dung các cuộc chat trước
      if (!messages.size) loadMessages().then(() => { if (!session && messages.size && !body.querySelector("textarea").value) showStart(); }).catch(() => {});
    }
    toggle(true);
  }

  bubble.addEventListener("click", () => { if (isOpen) toggle(false); else open(); });
  panel.querySelector(".chat-close").addEventListener("click", () => toggle(false));
  document.addEventListener("click", event => {
    const button = event.target.closest(".open-chat");
    if (!button) return;
    event.preventDefault();
    open();
  });

  window.chat = { open };

  // Đang chat dở mà chuyển trang thì nối lại để không mất cuộc chat
  if (api.getSession()) {
    api.get("/api/customer/chat/current").then(current => {
      if (!current) return;
      showSession(current);
      badge.hidden = isOpen;
      connect().catch(() => {});
    }).catch(() => {});
  }
})();

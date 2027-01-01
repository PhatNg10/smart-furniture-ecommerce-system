/* Trang trực chat của nhân viên. Yêu cầu được gửi lần lượt, mỗi người có 15 giây để nhận */
staff.start(async () => {
  const esc = api.escapeHtml;
  const STOMP_URL = "https://cdn.jsdelivr.net/npm/@stomp/stompjs@7.0.0/bundles/stomp.umd.min.js";
  const box = document.getElementById("chatRoot");
  const toggle = document.getElementById("onlineBtn");
  const label = document.getElementById("onlineText");
  let wantOnline = false;   // nhân viên đã bấm bắt đầu trực, rớt mạng thì tự trực lại
  let session = null;
  let shown = new Set();
  let timer = null;

  const history = staff.chatHistory(document.getElementById("chatHistory"), {
    url: "/api/staff/chat/history", messagesUrl: id => `/api/staff/chat/${id}/messages`
  });

  function paintOnline(online) {
    label.textContent = online ? "Đang trực, chờ khách" : "Chưa trực";
    toggle.textContent = wantOnline ? "Ngừng trực" : "Bắt đầu trực";
  }

  function showIdle(notice = "") {
    clearInterval(timer);
    session = null;
    box.innerHTML = `<div class="staff-card table-empty">${notice ? `<p><strong>${esc(notice)}</strong></p>` : ""}
      ${wantOnline ? "Chưa có yêu cầu nào. Giữ trang này mở để nhận khách." : "Bấm Bắt đầu trực để nhận yêu cầu tư vấn."}</div>`;
  }

  function showRequest(request) {
    clearInterval(timer);
    session = null;
    box.innerHTML = `<div class="staff-card chat-request"><h2>${esc(request.customerName)} cần tư vấn</h2>
      ${request.itemName ? `<p>Hỏi về: <strong>${esc(request.itemName)}</strong></p>` : ""}
      <blockquote>${esc(request.question)}</blockquote>
      <p>Còn <strong class="countdown"></strong> giây để nhận.</p>
      <div class="row-actions">${staff.actionButton("accept", request.sessionId, "Nhận khách", "primary-custom")}
        ${staff.actionButton("decline", request.sessionId, "Bỏ qua")}</div></div>`;
    const count = box.querySelector(".countdown");
    const tick = () => { count.textContent = Math.max(0, Math.ceil((ui.toDate(request.expiresAt) - Date.now()) / 1000)); };
    timer = setInterval(tick, 500);
    tick();
  }

  function addMessage(message) {
    const list = box.querySelector(".chat-messages");
    if (!list || shown.has(message.id)) return;
    shown.add(message.id);
    const line = document.createElement("div");
    line.className = "chat-message " + (message.sender === "STAFF" ? "mine" : "theirs");
    line.textContent = message.content;
    line.title = ui.dateTime(message.createdAt);
    list.append(line);
    list.scrollTop = list.scrollHeight;
  }

  async function showSession(next) {
    clearInterval(timer);
    if (session?.id !== next.id) {
      session = next;
      shown = new Set();
      box.innerHTML = `<div class="staff-card staff-chat"><div class="staff-head"><h2 class="mb-0">${esc(next.customerName)}</h2>
          ${next.itemName ? `<span>Hỏi về: <strong>${esc(next.itemName)}</strong></span>` : ""}
          ${staff.actionButton("close", next.id, "Kết thúc", "outline-danger")}</div>
        <div class="chat-messages" aria-live="polite"></div>
        <form class="chat-send"><input class="form-control" maxlength="2000" autocomplete="off" placeholder="Nhập tin nhắn" aria-label="Tin nhắn" />
          <button type="submit" class="btn btn-primary-custom">Gửi</button></form></div>`;
      box.querySelector(".chat-send").addEventListener("submit", send);
      box.querySelector(".chat-send input").focus();
    }
    const messages = await api.get(`/api/staff/chat/${next.id}/messages`);
    if (session?.id === next.id) messages.forEach(addMessage);
  }

  async function send(event) {
    event.preventDefault();
    const input = event.target.querySelector("input");
    const content = input.value.trim();
    if (!content) return;
    await ui.busy(event.target.querySelector("button"), async () => {
      try {
        addMessage(await api.post(`/api/staff/chat/${session.id}/messages`, { content }));
        input.value = "";
      } catch (e) { staff.fail(e); }
    });
    input.focus();
  }

  // Hỏi lại tình trạng thật ở backend rồi vẽ theo đó
  async function refresh(notice) {
    const state = await api.get("/api/staff/chat");
    paintOnline(state.online);
    if (state.activeSession) await showSession(state.activeSession);
    else if (state.request) showRequest(state.request);
    else showIdle(notice);
  }

  function receive(event) {
    if (event.type === "MESSAGE") { if (event.sessionId === session?.id) addMessage(event.message); return; }
    if (event.type === "REQUEST") {
      // Chỉ có 15 giây để nhận nên đóng hộp xem lại chat đang che màn hình
      document.querySelector(".chat-view")?.closest("dialog").close();
      showRequest(event.request);
      return;
    }
    const notices = { CLOSED: "Cuộc chat đã kết thúc, nội dung nằm trong lịch sử bên dưới.", REQUEST_ENDED: "Yêu cầu vừa rồi đã chuyển cho người khác hoặc khách không chờ nữa." };
    refresh(notices[event.type]).catch(staff.fail);
    if (event.type === "ACCEPTED" || event.type === "CLOSED") history.show(0);
  }

  /* ----- Kết nối ----- */

  await ui.loadScript(STOMP_URL);
  const client = new StompJs.Client({
    brokerURL: `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/ws`,
    reconnectDelay: 3000,
    onConnect: async () => {
      client.subscribe("/user/queue/chat", message => receive(JSON.parse(message.body)));
      toggle.disabled = false;
      try {
        // Rớt kết nối thì backend tự cho ngừng trực, nối lại phải báo trực lại
        if (wantOnline) await api.post("/api/staff/chat/online");
        await refresh();
      } catch (e) { staff.fail(e); }
    },
    onWebSocketClose: () => { toggle.disabled = true; label.textContent = "Mất kết nối, đang nối lại"; }
  });

  toggle.addEventListener("click", () => ui.busy(toggle, async () => {
    try {
      await api.post("/api/staff/chat/" + (wantOnline ? "offline" : "online"));
      wantOnline = !wantOnline;
      await refresh();
    } catch (e) { staff.fail(e); }
  }));

  staff.onAction(box, {
    async accept(id) { await showSession(await api.post(`/api/staff/chat/${id}/accept`)); },
    async decline(id) { await api.post(`/api/staff/chat/${id}/decline`); await refresh(); },
    async close(id) { await api.post(`/api/staff/chat/${id}/close`); await refresh("Cuộc chat đã kết thúc, nội dung nằm trong lịch sử bên dưới."); }
  });

  const state = await api.get("/api/staff/chat");
  wantOnline = state.online;
  await Promise.all([refresh(), history.show(0)]);
  client.activate();
});

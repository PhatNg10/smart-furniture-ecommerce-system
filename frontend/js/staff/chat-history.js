/* Lịch sử chat, dùng chung cho trang của nhân viên và trang quản trị */
(function () {
  "use strict";

  const esc = api.escapeHtml;

  function openDetail(item, messages) {
    const facts = [
      ["Khách", item.customerName], ["Nhân viên", item.staffName], ["Hỏi về", item.itemName || "Hỏi chung"],
      ["Bắt đầu", ui.dateTime(item.createdAt)], ["Kết thúc", item.closedAt ? ui.dateTime(item.closedAt) : "Đang chat"]
    ];
    staff.openForm({
      title: "Nội dung cuộc chat",
      body: `<div class="chat-view"><dl class="facts">${facts.map(([name, value]) => `<dt>${name}</dt><dd>${esc(value)}</dd>`).join("")}</dl>
        <div class="chat-messages">${messages.map(message => `<div class="chat-message ${message.sender === "STAFF" ? "mine" : "theirs"}">${esc(message.content)}<small>${ui.dateTime(message.createdAt)}</small></div>`).join("")}</div></div>`
    });
  }

  // url trả về danh sách cuộc chat, messagesUrl trả về địa chỉ lấy tin nhắn của một cuộc.
  // Có staffOptions thì thêm ô chọn và cột nhân viên
  staff.chatHistory = function (container, { url, messagesUrl, staffOptions }) {
    container.innerHTML = `<form class="filters mb-3">
        ${staffOptions ? `<div><label class="form-label" for="staffId">Nhân viên</label><select id="staffId" name="staffId" class="form-select">${staffOptions}</select></div>` : ""}
        <div><label class="form-label" for="customer">Khách (tên, email, số điện thoại)</label><input id="customer" name="customer" type="search" class="form-control" /></div>
        <div><label class="form-label" for="fromDate">Từ ngày</label><input id="fromDate" name="fromDate" type="date" class="form-control" /></div>
        <div><label class="form-label" for="toDate">Đến ngày</label><input id="toDate" name="toDate" type="date" class="form-control" /></div>
      </form><div></div>`;
    const [form, box] = container.children;
    let items = [];

    const chats = staff.list(box, {
      load: page => api.get(url + "?" + ui.query({
        ...staff.values(form, "customer", "fromDate", "toDate", ...(staffOptions ? ["staffId"] : [])), page
      })),
      headers: ["Bắt đầu", ...(staffOptions ? ["Nhân viên"] : []), "Khách", "Hỏi về", "Kết thúc", ""],
      row: item => [ui.dateTime(item.createdAt), ...(staffOptions ? [esc(item.staffName)] : []), esc(item.customerName),
        esc(item.itemName || "Hỏi chung"), item.closedAt ? ui.dateTime(item.closedAt) : "Đang chat",
        staff.actionButton("view", item.id, "Xem nội dung")],
      emptyText: "Không có cuộc chat nào.",
      after: result => { items = result.content; }
    });

    staff.onAction(box, {
      async view(id) { openDetail(items.find(item => item.id === id), await api.get(messagesUrl(id))); }
    });

    let timer;
    form.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(() => chats.show(0), 300); });
    form.addEventListener("submit", event => event.preventDefault());
    return chats;
  };
})();

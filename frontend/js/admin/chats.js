/* Quản trị viên xem lại các cuộc chat của mọi nhân viên */
staff.start(async () => {
  const people = (await staff.loadAll("/api/admin/staff")).filter(person => person.type === "STAFF");
  const names = Object.fromEntries(people.map(person => [person.id, `${person.fullName} (${person.username})`]));
  await staff.chatHistory(document.getElementById("chatHistory"), {
    url: "/api/admin/chats",
    messagesUrl: id => `/api/admin/chats/${id}/messages`,
    staffOptions: ui.options(names, "Tất cả")
  }).show(0);
});

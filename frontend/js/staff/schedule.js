/* Lịch lắp đặt dạng Gantt: mỗi dòng là một đội, mỗi cột là một ngày. Một đội nhận một đơn mỗi ngày */
staff.start(() => {
  const esc = api.escapeHtml;
  const form = document.getElementById("scheduleFilter");
  const box = document.getElementById("scheduleGrid");
  const DAY = 86400000;
  const addDays = (iso, days) => new Date(Date.parse(iso) + days * DAY).toISOString().slice(0, 10);

  function cellHtml(slot, day) {
    if (!slot?.orderId) return `<div class="slot free">${new Date(day).getUTCDay() === 1 ? "Nghỉ" : "Trống"}</div>`;
    return `<a class="slot status-${slot.orderStatus}" href="order-detail.html?id=${slot.orderId}"
        title="${esc(`${slot.orderCode}\n${slot.receiverName}, ${slot.receiverPhone}\n${slot.address}${slot.note ? `\nLời dặn: ${slot.note}` : ""}`)}">
      <strong>${slot.estimatedArrivalAt ? ui.time(slot.estimatedArrivalAt) : ""} ${esc(slot.receiverName)}</strong>
      <span>${esc(slot.address)}</span><span>${esc(ui.statusName(slot.orderStatus))}</span></a>`;
  }

  let requestNo = 0;
  async function load() {
    const number = ++requestNo;
    const fromDate = form.elements.fromDate.value;
    if (!fromDate) return;
    const count = Number(form.elements.days.value);
    const days = Array.from({ length: count }, (_, i) => addDays(fromDate, i));
    const slots = await api.get("/api/staff/install-schedule?" + ui.query({ fromDate, toDate: days.at(-1) }));
    if (number !== requestNo) return;
    const teams = [...new Map(slots.map(slot => [slot.teamId, slot.teamName]))].sort((a, b) => a[0] - b[0]);
    const byKey = new Map(slots.map(slot => [slot.teamId + slot.workDate, slot]));
    const today = ui.isoDay();
    box.innerHTML = teams.length ? `<table class="schedule-table"><thead><tr><th>Đội</th>${days.map(day =>
      `<th class="${day === today ? "today" : ""}">${esc(ui.dayName(day))}<br />${ui.date(day).slice(0, 5)}</th>`).join("")}</tr></thead>
      <tbody>${teams.map(([id, name]) => `<tr><th>${esc(name)}</th>${days.map(day =>
        `<td class="${day === today ? "today" : ""}">${cellHtml(byKey.get(id + day), day)}</td>`).join("")}</tr>`).join("")}</tbody></table>`
      : '<p class="table-empty">Không có đội nào làm việc trong khoảng này.</p>';
    const busy = slots.filter(slot => slot.orderId).length;
    document.getElementById("scheduleCount").textContent = `${busy} đơn trong ${count} ngày`;
  }

  const reload = () => load().catch(staff.fail);
  form.elements.fromDate.value = ui.isoDay();
  form.addEventListener("change", reload);
  form.addEventListener("submit", event => event.preventDefault());
  form.querySelectorAll("[data-move]").forEach(button => button.addEventListener("click", () => {
    const step = Number(button.dataset.move);
    form.elements.fromDate.value = step ? addDays(form.elements.fromDate.value || ui.isoDay(), step * Number(form.elements.days.value)) : ui.isoDay();
    reload();
  }));
  return load();
});

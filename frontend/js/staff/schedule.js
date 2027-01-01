/* Lịch lắp đặt dạng Gantt: mỗi dòng là một đội hoặc một khu vực, mỗi cột là một ngày. Một đội nhận một đơn mỗi ngày */
staff.start(() => {
  const esc = api.escapeHtml;
  const form = document.getElementById("scheduleFilter");
  const box = document.getElementById("scheduleGrid");
  const DAY = 86400000;
  const addDays = (iso, days) => new Date(Date.parse(iso) + days * DAY).toISOString().slice(0, 10);

  const orderHtml = slot =>
    `<a class="slot status-${slot.orderStatus}" href="order-detail.html?id=${slot.orderId}"
        title="${esc(`${slot.orderCode}\n${slot.receiverName}, ${slot.receiverPhone}\n${slot.address}${slot.note ? `\nLời dặn: ${slot.note}` : ""}`)}">
      <strong>${slot.estimatedArrivalAt ? ui.time(slot.estimatedArrivalAt) : ""} ${esc(slot.receiverName)}</strong>
      <span>${esc(slot.address)}</span><span>${esc(ui.statusName(slot.orderStatus))}</span></a>`;

  function teamCell(slot, day, area) {
    if (!slot?.orderId) return `<div class="slot free">${new Date(day).getUTCDay() === 1 ? "Nghỉ" : "Trống"}</div>`;
    return area && slot.areaName !== area ? '<div class="slot free">Khu vực khác</div>' : orderHtml(slot);
  }

  // Một khu vực có thể có nhiều đơn trong ngày, mỗi đơn do một đội lắp
  const areaCell = slots => slots.map(slot => `<small class="slot-team">${esc(slot.teamName)}</small>${orderHtml(slot)}`).join("");

  let requestNo = 0;
  async function load() {
    const number = ++requestNo;
    const fromDate = form.elements.fromDate.value;
    if (!fromDate) return;
    const count = Number(form.elements.days.value);
    const days = Array.from({ length: count }, (_, i) => addDays(fromDate, i));
    const slots = await api.get("/api/staff/install-schedule?" + ui.query({ fromDate, toDate: days.at(-1) }));
    if (number !== requestNo) return;
    const orders = slots.filter(slot => slot.orderId);

    // Chỉ liệt kê các khu vực có đơn trong khoảng đang xem, kèm số đơn
    const counts = {};
    orders.forEach(slot => { counts[slot.areaName] = (counts[slot.areaName] || 0) + 1; });
    const areas = Object.keys(counts).sort((a, b) => counts[b] - counts[a] || a.localeCompare(b, "vi"));
    const area = form.elements.area.value;
    if (area && !counts[area]) counts[area] = 0;
    form.elements.area.innerHTML = ui.options(Object.fromEntries(Object.entries(counts).sort((a, b) => a[0].localeCompare(b[0], "vi"))
      .map(([name, total]) => [name, `${name} (${total} đơn)`])), "Tất cả", area);

    const today = ui.isoDay();
    const mark = day => day === today ? "today" : "";
    let rows;
    if (form.elements.view.value === "area") {
      rows = areas.filter(name => !area || name === area).map(name =>
        [name, day => areaCell(orders.filter(slot => slot.areaName === name && slot.workDate === day))]);
    } else {
      const byKey = new Map(slots.map(slot => [slot.teamId + slot.workDate, slot]));
      rows = [...new Map(slots.map(slot => [slot.teamId, slot.teamName]))].sort((a, b) => a[0] - b[0])
        .map(([id, name]) => [name, day => teamCell(byKey.get(id + day), day, area)]);
    }
    box.innerHTML = rows.length ? `<table class="schedule-table"><thead><tr><th>${form.elements.view.value === "area" ? "Khu vực" : "Đội"}</th>${days.map(day =>
      `<th class="${mark(day)}">${esc(ui.dayName(day))}<br />${ui.date(day).slice(0, 5)}</th>`).join("")}</tr></thead>
      <tbody>${rows.map(([name, cell]) => `<tr><th>${esc(name)}</th>${days.map(day => `<td class="${mark(day)}">${cell(day)}</td>`).join("")}</tr>`).join("")}</tbody></table>`
      : `<p class="table-empty">${form.elements.view.value === "area" ? "Không có đơn nào trong khoảng này." : "Không có đội nào làm việc trong khoảng này."}</p>`;
    document.getElementById("scheduleCount").textContent = `${area ? counts[area] : orders.length} đơn trong ${count} ngày`;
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

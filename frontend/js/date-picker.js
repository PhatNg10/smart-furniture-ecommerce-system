/* Ô nhập ngày kèm lịch: gõ 07/01/2027 hoặc bấm chọn trên lịch. Ngày không nhận đơn thì bị khóa */
(function () {
  "use strict";

  const WEEKDAYS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"];
  const pad = number => String(number).padStart(2, "0");

  // Đổi 7/1/2027, 07-01-27 hoặc 07012027 thành 2027-01-07. Không gõ năm thì lấy ngày gần nhất trong danh sách
  function readDate(text, dates) {
    const parts = text.trim().match(/^(\d{1,2})[\/\-. ](\d{1,2})(?:[\/\-. ](\d{4}|\d{2}))?$/) || text.trim().match(/^(\d{2})(\d{2})(\d{4})$/);
    if (!parts) return null;
    const [day, month] = [Number(parts[1]), Number(parts[2])];
    const tail = `-${pad(month)}-${pad(day)}`;
    const firstYear = Number((dates[0] || ui.isoDay()).slice(0, 4));
    const year = parts[3] ? Number(parts[3].length === 2 ? "20" + parts[3] : parts[3])
      : dates.some(iso => iso.endsWith(tail)) ? Number(dates.find(iso => iso.endsWith(tail)).slice(0, 4)) : firstYear;
    const real = new Date(Date.UTC(year, month - 1, day));
    return real.getUTCMonth() === month - 1 && real.getUTCDate() === day ? year + tail : null;
  }

  function datePicker(input, onChange) {
    let allDates = [];    // các ngày còn nhận đơn, dạng 2027-01-07
    let dates = [];       // các ngày trong đó mà xe kịp giao tới
    let earliest = "";    // ngày sớm nhất xe tới được nơi giao
    let value = null;
    let month = "";       // tháng đang mở trên lịch, dạng 2027-01

    const box = document.createElement("div");
    box.className = "date-picker";
    input.before(box);
    box.innerHTML = `<div class="input-group"><button type="button" class="btn calendar-toggle" aria-label="Mở lịch"><i class="fa-regular fa-calendar"></i></button></div>
      <div class="calendar" role="group" aria-label="Lịch chọn ngày" hidden></div>
      <p class="small mt-2 mb-0" role="status" hidden></p>`;
    const group = box.firstElementChild;
    const calendar = box.children[1];
    const hint = box.lastElementChild;
    group.prepend(input);
    Object.assign(input, { type: "text", inputMode: "numeric", autocomplete: "off", placeholder: "dd/mm/yyyy", maxLength: 10 });

    function paint() {
      const [year, number] = month.split("-").map(Number);
      const blanks = (new Date(Date.UTC(year, number - 1, 1)).getUTCDay() + 6) % 7;      // tuần bắt đầu từ thứ Hai
      const count = new Date(Date.UTC(year, number, 0)).getUTCDate();
      const days = Array.from({ length: count }, (_, i) => `${month}-${pad(i + 1)}`);
      calendar.innerHTML = `<div class="calendar-head">
          <button type="button" data-move="-1" aria-label="Tháng trước" ${!dates.length || month <= dates[0].slice(0, 7) ? "disabled" : ""}><i class="fa-solid fa-chevron-left"></i></button>
          <strong aria-live="polite">Tháng ${number}, ${year}</strong>
          <button type="button" data-move="1" aria-label="Tháng sau" ${!dates.length || month >= dates.at(-1).slice(0, 7) ? "disabled" : ""}><i class="fa-solid fa-chevron-right"></i></button></div>
        <div class="calendar-grid">${WEEKDAYS.map(name => `<span>${name}</span>`).join("")}${"<i></i>".repeat(blanks)}
          ${days.map((iso, i) => `<button type="button" data-day="${iso}" aria-label="${ui.dayName(iso)}, ${ui.date(iso)}" aria-pressed="${iso === value}"
            ${dates.includes(iso) ? "" : "disabled"}>${i + 1}</button>`).join("")}</div>`;
    }

    function open() {
      if (!calendar.hidden) return;
      month = (value || dates[0] || ui.isoDay()).slice(0, 7);
      paint();
      calendar.hidden = false;
    }
    const close = () => { calendar.hidden = true; };

    function clearError() {
      input.classList.remove("is-invalid");
      box.querySelectorAll(".field-error").forEach(line => line.remove());
    }

    function setValue(next) {
      const changed = next !== value;
      value = next;
      if (changed) onChange();
    }

    // Lý do ngày đang gõ không dùng được, rỗng nếu dùng được
    function problem() {
      const iso = readDate(input.value, dates);
      if (!input.value.trim()) return "Hãy chọn ngày lắp đặt";
      if (!iso) return "Ngày chưa đúng, hãy nhập dạng ngày/tháng/năm";
      if (dates.includes(iso)) return "";
      if (iso < earliest && iso >= (allDates[0] || "")) {
        return dates.length ? `Nơi này nhận hàng sớm nhất ngày ${ui.date(dates[0])}, hãy chọn từ ngày đó trở đi`
          : "Nơi này quá xa, chưa có ngày giao trong 60 ngày tới";
      }
      if (!dates.length || iso < dates[0] || iso > dates.at(-1)) {
        return dates.length ? `Hãy chọn ngày từ ${ui.date(dates[0])} đến ${ui.date(dates.at(-1))}` : "Hiện chưa có ngày nào nhận đơn";
      }
      return new Date(iso).getUTCDay() === 1 ? "Thứ Hai cửa hàng không giao hàng, hãy chọn ngày khác" : "Ngày này đã kín lịch, hãy chọn ngày khác";
    }

    // Khóa các ngày xe chưa tới kịp. Ngày đang chọn bị khóa thì bỏ chọn và báo lý do
    function applyDates() {
      dates = allDates.filter(iso => iso >= earliest);
      if (month && !calendar.hidden) {
        if (dates.length && month < dates[0].slice(0, 7)) month = dates[0].slice(0, 7);
        paint();
      }
      if (input.value.trim() && (value ? !dates.includes(value) : !problem())) readInput();
    }

    function readInput() {
      clearError();
      const message = problem();
      if (!message) {
        const iso = readDate(input.value, dates);
        input.value = ui.date(iso);
        setValue(iso);
        return;
      }
      setValue(null);
      if (!input.value.trim()) return;
      input.classList.add("is-invalid");
      const line = document.createElement("div");
      line.className = "field-error";
      line.textContent = message;
      group.after(line);
    }

    input.addEventListener("click", open);
    input.addEventListener("focus", open);
    input.addEventListener("change", readInput);
    input.addEventListener("input", () => {
      const iso = readDate(input.value, dates);
      // Gõ đủ một ngày hợp lệ thì lịch nhảy theo
      if (iso && dates.includes(iso) && input.value.length >= 8) { value = null; month = iso.slice(0, 7); setValue(iso); paint(); }
    });
    input.addEventListener("keydown", event => {
      if (event.key === "Enter") { event.preventDefault(); readInput(); close(); }
    });
    box.addEventListener("keydown", event => {
      if (event.key === "Escape" && !calendar.hidden) { event.stopPropagation(); close(); }
    });
    group.querySelector("button").addEventListener("click", () => { if (calendar.hidden) open(); else close(); });
    calendar.addEventListener("click", event => {
      const move = event.target.closest("[data-move]");
      const day = event.target.closest("[data-day]");
      if (move) {
        const [year, number] = month.split("-").map(Number);
        month = new Date(Date.UTC(year, number - 1 + Number(move.dataset.move), 1)).toISOString().slice(0, 7);
        paint();
      }
      if (day) {
        input.value = ui.date(day.dataset.day);
        clearError();
        setValue(day.dataset.day);
        close();
      }
    });
    // Bấm hoặc chuyển ra ngoài thì đóng lịch
    document.addEventListener("pointerdown", event => { if (!box.contains(event.target)) close(); });
    box.addEventListener("focusout", event => { if (event.relatedTarget && !box.contains(event.relatedTarget)) close(); });

    return {
      getValue: () => value,
      problem,
      setDates(next) {
        allDates = next;
        applyDates();
      },
      // Bỏ trống khi chưa có nơi giao
      setEarliest(iso, distance) {
        earliest = iso || "";
        applyDates();
        hint.hidden = !iso;
        hint.textContent = !iso ? "" : `Cách cửa hàng khoảng ${distance}, `
          + (dates.length ? `giao sớm nhất ngày ${ui.date(dates[0])}.` : "chưa có ngày giao trong 60 ngày tới.");
      }
    };
  }

  window.datePicker = datePicker;
})();

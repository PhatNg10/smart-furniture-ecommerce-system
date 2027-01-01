/* Phần dùng chung của các biểu đồ ở trang báo cáo và giám sát an toàn. Nạp sau ui.js và staff-common.js */
(function () {
  "use strict";

  const esc = api.escapeHtml;
  const byId = id => document.getElementById(id);
  // Biểu đồ có một nhóm số liệu thì dùng chung một màu, có nhiều nhóm thì lấy lần lượt trong COLORS. Chữ và đường kẻ dùng màu nhạt
  const COLOR = "#b86b4b";
  const COLORS = [COLOR, "#2a78c8", "#7a8f1f"];
  const INK = "#232621";
  const MUTED = "#71776d";
  const LINE = "#e3ded4";

  // Tải thư viện vẽ biểu đồ trước khi gọi các hàm bên dưới
  const load = () => ui.loadScript("https://cdn.jsdelivr.net/npm/echarts@5.5.1/dist/echarts.min.js");

  const charts = {};
  function chart(id) {
    if (!charts[id]) {
      charts[id] = echarts.init(byId(id), null, { renderer: "svg" });
      new ResizeObserver(() => charts[id].resize()).observe(byId(id));
    }
    return charts[id];
  }

  // Số tiền lớn viết gọn: 1,2 tỷ, 350 triệu
  function shortMoney(value) {
    const number = Number(value);
    const format = (amount, unit) => amount.toLocaleString("vi-VN", { maximumFractionDigits: 1 }) + "\u00a0" + unit;
    if (Math.abs(number) >= 1e9) return format(number / 1e9, "tỷ");
    if (Math.abs(number) >= 1e6) return format(number / 1e6, "triệu");
    return number.toLocaleString("vi-VN");
  }

  const text = { color: MUTED, fontFamily: "Manrope, sans-serif", fontSize: 12 };
  const tooltip = rows => rows.map(([label, value]) => `${esc(label)}: <strong>${esc(value)}</strong>`).join("<br />");
  const base = { textStyle: { fontFamily: "Manrope, sans-serif" }, animationDuration: 300 };
  const box = { backgroundColor: "#fff", borderColor: LINE, textStyle: { color: INK, fontSize: 13 }, confine: true };

  function setTable(id, headers, rows) {
    byId(id + "Table").innerHTML = staff.table(headers, rows);
  }

  // Không có số liệu thì báo bằng chữ thay cho khung trống
  function draw(id, isEmpty, option, onClick) {
    byId(id).closest(".staff-card").querySelector(".chart-empty").hidden = !isEmpty;
    byId(id).hidden = isEmpty;
    if (isEmpty) return;
    const instance = chart(id);
    instance.setOption({ ...base, ...option }, true);
    instance.off("click");
    if (onClick) instance.on("click", onClick);
    instance.resize();
  }

  /* ----- Gộp số liệu từng ngày ----- */

  // Xem hơn 92 ngày thì gộp theo tuần, hơn một năm thì gộp theo tháng cho đường vẽ dễ đọc
  const unitOf = rows => rows.length > 366 ? "tháng" : rows.length > 92 ? "tuần" : "ngày";

  // rows là mỗi ngày một dòng có date, fields là các cột cần cộng lại
  function groupDays(rows, fields) {
    const unit = unitOf(rows);
    const groups = [];
    let lastKey = null;
    rows.forEach((row, i) => {
      const key = unit === "tháng" ? row.date.slice(0, 7) : Math.floor(i / (unit === "tuần" ? 7 : 1));
      if (key !== lastKey) groups.push({ from: row.date, ...Object.fromEntries(fields.map(name => [name, 0])) });
      lastKey = key;
      const group = groups.at(-1);
      group.to = row.date;
      fields.forEach(name => { group[name] += Number(row[name]); });
    });
    // Ngày dạng 30/12/2026. Gộp theo tháng thì ghi tháng và năm, còn lại ghi ngày và tháng
    groups.forEach(group => {
      group.axisName = unit === "tháng" ? ui.date(group.from).slice(3) : ui.date(group.from).slice(0, 5);
      group.name = group.from === group.to ? ui.date(group.from) : `${ui.date(group.from)} đến ${ui.date(group.to)}`;
    });
    return { unit, groups };
  }

  // Trục ngang là thời gian, trục dọc là số
  const timeAxes = (groups, format) => ({
    grid: { left: 8, right: 28, top: 16, bottom: 4, containLabel: true },
    xAxis: { type: "category", boundaryGap: false, data: groups.map(group => group.axisName), axisLabel: { ...text, hideOverlap: true }, axisLine: { lineStyle: { color: LINE } }, axisTick: { show: false } },
    yAxis: { type: "value", axisLabel: { ...text, formatter: format }, splitLine: { lineStyle: { color: LINE } } }
  });
  const legend = { top: 0, left: 0, icon: "roundRect", itemWidth: 12, itemHeight: 12, textStyle: { ...text, color: INK } };

  // Cột nằm ngang, tên bên trái, số ở cuối cột
  function barOption(names, values, label, tip) {
    return {
      grid: { left: 8, right: 84, top: 8, bottom: 4, containLabel: true },
      tooltip: { ...box, trigger: "item", formatter: point => tip(point.dataIndex) },
      xAxis: { type: "value", axisLabel: { show: false }, splitLine: { show: false } },
      yAxis: { type: "category", inverse: true, data: names, axisLabel: { ...text, color: INK, width: 170, overflow: "truncate" }, axisLine: { lineStyle: { color: LINE } }, axisTick: { show: false } },
      series: [{ type: "bar", data: values, barMaxWidth: 22, itemStyle: { color: COLOR, borderRadius: [0, 4, 4, 0] },
        label: { show: true, position: "right", color: INK, fontSize: 12, formatter: point => label(point.dataIndex) } }]
    };
  }

  window.charts = { COLOR, COLORS, INK, MUTED, LINE, load, chart, draw, setTable, shortMoney, tooltip, box, text, legend, groupDays, timeAxes, barOption };
})();

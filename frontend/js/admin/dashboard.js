/* Trang báo cáo: các chỉ số chính, biểu đồ và danh sách đơn đứng sau mỗi điểm trên biểu đồ */
staff.start(async () => {
  const esc = api.escapeHtml;
  const byId = id => document.getElementById(id);
  const form = byId("reportFilter");
  // Mỗi biểu đồ chỉ có một nhóm số liệu nên dùng chung một màu, chữ và đường kẻ dùng màu nhạt
  const COLOR = "#b86b4b";
  const INK = "#232621";
  const MUTED = "#71776d";
  const LINE = "#e3ded4";
  const DAY = 86400000;

  form.elements.productType.innerHTML = ui.options(ui.TYPE_NAMES, "Tất cả");
  form.elements.channel.innerHTML = ui.options(ui.CHANNEL_NAMES, "Tất cả");
  form.elements.fromDate.value = ui.isoDay(-89);
  form.elements.toDate.value = ui.isoDay();

  await ui.loadScript("https://cdn.jsdelivr.net/npm/echarts@5.5.1/dist/echarts.min.js");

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

  /* ----- Các chỉ số chính ----- */

  function showTiles(revenue, previous, campaigns) {
    const total = rows => rows.reduce((sum, row) => sum + Number(row.revenue), 0);
    const count = rows => rows.reduce((sum, row) => sum + row.orderCount, 0);
    const average = rows => count(rows) ? total(rows) / count(rows) : 0;
    const change = (now, before) => {
      if (!before) return "Kỳ trước không có số liệu";
      const percent = Math.round((now - before) / before * 100);
      return `${percent > 0 ? "Tăng" : percent < 0 ? "Giảm" : "Không đổi"} ${percent ? Math.abs(percent) + "%" : ""} so với kỳ trước`;
    };
    const cost = campaigns.reduce((sum, row) => sum + Number(row.cost), 0);
    const income = campaigns.reduce((sum, row) => sum + Number(row.revenue), 0);
    byId("tiles").innerHTML = [
      ["Doanh thu", shortMoney(total(revenue)) + " ₫", change(total(revenue), total(previous))],
      ["Đơn hoàn tất", count(revenue).toLocaleString("vi-VN"), change(count(revenue), count(previous))],
      ["Giá trị đơn trung bình", shortMoney(average(revenue)) + " ₫", change(average(revenue), average(previous))],
      ["Chi phí quảng cáo", shortMoney(cost) + " ₫", cost ? `Mỗi đồng chi thu về ${(income / cost).toLocaleString("vi-VN", { maximumFractionDigits: 1 })} đồng` : "Chưa có chi phí"]
    ].map(([label, value, note]) => `<div class="col-6 col-xl-3"><div class="staff-card tile"><span>${label}</span><strong>${value}</strong><small>${note}</small></div></div>`).join("");
  }

  /* ----- Biểu đồ ----- */

  // Xem hơn 92 ngày thì gộp theo tuần cho đường vẽ dễ đọc
  function groupRevenue(rows) {
    const size = rows.length > 92 ? 7 : 1;
    const groups = [];
    for (let i = 0; i < rows.length; i += size) {
      const part = rows.slice(i, i + size);
      groups.push({
        from: part[0].date, to: part.at(-1).date,
        revenue: part.reduce((sum, row) => sum + Number(row.revenue), 0),
        orderCount: part.reduce((sum, row) => sum + row.orderCount, 0)
      });
    }
    return groups;
  }
  const rangeName = group => group.from === group.to ? ui.date(group.from) : `${ui.date(group.from)} đến ${ui.date(group.to)}`;

  function showRevenue(rows) {
    const groups = groupRevenue(rows);
    byId("revenueUnit").textContent = groups.length < rows.length ? "theo tuần" : "theo ngày";
    const option = {
      grid: { left: 8, right: 16, top: 16, bottom: 4, containLabel: true },
      tooltip: { ...box, trigger: "axis", axisPointer: { type: "line", lineStyle: { color: MUTED, width: 1 } },
        formatter: ([point]) => tooltip([[rangeName(groups[point.dataIndex]), ui.money(groups[point.dataIndex].revenue)], ["Số đơn", groups[point.dataIndex].orderCount]]) },
      xAxis: { type: "category", boundaryGap: false, data: groups.map(group => ui.date(group.from).slice(0, 5)), axisLabel: { ...text, hideOverlap: true }, axisLine: { lineStyle: { color: LINE } }, axisTick: { show: false } },
      yAxis: { type: "value", axisLabel: { ...text, formatter: shortMoney }, splitLine: { lineStyle: { color: LINE } } },
      series: [{ type: "line", data: groups.map(group => group.revenue), symbol: "circle", symbolSize: 8, showSymbol: groups.length < 40, triggerLineEvent: true,
        lineStyle: { width: 2, color: COLOR }, itemStyle: { color: COLOR, borderColor: "#fff", borderWidth: 2 }, areaStyle: { color: COLOR, opacity: .1 } }]
    };
    const isEmpty = !groups.some(group => group.orderCount);
    draw("revenue", isEmpty, option);
    if (!isEmpty) {
      // Bấm ở đâu trong biểu đồ cũng được, lấy ngày gần nhất theo chiều ngang
      const zr = chart("revenue").getZr();
      zr.off("click");
      zr.on("click", event => {
        const point = [event.offsetX, event.offsetY];
        if (!chart("revenue").containPixel("grid", point)) return;
        const group = groups[Math.round(chart("revenue").convertFromPixel({ seriesIndex: 0 }, point)[0])];
        if (group) showOrders(`Đơn hoàn tất ${rangeName(group)}`, { fromDate: group.from, toDate: group.to });
      });
    }
    setTable("revenue", ["Thời gian", "Số đơn", "Doanh thu"], groups.filter(group => group.orderCount).map(group => [rangeName(group), group.orderCount, ui.money(group.revenue)]));
  }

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

  function showFunnel(funnel) {
    const steps = [["Mở chat", funnel.openedChat], ["Được tư vấn", funnel.consulted], ["Đã trả trước", funnel.deposited], ["Hoàn tất đơn", funnel.completed]];
    const rate = i => i && steps[0][1] ? ` (${Math.round(steps[i][1] / steps[0][1] * 100)}%)` : "";
    draw("funnel", !funnel.openedChat, barOption(steps.map(step => step[0]), steps.map(step => step[1]), i => steps[i][1] + rate(i),
      i => tooltip([[steps[i][0], steps[i][1] + " khách"], ...(i ? [["So với bước trước", steps[i - 1][1] ? Math.round(steps[i][1] / steps[i - 1][1] * 100) + "%" : "—"]] : [])])));
    setTable("funnel", ["Bước", "Số khách"], steps);
  }

  function showCampaigns(rows) {
    const sorted = [...rows].sort((a, b) => b.revenue - a.revenue);
    const top = sorted.slice(0, 8);
    draw("campaigns", !top.length, barOption(top.map(row => row.campaignName), top.map(row => Number(row.revenue)), i => shortMoney(top[i].revenue), i => tooltip([
      [top[i].campaignName, ui.CHANNEL_NAMES[top[i].channel]], ["Doanh thu", ui.money(top[i].revenue)], ["Chi phí", ui.money(top[i].cost)],
      ["Lượt hiển thị", top[i].impressions.toLocaleString("vi-VN")], ["Lượt truy cập", top[i].visitCount.toLocaleString("vi-VN")], ["Số đơn", top[i].orderCount]])),
    point => showOrders("Đơn từ chiến dịch " + top[point.dataIndex].campaignName, { campaignId: top[point.dataIndex].campaignId }));
    setTable("campaigns", ["Chiến dịch", "Kênh", "Hiển thị", "Truy cập", "Đơn", "Chi phí", "Doanh thu"], sorted.map(row => [esc(row.campaignName), ui.CHANNEL_NAMES[row.channel],
      row.impressions.toLocaleString("vi-VN"), row.visitCount.toLocaleString("vi-VN"), row.orderCount, ui.money(row.cost), ui.money(row.revenue)]));
  }

  function showAverage(rows) {
    // Giữ thứ tự từ căn hộ nhỏ đến lớn
    const order = Object.keys(ui.APARTMENT_NAMES);
    const sorted = [...rows].sort((a, b) => order.indexOf(a.apartmentType) - order.indexOf(b.apartmentType));
    draw("average", !sorted.length, barOption(sorted.map(row => ui.APARTMENT_NAMES[row.apartmentType]), sorted.map(row => Number(row.averageValue)), i => shortMoney(sorted[i].averageValue),
      i => tooltip([[ui.APARTMENT_NAMES[sorted[i].apartmentType], ui.money(sorted[i].averageValue)], ["Số đơn", sorted[i].orderCount]])),
    point => showOrders("Đơn có gói " + ui.APARTMENT_NAMES[sorted[point.dataIndex].apartmentType], { apartmentType: sorted[point.dataIndex].apartmentType, productType: null }));
    setTable("average", ["Loại căn hộ", "Số đơn", "Giá trị trung bình"], sorted.map(row => [ui.APARTMENT_NAMES[row.apartmentType], row.orderCount, ui.money(row.averageValue)]));
  }

  function showConsulted(rows) {
    draw("consulted", !rows.length, barOption(rows.map(row => row.name), rows.map(row => row.chatCount), i => rows[i].chatCount,
      i => tooltip([[rows[i].name, rows[i].chatCount + " lượt hỏi"], ["Loại", rows[i].packageId ? "Gói căn hộ" : "Sản phẩm"]])));
    setTable("consulted", ["Sản phẩm hoặc gói", "Lượt hỏi"], rows.map(row => [esc(row.name), row.chatCount]));
  }

  let map = null;
  let points = null;
  function showMap(rows) {
    const provinces = Object.entries(rows.reduce((sum, row) => ({ ...sum, [row.provinceName]: (sum[row.provinceName] || 0) + 1 }), {})).sort((a, b) => b[1] - a[1]);
    setTable("map", ["Tỉnh, thành phố", "Số đơn"], provinces.map(([name, count]) => [esc(name), count]));
    if (!window.L) { byId("map").textContent = "Không tải được bản đồ."; return; }
    if (!map) {
      map = L.map("map").setView([10.85, 106.77], 10);
      L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 18, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(map);
    }
    points?.remove();
    points = L.featureGroup(rows.map(row => L.circleMarker([row.lat, row.lng], { radius: 6, color: "#fff", weight: 1.5, fillColor: COLOR, fillOpacity: .85 })
      .bindTooltip(esc(row.provinceName)))).addTo(map);
    if (rows.length) map.fitBounds(points.getBounds(), { padding: [20, 20], maxZoom: 12 });
  }

  /* ----- Danh sách đơn sau biểu đồ ----- */

  const filterValues = () => staff.values(form, "fromDate", "toDate", "productType", "channel");

  function showOrders(title, extra) {
    const panel = byId("drill");
    const values = { ...filterValues(), ...extra };
    panel.hidden = false;
    byId("drillTitle").textContent = title;
    const place = document.createElement("div");
    byId("drillList").replaceChildren(place);
    staff.list(place, {
      load: page => api.get("/api/admin/reports/orders?" + ui.query({ ...values, page })),
      headers: ["Mã đơn", "Khách", "Hoàn tất lúc", "Sản phẩm", "Tổng tiền"],
      row: order => [`<a class="text-link" href="../staff/order-detail.html?id=${order.id}">${esc(order.orderCode)}</a>`, esc(order.customerName),
        ui.dateTime(order.completedAt), order.items.map(item => esc(item.name)).join(", "), ui.money(order.totalAmount)],
      after: result => { byId("drillTitle").textContent = `${title}: ${result.totalElements} đơn`; }
    }).show(0);
    panel.scrollIntoView({ behavior: "smooth", block: "start" });
  }
  byId("drillClose").addEventListener("click", () => { byId("drill").hidden = true; });

  /* ----- Tải số liệu ----- */

  let requestNo = 0;
  async function load() {
    const number = ++requestNo;
    ui.clearFormErrors(form);
    const values = filterValues();
    if (!values.fromDate || !values.toDate) return;
    const get = (name, change) => api.get(`/api/admin/reports/${name}?` + ui.query({ ...values, ...change }));
    // Kỳ trước dài bằng kỳ đang xem và liền ngay trước đó
    const from = Date.parse(values.fromDate);
    const length = Date.parse(values.toDate) - from + DAY;
    const iso = time => new Date(time).toISOString().slice(0, 10);
    document.body.classList.add("loading");
    try {
      const [revenue, previous, campaigns, funnel, average, consulted, locations] = await Promise.all([
        get("revenue"), get("revenue", { fromDate: iso(from - length), toDate: iso(from - DAY) }), get("campaigns"), get("funnel"),
        get("average-order-value"), get("consulted-items"), get("customer-locations")
      ]);
      if (number !== requestNo) return;
      byId("drill").hidden = true;
      showTiles(revenue, previous, campaigns);
      showRevenue(revenue);
      showFunnel(funnel);
      showCampaigns(campaigns);
      showAverage(average);
      showConsulted(consulted);
      showMap(locations);
    } catch (e) {
      if (number !== requestNo) return;
      if (e.status === 401) staff.fail(e);
      else ui.showFormErrors(form, e);
    } finally {
      if (number === requestNo) document.body.classList.remove("loading");
    }
  }

  form.addEventListener("change", load);
  form.addEventListener("submit", event => event.preventDefault());
  form.querySelectorAll("[data-days]").forEach(button => button.addEventListener("click", () => {
    form.elements.fromDate.value = ui.isoDay(1 - Number(button.dataset.days));
    form.elements.toDate.value = ui.isoDay();
    load();
  }));
  await load();
});

/* Trang báo cáo: các chỉ số chính, biểu đồ và danh sách đơn đứng sau mỗi điểm trên biểu đồ */
staff.start(async () => {
  const esc = api.escapeHtml;
  const byId = id => document.getElementById(id);
  const form = byId("reportFilter");
  const { COLOR, COLORS, INK, MUTED, LINE, chart, draw, setTable, shortMoney, tooltip, box, text, legend, groupDays, timeAxes, barOption } = charts;
  const DAY = 86400000;

  form.elements.productType.innerHTML = ui.options(ui.TYPE_NAMES, "Tất cả");
  form.elements.channel.innerHTML = ui.options(ui.CHANNEL_NAMES, "Tất cả");
  form.elements.fromDate.value = ui.isoDay(-89);
  form.elements.toDate.value = ui.isoDay();

  await charts.load();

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

  function showRevenue(rows) {
    const { unit, groups } = groupDays(rows, ["revenue", "orderCount"]);
    byId("revenueUnit").textContent = "theo " + unit;
    const option = {
      ...timeAxes(groups, shortMoney),
      tooltip: { ...box, trigger: "axis", axisPointer: { type: "line", lineStyle: { color: MUTED, width: 1 } },
        formatter: ([point]) => tooltip([[groups[point.dataIndex].name, ui.money(groups[point.dataIndex].revenue)], ["Số đơn", groups[point.dataIndex].orderCount]]) },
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
        if (group) showOrders(`Đơn hoàn tất ${group.name}`, { fromDate: group.from, toDate: group.to });
      });
    }
    setTable("revenue", ["Thời gian", "Số đơn", "Doanh thu"], groups.filter(group => group.orderCount).map(group => [group.name, group.orderCount, ui.money(group.revenue)]));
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

  /* ----- Traffic ----- */

  const DEVICES = { MOBILE: "Điện thoại", DESKTOP: "Máy tính", TABLET: "Máy tính bảng" };
  const COUNTS = ["visitCount", "pageCount", "viewedCount", "cartCount", "checkoutCount", "purchaseCount", "orderCount", "revenue"];
  const SOURCES = { DIRECT: "Tự vào website", "www.google.com": "Tìm kiếm Google", ...ui.CHANNEL_NAMES };
  const sourceName = source => SOURCES[source] || source;
  const number = value => Number(value).toLocaleString("vi-VN");
  const percent = (part, all) => all ? (part / all * 100).toLocaleString("vi-VN", { maximumFractionDigits: 1 }) + "%" : "0%";

  let traffic = { rows: [], fromDate: "", toDate: "" };
  let picked = {};      // nguồn và thiết bị đang chọn trên biểu đồ, dùng để lọc các biểu đồ còn lại

  function sumBy(rows, key) {
    const groups = new Map();
    rows.forEach(row => {
      if (!groups.has(row[key])) groups.set(row[key], { key: row[key], ...Object.fromEntries(COUNTS.map(name => [name, 0])) });
      COUNTS.forEach(name => { groups.get(row[key])[name] += Number(row[name]); });
    });
    return [...groups.values()];
  }

  function pick(name, value) {
    picked = { ...picked, [name]: picked[name] === value ? undefined : value };
    showTraffic();
  }

  function showTraffic() {
    // Biểu đồ nguồn và thiết bị không tự lọc chính mình, để còn bấm sang mục khác
    const keep = (row, skip) => ["source", "deviceType"].every(name => name === skip || !picked[name] || row[name] === picked[name]);
    const rows = traffic.rows.filter(row => keep(row));
    const total = sumBy(rows.map(row => ({ ...row, all: 1 })), "all")[0] || Object.fromEntries(COUNTS.map(name => [name, 0]));

    byId("trafficTiles").innerHTML = [
      ["Lượt truy cập", number(total.visitCount), "Mở một tab mới tính một lượt"],
      ["Trang xem mỗi lượt", total.visitCount ? (total.pageCount / total.visitCount).toLocaleString("vi-VN", { maximumFractionDigits: 1 }) : "0", `${number(total.pageCount)} lượt xem trang`],
      ["Tỷ lệ chuyển đổi", percent(total.purchaseCount, total.visitCount), `${number(total.purchaseCount)} lượt có mua hàng`],
      ["Doanh thu từ website", shortMoney(total.revenue) + " ₫", `${number(total.orderCount)} đơn đặt trên website`]
    ].map(([label, value, note]) => `<div class="col-6 col-xl-3"><div class="staff-card tile"><span>${label}</span><strong>${value}</strong><small>${note}</small></div></div>`).join("");
    byId("trafficPicked").innerHTML = [["source", sourceName(picked.source)], ["deviceType", DEVICES[picked.deviceType]]].filter(([name]) => picked[name])
      .map(([name, label]) => `<button type="button" class="btn btn-sm btn-outline-custom" data-unpick="${name}">${esc(label)} <i class="fa-solid fa-xmark ms-1"></i></button>`).join("");

    // Nguồn ra đơn
    const sources = sumBy(traffic.rows.filter(row => keep(row, "source")), "source").sort((a, b) => b.orderCount - a.orderCount || b.visitCount - a.visitCount);
    const top = sources.slice(0, 8);
    const sourceChart = barOption(top.map(row => sourceName(row.key)), top.map(row => row.orderCount), i => `${number(top[i].orderCount)} (${percent(top[i].purchaseCount, top[i].visitCount)})`,
      i => tooltip([[sourceName(top[i].key), number(top[i].orderCount) + " đơn"], ["Lượt truy cập", number(top[i].visitCount)], ["Tỷ lệ chuyển đổi", percent(top[i].purchaseCount, top[i].visitCount)], ["Doanh thu", ui.money(top[i].revenue)]]));
    fade(sourceChart, top, "source");
    draw("sources", !top.length, sourceChart, point => pick("source", top[point.dataIndex].key));
    setTable("sources", ["Nguồn", "Lượt truy cập", "Lượt có mua", "Chuyển đổi", "Đơn", "Doanh thu"], sources.map(row => [esc(sourceName(row.key)), number(row.visitCount),
      number(row.purchaseCount), percent(row.purchaseCount, row.visitCount), number(row.orderCount), ui.money(row.revenue)]));

    // Phễu hành vi
    const SHADES = ["#b86b4b", "#c17f63", "#cb927a", "#d4a693", "#ddb9ab"];
    const steps = [["Vào website", total.visitCount], ["Xem sản phẩm", total.viewedCount], ["Thêm vào giỏ", total.cartCount], ["Bắt đầu đặt hàng", total.checkoutCount], ["Mua hàng", total.purchaseCount]];
    draw("behavior", !total.visitCount, {
      tooltip: { ...box, trigger: "item", formatter: ({ dataIndex: i }) => tooltip([[steps[i][0], number(steps[i][1]) + " lượt"], ["So với lúc vào", percent(steps[i][1], total.visitCount)],
        ...(i ? [["So với bước trước", percent(steps[i][1], steps[i - 1][1])]] : [])]) },
      series: [{ type: "funnel", sort: "none", left: 8, width: "42%", top: 8, bottom: 8, minSize: "4%", gap: 2, funnelAlign: "center",
        data: steps.map(([name, value], i) => ({ name, value, itemStyle: { color: SHADES[i], borderWidth: 0 } })),
        label: { position: "right", color: INK, fontSize: 12, formatter: ({ dataIndex: i }) => `${steps[i][0]}: ${number(steps[i][1])} (${percent(steps[i][1], total.visitCount)})` },
        labelLine: { length: 14, lineStyle: { color: LINE } } }]
    });
    setTable("behavior", ["Bước", "Số lượt", "So với lúc vào"], steps.map(([name, value]) => [name, number(value), percent(value, total.visitCount)]));

    // Thiết bị
    const byDevice = sumBy(traffic.rows.filter(row => keep(row, "deviceType")), "deviceType");
    const devices = Object.keys(DEVICES).map(key => byDevice.find(row => row.key === key)).filter(Boolean);
    const all = devices.reduce((sum, row) => sum + row.visitCount, 0);
    draw("devices", !all, {
      tooltip: { ...box, trigger: "item", formatter: ({ dataIndex: i }) => tooltip([[DEVICES[devices[i].key], number(devices[i].visitCount) + " lượt"], ["Tỷ lệ", percent(devices[i].visitCount, all)],
        ["Tỷ lệ chuyển đổi", percent(devices[i].purchaseCount, devices[i].visitCount)], ["Số đơn", number(devices[i].orderCount)]]) },
      series: [{ type: "pie", radius: ["48%", "72%"], itemStyle: { borderColor: "#fff", borderWidth: 2 },
        data: devices.map(row => ({ name: DEVICES[row.key], value: row.visitCount, itemStyle: { color: COLORS[Object.keys(DEVICES).indexOf(row.key)], opacity: !picked.deviceType || picked.deviceType === row.key ? 1 : .3 } })),
        label: { color: INK, fontSize: 12, formatter: ({ dataIndex: i }) => `${DEVICES[devices[i].key]}\n${percent(devices[i].visitCount, all)}` }, labelLine: { lineStyle: { color: LINE } } }]
    }, point => pick("deviceType", devices[point.dataIndex].key));
    setTable("devices", ["Thiết bị", "Lượt truy cập", "Tỷ lệ", "Chuyển đổi"], devices.map(row => [DEVICES[row.key], number(row.visitCount), percent(row.visitCount, all), percent(row.purchaseCount, row.visitCount)]));

    // Theo ngày, ngày không có ai vào vẫn có dòng bằng 0
    const byDate = new Map(sumBy(rows, "date").map(row => [row.key, row]));
    const days = [];
    for (let time = Date.parse(traffic.fromDate); time <= Date.parse(traffic.toDate); time += DAY) {
      const date = new Date(time).toISOString().slice(0, 10);
      days.push({ date, visitCount: byDate.get(date)?.visitCount || 0, pageCount: byDate.get(date)?.pageCount || 0 });
    }
    const { unit, groups } = groupDays(days, ["visitCount", "pageCount"]);
    byId("visitsUnit").textContent = "theo " + unit;
    const axes = timeAxes(groups, number);
    const line = (name, field, color) => ({ name, type: "line", data: groups.map(group => group[field]), symbol: "circle", symbolSize: 8, showSymbol: groups.length < 40,
      lineStyle: { width: 2, color }, itemStyle: { color, borderColor: "#fff", borderWidth: 2 } });
    draw("visits", !total.visitCount, {
      ...axes, grid: { ...axes.grid, top: 40 }, legend,
      tooltip: { ...box, trigger: "axis", axisPointer: { type: "line", lineStyle: { color: MUTED, width: 1 } },
        formatter: ([point]) => `${esc(groups[point.dataIndex].name)}<br />` + tooltip([["Lượt xem trang", number(groups[point.dataIndex].pageCount)], ["Lượt truy cập", number(groups[point.dataIndex].visitCount)]]) },
      series: [line("Lượt xem trang", "pageCount", COLORS[1]), line("Lượt truy cập", "visitCount", COLORS[0])]
    });
    setTable("visits", ["Thời gian", "Lượt truy cập", "Lượt xem trang"], groups.map(group => [group.name, number(group.visitCount), number(group.pageCount)]));
  }

  // Mục không được chọn thì vẽ mờ
  function fade(option, items, name) {
    if (!picked[name]) return;
    const [series] = option.series;
    series.data = series.data.map((value, i) => ({ value, itemStyle: { opacity: items[i].key === picked[name] ? 1 : .3 } }));
  }
  byId("trafficPicked").addEventListener("click", event => {
    const name = event.target.closest("[data-unpick]")?.dataset.unpick;
    if (name) pick(name, undefined);
  });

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
      const [revenue, previous, campaigns, funnel, average, consulted, locations, visits] = await Promise.all([
        get("revenue"), get("revenue", { fromDate: iso(from - length), toDate: iso(from - DAY) }), get("campaigns"), get("funnel"),
        get("average-order-value"), get("consulted-items"), get("customer-locations"), get("traffic")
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
      traffic = { rows: visits, fromDate: values.fromDate, toDate: values.toDate };
      picked = {};
      showTraffic();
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

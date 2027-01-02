/* Quản lý chiến dịch quảng cáo và đường link có gắn mã theo dõi */
staff.start(() => {
  const esc = api.escapeHtml;
  const box = document.getElementById("campaignList");
  let shown = [];

  const campaigns = staff.list(box, {
    load: page => api.get("/api/admin/campaigns?page=" + page),
    headers: ["Tên", "Kênh", "Thời gian", "Ngân sách", "Gói quảng cáo", "Link theo dõi"],
    row: item => [`${esc(item.name)}<small>${esc(item.utmCampaign)}</small>`, esc(ui.CHANNEL_NAMES[item.channel]),
      `${ui.date(item.startDate)}<small>đến ${ui.date(item.endDate)}</small>`, ui.money(item.budget), esc(item.packageName || "—"),
      `${staff.actionButton("copy", item.id, "Chép link")}<small class="link-text">${esc(item.trackingUrl)}</small>`],
    emptyText: "Chưa có chiến dịch nào.",
    after: result => { shown = result.content; }
  });

  staff.onAction(box, {
    async copy(id) {
      const { trackingUrl } = shown.find(item => item.id === id);
      try {
        await navigator.clipboard.writeText(trackingUrl);
        ui.toast("Đã chép link.");
      } catch (e) { ui.toast("Trình duyệt không cho chép, hãy bôi đen link để chép.", "error"); }
    }
  });

  const addButton = document.getElementById("addCampaign");
  addButton.addEventListener("click", () => ui.busy(addButton, async () => {
    try {
      const packages = await staff.loadAll("/api/admin/packages");
      staff.openForm({
        title: "Tạo chiến dịch", submitLabel: "Tạo",
        body: `<div class="row g-3">${staff.field("name", "Tên chiến dịch", { col: "col-12", attrs: 'maxlength="150"' })}
          ${staff.field("channel", "Kênh", { kind: "select", options: ui.options(ui.CHANNEL_NAMES, "Chọn kênh") })}
          ${staff.field("utmCampaign", "Mã trên đường link", { attrs: 'maxlength="100" placeholder="tet_2027"', hint: "Chữ thường không dấu, số, gạch ngang, gạch dưới" })}
          ${staff.field("packageId", "Gói được quảng cáo", { kind: "select", options: ui.options(Object.fromEntries(packages.filter(item => item.active).map(item => [item.id, item.name])), "Không riêng gói nào"), hint: "Có chọn gói thì link mở thẳng trang gói đó" })}
          ${staff.field("budget", "Ngân sách (₫)", { kind: "number", value: 0, attrs: 'min="0" step="1000"' })}
          ${staff.field("startDate", "Ngày bắt đầu", { kind: "date", value: ui.isoDay() })}${staff.field("endDate", "Ngày kết thúc", { kind: "date", value: ui.isoDay(30) })}</div>`,
        async send(form) {
          await api.post("/api/admin/campaigns", staff.values(form, "name", "channel", "utmCampaign", "packageId", "budget", "startDate", "endDate"));
          ui.toast("Đã tạo chiến dịch.");
          await campaigns.show(0);
        }
      });
    } catch (e) { staff.fail(e); }
  }));
  return campaigns.show(0);
});

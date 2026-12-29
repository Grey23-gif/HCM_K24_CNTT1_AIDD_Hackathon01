import { useEffect, useRef, useState } from "react";
import { createOrder, fetchHealth, fetchMenuItems, fetchOrders, orderAction, fetchDetail, fetchReport } from "./api/ordersApi";

const labels = { PENDING: "Chờ xác nhận", CONFIRMED: "Đã xác nhận", DELIVERED: "Đã giao", CANCELLED: "Đã huỷ" };
const money = value => `${Number(value || 0).toLocaleString("vi-VN")} VND`;
const nextDay = today => { const date = new Date(`${today}T00:00:00Z`); date.setUTCDate(date.getUTCDate() + 1); return date.toISOString().slice(0, 10); };

export default function App() {
  const [today, setToday] = useState("");
  const [menu, setMenu] = useState([]);
  const [orders, setOrders] = useState([]);
  const [filters, setFilters] = useState({ status: "", date: "" });
  const [form, setForm] = useState({ menuItemId: "", companyName: "", deliveryDate: "", quantity: "5" });
  const [banner, setBanner] = useState(null);
  const [busy, setBusy] = useState(false);
  const [editor, setEditor] = useState(null);
  const [detail, setDetail] = useState(null);
  const [reportDate, setReportDate] = useState("");
  const [report, setReport] = useState(null);
  const listRequest = useRef(0);
  const error = err => setBanner({ type: "err", text: err.message });

  async function refresh(selected = filters) {
    const request = ++listRequest.current;
    const data = await fetchOrders(selected);
    if (request === listRequest.current) setOrders(data.orders);
  }
  useEffect(() => {
    Promise.all([fetchHealth(), fetchMenuItems()]).then(([health, data]) => {
      setToday(health.today); setMenu(data.menuItems); setReportDate(health.today);
      setForm(current => ({ ...current, menuItemId: String(data.menuItems[0]?.id || ""), deliveryDate: nextDay(health.today) }));
    }).catch(error);
  }, []);
  useEffect(() => { refresh(filters).catch(error); }, [filters.status, filters.date]);

  async function create(event) {
    event.preventDefault(); setBusy(true); setBanner(null);
    try {
      const data = await createOrder({ ...form, menuItemId: Number(form.menuItemId), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.order.id}` });
      setForm(current => ({ ...current, companyName: "" })); await refresh();
    } catch (err) { error(err); } finally { setBusy(false); }
  }
  async function action(id, name, payload) {
    setBusy(true); setBanner(null);
    try {
      const data = await orderAction(id, name, payload);
      setBanner({ type: "ok", text: `Đã cập nhật đơn #${id}${data.fee !== undefined ? ` · Phí tăng: ${money(data.fee)}` : ""}` });
      setEditor(null); await refresh();
      if (detail?.order.id === id) setDetail(await fetchDetail(id));
      if (report) setReport(await fetchReport(report.date));
    } catch (err) { error(err); } finally { setBusy(false); }
  }
  async function showDetail(id) {
    setBusy(true); try { setDetail(await fetchDetail(id)); } catch (err) { error(err); } finally { setBusy(false); }
  }
  async function showReport(event) {
    event.preventDefault(); setBusy(true); setReport(null);
    try { setReport(await fetchReport(reportDate)); } catch (err) { error(err); } finally { setBusy(false); }
  }

  return <main>
    <h1>CateringBox</h1>
    <p className="meta">Quản lý suất ăn công ty · Ngày hệ thống: {today || "Đang tải…"}</p>
    {banner && <div role="status" className={`banner ${banner.type}`}>{banner.text}</div>}
    <section className="card"><h2>Tạo đơn suất ăn</h2>
      <form className="form-grid" onSubmit={create}>
        <label>Món ăn<select required value={form.menuItemId} onChange={e => setForm({ ...form, menuItemId: e.target.value })}>
          <option value="">Chọn món</option>{menu.map(item => <option key={item.id} value={item.id}>{item.name} · {money(item.unitPrice)} · {item.dailyLimit} suất/ngày</option>)}
        </select></label>
        <label>Công ty<input required maxLength={100} value={form.companyName} onChange={e => setForm({ ...form, companyName: e.target.value })} /></label>
        <label>Ngày giao<input required type="date" min={today ? nextDay(today) : undefined} value={form.deliveryDate} onChange={e => setForm({ ...form, deliveryDate: e.target.value })} /></label>
        <label>Số suất<input required type="number" min="5" step="1" value={form.quantity} onChange={e => setForm({ ...form, quantity: e.target.value })} /></label>
        <button disabled={busy || !today}>Tạo đơn</button>
      </form>
    </section>
    <section className="card"><h2>Danh sách đơn</h2><div className="filter-row">
      <label>Trạng thái<select value={filters.status} onChange={e => setFilters({ ...filters, status: e.target.value })}><option value="">Tất cả</option>{Object.entries(labels).map(([key, value]) => <option key={key} value={key}>{value}</option>)}</select></label>
      <label>Ngày giao<input type="date" value={filters.date} onChange={e => setFilters({ ...filters, date: e.target.value })} /></label>
      <button disabled={busy} onClick={() => setFilters({ status: "", date: "" })}>Xoá bộ lọc</button>
      <button disabled={busy} onClick={() => refresh().catch(error)}>Tải lại</button>
    </div>
    <div className="table-scroll"><table><thead><tr><th>ID</th><th>Món / Công ty</th><th>Ngày giao</th><th>Số suất</th><th>Tạm tính</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
    <tbody>{orders.map(order => <tr key={order.id}>
      <td>#{order.id}</td><td>{order.menuItem?.name}<br /><small>{order.companyName}</small></td><td>{order.deliveryDate}</td><td>{order.quantity}</td><td>{money(order.baseAmount + order.addedAmount)}</td><td>{labels[order.status]}</td>
      <td><div className="actions">
        <button disabled={busy} onClick={() => showDetail(order.id)}>Chi tiết / Lịch sử</button>
        {order.status === "PENDING" && order.deliveryDate >= today && <button disabled={busy || !today} onClick={() => action(order.id, "confirm")}>Xác nhận</button>}
        {["PENDING", "CONFIRMED"].includes(order.status) && today && order.deliveryDate > nextDay(today) && order.modifyCount < 2 && <button disabled={busy} onClick={() => setEditor({ order, action: "quantity", value: String(order.quantity + 1) })}>Tăng suất</button>}
        {order.status === "CONFIRMED" && order.deliveryDate === today && <button disabled={busy} onClick={() => setEditor({ order, action: "deliver", value: "0" })}>Giao đơn</button>}
      </div></td></tr>)}</tbody></table>{!orders.length && <p>Không có đơn phù hợp.</p>}</div>
    <p className="meta">Đơn giao ngày mai đã qua giờ chốt bếp, không được tăng suất.</p>
    </section>
    {editor && <section className="card"><h2>{editor.action === "quantity" ? "Tăng suất" : "Giao đơn"} #{editor.order.id}</h2>
      <form className="filter-row" onSubmit={e => { e.preventDefault(); action(editor.order.id, editor.action, editor.action === "quantity" ? { newQuantity: Number(editor.value) } : { lateMinutes: editor.value === "" ? 0 : Number(editor.value) }); }}>
        <label>{editor.action === "quantity" ? `Số suất mới (hiện tại ${editor.order.quantity}, đã tăng ${editor.order.modifyCount}/2 lần)` : "Số phút giao trễ"}
          <input required={editor.action === "quantity"} type="number" step="1" min={editor.action === "quantity" ? editor.order.quantity + 1 : 0} max={editor.action === "quantity" ? editor.order.quantity + 30 : undefined} value={editor.value} onChange={e => setEditor({ ...editor, value: e.target.value })} />
        </label><button disabled={busy}>Lưu</button><button type="button" disabled={busy} onClick={() => setEditor(null)}>Huỷ</button>
      </form>
    </section>}
    {detail && <section className="card"><h2>Chi tiết đơn #{detail.order.id}</h2>
      <p>{detail.order.companyName} · {labels[detail.order.status]} · {detail.order.quantity} suất · Đã tăng {detail.order.modifyCount}/2 lần</p>
      <p>Tiền gốc: {money(detail.order.baseAmount)} · Tăng suất: {money(detail.order.addedAmount)}</p>
      {detail.order.status === "DELIVERED" && <p>Trễ: {detail.order.lateMinutes} phút · Phí dịch vụ: {money(detail.order.serviceFee)} · VAT: {money(detail.order.vatAmount)} · Tổng: <strong>{money(detail.order.totalAmount)}</strong> · Ngày giao thực tế: {detail.order.deliveredDate}</p>}
      <h3>Lịch sử tăng suất</h3><div className="table-scroll"><table><thead><tr><th>Ngày</th><th>Suất cũ</th><th>Suất mới</th><th>Thêm</th><th>Phí</th></tr></thead><tbody>{detail.history.map(log => <tr key={log.id}><td>{log.createdAt}</td><td>{log.oldQuantity}</td><td>{log.newQuantity}</td><td>{log.addedBoxes}</td><td>{money(log.fee)}</td></tr>)}</tbody></table></div>
      {!detail.history.length && <p>Chưa có lịch sử ghi nhận. Những lần tăng trước khi cài chức năng không có bản ghi chi tiết.</p>}
      <button onClick={() => setDetail(null)}>Đóng chi tiết</button>
    </section>}
    <section className="card"><h2>Báo cáo theo ngày giao</h2><form className="filter-row" onSubmit={showReport}><label>Ngày giao<input required type="date" value={reportDate} onChange={e => { setReportDate(e.target.value); setReport(null); }} /></label><button disabled={busy}>Xem báo cáo</button></form>
    {report && <div className="report-grid"><p>Ngày: <strong>{report.date}</strong></p><p>Đã giao: <strong>{report.orderCount} đơn</strong></p><p>Số suất: <strong>{report.totalQuantity}</strong></p><p>Lấp đầy: <strong>{report.occupancyPercent}%</strong> / {report.capacity} suất</p><p>Doanh thu: <strong>{money(report.revenue)}</strong></p></div>}
    </section>
  </main>;
}

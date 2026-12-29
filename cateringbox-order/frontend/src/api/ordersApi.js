async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchMenuItems() {
  return parseResponse(await fetch("/api/menu-items"));
}

export async function fetchOrders({ status = "", date = "" } = {}) {
  const params = new URLSearchParams();
  if (date) params.set("date", date);
  if (status) params.set("status", status);
  const query = params.toString();
  return parseResponse(await fetch(`/api/orders${query ? `?${query}` : ""}`));
}

export async function createOrder(payload) {
  return parseResponse(
    await fetch("/api/orders", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export async function orderAction(id, action, payload) {
  return parseResponse(await fetch(`/api/orders/${id}/${action}`, {
    method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload || {})
  }));
}
export async function fetchDetail(id) { return parseResponse(await fetch(`/api/orders/${id}`)); }
export async function fetchReport(date) { return parseResponse(await fetch(`/api/reports?${new URLSearchParams({ date })}`)); }

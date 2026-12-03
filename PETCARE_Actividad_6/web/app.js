let selectedService = "Consulta veterinaria";
const $ = (id) => document.getElementById(id);
const money = (n) => "$" + Number(n).toLocaleString("es-CO");

document.querySelectorAll("[data-view]").forEach(button => {
  button.addEventListener("click", () => showView(button.dataset.view));
});
document.querySelectorAll("[data-service]").forEach(button => {
  button.addEventListener("click", () => {
    selectedService = button.dataset.service;
    document.querySelectorAll("[data-service]").forEach(b => b.classList.toggle("active", b === button));
    loadProviders();
  });
});
$("searchButton").addEventListener("click", loadProviders);
$("refreshRequests").addEventListener("click", loadMyRequests);
$("requestForm").addEventListener("submit", createRequest);

function showView(view) {
  $("ownerView").classList.toggle("hidden", view !== "owner");
  $("providerView").classList.toggle("hidden", view !== "provider");
  $("adminView").classList.toggle("hidden", view !== "admin");
  if (view === "owner") { loadProviders(); loadMyRequests(); }
  if (view === "provider") loadProviderRequests();
  if (view === "admin") loadAdminProviders();
}
async function loadProviders() {
  const params = new URLSearchParams({type:selectedService, q:$("searchText").value});
  const data = await fetch("/api/providers?" + params).then(r => r.json());
  $("providers").innerHTML = data.length ? data.map(p => `
    <article class="card">
      <h3>${p.name}</h3><p class="muted">${p.serviceType} · ${p.location}</p>
      <p class="price">Desde ${money(p.price)}</p>
      <p class="muted">${p.schedule} · ${p.rating ? "★ " + p.rating : "Sin valoración"}</p>
      <button class="primary choose-provider" data-id="${p.id}">Solicitar este servicio</button>
    </article>`).join("") : "<p>No hay proveedores activos para esta búsqueda.</p>";
  $("providerId").innerHTML = data.map(p => `<option value="${p.id}">${p.name} · ${money(p.price)}</option>`).join("");
  document.querySelectorAll(".choose-provider").forEach(b => b.addEventListener("click", () => {
    $("providerId").value = b.dataset.id;
    $("petName").focus();
    $("requestForm").scrollIntoView({behavior:"smooth"});
  }));
}
async function createRequest(event) {
  event.preventDefault();
  const body = new URLSearchParams({
    owner:$("ownerName").value, petName:$("petName").value,
    providerId:$("providerId").value, date:$("date").value,
    timeSlot:$("timeSlot").value
  });
  const response = await fetch("/api/requests", {method:"POST",body});
  const data = await response.json();
  $("requestMessage").textContent = response.ok
    ? `Solicitud #${data.id} registrada. Estado: Pendiente.`
    : data.error;
  if (response.ok) { $("requestForm").reset(); loadMyRequests(); }
}
async function loadMyRequests() {
  const owner = encodeURIComponent($("ownerName").value);
  const data = await fetch("/api/requests?owner=" + owner).then(r => r.json());
  $("myRequests").innerHTML = data.length ? data.map(requestCard).join("") : "<p class='muted'>Todavía no tienes solicitudes.</p>";
}
function requestCard(r, actions=false) {
  const status = r.status.toLowerCase();
  return `<article class="request">
    <b>#${r.id} · ${r.providerName}</b>
    <p class="muted">${r.serviceType} para ${r.petName} · ${r.date} · ${r.timeSlot}</p>
    <span class="status ${status}">${statusLabel(r.status)}</span>
    ${actions && r.status === "PENDING" ? `<div class="actions">
      <button class="primary" data-request="${r.id}" data-status="ACCEPTED">Aceptar</button>
      <button data-request="${r.id}" data-status="REJECTED">Rechazar</button>
    </div>` : ""}
  </article>`;
}
function statusLabel(s) {
  return ({PENDING:"Pendiente",ACCEPTED:"Aceptada",REJECTED:"Rechazada",CANCELLED:"Cancelada"})[s] || s;
}
async function loadProviderRequests() {
  const data = await fetch("/api/admin/requests").then(r => r.json());
  $("providerRequests").innerHTML = data.length ? data.map(r => requestCard(r,true)).join("") : "<p>No hay solicitudes recibidas.</p>";
  document.querySelectorAll("[data-request]").forEach(b => b.addEventListener("click", async () => {
    const body = new URLSearchParams({status:b.dataset.status});
    await fetch(`/api/requests/${b.dataset.request}/status`,{method:"POST",body});
    loadProviderRequests();
  }));
}
async function loadAdminProviders() {
  const data = await fetch("/api/admin/providers").then(r => r.json());
  $("adminProviders").innerHTML = data.map(p => `<article class="request">
    <b>${p.name}</b><p class="muted">${p.serviceType} · ${p.location}</p>
    <span class="status">${p.status}</span><div class="actions">
    ${p.status !== "ACTIVE" ? `<button class="primary" data-provider="${p.id}" data-action="approve">Aprobar</button>` : ""}
    ${p.status === "ACTIVE" ? `<button data-provider="${p.id}" data-action="suspend">Suspender</button>` : ""}
    ${p.status === "SUSPENDED" ? `<button class="primary" data-provider="${p.id}" data-action="reactivate">Reactivar</button>` : ""}
    </div></article>`).join("");
  document.querySelectorAll("[data-provider]").forEach(b => b.addEventListener("click", async () => {
    const body = new URLSearchParams({action:b.dataset.action});
    await fetch(`/api/providers/${b.dataset.provider}/action`,{method:"POST",body});
    loadAdminProviders();
  }));
}
$("date").min = new Date().toISOString().slice(0,10);
loadProviders();
loadMyRequests();

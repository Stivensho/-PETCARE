const $ = (id) => document.getElementById(id);
const money = (n) => "$" + Number(n).toLocaleString("es-CO");
// Evita que un texto escrito por el usuario se interprete como HTML.
const safe = (t) => String(t).replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const initials = (name) => name.split(" ").filter(Boolean).map(w => w[0]).join("").slice(0, 2).toUpperCase();

const ICONS = {
  pet:'<circle cx="7" cy="8" r="2"/><circle cx="17" cy="8" r="2"/><circle cx="4.5" cy="13" r="2"/><circle cx="19.5" cy="13" r="2"/><path d="M8 18c0-3 1.8-5 4-5s4 2 4 5c0 2-1.5 3-4 3s-4-1-4-3Z"/>',
  plus:'<path d="M12 8v8M8 12h8"/><rect x="3" y="3" width="18" height="18" rx="4"/>',
  spark:'<path d="m12 3 1.4 4.4L18 9l-4.6 1.6L12 15l-1.4-4.4L6 9l4.6-1.6L12 3Z"/>',
  route:'<circle cx="6" cy="18" r="3"/><circle cx="18" cy="6" r="3"/><path d="M8.5 16.5c2-1 1-4 3.5-4.5 2.8-.6 2.4-3.7 3.8-4.5"/>',
  arrow:'<path d="m9 18 6-6-6-6"/>',
  check:'<path d="m5 12 4 4L19 6"/>',
  calendar:'<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4M16 3v4M3 10h18"/>',
  pin:'<path d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z"/><circle cx="12" cy="10" r="2.5"/>'
};
document.querySelectorAll("[data-icon]").forEach(el => {
  el.innerHTML = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONS[el.dataset.icon]}</svg>`;
});

const SLOTS = ["08:00 - 10:00", "10:00 - 12:00", "13:00 - 15:00", "15:00 - 17:00"];
let ownerName = "";
let selectedService = "Consulta veterinaria";
let selectedProvider = null;
let selectedSlot = SLOTS[0];
let requestTab = "all";
let providers = [];

async function api(url, options) {
  const response = await fetch(url, options);
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || "Ocurrió un error.");
  return data;
}
const post = (url, values) => api(url, {method:"POST", body:new URLSearchParams(values)});

function showView(view) {
  if ((view === "detail" || view === "request") && !selectedProvider) view = "home";
  document.querySelectorAll(".view").forEach(v => v.classList.toggle("hidden", v.id !== view + "View"));
  document.querySelectorAll("nav [data-view]").forEach(b => b.classList.toggle("active", b.dataset.view === view));
  window.scrollTo(0, 0);
  const loaders = {providers:loadProviders, detail:renderDetail, request:renderRequest, requests:loadMyRequests, provider:loadProviderRequests, admin:loadAdmin};
  if (loaders[view]) Promise.resolve(loaders[view]()).catch(error => alert(error.message));
}

function setOwner(name) {
  ownerName = name.trim();
  $("userLabel").textContent = ownerName || "Invitado";
  $("avatar").textContent = ownerName ? initials(ownerName) : "PC";
  $("hello").textContent = "HOLA, " + ownerName.toUpperCase();
  $("question").textContent = ownerName + ", ¿qué necesita tu mascota hoy?";
  $("nameForm").classList.toggle("hidden", !!ownerName);
  $("greeting").classList.toggle("hidden", !ownerName);
  try { localStorage.setItem("petcare-owner", ownerName); } catch (e) {}
}

async function loadProviders() {
  $("serviceLabel").textContent = selectedService.toUpperCase();
  const data = await api("/api/providers?" + new URLSearchParams({type:selectedService, q:$("searchText").value}));
  const max = Number($("maxPrice").value.replace(/\D/g, "")) || Infinity;
  const zone = $("zone").value;
  providers = data.filter(p => p.price <= max && (!zone || p.location === zone));
  providers.sort($("order").value === "price" ? (a, b) => a.price - b.price : (a, b) => b.rating - a.rating);
  $("resultCount").textContent = providers.length === 1 ? "1 proveedor encontrado" : `${providers.length} proveedores encontrados`;
  $("providers").innerHTML = providers.length ? providers.map(p => `
    <article class="card provider-card">
      <div class="logo">${safe(initials(p.name))}</div>
      <div>
        <h3>${safe(p.name)}</h3>
        <p class="muted">${safe(p.location)} · <span class="rating">${p.rating ? "★ " + p.rating : "Sin valoración"}</span></p>
        <div class="facts"><span><small>DESDE</small><b>${money(p.price)}</b></span><span><small>HORARIO</small><b>${safe(p.schedule)}</b></span></div>
      </div>
      <button class="btn" data-id="${p.id}">Ver perfil ›</button>
    </article>`).join("") : `<div class="card"><h3>No encontramos proveedores con estos criterios</h3><p class="muted">Prueba quitando algunos filtros.</p></div>`;
}

function renderDetail() {
  const p = selectedProvider;
  $("detail").innerHTML = `
    <div class="card profile">
      <div class="logo">${safe(initials(p.name))}</div>
      <div><span class="status">✓ Proveedor aprobado</span><h1>${safe(p.name)}</h1><p class="muted">${safe(p.location)}</p><span class="rating">${p.rating ? "★ " + p.rating : "Sin valoración"}</span></div>
      <div><small class="muted">${safe(p.serviceType)} desde</small><p class="price">${money(p.price)}</p><button class="btn primary" data-view="request">Solicitar servicio</button></div>
    </div>
    <div class="card"><h2>Horarios de atención</h2><p class="muted">${safe(p.schedule)}</p></div>`;
}

function renderRequest() {
  $("requestOwner").value = ownerName;
  $("requestMessage").textContent = "";
  $("slots").innerHTML = SLOTS.map(s => `<button type="button" data-slot="${s}" class="${s === selectedSlot ? "selected" : ""}">${s}</button>`).join("");
  renderSummary();
}
function renderSummary() {
  const p = selectedProvider;
  const item = (label, value) => `<div class="summary-item"><small>${label}</small><b>${safe(value)}</b></div>`;
  $("summary").innerHTML = `<h3>${safe(p.name)}</h3><p class="muted">${safe(p.location)}</p>`
    + item("SERVICIO", p.serviceType)
    + item("FECHA Y HORA", ($("date").value || "Elige una fecha") + " · " + selectedSlot)
    + item("VALOR DE REFERENCIA", money(p.price));
}

async function createRequest(event) {
  event.preventDefault();
  try {
    const r = await post("/api/requests", {owner:$("requestOwner").value, petName:$("petName").value, providerId:selectedProvider.id, date:$("date").value, timeSlot:selectedSlot});
    setOwner(r.owner);
    $("receiptText").textContent = `La enviamos a ${r.providerName}.`;
    $("receipt").innerHTML = requestCard(r);
    $("requestForm").reset();
    showView("receipt");
  } catch (error) {
    $("requestMessage").textContent = error.message;
  }
}

function statusLabel(s) {
  return ({PENDING:"Pendiente", ACCEPTED:"Aceptada", REJECTED:"Rechazada", CANCELLED:"Cancelada"})[s] || s;
}
function requestCard(r, buttons = "") {
  return `<article class="card item">
    <div><span class="status ${r.status.toLowerCase()}">${statusLabel(r.status)}</span>
      <h3>#${r.id} · ${safe(r.serviceType)}</h3>
      <p class="muted">${safe(r.providerName)} · ${safe(r.petName)} · ${safe(r.owner)}</p>
      <p class="muted">${safe(r.date)} · ${safe(r.timeSlot)}</p></div>
    <div class="actions">${buttons}</div>
  </article>`;
}
const statusButton = (r, status, text, style) => `<button class="btn ${style}" data-request="${r.id}" data-status="${status}">${text}</button>`;
const empty = (text) => `<div class="card muted">${text}</div>`;

async function loadMyRequests() {
  if (!ownerName) { $("myRequests").innerHTML = empty("Escribe tu nombre en Inicio para ver tus solicitudes."); return; }
  let data = await api("/api/requests?owner=" + encodeURIComponent(ownerName));
  if (requestTab !== "all") data = data.filter(r => (r.status === "PENDING" || r.status === "ACCEPTED") === (requestTab === "active"));
  $("myRequests").innerHTML = data.length ? data.map(r => requestCard(r, r.status === "PENDING" ? statusButton(r, "CANCELLED", "Cancelar solicitud", "") : "")).join("") : empty("No hay solicitudes en esta pestaña.");
}
async function loadProviderRequests() {
  const data = await api("/api/admin/requests");
  $("providerRequests").innerHTML = data.length ? data.map(r => requestCard(r, r.status === "PENDING" ? statusButton(r, "ACCEPTED", "Aceptar", "primary") + statusButton(r, "REJECTED", "Rechazar", "danger") : "")).join("") : empty("No hay solicitudes recibidas.");
}
async function loadAdmin() {
  const data = await api("/api/admin/providers");
  const count = (s) => data.filter(p => p.status === s).length;
  $("adminStats").innerHTML = [["TOTAL PROVEEDORES", data.length], ["PENDIENTES", count("PENDING")], ["ACTIVOS", count("ACTIVE")], ["SUSPENDIDOS", count("SUSPENDED")]]
    .map(([label, n]) => `<div class="card"><small>${label}</small><b>${n}</b></div>`).join("");
  const options = {PENDING:["approve", "Aprobar", "Pendiente", "primary"], ACTIVE:["suspend", "Suspender", "Activo", ""], SUSPENDED:["reactivate", "Reactivar", "Suspendido", "primary"]};
  $("adminProviders").innerHTML = data.map(p => {
    const [action, text, label, style] = options[p.status];
    return `<div class="admin-row"><div class="logo">${safe(initials(p.name))}</div><div><b>${safe(p.name)}</b><br><small class="muted">${safe(p.serviceType)} · ${safe(p.location)}</small></div>
      <div><span class="status ${p.status.toLowerCase()}">${label}</span></div><button class="btn ${style}" data-provider="${p.id}" data-action="${action}">${text}</button></div>`;
  }).join("");
}

// Un solo manejador para todos los botones, incluidos los creados dinámicamente.
document.addEventListener("click", async (event) => {
  const button = event.target.closest("button");
  if (!button) return;
  const d = button.dataset;
  try {
    if (d.view) showView(d.view);
    else if (d.service) { selectedService = d.service; $("searchText").value = $("maxPrice").value = $("zone").value = ""; showView("providers"); }
    else if (d.id) { selectedProvider = providers.find(p => p.id === Number(d.id)); showView("detail"); }
    else if (d.slot) { selectedSlot = d.slot; document.querySelectorAll("[data-slot]").forEach(b => b.classList.toggle("selected", b === button)); renderSummary(); }
    else if (d.tab) { requestTab = d.tab; document.querySelectorAll("[data-tab]").forEach(b => b.classList.toggle("active", b === button)); await loadMyRequests(); }
    else if (d.request) { await post(`/api/requests/${d.request}/status`, {status:d.status}); await (d.status === "CANCELLED" ? loadMyRequests() : loadProviderRequests()); }
    else if (d.provider) { await post(`/api/providers/${d.provider}/action`, {action:d.action}); await loadAdmin(); }
  } catch (error) { alert(error.message); }
});

$("ownerForm").addEventListener("submit", e => { e.preventDefault(); setOwner($("ownerName").value); });
$("changeName").addEventListener("click", () => { $("ownerName").value = ownerName; setOwner(""); });
$("requestForm").addEventListener("submit", createRequest);
$("date").addEventListener("change", renderSummary);
["searchText", "maxPrice", "zone", "order"].forEach(id => $(id).addEventListener("input", () => loadProviders().catch(e => alert(e.message))));
$("clearFilters").addEventListener("click", () => { $("maxPrice").value = $("zone").value = $("searchText").value = ""; loadProviders(); });

const now = new Date();
$("date").min = new Date(now - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
let storedName = "";
try { storedName = localStorage.getItem("petcare-owner") || ""; } catch (e) {}
setOwner(storedName);
showView("home");

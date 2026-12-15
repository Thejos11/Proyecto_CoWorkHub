/* CoWorkHub frontend: JavaScript puro, consume la API REST con JWT. */
(function () {
    "use strict";

    const TOKEN_KEY = "coworkhub.token";
    const ACTIVE_STATUSES = ["PENDING", "CONFIRMED"];

    const state = {
        token: localStorage.getItem(TOKEN_KEY),
        user: null,
        locations: [],
        rooms: [],
        equipments: [],
        services: [],
        plans: [],
        members: [],
        bookings: [],
        activeCatalog: "locations",
        activeView: "dashboard"
    };

    const $ = (id) => document.getElementById(id);

    // ------------------------------------------------------------- utils

    function esc(value) {
        return String(value ?? "")
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll('"', "&quot;")
            .replaceAll("'", "&#39;");
    }

    const money = (value) => new Intl.NumberFormat("es-CO", {
        style: "currency",
        currency: "COP",
        maximumFractionDigits: 0
    }).format(Number(value ?? 0));

    const number = (value) => new Intl.NumberFormat("es-CO", { maximumFractionDigits: 2 }).format(Number(value ?? 0));

    const dateTime = (value) => value
        ? new Intl.DateTimeFormat("es-CO", { dateStyle: "short", timeStyle: "short" })
            .format(new Date(value))
        : "—";

    const pad = (n) => String(n).padStart(2, "0");

    function toLocalInput(date) {
        return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
    }

    function todayInput() {
        const now = new Date();
        return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
    }

    function currentMonthInput() {
        const now = new Date();
        return `${now.getFullYear()}-${pad(now.getMonth() + 1)}`;
    }

    function toast(message, type = "success") {
        const element = $("toast");
        element.textContent = message;
        element.className = `toast ${type}`;
        element.classList.remove("hidden");
        clearTimeout(toast.timer);
        toast.timer = setTimeout(() => element.classList.add("hidden"), 4200);
    }

    async function api(path, options = {}) {
        const headers = { ...(options.body ? { "Content-Type": "application/json" } : {}) };
        if (state.token) {
            headers.Authorization = `Bearer ${state.token}`;
        }
        const response = await fetch(path, { ...options, headers: { ...headers, ...(options.headers || {}) } });
        if (response.status === 401) {
            logout(false);
            throw new Error("La sesión venció. Inicia sesión de nuevo.");
        }
        const text = await response.text();
        let data = null;
        if (text) {
            try {
                data = JSON.parse(text);
            } catch {
                data = null;
            }
        }
        if (!response.ok) {
            const error = new Error(data && data.error ? data.error : `Error ${response.status}`);
            error.status = response.status;
            error.code = data && data.codigo;
            throw error;
        }
        return data;
    }

    // -------------------------------------------------------------- auth

    async function login(event) {
        event.preventDefault();
        $("login-error").textContent = "";
        try {
            const credentials = {
                username: $("login-username").value.trim(),
                password: $("login-password").value
            };
            const response = await api("/auth/login", { method: "POST", body: JSON.stringify(credentials) });
            state.token = response.token;
            localStorage.setItem(TOKEN_KEY, response.token);
            state.user = await api("/auth/me");
            await bootApp();
            toast(`Bienvenido, ${state.user.username}`);
        } catch (error) {
            $("login-error").textContent = error.message;
        }
    }

    function logout(showMessage = true) {
        state.token = null;
        state.user = null;
        state.locations = [];
        state.rooms = [];
        state.equipments = [];
        state.services = [];
        state.plans = [];
        state.members = [];
        state.bookings = [];
        localStorage.removeItem(TOKEN_KEY);
        $("app-view").classList.add("hidden");
        $("login-view").classList.remove("hidden");
        $("login-form").reset();
        if (showMessage) {
            toast("Sesión cerrada", "success");
        }
    }

    async function bootApp() {
        $("login-view").classList.add("hidden");
        $("app-view").classList.remove("hidden");
        $("user-badge").textContent = `${state.user.username} · ${state.user.role}`;

        document.querySelectorAll("[data-roles]").forEach((element) => {
            const roles = element.dataset.roles.split(",");
            element.classList.toggle("hidden", !roles.includes(state.user.role));
        });
        document.querySelectorAll(".staff-only").forEach((element) => {
            element.classList.toggle("hidden", !isStaff());
        });

        await loadCatalogs();
        if (isStaff()) {
            await loadMembers();
        }
        ensureDefaults();
        await selectView("dashboard");
    }

    const isStaff = () => state.user && (state.user.role === "ADMIN" || state.user.role === "RECEPTIONIST");
    const isAdmin = () => state.user && state.user.role === "ADMIN";
    const canManage = (booking) => isStaff() || booking.memberId === state.user.memberId;

    function ensureDefaults() {
        if (!$("av-date").value) $("av-date").value = todayInput();
        if (!$("consumption-month").value) $("consumption-month").value = currentMonthInput();
    }

    // ------------------------------------------------------------ catalogs

    async function loadCatalogs() {
        const [locations, equipments, rooms, services, plans] = await Promise.all([
            api("/api/sedes"),
            api("/api/equipamientos"),
            api("/api/salas"),
            api("/api/servicios-adicionales"),
            api("/api/planes")
        ]);
        state.locations = locations || [];
        state.equipments = equipments || [];
        state.rooms = rooms || [];
        state.services = services || [];
        state.plans = plans || [];
        fillEquipmentSelect();
        fillMemberFilter();
    }

    function fillEquipmentSelect() {
        $("av-equipment").innerHTML = state.equipments
            .map((equipment) => `<option value="${equipment.id}">${esc(equipment.name)}</option>`)
            .join("");
    }

    function fillMemberFilter() {
        const select = $("filter-member");
        if (!select) return;
        const current = select.value;
        select.innerHTML = `<option value="">Todos</option>` + state.members
            .map((member) => `<option value="${member.id}">${esc(member.fullName)}</option>`)
            .join("");
        select.value = current;
    }

    async function loadMembers() {
        state.members = await api("/api/miembros");
        fillMemberFilter();
    }

    // ------------------------------------------------------------- views

    async function selectView(view) {
        if (view === "members" && !isStaff()) view = "dashboard";
        state.activeView = view;
        document.querySelectorAll(".view").forEach((section) => section.classList.remove("active"));
        const section = $(`view-${view}`);
        if (section) section.classList.add("active");
        document.querySelectorAll(".nav-link").forEach((button) => {
            button.classList.toggle("active", button.dataset.view === view);
        });

        if (view === "dashboard") await renderDashboard();
        if (view === "availability") renderAvailabilityResults(null);
        if (view === "bookings") await renderBookings();
        if (view === "members") await renderMembers();
        if (view === "catalogs") renderCatalog();
        if (view === "consumption") await renderConsumption();
    }

    function table(headers, rows, emptyMessage = "No hay datos para mostrar") {
        return `<table><thead><tr>${headers.map((h) => `<th>${h}</th>`).join("")}</tr></thead>
            <tbody>${rows.length ? rows.join("") : `<tr><td colspan="${headers.length}" class="empty">${esc(emptyMessage)}</td></tr>`}</tbody></table>`;
    }

    // ----------------------------------------------------------- dashboard

    async function renderDashboard() {
        state.bookings = await api("/api/reservas");
        $("dashboard-greeting").textContent = `Hola, ${state.user.username}. Este es el resumen de la red de coworking.`;

        let stats;
        if (isStaff()) {
            const activeMembers = state.members.filter((m) => m.status === "ACTIVE").length;
            const activeBookings = state.bookings.filter((b) => ACTIVE_STATUSES.includes(b.status)).length;
            const activeRooms = state.rooms.filter((r) => r.active).length;
            stats = [
                ["Sedes", state.locations.length, "locaciones registradas", ""],
                ["Salas activas", activeRooms, `de ${state.rooms.length} salas`, "accent"],
                ["Miembros activos", activeMembers, `de ${state.members.length} miembros`, "success"],
                ["Reservas activas", activeBookings, "PENDING + CONFIRMED", "warning"]
            ];
        } else {
            const activeBookings = state.bookings.filter((b) => ACTIVE_STATUSES.includes(b.status)).length;
            const completed = state.bookings.filter((b) => b.status === "COMPLETED").length;
            const spent = state.bookings
                .filter((b) => b.status !== "CANCELLED")
                .reduce((sum, b) => sum + Number(b.totalCost || 0), 0);
            stats = [
                ["Mis reservas activas", activeBookings, "PENDING + CONFIRMED", "warning"],
                ["Completadas", completed, "histórico", "success"],
                ["Gasto acumulado", money(spent), "reservas no canceladas", "accent"],
                ["Salas disponibles", state.rooms.filter((r) => r.active).length, "en toda la red", ""]
            ];
        }

        $("dashboard-stats").innerHTML = stats.map(([label, value, hint, tone]) => `
            <div class="stat-card ${tone}">
                <div class="stat-label">${esc(label)}</div>
                <div class="stat-value">${typeof value === "number" ? number(value) : esc(value)}</div>
                <div class="stat-hint">${esc(hint)}</div>
            </div>`).join("");

        const now = new Date();
        const upcoming = state.bookings
            .filter((booking) => ACTIVE_STATUSES.includes(booking.status) && new Date(booking.endTime) >= now)
            .sort((a, b) => new Date(a.startTime) - new Date(b.startTime))
            .slice(0, 5);

        $("dashboard-bookings").innerHTML = table(
            ["Fecha", "Sala", "Miembro", "Estado", "Total"],
            upcoming.map((booking) => `
                <tr>
                    <td>${dateTime(booking.startTime)}</td>
                    <td>${esc(booking.roomName)}<br><span class="muted">${esc(booking.locationName)}</span></td>
                    <td>${esc(booking.memberName)}</td>
                    <td><span class="status ${booking.status}">${booking.status}</span></td>
                    <td>${money(booking.totalCost)}</td>
                </tr>`),
            "No hay reservas próximas"
        );
    }

    // -------------------------------------------------------- availability

    async function searchAvailability(event) {
        event.preventDefault();
        const params = new URLSearchParams({
            fecha: $("av-date").value,
            horaInicio: $("av-start").value,
            horaFin: $("av-end").value
        });
        if ($("av-capacity").value) params.set("capacidadMinima", $("av-capacity").value);
        const equipmentIds = Array.from($("av-equipment").selectedOptions).map((option) => option.value);
        equipmentIds.forEach((id) => params.append("equipamientoIds", id));

        try {
            const rooms = await api(`/api/disponibilidad?${params.toString()}`);
            renderAvailabilityResults(rooms);
        } catch (error) {
            toast(error.message, "error");
        }
    }

    function renderAvailabilityResults(rooms) {
        if (rooms === null) {
            $("availability-results").innerHTML = `<p class="empty">Elige fecha y horario para ver las salas libres.</p>`;
            return;
        }
        $("availability-results").innerHTML = table(
            ["Sala", "Sede", "Tipo", "Capacidad", "Tarifa/h", "Equipamiento", ""],
            rooms.map((room) => `
                <tr>
                    <td><strong>${esc(room.roomName)}</strong></td>
                    <td>${esc(room.locationName)}</td>
                    <td>${room.type}</td>
                    <td>${room.capacity}</td>
                    <td>${money(room.hourlyRate)}</td>
                    <td>${(room.equipments || []).map(esc).join(", ") || "—"}</td>
                    <td><button class="btn btn-sm btn-primary"
                        onclick="openBookingModal(${room.roomId}, '${$("av-date").value}', '${$("av-start").value}', '${$("av-end").value}')">Reservar</button></td>
                </tr>`),
            "No hay salas libres con esos criterios"
        );
    }

    // ------------------------------------------------------------ bookings

    function bookingFilters() {
        const params = new URLSearchParams();
        if (isStaff() && $("filter-member").value) params.set("miembroId", $("filter-member").value);
        if ($("filter-date").value) params.set("fecha", $("filter-date").value);
        if ($("filter-status").value) params.set("estado", $("filter-status").value);
        return params.toString();
    }

    async function renderBookings() {
        try {
            const query = bookingFilters();
            state.bookings = await api(`/api/reservas${query ? `?${query}` : ""}`);
            const rows = state.bookings.map((booking) => {
                const actions = [];
                if (isStaff() && booking.status === "PENDING") {
                    actions.push(`<button class="btn btn-sm btn-secondary" onclick="confirmBooking(${booking.id})">Confirmar</button>`);
                }
                if (isStaff() && booking.status === "CONFIRMED") {
                    actions.push(`<button class="btn btn-sm btn-secondary" onclick="completeBooking(${booking.id})">Completar</button>`);
                }
                if (ACTIVE_STATUSES.includes(booking.status) && canManage(booking)) {
                    actions.push(`<button class="btn btn-sm btn-danger" onclick="cancelBooking(${booking.id})">Cancelar</button>`);
                }
                if (booking.status === "PENDING" && canManage(booking)) {
                    actions.push(`<button class="btn btn-sm btn-ghost" onclick="openAddService(${booking.id})">+ Servicio</button>`);
                }
                const canRemoveServices = booking.status === "PENDING" && canManage(booking);
                const services = (booking.items || []).length
                    ? booking.items.map((item) =>
                        `${esc(item.serviceName)} ×${item.quantity}` +
                        (canRemoveServices
                            ? ` <button class="btn btn-sm btn-danger" title="Quitar servicio" onclick="removeService(${booking.id},${item.serviceId})">×</button>`
                            : "")).join("<br>")
                    : "—";
                return `
                    <tr>
                        <td>#${booking.id}</td>
                        <td>${esc(booking.memberName)}</td>
                        <td>${esc(booking.roomName)}<br><span class="muted">${esc(booking.locationName)}</span></td>
                        <td>${dateTime(booking.startTime)}<br><span class="muted">hasta ${dateTime(booking.endTime)}</span></td>
                        <td><span class="status ${booking.status}">${booking.status}</span></td>
                        <td>${services}</td>
                        <td>${money(booking.totalCost)}<br><span class="muted">Sala ${money(booking.roomCost)}</span></td>
                        <td><div class="row-actions">${actions.join("") || "—"}</div></td>
                    </tr>`;
            });
            $("bookings-table").innerHTML = table(
                ["#", "Miembro", "Sala", "Horario", "Estado", "Servicios", "Total", "Acciones"],
                rows,
                "No hay reservas con esos filtros"
            );
        } catch (error) {
            toast(error.message, "error");
        }
    }

    async function confirmBooking(id) {
        await bookingAction(`/api/reservas/${id}/confirmar`, "Reserva confirmada");
    }

    async function completeBooking(id) {
        await bookingAction(`/api/reservas/${id}/completar`, "Reserva completada");
    }

    async function cancelBooking(id) {
        if (!confirm("¿Cancelar esta reserva? Se aplicará la regla RN-08.")) return;
        await bookingAction(`/api/reservas/${id}/cancelar`, "Reserva cancelada");
    }

    async function bookingAction(path, successMessage) {
        try {
            await api(path, { method: "POST" });
            toast(successMessage);
            await renderBookings();
            if (state.activeView === "dashboard") await renderDashboard();
        } catch (error) {
            toast(error.message, "error");
        }
    }

    function openBookingModal(roomId, date, start, end) {
        const startValue = start && date ? `${date}T${start}` : toLocalInput(new Date(Date.now() + 86400000));
        const endValue = end && date ? `${date}T${end}` : toLocalInput(new Date(Date.now() + 86400000 + 3600000));

        const memberField = isStaff() ? `
            <label class="span-2">Miembro
                <select id="booking-member" required>
                    <option value="">Selecciona un miembro</option>
                    ${state.members.map((member) =>
                        `<option value="${member.id}" ${member.status === "SUSPENDED" ? "disabled" : ""}>${esc(member.fullName)} ${member.status === "SUSPENDED" ? "(suspendido)" : ""}</option>`).join("")}
                </select>
            </label>` : "";

        const serviceRows = state.services.map((service) => `
            <div class="service-row">
                <label style="flex-direction:row;align-items:center;gap:8px;font-weight:500">
                    <input type="checkbox" data-service="${service.id}" style="width:auto">
                    ${esc(service.name)} · ${money(service.unitPrice)}
                </label>
                <input type="number" data-qty="${service.id}" min="1" value="1" disabled>
            </div>`).join("");

        openModal("Nueva reserva", "RN-01 a RN-07 se aplican automáticamente al guardar.", `
            <div class="form-grid">
                ${memberField}
                <label>Sala
                    <select id="booking-room" required>
                        ${state.rooms.filter((room) => room.active).map((room) =>
                            `<option value="${room.id}" ${String(room.id) === String(roomId) ? "selected" : ""}>${esc(room.name)} · ${esc(room.locationName)}</option>`).join("")}
                    </select>
                </label>
                <label>Asistentes
                    <input type="number" id="booking-attendees" min="1" value="1" required>
                </label>
                <label>Inicio
                    <input type="datetime-local" id="booking-start" step="1800" value="${startValue}" required>
                </label>
                <label>Fin
                    <input type="datetime-local" id="booking-end" step="1800" value="${endValue}" required>
                </label>
            </div>
            <h4 style="margin:0 0 8px">Servicios adicionales</h4>
            ${serviceRows || '<p class="muted">No hay servicios disponibles.</p>'}
        `, async () => {
            const services = [];
            document.querySelectorAll("[data-service]").forEach((checkbox) => {
                if (checkbox.checked) {
                    const quantity = document.querySelector(`[data-qty="${checkbox.dataset.service}"]`);
                    services.push({ serviceId: Number(checkbox.dataset.service), quantity: Number(quantity.value || 1) });
                }
            });
            const body = {
                roomId: Number($("booking-room").value),
                startTime: $("booking-start").value,
                endTime: $("booking-end").value,
                attendees: Number($("booking-attendees").value),
                services
            };
            if (isStaff()) body.memberId = Number($("booking-member").value);
            await api("/api/reservas", { method: "POST", body: JSON.stringify(body) });
            toast("Reserva creada");
            await renderBookings();
            if (state.activeView === "availability") await searchAvailability(new Event("submit"));
        }, "Crear reserva");

        document.querySelectorAll("[data-service]").forEach((checkbox) => {
            checkbox.addEventListener("change", () => {
                const quantity = document.querySelector(`[data-qty="${checkbox.dataset.service}"]`);
                quantity.disabled = !checkbox.checked;
            });
        });
    }

    function openAddService(bookingId) {
        openModal("Agregar servicio", "Solo se permite mientras la reserva está PENDING (RN-10).", `
            <div class="form-grid">
                <label>Servicio
                    <select id="add-service-id" required>
                        ${state.services.map((service) => `<option value="${service.id}">${esc(service.name)} · ${money(service.unitPrice)}</option>`).join("")}
                    </select>
                </label>
                <label>Cantidad
                    <input type="number" id="add-service-qty" min="1" value="1" required>
                </label>
            </div>
        `, async () => {
            await api(`/api/reservas/${bookingId}/servicios`, {
                method: "POST",
                body: JSON.stringify({
                    serviceId: Number($("add-service-id").value),
                    quantity: Number($("add-service-qty").value)
                })
            });
            toast("Servicio agregado y costo recalculado");
            await renderBookings();
        }, "Agregar");
    }

    async function removeService(bookingId, serviceId) {
        if (!confirm("¿Quitar este servicio de la reserva? Solo aplica en estado PENDING (RN-10).")) return;
        try {
            await api(`/api/reservas/${bookingId}/servicios/${serviceId}`, { method: "DELETE" });
            toast("Servicio retirado y costo recalculado");
            await renderBookings();
        } catch (error) {
            toast(error.message, "error");
        }
    }

    // ------------------------------------------------------------- members

    async function renderMembers() {
        try {
            const params = new URLSearchParams();
            if ($("filter-member-name").value) params.set("nombre", $("filter-member-name").value);
            if ($("filter-member-status").value) params.set("estado", $("filter-member-status").value);
            const query = params.toString();
            state.members = await api(`/api/miembros${query ? `?${query}` : ""}`);
            fillMemberFilter();
            $("members-table").innerHTML = table(
                ["#", "Documento", "Nombre", "Email", "Plan", "Estado", "Usuario", "Acciones"],
                state.members.map((member) => `
                    <tr>
                        <td>${member.id}</td>
                        <td>${esc(member.documentNumber)}</td>
                        <td><strong>${esc(member.fullName)}</strong></td>
                        <td>${esc(member.email)}</td>
                        <td>${esc(member.planName)}</td>
                        <td><span class="status ${member.status}">${member.status}</span></td>
                        <td>${esc(member.username || "—")}</td>
                        <td><div class="row-actions">
                            <button class="btn btn-sm btn-ghost" onclick="openMemberForm(${member.id})">Editar</button>
                            ${member.status === "ACTIVE"
                                ? `<button class="btn btn-sm btn-danger" onclick="suspendMember(${member.id})">Suspender</button>`
                                : `<button class="btn btn-sm btn-secondary" onclick="activateMember(${member.id})">Reactivar</button>`}
                            <button class="btn btn-sm btn-ghost" onclick="openMemberConsumption(${member.id})">Consumo</button>
                            <button class="btn btn-sm btn-danger" onclick="deleteMember(${member.id})">Eliminar</button>
                        </div></td>
                    </tr>`),
                "No hay miembros con esos filtros"
            );
        } catch (error) {
            toast(error.message, "error");
        }
    }

    function openMemberForm(memberId) {
        const member = memberId ? state.members.find((m) => m.id === memberId) : null;
        const planOptions = state.plans.map((plan) =>
            `<option value="${plan.id}" ${member && member.planId === plan.id ? "selected" : ""}>${esc(plan.name)} · ${plan.includedHoursPerMonth} h</option>`).join("");

        if (member) {
            openModal("Editar miembro", "Actualiza nombre, email y plan.", `
                <div class="form-grid">
                    <label>Nombre completo<input id="member-name" value="${esc(member.fullName)}" required></label>
                    <label>Email<input type="email" id="member-email" value="${esc(member.email)}" required></label>
                    <label class="span-2">Plan<select id="member-plan">${planOptions}</select></label>
                </div>
            `, async () => {
                await api(`/api/miembros/${member.id}`, {
                    method: "PUT",
                    body: JSON.stringify({
                        fullName: $("member-name").value,
                        email: $("member-email").value,
                        planId: Number($("member-plan").value)
                    })
                });
                toast("Miembro actualizado");
                await loadMembers();
                await renderMembers();
            }, "Guardar cambios");
            return;
        }

        openModal("Nuevo miembro", "Se crea el Member y su UserAccount con rol MEMBER.", `
            <div class="form-grid">
                <label>Documento<input id="member-document" required></label>
                <label>Nombre completo<input id="member-name" required></label>
                <label>Email<input type="email" id="member-email" required></label>
                <label>Plan<select id="member-plan">${planOptions}</select></label>
                <label>Usuario<input id="member-username" required></label>
                <label>Contraseña<input type="password" id="member-password" minlength="6" required></label>
            </div>
        `, async () => {
            await api("/api/miembros", {
                method: "POST",
                body: JSON.stringify({
                    documentNumber: $("member-document").value,
                    fullName: $("member-name").value,
                    email: $("member-email").value,
                    planId: Number($("member-plan").value),
                    username: $("member-username").value,
                    password: $("member-password").value
                })
            });
            toast("Miembro y cuenta creados");
            await loadMembers();
            await renderMembers();
        }, "Registrar");
    }

    async function memberStatusAction(id, action, message) {
        try {
            await api(`/api/miembros/${id}/${action}`, { method: "PATCH" });
            toast(message);
            await loadMembers();
            await renderMembers();
        } catch (error) {
            toast(error.message, "error");
        }
    }

    function suspendMember(id) { memberStatusAction(id, "suspender", "Miembro suspendido"); }
    function activateMember(id) { memberStatusAction(id, "activar", "Miembro reactivado"); }

    async function deleteMember(id) {
        if (!confirm("¿Eliminar este miembro? Solo se permite si no tiene reservas.")) return;
        try {
            await api(`/api/miembros/${id}`, { method: "DELETE" });
            toast("Miembro eliminado");
            await loadMembers();
            await renderMembers();
        } catch (error) {
            toast(error.message, "error");
        }
    }

    function openMemberConsumption(memberId) {
        const member = state.members.find((m) => m.id === memberId);
        $("modal-root").innerHTML = `
            <div class="modal-backdrop">
                <div class="modal">
                    <h3>Consumo mensual</h3>
                    <p class="modal-sub">${esc(member ? member.fullName : "Miembro")} · RF-10</p>
                    <form id="member-consumption-form" class="form-grid">
                        <label>Mes<input type="month" id="member-consumption-month" value="${currentMonthInput()}" required></label>
                        <div class="form-actions"><button class="btn btn-primary" type="submit">Consultar</button></div>
                    </form>
                    <div id="member-consumption-result" class="stats-grid" style="margin-top:16px"></div>
                    <div class="modal-actions"><button class="btn btn-ghost" id="modal-close">Cerrar</button></div>
                </div>
            </div>`;
        $("modal-close").onclick = closeModal;
        $("member-consumption-form").onsubmit = async (event) => {
            event.preventDefault();
            try {
                const data = await api(`/api/miembros/${memberId}/consumo-mensual?mes=${$("member-consumption-month").value}`);
                $("member-consumption-result").innerHTML = consumptionCards(data);
            } catch (error) {
                toast(error.message, "error");
            }
        };
    }

    function consumptionCards(data) {
        return [
            ["Horas incluidas", `${number(data.includedHours)} h`, "", ""],
            ["Horas usadas", `${number(data.usedHours)} h`, "", "warning"],
            ["Horas restantes", `${number(data.remainingHours)} h`, "", "success"],
            ["Horas excedentes", `${number(data.excessHours)} h`, data.excessCost > 0 ? `Costo ${money(data.excessCost)}` : "Sin excedente", data.excessHours > 0 ? "danger" : ""]
        ].map(([label, value, hint, tone]) => `
            <div class="stat-card ${tone}">
                <div class="stat-label">${esc(label)}</div>
                <div class="stat-value">${esc(value)}</div>
                <div class="stat-hint">${esc(hint)}</div>
            </div>`).join("");
    }

    async function renderConsumption() {
        ensureDefaults();
        try {
            const data = await api(`/api/miembros/${state.user.memberId}/consumo-mensual?mes=${$("consumption-month").value}`);
            $("consumption-result").innerHTML = consumptionCards(data);
        } catch (error) {
            toast(error.message, "error");
        }
    }

    // ------------------------------------------------------------ catalogs

    const catalogConfig = {
        locations: {
            title: "Sedes",
            endpoint: "/api/sedes",
            headers: ["#", "Nombre", "Ciudad", "Dirección", "Apertura", "Cierre", ""],
            row: (item) => [item.id, esc(item.name), esc(item.city), esc(item.address), item.openingTime, item.closingTime]
        },
        rooms: {
            title: "Salas",
            endpoint: "/api/salas",
            headers: ["#", "Nombre", "Sede", "Tipo", "Capacidad", "Tarifa/h", "Activa", "Equipamiento", ""],
            row: (item) => [item.id, esc(item.name), esc(item.locationName), item.type, item.capacity, money(item.hourlyRate),
                item.active ? "Sí" : "No", (item.equipments || []).map((e) => esc(e.name)).join(", ") || "—"]
        },
        equipments: {
            title: "Equipamientos",
            endpoint: "/api/equipamientos",
            headers: ["#", "Nombre", ""],
            row: (item) => [item.id, esc(item.name)]
        },
        services: {
            title: "Servicios adicionales",
            endpoint: "/api/servicios-adicionales",
            headers: ["#", "Nombre", "Precio unitario", ""],
            row: (item) => [item.id, esc(item.name), money(item.unitPrice)]
        },
        plans: {
            title: "Planes",
            endpoint: "/api/planes",
            headers: ["#", "Nombre", "Horas/mes", "Descuento", "Máx. reservas activas", ""],
            row: (item) => [item.id, esc(item.name), item.includedHoursPerMonth, `${number(item.averageDiscount)} %`, item.maxActiveBookings]
        }
    };

    function renderCatalog() {
        const config = catalogConfig[state.activeCatalog];
        $("catalog-title").textContent = config.title;
        $("catalog-add-btn").classList.toggle("hidden", !isAdmin());
        document.querySelectorAll("#catalog-tabs .tab").forEach((tab) => {
            tab.classList.toggle("active", tab.dataset.catalog === state.activeCatalog);
        });

        const rows = state[state.activeCatalog].map((item) => {
            const cells = config.row(item);
            const actions = isAdmin()
                ? `<div class="row-actions">
                        <button class="btn btn-sm btn-ghost" onclick="openCatalogForm(${item.id})">Editar</button>
                        <button class="btn btn-sm btn-danger" onclick="deleteCatalogItem(${item.id})">Eliminar</button>
                   </div>`
                : "";
            return `<tr>${cells.map((cell) => `<td>${cell}</td>`).join("")}<td>${actions}</td></tr>`;
        });

        $("catalog-table").innerHTML = table(config.headers, rows, "Sin registros");
    }

    function openCatalogForm(itemId) {
        const catalog = state.activeCatalog;
        const item = itemId ? state[catalog].find((entry) => entry.id === itemId) : null;
        const method = item ? "PUT" : "POST";
        const endpoint = item ? `${catalogConfig[catalog].endpoint}/${item.id}` : catalogConfig[catalog].endpoint;

        let bodyHtml = "";
        let collect = null;

        if (catalog === "locations") {
            bodyHtml = `
                <div class="form-grid">
                    <label>Nombre<input id="cat-name" value="${item ? esc(item.name) : ""}" required></label>
                    <label>Ciudad<input id="cat-city" value="${item ? esc(item.city) : "Bogotá"}" required></label>
                    <label class="span-2">Dirección<input id="cat-address" value="${item ? esc(item.address) : ""}" required></label>
                    <label>Apertura<input type="time" id="cat-open" value="${item ? item.openingTime : "08:00"}" required></label>
                    <label>Cierre<input type="time" id="cat-close" value="${item ? item.closingTime : "18:00"}" required></label>
                </div>`;
            collect = () => ({
                name: $("cat-name").value,
                city: $("cat-city").value,
                address: $("cat-address").value,
                openingTime: $("cat-open").value,
                closingTime: $("cat-close").value
            });
        } else if (catalog === "rooms") {
            const selectedEquipment = item ? item.equipments.map((e) => String(e.id)) : [];
            bodyHtml = `
                <div class="form-grid">
                    <label>Sede<select id="cat-location">${state.locations.map((location) =>
                        `<option value="${location.id}" ${item && item.locationId === location.id ? "selected" : ""}>${esc(location.name)}</option>`).join("")}</select></label>
                    <label>Nombre<input id="cat-name" value="${item ? esc(item.name) : ""}" required></label>
                    <label>Tipo<select id="cat-type">
                        ${["MEETING_ROOM", "PRIVATE_OFFICE", "DESK"].map((type) =>
                            `<option value="${type}" ${item && item.type === type ? "selected" : ""}>${type}</option>`).join("")}
                    </select></label>
                    <label>Capacidad<input type="number" id="cat-capacity" min="1" value="${item ? item.capacity : 4}" required></label>
                    <label>Tarifa por hora<input type="number" id="cat-rate" min="0" step="1000" value="${item ? item.hourlyRate : 20000}" required></label>
                    <label>Activa<select id="cat-active"><option value="true" ${!item || item.active ? "selected" : ""}>Sí</option><option value="false" ${item && !item.active ? "selected" : ""}>No</option></select></label>
                    <label class="span-2">Equipamiento<select id="cat-equipment" multiple size="4">
                        ${state.equipments.map((equipment) =>
                            `<option value="${equipment.id}" ${selectedEquipment.includes(String(equipment.id)) ? "selected" : ""}>${esc(equipment.name)}</option>`).join("")}
                    </select></label>
                </div>`;
            collect = () => ({
                locationId: Number($("cat-location").value),
                name: $("cat-name").value,
                type: $("cat-type").value,
                capacity: Number($("cat-capacity").value),
                hourlyRate: Number($("cat-rate").value),
                active: $("cat-active").value === "true",
                equipmentIds: Array.from($("cat-equipment").selectedOptions).map((option) => Number(option.value))
            });
        } else if (catalog === "equipments") {
            bodyHtml = `<div class="form-grid"><label class="span-2">Nombre<input id="cat-name" value="${item ? esc(item.name) : ""}" required></label></div>`;
            collect = () => ({ name: $("cat-name").value });
        } else if (catalog === "services") {
            bodyHtml = `
                <div class="form-grid">
                    <label>Nombre<input id="cat-name" value="${item ? esc(item.name) : ""}" required></label>
                    <label>Precio unitario<input type="number" id="cat-price" min="0" step="500" value="${item ? item.unitPrice : 10000}" required></label>
                </div>`;
            collect = () => ({ name: $("cat-name").value, unitPrice: Number($("cat-price").value) });
        } else if (catalog === "plans") {
            bodyHtml = `
                <div class="form-grid">
                    <label>Nombre<input id="cat-name" value="${item ? esc(item.name) : ""}" required></label>
                    <label>Horas incluidas<input type="number" id="cat-hours" min="0" value="${item ? item.includedHoursPerMonth : 10}" required></label>
                    <label>Descuento (%)<input type="number" id="cat-discount" min="0" max="100" step="0.01" value="${item ? item.averageDiscount : 0}" required></label>
                    <label>Máx. reservas activas<input type="number" id="cat-max" min="1" value="${item ? item.maxActiveBookings : 3}" required></label>
                </div>`;
            collect = () => ({
                name: $("cat-name").value,
                includedHoursPerMonth: Number($("cat-hours").value),
                averageDiscount: Number($("cat-discount").value),
                maxActiveBookings: Number($("cat-max").value)
            });
        }

        openModal(item ? `Editar ${catalogConfig[catalog].title}` : `Nuevo ${catalogConfig[catalog].title}`,
            "Los catálogos solo pueden modificarse con rol ADMIN.", bodyHtml, async () => {
                await api(endpoint, { method, body: JSON.stringify(collect()) });
                toast("Catálogo actualizado");
                await loadCatalogs();
                renderCatalog();
            }, item ? "Guardar cambios" : "Crear");
    }

    async function deleteCatalogItem(id) {
        if (!confirm("¿Eliminar este registro? Se aplica RN-12 si está en uso.")) return;
        try {
            await api(`${catalogConfig[state.activeCatalog].endpoint}/${id}`, { method: "DELETE" });
            toast("Registro eliminado");
            await loadCatalogs();
            renderCatalog();
        } catch (error) {
            toast(error.message, "error");
        }
    }

    // ------------------------------------------------------------- modal

    function openModal(title, subtitle, bodyHtml, onSave, saveLabel = "Guardar") {
        $("modal-root").innerHTML = `
            <div class="modal-backdrop">
                <div class="modal">
                    <h3>${esc(title)}</h3>
                    <p class="modal-sub">${esc(subtitle)}</p>
                    <form id="modal-form">
                        ${bodyHtml}
                        <div class="modal-actions">
                            <button type="button" class="btn btn-ghost" id="modal-cancel">Cancelar</button>
                            <button type="submit" class="btn btn-primary">${esc(saveLabel)}</button>
                        </div>
                    </form>
                </div>
            </div>`;
        $("modal-cancel").onclick = closeModal;
        $("modal-form").onsubmit = async (event) => {
            event.preventDefault();
            const submit = event.target.querySelector("button[type=submit]");
            submit.disabled = true;
            try {
                await onSave();
                closeModal();
            } catch (error) {
                toast(error.message, "error");
            } finally {
                submit.disabled = false;
            }
        };
    }

    function closeModal() {
        $("modal-root").innerHTML = "";
    }

    // ------------------------------------------------------------- events

    function bindEvents() {
        $("login-form").addEventListener("submit", login);
        $("logout-btn").addEventListener("click", () => logout());

        document.querySelectorAll(".nav-link").forEach((button) => {
            button.addEventListener("click", () => selectView(button.dataset.view));
        });
        document.querySelectorAll("[data-goto]").forEach((button) => {
            button.addEventListener("click", () => selectView(button.dataset.goto));
        });

        $("availability-form").addEventListener("submit", searchAvailability);
        $("booking-filters").addEventListener("submit", (event) => {
            event.preventDefault();
            renderBookings();
        });
        $("member-filters").addEventListener("submit", (event) => {
            event.preventDefault();
            renderMembers();
        });
        $("consumption-form").addEventListener("submit", (event) => {
            event.preventDefault();
            renderConsumption();
        });

        $("new-booking-btn").addEventListener("click", () => openBookingModal());
        $("new-member-btn").addEventListener("click", () => openMemberForm());

        document.querySelectorAll("#catalog-tabs .tab").forEach((tab) => {
            tab.addEventListener("click", () => {
                state.activeCatalog = tab.dataset.catalog;
                renderCatalog();
            });
        });
        $("catalog-add-btn").addEventListener("click", () => openCatalogForm());
    }

    // --------------------------------------------------------------- init

    async function init() {
        bindEvents();
        ensureDefaults();
        if (state.token) {
            try {
                state.user = await api("/auth/me");
                await bootApp();
            } catch {
                logout(false);
            }
        }
    }

    // expose functions used from inline handlers
    Object.assign(window, {
        openBookingModal,
        openAddService,
        removeService,
        confirmBooking,
        completeBooking,
        cancelBooking,
        openMemberForm,
        suspendMember,
        activateMember,
        deleteMember,
        openMemberConsumption,
        openCatalogForm,
        deleteCatalogItem
    });

    document.addEventListener("DOMContentLoaded", init);
})();

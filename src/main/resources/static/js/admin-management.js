/* ============================================================================
   QueueLess – Admin Management (Services, Appointments, Queue Control, Students)
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const page = document.body.dataset.page;
    if (!page) return;

    const user = await QL.requireAuth('ROLE_ADMIN');
    if (!user) return;

    if (page === 'admin-services') {
        await initAdminServices();
    } else if (page === 'admin-appointments') {
        await initAdminAppointments();
    } else if (page === 'admin-queue') {
        await initAdminQueueControl();
    } else if (page === 'admin-students') {
        await initAdminStudents();
    }
});

// ----------------------------------------------------------------------------
// Manage Services
// ----------------------------------------------------------------------------
async function initAdminServices() {
    const tbody = document.getElementById('adminServicesTableBody');
    const modalEl = document.getElementById('serviceModal');
    const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
    const form = document.getElementById('serviceForm');
    let services = [];

    document.getElementById('addServiceBtn')?.addEventListener('click', () => {
        document.getElementById('serviceModalTitle').textContent = 'Add New Service';
        document.getElementById('editServiceId').value = '';
        form.reset();
        document.getElementById('serviceActive').checked = true;
        document.getElementById('serviceIcon').value = 'bi-building';
        modal.show();
    });

    async function load() {
        try {
            services = await QL.get('/api/admin/services');
            tbody.innerHTML = services.map(s => `
                <tr>
                    <td><span class="token-code-chip">${QL.escapeHtml(s.code)}</span></td>
                    <td>
                        <div class="fw-semibold"><i class="bi ${QL.escapeHtml(s.icon)} me-2" style="color: var(--accent-rose);"></i>${QL.escapeHtml(s.name)}</div>
                        <div class="small muted-text">${QL.escapeHtml(s.description)}</div>
                    </td>
                    <td>${s.averageProcessingMinutes} min</td>
                    <td>${s.todayBookedCount} / ${s.dailyCapacity}</td>
                    <td>${s.active ? '<span class="status-badge status-active">Active</span>' : '<span class="status-badge status-inactive">Inactive</span>'}</td>
                    <td class="text-end text-nowrap">
                        <button class="btn-ql-outline btn-sm py-1 px-2 me-1" data-edit-id="${s.id}">
                            <i class="bi bi-pencil"></i> Edit
                        </button>
                        <button class="btn-ql-danger btn-sm py-1 px-2" data-delete-id="${s.id}" data-name="${QL.escapeHtml(s.name)}">
                            <i class="bi bi-trash"></i>
                        </button>
                    </td>
                </tr>
            `).join('');

            tbody.querySelectorAll('[data-edit-id]').forEach(btn => {
                btn.addEventListener('click', () => {
                    const s = services.find(item => String(item.id) === btn.dataset.editId);
                    if (!s) return;
                    document.getElementById('serviceModalTitle').textContent = 'Edit Service';
                    document.getElementById('editServiceId').value = s.id;
                    document.getElementById('serviceCode').value = s.code;
                    document.getElementById('serviceName').value = s.name;
                    document.getElementById('serviceDesc').value = s.description;
                    document.getElementById('serviceIcon').value = s.icon;
                    document.getElementById('serviceMinutes').value = s.averageProcessingMinutes;
                    document.getElementById('serviceCapacity').value = s.dailyCapacity;
                    document.getElementById('serviceActive').checked = s.active;
                    modal.show();
                });
            });

            tbody.querySelectorAll('[data-delete-id]').forEach(btn => {
                btn.addEventListener('click', async () => {
                    const ok = await QL.confirmDialog({
                        title: 'Delete Service',
                        message: `Delete "${btn.dataset.name}"? Services with existing appointments cannot be deleted.`,
                        confirmText: 'Delete',
                        danger: true
                    });
                    if (!ok) return;
                    try {
                        await QL.del(`/api/admin/services/${btn.dataset.deleteId}`);
                        QL.toast('Service deleted.', 'success');
                        await load();
                    } catch (err) {
                        QL.toast(err.message, 'error');
                    }
                });
            });
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    }

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const id = document.getElementById('editServiceId').value;
        const payload = {
            code: document.getElementById('serviceCode').value.trim().toUpperCase(),
            name: document.getElementById('serviceName').value.trim(),
            description: document.getElementById('serviceDesc').value.trim(),
            icon: document.getElementById('serviceIcon').value.trim() || 'bi-building',
            averageProcessingMinutes: Number(document.getElementById('serviceMinutes').value),
            dailyCapacity: Number(document.getElementById('serviceCapacity').value),
            active: document.getElementById('serviceActive').checked
        };
        try {
            if (id) {
                await QL.put(`/api/admin/services/${id}`, payload);
                QL.toast('Service updated successfully.', 'success');
            } else {
                await QL.post('/api/admin/services', payload);
                QL.toast('Service created successfully.', 'success');
            }
            modal.hide();
            await load();
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    });

    await load();
}

// ----------------------------------------------------------------------------
// All Appointments Management
// ----------------------------------------------------------------------------
async function initAdminAppointments() {
    const tbody = document.getElementById('adminAppointmentsBody');
    const serviceFilter = document.getElementById('filterService');
    const dateFilter = document.getElementById('filterDate');
    const statusFilter = document.getElementById('filterStatus');
    const searchInput = document.getElementById('filterSearch');
    const detailModal = bootstrap.Modal.getOrCreateInstance(document.getElementById('appointmentDetailModal'));

    try {
        const services = await QL.get('/api/admin/services');
        serviceFilter.innerHTML = `<option value="">All Services</option>` +
            services.map(s => `<option value="${s.id}">${QL.escapeHtml(s.name)}</option>`).join('');
    } catch (err) {
        QL.toast(err.message, 'error');
    }

    async function loadAppointments() {
        const params = new URLSearchParams();
        if (serviceFilter.value) params.set('serviceId', serviceFilter.value);
        if (dateFilter.value) params.set('date', dateFilter.value);
        if (statusFilter.value) params.set('status', statusFilter.value);
        if (searchInput.value.trim()) params.set('search', searchInput.value.trim());

        try {
            const rows = await QL.get(`/api/admin/appointments?${params.toString()}`);
            if (!rows.length) {
                tbody.innerHTML = `<tr><td colspan="6" class="text-center py-4 muted-text">No appointments match the current filters.</td></tr>`;
                return;
            }
            tbody.innerHTML = rows.map(a => `
                <tr>
                    <td><span class="token-code-chip">${QL.escapeHtml(a.tokenNumber)}</span></td>
                    <td>
                        <div class="fw-semibold">${QL.escapeHtml(a.studentName)}</div>
                        <div class="small muted-text">${QL.escapeHtml(a.studentId || a.studentEmail)}</div>
                    </td>
                    <td>${QL.escapeHtml(a.serviceName)}</td>
                    <td>${QL.formatDate(a.bookingDate)} <div class="small muted-text">${QL.formatTime(a.bookingTime)}</div></td>
                    <td>${QL.statusBadge(a.status)}</td>
                    <td class="text-end text-nowrap">
                        <button class="btn-ql-outline btn-sm py-1 px-2 me-1" data-view-id="${a.id}"><i class="bi bi-eye"></i></button>
                        ${a.status === 'SERVING'
                            ? `<button class="btn-ql-success btn-sm py-1 px-2 me-1" data-complete-id="${a.id}">Complete</button>` : ''}
                        ${(a.status === 'WAITING' || a.status === 'SERVING')
                            ? `<button class="btn-ql-danger btn-sm py-1 px-2" data-cancel-id="${a.id}">Cancel</button>` : ''}
                    </td>
                </tr>
            `).join('');

            tbody.querySelectorAll('[data-view-id]').forEach(btn => {
                btn.addEventListener('click', () => {
                    const a = rows.find(item => String(item.id) === btn.dataset.viewId);
                    if (!a) return;
                    document.getElementById('appointmentDetailBody').innerHTML = `
                        <div class="text-center mb-3">
                            <div class="token-code-chip fs-4 px-3 py-2">${QL.escapeHtml(a.tokenNumber)}</div>
                            <div class="mt-2">${QL.statusBadge(a.status)}</div>
                        </div>
                        <div class="token-detail-row"><span class="token-detail-label">Student Name</span><span class="token-detail-value">${QL.escapeHtml(a.studentName)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Student ID</span><span class="token-detail-value">${QL.escapeHtml(a.studentId || '-')}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Email</span><span class="token-detail-value">${QL.escapeHtml(a.studentEmail)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Department</span><span class="token-detail-value">${QL.escapeHtml(a.studentDepartment)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Service</span><span class="token-detail-value">${QL.escapeHtml(a.serviceName)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Date &amp; Time</span><span class="token-detail-value">${QL.formatDate(a.bookingDate)} ${QL.formatTime(a.bookingTime)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Notes</span><span class="token-detail-value">${QL.escapeHtml(a.notes || 'None')}</span></div>
                    `;
                    detailModal.show();
                });
            });

            tbody.querySelectorAll('[data-complete-id]').forEach(btn => {
                btn.addEventListener('click', async () => {
                    try {
                        await QL.post(`/api/admin/appointments/${btn.dataset.completeId}/complete`);
                        QL.toast('Appointment marked as COMPLETED.', 'success');
                        await loadAppointments();
                    } catch (err) {
                        QL.toast(err.message, 'error');
                    }
                });
            });

            tbody.querySelectorAll('[data-cancel-id]').forEach(btn => {
                btn.addEventListener('click', async () => {
                    const ok = await QL.confirmDialog({
                        title: 'Cancel Appointment',
                        message: 'Are you sure you want to cancel this student appointment?',
                        confirmText: 'Cancel Appointment',
                        danger: true
                    });
                    if (!ok) return;
                    try {
                        await QL.post(`/api/admin/appointments/${btn.dataset.cancelId}/cancel`);
                        QL.toast('Appointment cancelled.', 'success');
                        await loadAppointments();
                    } catch (err) {
                        QL.toast(err.message, 'error');
                    }
                });
            });
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    }

    document.getElementById('applyFiltersBtn')?.addEventListener('click', loadAppointments);
    document.getElementById('resetFiltersBtn')?.addEventListener('click', () => {
        serviceFilter.value = '';
        dateFilter.value = '';
        statusFilter.value = '';
        searchInput.value = '';
        loadAppointments();
    });

    await loadAppointments();
}

// ----------------------------------------------------------------------------
// Queue Control Page
// ----------------------------------------------------------------------------
async function initAdminQueueControl() {
    const serviceSelect = document.getElementById('controlServiceSelect');
    const dateInput = document.getElementById('controlDateInput');
    const panel = document.getElementById('queueControlPanel');

    dateInput.value = QL.todayISO();

    try {
        const services = await QL.get('/api/admin/services');
        serviceSelect.innerHTML = services.map(s =>
            `<option value="${s.id}">${QL.escapeHtml(s.name)} (${QL.escapeHtml(s.code)})</option>`
        ).join('');
    } catch (err) {
        QL.toast(err.message, 'error');
        return;
    }

    async function loadQueue() {
        const sid = serviceSelect.value;
        const date = dateInput.value;
        if (!sid) return;
        try {
            const q = await QL.get(`/api/queue/service/${sid}?date=${encodeURIComponent(date)}`);
            const waitingRows = (q.waitingList || []).map(w => `
                <tr>
                    <td><strong>#${w.position}</strong></td>
                    <td><span class="token-code-chip">${QL.escapeHtml(w.tokenNumber)}</span></td>
                    <td>
                        <div class="fw-semibold">${QL.escapeHtml(w.studentName)}</div>
                        <div class="small muted-text">${QL.escapeHtml(w.studentId || '')}</div>
                    </td>
                    <td>${QL.formatTime(w.bookingTime)}</td>
                    <td class="text-end">
                        <button class="btn-ql-danger btn-sm py-1 px-2" data-cancel-id="${w.appointmentId}">Cancel</button>
                    </td>
                </tr>
            `).join('') || `<tr><td colspan="5" class="text-center py-4 muted-text">No waiting tokens in queue.</td></tr>`;

            panel.innerHTML = `
                <div class="row g-4 mb-4">
                    <div class="col-lg-5">
                        <div class="token-ticket h-100" style="max-width: 100%;">
                            <div class="token-ticket-header py-4">
                                <div class="small text-uppercase" style="letter-spacing: 0.1em; opacity: 0.8;">Currently Serving</div>
                                <div class="token-ticket-value">${QL.escapeHtml(q.currentlyServingToken || 'IDLE')}</div>
                                <div class="small">${QL.escapeHtml(q.currentlyServingStudentName || 'No active token')}</div>
                            </div>
                            <div class="token-ticket-body text-center">
                                <div class="d-flex justify-content-around mb-3 small">
                                    <div><div class="fw-bold fs-5">${q.waitingCount}</div><span class="muted-text">Waiting</span></div>
                                    <div><div class="fw-bold fs-5">${q.completedCount}</div><span class="muted-text">Completed</span></div>
                                    <div><div class="fw-bold fs-5">${q.cancelledCount}</div><span class="muted-text">Cancelled</span></div>
                                </div>
                                <div class="d-flex flex-column gap-2">
                                    <button id="callNextBtn" class="btn-ql-primary w-100" ${q.currentlyServingToken || !q.waitingCount ? 'disabled' : ''}>
                                        <i class="bi bi-megaphone"></i> Call Next Token ${q.nextToken ? `(${q.nextToken})` : ''}
                                    </button>
                                    ${q.currentlyServingAppointmentId ? `
                                        <div class="d-flex gap-2">
                                            <button id="completeServingBtn" class="btn-ql-success flex-grow-1">
                                                <i class="bi bi-check2-circle"></i> Mark Completed
                                            </button>
                                            <button id="cancelServingBtn" class="btn-ql-danger">
                                                <i class="bi bi-x-circle"></i> Cancel
                                            </button>
                                        </div>` : ''}
                                </div>
                            </div>
                        </div>
                    </div>
                    <div class="col-lg-7">
                        <div class="ql-panel h-100">
                            <div class="ql-panel-header">
                                <h6 class="ql-panel-title"><i class="bi bi-list-ol me-2"></i>Waiting List — ${QL.escapeHtml(q.serviceName)}</h6>
                                <button id="refreshControlBtn" class="btn-ql-outline btn-sm py-1 px-2"><i class="bi bi-arrow-clockwise"></i> Refresh</button>
                            </div>
                            <div class="table-responsive">
                                <table class="ql-table">
                                    <thead>
                                        <tr><th>#</th><th>Token</th><th>Student</th><th>Time</th><th class="text-end">Action</th></tr>
                                    </thead>
                                    <tbody>${waitingRows}</tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            `;

            document.getElementById('refreshControlBtn')?.addEventListener('click', loadQueue);
            document.getElementById('callNextBtn')?.addEventListener('click', async () => {
                try {
                    const called = await QL.post(`/api/admin/queue/${sid}/next?date=${encodeURIComponent(date)}`);
                    QL.toast(`Now serving ${called.tokenNumber} (${called.studentName})!`, 'success');
                    await loadQueue();
                } catch (err) {
                    QL.toast(err.message, 'error');
                }
            });
            document.getElementById('completeServingBtn')?.addEventListener('click', async () => {
                try {
                    await QL.post(`/api/admin/appointments/${q.currentlyServingAppointmentId}/complete`);
                    QL.toast(`Token ${q.currentlyServingToken} completed.`, 'success');
                    await loadQueue();
                } catch (err) {
                    QL.toast(err.message, 'error');
                }
            });
            document.getElementById('cancelServingBtn')?.addEventListener('click', async () => {
                const ok = await QL.confirmDialog({
                    title: 'Cancel Serving Token',
                    message: `Cancel token ${q.currentlyServingToken}?`,
                    confirmText: 'Cancel Token',
                    danger: true
                });
                if (!ok) return;
                try {
                    await QL.post(`/api/admin/appointments/${q.currentlyServingAppointmentId}/cancel`);
                    QL.toast('Token cancelled.', 'success');
                    await loadQueue();
                } catch (err) {
                    QL.toast(err.message, 'error');
                }
            });
            panel.querySelectorAll('[data-cancel-id]').forEach(btn => {
                btn.addEventListener('click', async () => {
                    const ok = await QL.confirmDialog({
                        title: 'Cancel Waiting Token',
                        message: 'Remove this token from the waiting queue?',
                        confirmText: 'Cancel Token',
                        danger: true
                    });
                    if (!ok) return;
                    try {
                        await QL.post(`/api/admin/appointments/${btn.dataset.cancelId}/cancel`);
                        QL.toast('Waiting token cancelled.', 'success');
                        await loadQueue();
                    } catch (err) {
                        QL.toast(err.message, 'error');
                    }
                });
            });
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    }

    serviceSelect.addEventListener('change', loadQueue);
    dateInput.addEventListener('change', loadQueue);
    await loadQueue();
}

// ----------------------------------------------------------------------------
// Manage Students Page
// ----------------------------------------------------------------------------
async function initAdminStudents() {
    const tbody = document.getElementById('adminStudentsBody');
    const deptFilter = document.getElementById('studentDeptFilter');
    const searchInput = document.getElementById('studentSearchInput');
    const historyModal = bootstrap.Modal.getOrCreateInstance(document.getElementById('studentHistoryModal'));

    async function loadStudents() {
        const params = new URLSearchParams();
        if (deptFilter.value) params.set('department', deptFilter.value);
        if (searchInput.value.trim()) params.set('search', searchInput.value.trim());

        try {
            const list = await QL.get(`/api/admin/students?${params.toString()}`);
            if (!list.length) {
                tbody.innerHTML = `<tr><td colspan="6" class="text-center py-4 muted-text">No registered students match your search.</td></tr>`;
                return;
            }
            tbody.innerHTML = list.map(s => `
                <tr>
                    <td>
                        <div class="fw-semibold">${QL.escapeHtml(s.fullName)}</div>
                        <div class="small muted-text">${QL.escapeHtml(s.email)}</div>
                    </td>
                    <td><span class="token-code-chip">${QL.escapeHtml(s.studentId || '-')}</span></td>
                    <td>${QL.escapeHtml(s.department)} <div class="small muted-text">${QL.escapeHtml(s.yearOfStudy)}</div></td>
                    <td>${s.totalAppointments}</td>
                    <td>${s.enabled ? '<span class="status-badge status-active">Active</span>' : '<span class="status-badge status-inactive">Deactivated</span>'}</td>
                    <td class="text-end text-nowrap">
                        <button class="btn-ql-outline btn-sm py-1 px-2 me-1" data-history-id="${s.id}" data-name="${QL.escapeHtml(s.fullName)}">
                            <i class="bi bi-clock-history"></i> History
                        </button>
                        <button class="${s.enabled ? 'btn-ql-danger' : 'btn-ql-success'} btn-sm py-1 px-2"
                                data-toggle-id="${s.id}" data-next="${!s.enabled}">
                            ${s.enabled ? 'Deactivate' : 'Activate'}
                        </button>
                    </td>
                </tr>
            `).join('');

            tbody.querySelectorAll('[data-history-id]').forEach(btn => {
                btn.addEventListener('click', async () => {
                    document.getElementById('studentHistoryTitle').textContent = `${btn.dataset.name} — Appointments`;
                    const body = document.getElementById('studentHistoryBody');
                    body.innerHTML = `<div class="ql-loading-box"><span class="ql-spinner"></span></div>`;
                    historyModal.show();
                    try {
                        const rows = await QL.get(`/api/admin/students/${btn.dataset.historyId}/appointments`);
                        body.innerHTML = rows.length
                            ? `<div class="table-responsive"><table class="ql-table"><thead><tr><th>Token</th><th>Service</th><th>Date</th><th>Status</th></tr></thead><tbody>` +
                              rows.map(a => `<tr><td><span class="token-code-chip">${QL.escapeHtml(a.tokenNumber)}</span></td><td>${QL.escapeHtml(a.serviceName)}</td><td>${QL.formatDate(a.bookingDate)}</td><td>${QL.statusBadge(a.status)}</td></tr>`).join('') +
                              `</tbody></table></div>`
                            : `<div class="empty-state py-3">No appointments booked by this student yet.</div>`;
                    } catch (err) {
                        body.innerHTML = `<div class="text-danger p-3">${QL.escapeHtml(err.message)}</div>`;
                    }
                });
            });

            tbody.querySelectorAll('[data-toggle-id]').forEach(btn => {
                btn.addEventListener('click', async () => {
                    const nextEnabled = btn.dataset.next === 'true';
                    const ok = await QL.confirmDialog({
                        title: nextEnabled ? 'Activate Student Account' : 'Deactivate Student Account',
                        message: `Are you sure you want to ${nextEnabled ? 'activate' : 'deactivate'} this student's account?`,
                        confirmText: nextEnabled ? 'Activate' : 'Deactivate',
                        danger: !nextEnabled
                    });
                    if (!ok) return;
                    try {
                        await QL.put(`/api/admin/students/${btn.dataset.toggleId}/status`, { enabled: nextEnabled });
                        QL.toast(`Student account ${nextEnabled ? 'activated' : 'deactivated'}.`, 'success');
                        await loadStudents();
                    } catch (err) {
                        QL.toast(err.message, 'error');
                    }
                });
            });
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    }

    document.getElementById('studentFilterBtn')?.addEventListener('click', loadStudents);
    deptFilter?.addEventListener('change', loadStudents);
    await loadStudents();
}

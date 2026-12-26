/* ============================================================================
   QueueLess – Student Dashboard, History & Profile Logic
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const page = document.body.dataset.page;
    if (!page) return;

    const user = await QL.requireAuth('ROLE_STUDENT');
    if (!user) return;

    if (page === 'student-dashboard') {
        await loadStudentDashboard();
    } else if (page === 'student-history') {
        await loadStudentHistory();
    } else if (page === 'student-profile') {
        await initStudentProfile();
    } else if (page === 'student-my-token') {
        await loadMyTokenPage();
    }
});

async function loadStudentDashboard() {
    const welcomeEl = document.getElementById('welcomeHeading');
    const activeWrap = document.getElementById('activeAppointmentsContainer');
    const servicesWrap = document.getElementById('dashboardServicesGrid');
    const recentBody = document.getElementById('recentAppointmentsBody');

    try {
        const data = await QL.get('/api/student/dashboard');
        if (welcomeEl) welcomeEl.textContent = `Hello, ${data.welcomeName}!`;
        setText('statTotal', data.totalAppointments);
        setText('statActive', data.activeTokens);
        setText('statCompleted', data.completedAppointments);
        setText('statCancelled', data.cancelledAppointments);

        // Active Token Cards
        if (activeWrap) {
            if (!data.activeAppointments || data.activeAppointments.length === 0) {
                activeWrap.innerHTML = `
                    <div class="empty-state py-4">
                        <i class="bi bi-ticket-perforated"></i>
                        <h6 class="fw-semibold mb-1">No Active Tokens</h6>
                        <p class="small mb-3">Book a campus service token to skip the waiting line.</p>
                        <a href="/student/booking.html" class="btn-ql-primary btn-sm">
                            <i class="bi bi-plus-circle"></i>Book Appointment
                        </a>
                    </div>`;
            } else {
                activeWrap.innerHTML = data.activeAppointments.map(a => `
                    <div class="p-3 mb-3 rounded-4 border" style="background: var(--light-pink-bg); border-color: var(--border-color) !important;">
                        <div class="d-flex justify-content-between align-items-start flex-wrap gap-2">
                            <div>
                                <div class="small muted-text">${QL.escapeHtml(a.serviceName)}</div>
                                <div class="fs-3 fw-bold" style="color: var(--dark-plum); font-family: 'Poppins', sans-serif;">
                                    ${QL.escapeHtml(a.tokenNumber)}
                                </div>
                                <div class="small mt-1">
                                    <i class="bi bi-calendar3 me-1"></i>${QL.formatDate(a.bookingDate)}
                                    <span class="mx-2">&bull;</span>
                                    <i class="bi bi-clock me-1"></i>${QL.formatTime(a.bookingTime)}
                                </div>
                                <div class="small mt-1 muted-text">
                                    ${a.status === 'SERVING'
                                        ? '<strong style="color: var(--dark-plum);">Currently being served! Proceed to counter.</strong>'
                                        : `People ahead: <strong>${a.peopleAhead}</strong> &bull; Est. wait: <strong>${a.estimatedWaitMinutes} min</strong>`}
                                </div>
                            </div>
                            <div class="text-end">
                                ${QL.statusBadge(a.status)}
                                <div class="d-flex gap-2 mt-3 flex-wrap justify-content-end">
                                    <a href="/student/my-token.html?id=${a.id}" class="btn-ql-outline btn-sm py-1 px-2">
                                        <i class="bi bi-ticket-detailed"></i> View Token
                                    </a>
                                    <a href="/student/queue.html?appointmentId=${a.id}" class="btn-ql-primary btn-sm py-1 px-2">
                                        <i class="bi bi-broadcast"></i> Track Queue
                                    </a>
                                </div>
                            </div>
                        </div>
                    </div>
                `).join('');
            }
        }

        // Available Services Grid
        if (servicesWrap) {
            if (!data.availableServices || data.availableServices.length === 0) {
                servicesWrap.innerHTML = `<div class="col-12"><div class="empty-state"><i class="bi bi-building"></i>No active services right now.</div></div>`;
            } else {
                servicesWrap.innerHTML = data.availableServices.map(s => `
                    <div class="col-md-6 col-xl-4">
                        <div class="ql-card d-flex flex-column">
                            <div class="d-flex justify-content-between align-items-start mb-2">
                                <div class="feature-icon-box mb-0"><i class="bi ${QL.escapeHtml(s.icon)}"></i></div>
                                <span class="status-badge status-active">${s.waitingCount} Waiting</span>
                            </div>
                            <h6 class="fw-bold mt-3 mb-1">${QL.escapeHtml(s.name)}</h6>
                            <p class="small muted-text flex-grow-1 mb-3">${QL.escapeHtml(s.description)}</p>
                            <div class="d-flex justify-content-between align-items-center pt-2 border-top small">
                                <span class="muted-text"><i class="bi bi-stopwatch me-1"></i>~${s.averageProcessingMinutes} min/token</span>
                                <a href="/student/booking.html?serviceId=${s.id}" class="btn-ql-primary btn-sm py-1 px-3">Book Now</a>
                            </div>
                        </div>
                    </div>
                `).join('');
            }
        }

        // Recent Appointments Table
        if (recentBody) {
            if (!data.recentAppointments || data.recentAppointments.length === 0) {
                recentBody.innerHTML = `<tr><td colspan="5" class="text-center py-4 muted-text">No appointments yet. Book your first token above!</td></tr>`;
            } else {
                recentBody.innerHTML = data.recentAppointments.map(a => `
                    <tr>
                        <td><span class="token-code-chip">${QL.escapeHtml(a.tokenNumber)}</span></td>
                        <td class="fw-medium">${QL.escapeHtml(a.serviceName)}</td>
                        <td>${QL.formatDate(a.bookingDate)} <span class="muted-text small">${QL.formatTime(a.bookingTime)}</span></td>
                        <td>${QL.statusBadge(a.status)}</td>
                        <td class="text-end">
                            <a href="/student/my-token.html?id=${a.id}" class="btn-ql-outline btn-sm py-1 px-2">View</a>
                        </td>
                    </tr>
                `).join('');
            }
        }
    } catch (err) {
        QL.toast(err.message || 'Failed to load dashboard.', 'error');
    }
}

async function loadStudentHistory() {
    const tbody = document.getElementById('historyTableBody');
    const filterSelect = document.getElementById('historyStatusFilter');
    let allRows = [];

    const render = () => {
        const status = filterSelect?.value || '';
        const filtered = status ? allRows.filter(r => r.status === status) : allRows;
        if (filtered.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="text-center py-4 muted-text">No matching appointment records found.</td></tr>`;
            return;
        }
        tbody.innerHTML = filtered.map(a => `
            <tr>
                <td><span class="token-code-chip">${QL.escapeHtml(a.tokenNumber)}</span></td>
                <td>
                    <div class="fw-semibold">${QL.escapeHtml(a.serviceName)}</div>
                    <div class="small muted-text">${QL.escapeHtml(a.notes || '')}</div>
                </td>
                <td>${QL.formatDate(a.bookingDate)}</td>
                <td>${QL.formatTime(a.bookingTime)}</td>
                <td>${QL.statusBadge(a.status)}</td>
                <td class="text-end text-nowrap">
                    <a href="/student/my-token.html?id=${a.id}" class="btn-ql-outline btn-sm py-1 px-2 me-1">Token</a>
                    ${(a.status === 'WAITING' || a.status === 'SERVING')
                        ? `<a href="/student/queue.html?appointmentId=${a.id}" class="btn-ql-primary btn-sm py-1 px-2 me-1">Track</a>` : ''}
                    ${a.status === 'WAITING'
                        ? `<button class="btn-ql-danger btn-sm py-1 px-2" data-cancel-id="${a.id}">Cancel</button>` : ''}
                </td>
            </tr>
        `).join('');

        tbody.querySelectorAll('[data-cancel-id]').forEach(btn => {
            btn.addEventListener('click', async () => {
                const ok = await QL.confirmDialog({
                    title: 'Cancel Appointment',
                    message: 'Are you sure you want to cancel this token? This cannot be undone.',
                    confirmText: 'Yes, Cancel Token',
                    danger: true
                });
                if (!ok) return;
                try {
                    await QL.put(`/api/appointments/${btn.dataset.cancelId}/cancel`);
                    QL.toast('Appointment cancelled successfully.', 'success');
                    await fetchRows();
                } catch (err) {
                    QL.toast(err.message, 'error');
                }
            });
        });
    };

    const fetchRows = async () => {
        try {
            allRows = await QL.get('/api/appointments/my');
            render();
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    };

    filterSelect?.addEventListener('change', render);
    await fetchRows();
}

async function loadMyTokenPage() {
    const container = document.getElementById('myTokenContainer');
    const params = new URLSearchParams(window.location.search);
    const requestedId = params.get('id');

    try {
        let token = null;
        if (requestedId) {
            token = await QL.get(`/api/appointments/${requestedId}`);
        } else {
            const list = await QL.get('/api/appointments/my');
            token = list.find(a => a.status === 'SERVING' || a.status === 'WAITING') || list[0];
        }

        if (!token) {
            container.innerHTML = `
                <div class="ql-panel"><div class="empty-state">
                    <i class="bi bi-ticket-perforated"></i>
                    <h5 class="fw-bold">No Tokens Yet</h5>
                    <p class="mb-3">Book a campus service appointment to generate your digital token.</p>
                    <a href="/student/booking.html" class="btn-ql-primary"><i class="bi bi-calendar-plus"></i>Book Appointment</a>
                </div></div>`;
            return;
        }

        container.innerHTML = `
            <div class="token-ticket">
                <div class="token-ticket-header">
                    <div class="small text-uppercase" style="letter-spacing: 0.12em; color: rgba(255,255,255,0.75);">
                        QueueLess Digital Token
                    </div>
                    <div class="token-ticket-value">${QL.escapeHtml(token.tokenNumber)}</div>
                    <div class="mt-2">${QL.statusBadge(token.status)}</div>
                </div>
                <div class="token-ticket-divider"></div>
                <div class="token-ticket-body">
                    <div class="token-detail-row">
                        <span class="token-detail-label">Student Name</span>
                        <span class="token-detail-value">${QL.escapeHtml(token.studentName)}</span>
                    </div>
                    <div class="token-detail-row">
                        <span class="token-detail-label">Student ID</span>
                        <span class="token-detail-value">${QL.escapeHtml(token.studentId || '-')}</span>
                    </div>
                    <div class="token-detail-row">
                        <span class="token-detail-label">Service</span>
                        <span class="token-detail-value">${QL.escapeHtml(token.serviceName)}</span>
                    </div>
                    <div class="token-detail-row">
                        <span class="token-detail-label">Booking Date</span>
                        <span class="token-detail-value">${QL.formatDate(token.bookingDate)}</span>
                    </div>
                    <div class="token-detail-row">
                        <span class="token-detail-label">Booking Time</span>
                        <span class="token-detail-value">${QL.formatTime(token.bookingTime)}</span>
                    </div>
                    <div class="token-detail-row">
                        <span class="token-detail-label">People Ahead</span>
                        <span class="token-detail-value">${token.status === 'WAITING' ? token.peopleAhead : 0}</span>
                    </div>
                    <div class="token-detail-row">
                        <span class="token-detail-label">Estimated Wait Time</span>
                        <span class="token-detail-value">${token.status === 'WAITING' ? token.estimatedWaitMinutes + ' min' : '—'}</span>
                    </div>
                    <div class="d-flex gap-2 mt-4 flex-wrap justify-content-center">
                        <a href="/student/queue.html?appointmentId=${token.id}" class="btn-ql-primary">
                            <i class="bi bi-broadcast"></i>Track Live Queue
                        </a>
                        <button type="button" class="btn-ql-outline" onclick="window.print()">
                            <i class="bi bi-printer"></i>Print Token
                        </button>
                        ${token.status === 'WAITING'
                            ? `<button type="button" class="btn-ql-danger" id="cancelMyTokenBtn"><i class="bi bi-x-circle"></i> Cancel</button>`
                            : ''}
                    </div>
                </div>
            </div>
        `;

        const cancelBtn = document.getElementById('cancelMyTokenBtn');
        cancelBtn?.addEventListener('click', async () => {
            const ok = await QL.confirmDialog({
                title: 'Cancel Token',
                message: `Cancel token ${token.tokenNumber} for ${token.serviceName}?`,
                confirmText: 'Cancel Token',
                danger: true
            });
            if (!ok) return;
            try {
                await QL.put(`/api/appointments/${token.id}/cancel`);
                QL.toast('Token cancelled.', 'success');
                await loadMyTokenPage();
            } catch (err) {
                QL.toast(err.message, 'error');
            }
        });
    } catch (err) {
        QL.toast(err.message || 'Unable to load token.', 'error');
    }
}

async function initStudentProfile() {
    const profileForm = document.getElementById('profileForm');
    const passwordForm = document.getElementById('changePasswordForm');

    try {
        const p = await QL.get('/api/student/profile');
        document.getElementById('fullName').value = p.fullName || '';
        document.getElementById('studentId').value = p.studentId || '';
        document.getElementById('email').value = p.email || '';
        document.getElementById('phone').value = p.phone || '';
        document.getElementById('department').value = p.department || '';
        document.getElementById('yearOfStudy').value = p.yearOfStudy || '';
        document.getElementById('registeredOn').textContent = QL.formatDate(p.createdAt);
    } catch (err) {
        QL.toast(err.message, 'error');
    }

    profileForm?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const updated = await QL.put('/api/student/profile', {
                fullName: document.getElementById('fullName').value.trim(),
                phone: document.getElementById('phone').value.trim(),
                department: document.getElementById('department').value,
                yearOfStudy: document.getElementById('yearOfStudy').value
            });
            QL.populateUserUI(updated);
            QL.toast('Profile updated successfully.', 'success');
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    });

    passwordForm?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const currentPassword = document.getElementById('currentPassword').value;
        const newPassword = document.getElementById('newPassword').value;
        const confirmPassword = document.getElementById('confirmPassword').value;
        if (newPassword !== confirmPassword) {
            QL.toast('New passwords do not match.', 'error');
            return;
        }
        try {
            const res = await QL.put('/api/student/password', { currentPassword, newPassword, confirmPassword });
            QL.toast(res.message, 'success');
            passwordForm.reset();
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    });
}

function setText(id, val) {
    const el = document.getElementById(id);
    if (el) el.textContent = val;
}

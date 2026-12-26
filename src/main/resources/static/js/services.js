/* ============================================================================
   QueueLess – Services Directory (Landing + Student Portal)
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const page = document.body.dataset.page;
    if (page === 'landing') {
        await loadLandingContent();
    } else if (page === 'student-services') {
        const user = await QL.requireAuth('ROLE_STUDENT');
        if (!user) return;
        await loadStudentServices();
    }
});

async function loadLandingContent() {
    // Public Stats from Backend
    try {
        const stats = await QL.get('/api/public/stats');
        setEl('statServices', stats.activeServices ?? 5);
        setEl('statStudents', stats.registeredStudents ?? 0);
        setEl('statAppointments', stats.totalAppointments ?? 0);
        setEl('statCompleted', stats.completedAppointments ?? 0);
    } catch (_) {
        // Leave defaults if server is starting
    }

    // Available Services Cards
    const grid = document.getElementById('landingServicesGrid');
    if (!grid) return;
    try {
        const services = await QL.get('/api/services');
        if (!services.length) {
            grid.innerHTML = `<div class="col-12 text-center muted-text">Campus services will appear here shortly.</div>`;
            return;
        }
        grid.innerHTML = services.map(s => `
            <div class="col-md-6 col-lg-4">
                <div class="ql-card d-flex flex-column">
                    <div class="d-flex justify-content-between align-items-start">
                        <div class="feature-icon-box"><i class="bi ${QL.escapeHtml(s.icon)}"></i></div>
                        <span class="status-badge status-active">${s.active ? 'Open' : 'Closed'}</span>
                    </div>
                    <h5 class="fw-bold mb-2">${QL.escapeHtml(s.name)}</h5>
                    <p class="muted-text small flex-grow-1 mb-3">${QL.escapeHtml(s.description)}</p>
                    <div class="d-flex justify-content-between align-items-center pt-3 border-top small">
                        <span class="muted-text"><i class="bi bi-clock me-1"></i>~${s.averageProcessingMinutes} min avg</span>
                        <a href="/login.html" class="fw-semibold" style="color: var(--accent-rose);">
                            Book Token <i class="bi bi-arrow-right"></i>
                        </a>
                    </div>
                </div>
            </div>
        `).join('');
    } catch (_) {
        grid.innerHTML = `<div class="col-12 text-center muted-text">Unable to load live services right now.</div>`;
    }
}

async function loadStudentServices() {
    const grid = document.getElementById('servicesCatalogGrid');
    const searchInput = document.getElementById('serviceSearchInput');
    let services = [];

    const render = () => {
        const q = (searchInput?.value || '').trim().toLowerCase();
        const filtered = services.filter(s =>
            s.name.toLowerCase().includes(q) || s.description.toLowerCase().includes(q)
        );
        if (!filtered.length) {
            grid.innerHTML = `<div class="col-12"><div class="empty-state"><i class="bi bi-search"></i>No services matched your search.</div></div>`;
            return;
        }
        grid.innerHTML = filtered.map(s => `
            <div class="col-md-6 col-xl-4">
                <div class="ql-card d-flex flex-column">
                    <div class="d-flex justify-content-between align-items-start mb-3">
                        <div class="feature-icon-box mb-0"><i class="bi ${QL.escapeHtml(s.icon)}"></i></div>
                        <span class="token-code-chip">${QL.escapeHtml(s.code)}</span>
                    </div>
                    <h5 class="fw-bold mb-2">${QL.escapeHtml(s.name)}</h5>
                    <p class="small muted-text flex-grow-1 mb-3">${QL.escapeHtml(s.description)}</p>
                    <div class="row g-2 text-center mb-3">
                        <div class="col-4">
                            <div class="p-2 rounded-3" style="background: var(--light-pink-bg);">
                                <div class="fw-bold small">${s.averageProcessingMinutes}m</div>
                                <div class="muted-text" style="font-size: 0.7rem;">Avg Time</div>
                            </div>
                        </div>
                        <div class="col-4">
                            <div class="p-2 rounded-3" style="background: var(--soft-lavender-light);">
                                <div class="fw-bold small">${s.waitingCount}</div>
                                <div class="muted-text" style="font-size: 0.7rem;">Waiting</div>
                            </div>
                        </div>
                        <div class="col-4">
                            <div class="p-2 rounded-3" style="background: var(--success-bg);">
                                <div class="fw-bold small">${Math.max(0, s.dailyCapacity - s.todayBookedCount)}</div>
                                <div class="muted-text" style="font-size: 0.7rem;">Slots Left</div>
                            </div>
                        </div>
                    </div>
                    <div class="d-flex gap-2">
                        <a href="/student/booking.html?serviceId=${s.id}" class="btn-ql-primary flex-grow-1 btn-sm">
                            <i class="bi bi-ticket-perforated"></i>Book Now
                        </a>
                        <a href="/student/queue.html?serviceId=${s.id}" class="btn-ql-outline btn-sm">
                            <i class="bi bi-eye"></i>Queue
                        </a>
                    </div>
                </div>
            </div>
        `).join('');
    };

    try {
        services = await QL.get('/api/services');
        render();
    } catch (err) {
        QL.toast(err.message, 'error');
    }

    searchInput?.addEventListener('input', render);
}

function setEl(id, val) {
    const el = document.getElementById(id);
    if (el) el.textContent = val;
}

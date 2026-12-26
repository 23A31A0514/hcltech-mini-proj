/* ============================================================================
   QueueLess – Live Queue Tracking (Auto-refresh every 10 seconds)
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const user = await QL.requireAuth('ROLE_STUDENT');
    if (!user) return;

    const params = new URLSearchParams(window.location.search);
    let activeAppointmentId = params.get('appointmentId');
    let activeServiceId = params.get('serviceId');
    const serviceSelect = document.getElementById('queueServiceSelect');
    const lastUpdatedEl = document.getElementById('queueLastUpdated');
    const contentEl = document.getElementById('liveQueueContent');
    let refreshTimer = null;

    // Load services for dropdown
    let services = [];
    let myAppointments = [];
    try {
        [services, myAppointments] = await Promise.all([
            QL.get('/api/services'),
            QL.get('/api/appointments/my')
        ]);
        serviceSelect.innerHTML = services.map(s =>
            `<option value="${s.id}">${QL.escapeHtml(s.name)} (${QL.escapeHtml(s.code)})</option>`
        ).join('');

        // Pick default active appointment if none specified
        if (!activeAppointmentId && !activeServiceId) {
            const live = myAppointments.find(a => a.status === 'SERVING' || a.status === 'WAITING');
            if (live) {
                activeAppointmentId = String(live.id);
                activeServiceId = String(live.serviceId);
            } else if (services.length > 0) {
                activeServiceId = String(services[0].id);
            }
        }
        if (activeServiceId) {
            serviceSelect.value = activeServiceId;
        }
    } catch (err) {
        QL.toast(err.message, 'error');
    }

    serviceSelect?.addEventListener('change', () => {
        activeAppointmentId = null;
        activeServiceId = serviceSelect.value;
        // If student has an active appointment for this service today, highlight it
        const matching = myAppointments.find(a =>
            String(a.serviceId) === activeServiceId &&
            (a.status === 'WAITING' || a.status === 'SERVING')
        );
        if (matching) activeAppointmentId = String(matching.id);
        fetchQueue();
    });

    async function fetchQueue() {
        try {
            let q;
            if (activeAppointmentId) {
                q = await QL.get(`/api/queue/my-position/${activeAppointmentId}`);
                if (serviceSelect && q.serviceId) serviceSelect.value = String(q.serviceId);
            } else if (activeServiceId || serviceSelect.value) {
                const sid = activeServiceId || serviceSelect.value;
                q = await QL.get(`/api/queue/service/${sid}`);
            } else {
                return;
            }
            renderQueue(q);
            if (lastUpdatedEl) {
                lastUpdatedEl.textContent = `Updated ${new Date().toLocaleTimeString()}`;
            }
        } catch (err) {
            contentEl.innerHTML = `<div class="ql-panel"><div class="empty-state"><i class="bi bi-exclamation-circle"></i>${QL.escapeHtml(err.message)}</div></div>`;
        }
    }

    function renderQueue(q) {
        if (!q.activeQueue && !q.myTokenNumber) {
            contentEl.innerHTML = `
                <div class="ql-panel">
                    <div class="empty-state py-5">
                        <i class="bi bi-cup-hot"></i>
                        <h5 class="fw-bold mb-1">No Active Queue</h5>
                        <p class="small mb-3">There are currently no waiting or serving tokens for <strong>${QL.escapeHtml(q.serviceName)}</strong> today.</p>
                        <a href="/student/booking.html?serviceId=${q.serviceId}" class="btn-ql-primary">
                            <i class="bi bi-plus-circle"></i>Book First Token
                        </a>
                    </div>
                </div>`;
            return;
        }

        const myHighlight = q.myTokenNumber ? `
            <div class="ql-panel mb-4" style="border-color: var(--baby-pink);">
                <div class="ql-panel-body">
                    <div class="row g-3 align-items-center">
                        <div class="col-md-3 text-center text-md-start">
                            <div class="small muted-text text-uppercase fw-semibold">Your Token</div>
                            <div class="fs-1 fw-bold" style="color: var(--dark-plum); font-family: 'Poppins', sans-serif;">
                                ${QL.escapeHtml(q.myTokenNumber)}
                            </div>
                            ${QL.statusBadge(q.myStatus)}
                        </div>
                        <div class="col-md-3 text-center">
                            <div class="small muted-text text-uppercase fw-semibold">Currently Serving</div>
                            <div class="fs-2 fw-bold" style="color: var(--accent-rose); font-family: 'Poppins', sans-serif;">
                                ${QL.escapeHtml(q.currentlyServingToken || '—')}
                            </div>
                        </div>
                        <div class="col-md-3 text-center">
                            <div class="small muted-text text-uppercase fw-semibold">People Ahead</div>
                            <div class="fs-2 fw-bold" style="color: var(--dark-plum); font-family: 'Poppins', sans-serif;">
                                ${q.peopleAhead}
                            </div>
                        </div>
                        <div class="col-md-3 text-center">
                            <div class="small muted-text text-uppercase fw-semibold">Est. Wait Time</div>
                            <div class="fs-2 fw-bold" style="color: var(--dark-plum); font-family: 'Poppins', sans-serif;">
                                ${q.estimatedWaitMinutes} <span class="fs-6 muted-text">min</span>
                            </div>
                        </div>
                    </div>
                    <div class="mt-4">
                        <div class="d-flex justify-content-between small mb-1">
                            <span class="fw-semibold" style="color: var(--dark-plum);">${QL.escapeHtml(q.queueMessage)}</span>
                            <span class="muted-text">${q.progressPercent}%</span>
                        </div>
                        <div class="queue-progress-wrap">
                            <div class="queue-progress-bar" style="width: ${q.progressPercent}%;"></div>
                        </div>
                    </div>
                </div>
            </div>
        ` : '';

        const waitingRows = (q.waitingList || []).length > 0
            ? q.waitingList.map(w => `
                <tr class="${w.tokenNumber === q.myTokenNumber ? 'table-light' : ''}">
                    <td><strong>#${w.position}</strong></td>
                    <td><span class="token-code-chip">${QL.escapeHtml(w.tokenNumber)}</span> ${w.tokenNumber === q.myTokenNumber ? '<span class="status-badge status-serving ms-1">You</span>' : ''}</td>
                    <td>${QL.formatTime(w.bookingTime)}</td>
                    <td>${QL.statusBadge(w.status)}</td>
                </tr>
            `).join('')
            : `<tr><td colspan="4" class="text-center py-4 muted-text">No tokens waiting right now.</td></tr>`;

        contentEl.innerHTML = `
            ${myHighlight}
            <div class="row g-3 mb-4">
                <div class="col-sm-6 col-xl-3">
                    <div class="stat-card">
                        <div class="stat-icon lavender"><i class="bi bi-broadcast"></i></div>
                        <div>
                            <div class="stat-number">${QL.escapeHtml(q.currentlyServingToken || '—')}</div>
                            <div class="stat-caption">Now Serving</div>
                        </div>
                    </div>
                </div>
                <div class="col-sm-6 col-xl-3">
                    <div class="stat-card">
                        <div class="stat-icon amber"><i class="bi bi-hourglass-split"></i></div>
                        <div>
                            <div class="stat-number">${q.waitingCount}</div>
                            <div class="stat-caption">Waiting Tokens</div>
                        </div>
                    </div>
                </div>
                <div class="col-sm-6 col-xl-3">
                    <div class="stat-card">
                        <div class="stat-icon green"><i class="bi bi-check2-circle"></i></div>
                        <div>
                            <div class="stat-number">${q.completedCount}</div>
                            <div class="stat-caption">Completed Today</div>
                        </div>
                    </div>
                </div>
                <div class="col-sm-6 col-xl-3">
                    <div class="stat-card">
                        <div class="stat-icon pink"><i class="bi bi-stopwatch"></i></div>
                        <div>
                            <div class="stat-number">${q.averageProcessingMinutes}m</div>
                            <div class="stat-caption">Avg. Processing</div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="ql-panel">
                <div class="ql-panel-header">
                    <h6 class="ql-panel-title"><i class="bi bi-list-ol me-2"></i>Waiting Queue — ${QL.escapeHtml(q.serviceName)}</h6>
                    <span class="small muted-text">${QL.formatDate(q.date)}</span>
                </div>
                <div class="table-responsive">
                    <table class="ql-table">
                        <thead>
                            <tr>
                                <th>Position</th>
                                <th>Token Number</th>
                                <th>Booked At</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>${waitingRows}</tbody>
                    </table>
                </div>
            </div>
        `;
    }

    document.getElementById('refreshQueueBtn')?.addEventListener('click', fetchQueue);

    await fetchQueue();
    // Auto-refresh every 10 seconds
    refreshTimer = setInterval(fetchQueue, 10000);
    window.addEventListener('beforeunload', () => clearInterval(refreshTimer));
});

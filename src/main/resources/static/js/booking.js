/* ============================================================================
   QueueLess – Appointment Booking & Token Generation
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const user = await QL.requireAuth('ROLE_STUDENT');
    if (!user) return;

    const select = document.getElementById('serviceId');
    const dateInput = document.getElementById('bookingDate');
    const infoCard = document.getElementById('selectedServiceInfo');
    const form = document.getElementById('bookingForm');
    const resultBox = document.getElementById('bookingConfirmationBox');

    const today = QL.todayISO();
    const maxDate = new Date();
    maxDate.setDate(maxDate.getDate() + 14);
    dateInput.min = today;
    dateInput.max = maxDate.toISOString().split('T')[0];
    dateInput.value = today;

    let services = [];
    const params = new URLSearchParams(window.location.search);
    const preselectId = params.get('serviceId');

    try {
        services = await QL.get('/api/services');
        select.innerHTML = `<option value="">-- Choose a campus service --</option>` +
            services.map(s => `<option value="${s.id}">${QL.escapeHtml(s.name)} (${QL.escapeHtml(s.code)})</option>`).join('');

        if (preselectId) {
            select.value = preselectId;
            updateServicePreview();
        }
    } catch (err) {
        QL.toast(err.message || 'Could not load services.', 'error');
    }

    select.addEventListener('change', updateServicePreview);

    function updateServicePreview() {
        const s = services.find(item => String(item.id) === select.value);
        if (!s) {
            infoCard.innerHTML = `
                <div class="empty-state py-4">
                    <i class="bi bi-cursor"></i>
                    <p class="small mb-0">Select a service on the left to view live queue details and processing time.</p>
                </div>`;
            return;
        }
        const slotsLeft = Math.max(0, s.dailyCapacity - s.todayBookedCount);
        infoCard.innerHTML = `
            <div class="d-flex align-items-center gap-3 mb-3">
                <div class="feature-icon-box mb-0"><i class="bi ${QL.escapeHtml(s.icon)}"></i></div>
                <div>
                    <h6 class="fw-bold mb-0">${QL.escapeHtml(s.name)}</h6>
                    <span class="token-code-chip mt-1">Prefix: ${QL.escapeHtml(s.code)}</span>
                </div>
            </div>
            <p class="small muted-text mb-3">${QL.escapeHtml(s.description)}</p>
            <div class="token-detail-row"><span class="token-detail-label">Average Processing</span><span class="token-detail-value">${s.averageProcessingMinutes} minutes</span></div>
            <div class="token-detail-row"><span class="token-detail-label">Daily Capacity</span><span class="token-detail-value">${s.dailyCapacity} tokens</span></div>
            <div class="token-detail-row"><span class="token-detail-label">Booked Today</span><span class="token-detail-value">${s.todayBookedCount} / ${s.dailyCapacity}</span></div>
            <div class="token-detail-row"><span class="token-detail-label">Currently Waiting</span><span class="token-detail-value">${s.waitingCount}</span></div>
            <div class="token-detail-row"><span class="token-detail-label">Currently Serving</span><span class="token-detail-value">${s.currentlyServingToken || 'None'}</span></div>
            <div class="mt-3">
                <span class="status-badge ${slotsLeft > 0 ? 'status-active' : 'status-cancelled'}">
                    ${slotsLeft > 0 ? `${slotsLeft} slots available today` : 'Daily capacity full'}
                </span>
            </div>
        `;
    }

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const btn = form.querySelector('button[type="submit"]');
        const serviceId = Number(select.value);
        if (!serviceId) {
            QL.toast('Please select a campus service.', 'warning');
            return;
        }

        btn.disabled = true;
        btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2"></span>Generating Token...`;

        try {
            const booked = await QL.post('/api/appointments/book', {
                serviceId,
                bookingDate: dateInput.value,
                notes: document.getElementById('notes').value.trim()
            });

            QL.toast(`Token ${booked.tokenNumber} booked successfully!`, 'success');
            resultBox.classList.remove('d-none');
            resultBox.innerHTML = `
                <div class="token-ticket mt-4">
                    <div class="token-ticket-header">
                        <div class="small text-uppercase" style="letter-spacing: 0.12em; opacity: 0.8;">Booking Confirmed</div>
                        <div class="token-ticket-value">${QL.escapeHtml(booked.tokenNumber)}</div>
                        ${QL.statusBadge(booked.status)}
                    </div>
                    <div class="token-ticket-divider"></div>
                    <div class="token-ticket-body">
                        <div class="token-detail-row"><span class="token-detail-label">Service</span><span class="token-detail-value">${QL.escapeHtml(booked.serviceName)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Date</span><span class="token-detail-value">${QL.formatDate(booked.bookingDate)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Time</span><span class="token-detail-value">${QL.formatTime(booked.bookingTime)}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">People Ahead</span><span class="token-detail-value">${booked.peopleAhead}</span></div>
                        <div class="token-detail-row"><span class="token-detail-label">Est. Wait</span><span class="token-detail-value">${booked.estimatedWaitMinutes} minutes</span></div>
                        <div class="d-flex gap-2 justify-content-center mt-4 flex-wrap">
                            <a href="/student/my-token.html?id=${booked.id}" class="btn-ql-outline">View Token Card</a>
                            <a href="/student/queue.html?appointmentId=${booked.id}" class="btn-ql-primary">Track Live Queue</a>
                        </div>
                    </div>
                </div>
            `;
            resultBox.scrollIntoView({ behavior: 'smooth', block: 'center' });
            services = await QL.get('/api/services');
            updateServicePreview();
        } catch (err) {
            QL.toast(err.message || 'Booking failed.', 'error');
        } finally {
            btn.disabled = false;
            btn.innerHTML = `<i class="bi bi-ticket-perforated"></i> Book Token`;
        }
    });
});

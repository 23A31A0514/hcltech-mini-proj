/* ============================================================================
   QueueLess – Admin Dashboard Logic (Live KPIs + Real Chart.js Data)
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const user = await QL.requireAuth('ROLE_ADMIN');
    if (!user) return;

    let dailyChart = null;
    let serviceChart = null;

    try {
        const [dash, dailyData, serviceData] = await Promise.all([
            QL.get('/api/admin/dashboard'),
            QL.get('/api/admin/analytics/daily?days=7'),
            QL.get('/api/admin/analytics/services')
        ]);

        setText('statTotalStudents', dash.totalStudents);
        setText('statTodayAppointments', dash.todayAppointments);
        setText('statWaiting', dash.waitingAppointments);
        setText('statServing', dash.servingAppointments);
        setText('statCompleted', dash.completedAppointments);
        setText('statCancelled', dash.cancelledAppointments);
        setText('mostUsedServiceName', dash.mostUsedServiceName);
        setText('mostUsedServiceCount', `${dash.mostUsedServiceCount} bookings`);

        // Live Service Queue Overview
        const qBody = document.getElementById('adminQueueStatusBody');
        if (qBody) {
            qBody.innerHTML = (dash.serviceQueues || []).map(s => `
                <tr>
                    <td class="fw-semibold"><i class="bi ${QL.escapeHtml(s.icon)} me-2" style="color: var(--accent-rose);"></i>${QL.escapeHtml(s.name)}</td>
                    <td><span class="token-code-chip">${QL.escapeHtml(s.currentlyServingToken || '—')}</span></td>
                    <td><strong>${s.waitingCount}</strong> waiting</td>
                    <td>${s.todayBookedCount} / ${s.dailyCapacity}</td>
                    <td>${s.active ? '<span class="status-badge status-active">Active</span>' : '<span class="status-badge status-inactive">Inactive</span>'}</td>
                </tr>
            `).join('');
        }

        // Recent Appointments
        const rBody = document.getElementById('adminRecentAppointmentsBody');
        if (rBody) {
            if (!dash.recentAppointments || dash.recentAppointments.length === 0) {
                rBody.innerHTML = `<tr><td colspan="5" class="text-center py-4 muted-text">No appointments recorded yet.</td></tr>`;
            } else {
                rBody.innerHTML = dash.recentAppointments.map(a => `
                    <tr>
                        <td><span class="token-code-chip">${QL.escapeHtml(a.tokenNumber)}</span></td>
                        <td>
                            <div class="fw-semibold">${QL.escapeHtml(a.studentName)}</div>
                            <div class="small muted-text">${QL.escapeHtml(a.studentId || '')}</div>
                        </td>
                        <td>${QL.escapeHtml(a.serviceName)}</td>
                        <td>${QL.formatDate(a.bookingDate)}</td>
                        <td>${QL.statusBadge(a.status)}</td>
                    </tr>
                `).join('');
            }
        }

        // Chart.js: Daily Bookings
        const dailyCanvas = document.getElementById('dailyBookingsChart');
        if (dailyCanvas && typeof Chart !== 'undefined') {
            dailyChart?.destroy();
            dailyChart = new Chart(dailyCanvas, {
                type: 'bar',
                data: {
                    labels: dailyData.map(d => QL.formatDate(d.date)),
                    datasets: [{
                        label: 'Appointments',
                        data: dailyData.map(d => d.count),
                        backgroundColor: 'rgba(217, 108, 157, 0.78)',
                        hoverBackgroundColor: '#351C35',
                        borderRadius: 10,
                        maxBarThickness: 42
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        y: { beginAtZero: true, ticks: { precision: 0, color: '#897B88' }, grid: { color: '#F0DFE8' } },
                        x: { ticks: { color: '#897B88' }, grid: { display: false } }
                    }
                }
            });
        }

        // Chart.js: Service Distribution
        const serviceCanvas = document.getElementById('serviceDistributionChart');
        if (serviceCanvas && typeof Chart !== 'undefined') {
            serviceChart?.destroy();
            const colors = ['#351C35', '#D96C9D', '#F8C8DC', '#B497D6', '#E7A64B', '#319B78'];
            serviceChart = new Chart(serviceCanvas, {
                type: 'doughnut',
                data: {
                    labels: serviceData.map(s => s.serviceName),
                    datasets: [{
                        data: serviceData.map(s => s.count),
                        backgroundColor: colors,
                        borderWidth: 2,
                        borderColor: '#FFF9FC'
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    cutout: '62%',
                    plugins: {
                        legend: {
                            position: 'bottom',
                            labels: { color: '#302431', padding: 14, usePointStyle: true }
                        }
                    }
                }
            });
        }
    } catch (err) {
        QL.toast(err.message || 'Failed to load admin dashboard.', 'error');
    }

    function setText(id, val) {
        const el = document.getElementById(id);
        if (el) el.textContent = val;
    }
});

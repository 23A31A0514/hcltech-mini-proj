/* ============================================================================
   QueueLess – Admin Analytics Page (Real Backend Chart.js Data)
   ============================================================================ */

document.addEventListener('DOMContentLoaded', async () => {
    const user = await QL.requireAuth('ROLE_ADMIN');
    if (!user) return;

    const rangeSelect = document.getElementById('analyticsRangeSelect');
    let dailyChart = null;
    let serviceBarChart = null;
    let statusPieChart = null;

    async function load() {
        const days = Number(rangeSelect?.value || 7);
        try {
            const [dash, daily, services] = await Promise.all([
                QL.get('/api/admin/dashboard'),
                QL.get(`/api/admin/analytics/daily?days=${days}`),
                QL.get('/api/admin/analytics/services')
            ]);

            document.getElementById('anTotalBookings').textContent = dash.totalAppointments;
            document.getElementById('anMostUsed').textContent = dash.mostUsedServiceName;
            document.getElementById('anCompleted').textContent = dash.completedAppointments;
            document.getElementById('anStudents').textContent = dash.totalStudents;

            dailyChart?.destroy();
            dailyChart = new Chart(document.getElementById('anDailyChart'), {
                type: 'line',
                data: {
                    labels: daily.map(d => QL.formatDate(d.date)),
                    datasets: [{
                        label: 'Daily Bookings',
                        data: daily.map(d => d.count),
                        borderColor: '#D96C9D',
                        backgroundColor: 'rgba(248, 200, 220, 0.35)',
                        tension: 0.38,
                        fill: true,
                        pointBackgroundColor: '#351C35',
                        pointRadius: 4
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

            serviceBarChart?.destroy();
            serviceBarChart = new Chart(document.getElementById('anServiceChart'), {
                type: 'bar',
                data: {
                    labels: services.map(s => s.serviceName),
                    datasets: [{
                        label: 'Total Bookings',
                        data: services.map(s => s.count),
                        backgroundColor: ['#351C35', '#D96C9D', '#B497D6', '#F8C8DC', '#E7A64B', '#319B78'],
                        borderRadius: 10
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

            statusPieChart?.destroy();
            statusPieChart = new Chart(document.getElementById('anStatusChart'), {
                type: 'doughnut',
                data: {
                    labels: ['Waiting Today', 'Serving Today', 'Completed (All)', 'Cancelled (All)'],
                    datasets: [{
                        data: [dash.waitingAppointments, dash.servingAppointments, dash.completedAppointments, dash.cancelledAppointments],
                        backgroundColor: ['#E7A64B', '#351C35', '#319B78', '#DC647A'],
                        borderColor: '#FFF9FC',
                        borderWidth: 2
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    cutout: '60%',
                    plugins: { legend: { position: 'bottom', labels: { usePointStyle: true } } }
                }
            });

            const tbl = document.getElementById('anServiceTableBody');
            if (tbl) {
                const total = services.reduce((acc, s) => acc + s.count, 0) || 1;
                tbl.innerHTML = services.map(s => `
                    <tr>
                        <td><span class="token-code-chip">${QL.escapeHtml(s.serviceCode)}</span></td>
                        <td class="fw-semibold">${QL.escapeHtml(s.serviceName)}</td>
                        <td>${s.count}</td>
                        <td>${Math.round((s.count * 100) / total)}%</td>
                    </tr>
                `).join('');
            }
        } catch (err) {
            QL.toast(err.message, 'error');
        }
    }

    rangeSelect?.addEventListener('change', load);
    await load();
});

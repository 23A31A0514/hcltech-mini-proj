/* ============================================================================
   QueueLess – Shared REST API Helper, Toast, Modal & Layout Utilities
   ============================================================================ */

const QL = (() => {
    const BASE_URL = '';

    async function request(path, options = {}) {
        const config = {
            credentials: 'same-origin',
            headers: {
                'Accept': 'application/json',
                ...(options.body ? { 'Content-Type': 'application/json' } : {}),
                ...(options.headers || {})
            },
            ...options
        };

        if (config.body && typeof config.body !== 'string') {
            config.body = JSON.stringify(config.body);
        }

        const res = await fetch(`${BASE_URL}${path}`, config);
        const contentType = res.headers.get('content-type') || '';
        const data = contentType.includes('application/json') ? await res.json() : null;

        if (!res.ok) {
            const err = new Error(data?.message || `Request failed (${res.status})`);
            err.status = res.status;
            err.data = data;
            throw err;
        }
        return data;
    }

    function get(path) {
        return request(path, { method: 'GET' });
    }

    function post(path, body) {
        return request(path, { method: 'POST', body });
    }

    function put(path, body) {
        return request(path, { method: 'PUT', body });
    }

    function del(path) {
        return request(path, { method: 'DELETE' });
    }

    function ensureToastContainer() {
        let container = document.getElementById('ql-toast-container');
        if (!container) {
            container = document.createElement('div');
            container.id = 'ql-toast-container';
            container.className = 'ql-toast-container';
            document.body.appendChild(container);
        }
        return container;
    }

    function toast(message, type = 'info') {
        const container = ensureToastContainer();
        const icons = {
            success: 'bi-check-circle-fill',
            error: 'bi-exclamation-circle-fill',
            warning: 'bi-exclamation-triangle-fill',
            info: 'bi-info-circle-fill'
        };
        const el = document.createElement('div');
        el.className = `ql-toast ${type}`;
        el.innerHTML = `
            <i class="bi ${icons[type] || icons.info} toast-icon"></i>
            <div class="flex-grow-1">${escapeHtml(message)}</div>
            <button type="button" class="btn-close btn-sm" aria-label="Close"></button>
        `;
        el.querySelector('.btn-close').addEventListener('click', () => el.remove());
        container.appendChild(el);
        setTimeout(() => {
            el.style.opacity = '0';
            el.style.transform = 'translateX(20px)';
            setTimeout(() => el.remove(), 220);
        }, 4200);
    }

    function confirmDialog({ title = 'Confirm Action', message = 'Are you sure?', confirmText = 'Confirm', danger = false }) {
        return new Promise((resolve) => {
            let modalEl = document.getElementById('qlConfirmModal');
            if (!modalEl) {
                modalEl = document.createElement('div');
                modalEl.id = 'qlConfirmModal';
                modalEl.className = 'modal fade';
                modalEl.tabIndex = -1;
                modalEl.innerHTML = `
                    <div class="modal-dialog modal-dialog-centered">
                        <div class="modal-content">
                            <div class="modal-header">
                                <h5 class="modal-title fw-bold" id="qlConfirmTitle"></h5>
                                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                            </div>
                            <div class="modal-body" id="qlConfirmMessage"></div>
                            <div class="modal-footer">
                                <button type="button" class="btn-ql-outline" data-bs-dismiss="modal">Cancel</button>
                                <button type="button" id="qlConfirmOkBtn"></button>
                            </div>
                        </div>
                    </div>
                `;
                document.body.appendChild(modalEl);
            }

            modalEl.querySelector('#qlConfirmTitle').textContent = title;
            modalEl.querySelector('#qlConfirmMessage').textContent = message;
            const okBtn = modalEl.querySelector('#qlConfirmOkBtn');
            okBtn.textContent = confirmText;
            okBtn.className = danger ? 'btn-ql-danger' : 'btn-ql-primary';

            const bsModal = bootstrap.Modal.getOrCreateInstance(modalEl);
            let decided = false;

            const onConfirm = () => {
                decided = true;
                bsModal.hide();
                cleanup();
                resolve(true);
            };
            const onHidden = () => {
                cleanup();
                if (!decided) resolve(false);
            };
            const cleanup = () => {
                okBtn.removeEventListener('click', onConfirm);
                modalEl.removeEventListener('hidden.bs.modal', onHidden);
            };

            okBtn.addEventListener('click', onConfirm);
            modalEl.addEventListener('hidden.bs.modal', onHidden);
            bsModal.show();
        });
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#039;');
    }

    function statusBadge(status) {
        const s = (status || '').toUpperCase();
        const cls = s === 'WAITING' ? 'status-waiting'
            : s === 'SERVING' ? 'status-serving'
            : s === 'COMPLETED' ? 'status-completed'
            : 'status-cancelled';
        const icon = s === 'WAITING' ? 'bi-hourglass-split'
            : s === 'SERVING' ? 'bi-broadcast'
            : s === 'COMPLETED' ? 'bi-check2-circle'
            : 'bi-x-circle';
        return `<span class="status-badge ${cls}"><i class="bi ${icon}"></i>${escapeHtml(s)}</span>`;
    }

    function formatDate(dateStr) {
        if (!dateStr) return '-';
        const d = new Date(dateStr.includes('T') ? dateStr : `${dateStr}T00:00:00`);
        if (isNaN(d)) return dateStr;
        return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
    }

    function formatTime(timeStr) {
        if (!timeStr) return '-';
        const parts = timeStr.split(':');
        if (parts.length < 2) return timeStr;
        let h = parseInt(parts[0], 10);
        const m = parts[1];
        const ampm = h >= 12 ? 'PM' : 'AM';
        h = h % 12 || 12;
        return `${h}:${m} ${ampm}`;
    }

    function initials(name) {
        if (!name) return 'U';
        const parts = name.trim().split(/\s+/);
        return parts.slice(0, 2).map(p => p[0].toUpperCase()).join('');
    }

    function todayISO() {
        const now = new Date();
        const offset = now.getTimezoneOffset();
        const local = new Date(now.getTime() - offset * 60000);
        return local.toISOString().split('T')[0];
    }

    async function requireAuth(requiredRole) {
        try {
            const user = await get('/api/auth/me');
            if (requiredRole && (!user.roles || !user.roles.includes(requiredRole))) {
                toast('Access restricted. Redirecting to login...', 'warning');
                setTimeout(() => {
                    window.location.href = requiredRole === 'ROLE_ADMIN' ? '/admin-login.html' : '/login.html';
                }, 900);
                return null;
            }
            populateUserUI(user);
            initSidebarToggle();
            initLogoutButtons();
            return user;
        } catch (err) {
            window.location.href = requiredRole === 'ROLE_ADMIN' ? '/admin-login.html' : '/login.html';
            return null;
        }
    }

    function populateUserUI(user) {
        document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.fullName);
        document.querySelectorAll('[data-user-email]').forEach(el => el.textContent = user.email);
        document.querySelectorAll('[data-user-avatar]').forEach(el => el.textContent = initials(user.fullName));
        document.querySelectorAll('[data-user-student-id]').forEach(el => el.textContent = user.studentId || 'ADMIN');
    }

    function initSidebarToggle() {
        const btn = document.getElementById('sidebarToggleBtn');
        const sidebar = document.getElementById('qlSidebar');
        const backdrop = document.getElementById('sidebarBackdrop');
        if (!btn || !sidebar) return;

        const close = () => {
            sidebar.classList.remove('open');
            backdrop?.classList.remove('show');
        };
        btn.onclick = () => {
            sidebar.classList.toggle('open');
            backdrop?.classList.toggle('show');
        };
        if (backdrop) backdrop.onclick = close;
    }

    function initLogoutButtons() {
        document.querySelectorAll('[data-logout-btn]').forEach(btn => {
            btn.onclick = async () => {
                const confirmed = await confirmDialog({
                    title: 'Log Out',
                    message: 'Are you sure you want to end your current session?',
                    confirmText: 'Log Out',
                    danger: true
                });
                if (!confirmed) return;
                try {
                    await post('/api/auth/logout');
                } catch (_) {
                    // ignore and redirect
                }
                window.location.href = '/index.html';
            };
        });
    }

    return {
        get, post, put, del,
        toast, confirmDialog, escapeHtml,
        statusBadge, formatDate, formatTime, initials, todayISO,
        requireAuth, populateUserUI, initSidebarToggle
    };
})();

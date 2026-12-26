/* ============================================================================
   QueueLess – Authentication Pages Logic
   ============================================================================ */

document.addEventListener('DOMContentLoaded', () => {
    // Password show/hide toggles
    document.querySelectorAll('[data-toggle-password]').forEach(btn => {
        btn.addEventListener('click', () => {
            const input = document.getElementById(btn.getAttribute('data-toggle-password'));
            if (!input) return;
            const icon = btn.querySelector('i');
            if (input.type === 'password') {
                input.type = 'text';
                icon?.classList.replace('bi-eye', 'bi-eye-slash');
            } else {
                input.type = 'password';
                icon?.classList.replace('bi-eye-slash', 'bi-eye');
            }
        });
    });

    // Student Login Form
    const studentLoginForm = document.getElementById('studentLoginForm');
    if (studentLoginForm) {
        studentLoginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const btn = studentLoginForm.querySelector('button[type="submit"]');
            const email = document.getElementById('email').value.trim();
            const password = document.getElementById('password').value;
            const rememberMe = document.getElementById('rememberMe')?.checked || false;

            if (!email || !password) {
                QL.toast('Please enter both email and password.', 'warning');
                return;
            }

            setLoading(btn, true, 'Signing in...');
            try {
                await QL.post('/api/auth/login', { email, password, rememberMe });
                QL.toast('Welcome back! Redirecting to dashboard...', 'success');
                setTimeout(() => window.location.href = '/student/dashboard.html', 600);
            } catch (err) {
                QL.toast(err.message || 'Login failed.', 'error');
                setLoading(btn, false, 'Sign In');
            }
        });
    }

    // Forgot Password Form inside Modal
    const forgotForm = document.getElementById('forgotPasswordForm');
    if (forgotForm) {
        forgotForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const email = document.getElementById('forgotEmail').value.trim();
            if (!email) {
                QL.toast('Enter your registered college email.', 'warning');
                return;
            }
            try {
                const res = await QL.post('/api/auth/forgot-password', { email });
                QL.toast(res.message, 'info');
                const modal = bootstrap.Modal.getInstance(document.getElementById('forgotPasswordModal'));
                modal?.hide();
                forgotForm.reset();
            } catch (err) {
                QL.toast(err.message, 'error');
            }
        });
    }

    // Admin Login Form
    const adminLoginForm = document.getElementById('adminLoginForm');
    if (adminLoginForm) {
        adminLoginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const btn = adminLoginForm.querySelector('button[type="submit"]');
            const email = document.getElementById('email').value.trim();
            const password = document.getElementById('password').value;

            if (!email || !password) {
                QL.toast('Please enter admin email and password.', 'warning');
                return;
            }

            setLoading(btn, true, 'Verifying admin...');
            try {
                await QL.post('/api/auth/admin-login', { email, password });
                QL.toast('Admin verified! Opening dashboard...', 'success');
                setTimeout(() => window.location.href = '/admin/dashboard.html', 600);
            } catch (err) {
                QL.toast(err.message || 'Admin login failed.', 'error');
                setLoading(btn, false, 'Sign In to Admin Portal');
            }
        });
    }

    // Student Registration Form
    const registerForm = document.getElementById('registerForm');
    if (registerForm) {
        registerForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const btn = registerForm.querySelector('button[type="submit"]');
            const payload = {
                fullName: document.getElementById('fullName').value.trim(),
                studentId: document.getElementById('studentId').value.trim(),
                email: document.getElementById('email').value.trim(),
                department: document.getElementById('department').value,
                yearOfStudy: document.getElementById('yearOfStudy').value,
                phone: document.getElementById('phone').value.trim(),
                password: document.getElementById('password').value,
                confirmPassword: document.getElementById('confirmPassword').value
            };

            if (payload.password !== payload.confirmPassword) {
                QL.toast('Password and confirm password do not match.', 'error');
                return;
            }

            setLoading(btn, true, 'Creating account...');
            try {
                const res = await QL.post('/api/auth/register', payload);
                QL.toast(res.message || 'Registration successful!', 'success');
                registerForm.reset();
                setTimeout(() => window.location.href = '/login.html', 1000);
            } catch (err) {
                QL.toast(err.message || 'Registration failed.', 'error');
                setLoading(btn, false, 'Create Student Account');
            }
        });
    }

    function setLoading(button, loading, label) {
        if (!button) return;
        button.disabled = loading;
        button.innerHTML = loading
            ? `<span class="spinner-border spinner-border-sm me-2"></span>${label}`
            : label;
    }
});

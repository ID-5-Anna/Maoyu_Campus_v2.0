const rawFetch = window.fetch.bind(window);
let csrf = null;
window.currentUser = null;
async function refreshCsrf() {
    const response = await rawFetch('/api/auth/csrf', {cache: 'no-store'});
    if (!response.ok) throw new Error('无法连接服务，请刷新重试。');
    csrf = await response.json();
}
window.apiFetch = async function(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = new Headers(options.headers || {});
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
        if (!csrf) await refreshCsrf();
        headers.set(csrf.headerName, csrf.token);
    }
    const response = await rawFetch(url, {...options, headers, credentials: 'same-origin'});
    if (response.status === 401 && !location.pathname.endsWith('/login.html')) location.replace('/login.html');
    return response;
};
window.authReady = (async () => {
    try {
        const response = await rawFetch('/api/auth/me', {cache: 'no-store'});
        if (!response.ok) throw new Error('session');
        const user = await response.json();
        window.currentUser = user.authenticated ? user : null;
        if (!user.authenticated && !location.pathname.endsWith('/login.html')) location.replace('/login.html');
        return window.currentUser;
    } catch (error) {
        if (!location.pathname.endsWith('/login.html')) location.replace('/login.html');
        return null;
    }
})();
window.logout = async function() {
    try {
        const response = await apiFetch('/api/auth/logout', {method: 'POST'});
        if (!response.ok) throw new Error('退出失败，请刷新重试。');
        csrf = null; window.currentUser = null; location.replace('/login.html');
    } catch (error) { alert(error.message); }
};
document.addEventListener('DOMContentLoaded', async () => {
    const form = document.getElementById('authForm');
    if (!form) return;
    if (await authReady) { location.replace('/'); return; }
    let register = false;
    const status = document.getElementById('authStatus');
    const submit = document.getElementById('authSubmit');
    function switchMode(value) {
        register = value;
        document.getElementById('confirmGroup').hidden = !value;
        document.getElementById('confirmPassword').required = value;
        document.getElementById('password').autocomplete = value ? 'new-password' : 'current-password';
        document.getElementById('loginTab').classList.toggle('active', !value);
        document.getElementById('registerTab').classList.toggle('active', value);
        document.getElementById('loginTab').setAttribute('aria-selected', String(!value));
        document.getElementById('registerTab').setAttribute('aria-selected', String(value));
        submit.textContent = value ? '注册账号' : '登录'; status.textContent = '';
    }
    document.getElementById('loginTab').onclick = () => switchMode(false);
    document.getElementById('registerTab').onclick = () => switchMode(true);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const username = document.getElementById('username').value.trim();
        const password = document.getElementById('password').value;
        if (register && password !== document.getElementById('confirmPassword').value) { status.textContent = '两次密码不一致。'; return; }
        submit.disabled = true; status.textContent = register ? '正在注册...' : '正在登录...';
        try {
            await refreshCsrf();
            const response = await apiFetch(register ? '/api/auth/register' : '/api/auth/login', {
                method: 'POST', headers: {'Content-Type': register ? 'application/json' : 'application/x-www-form-urlencoded'},
                body: register ? JSON.stringify({username, password}) : new URLSearchParams({username, password})
            });
            if (!response.ok) {
                const messages = {400: '用户名需2–32位文字、数字、下划线或短横线，密码至少6位、最多72字节。',401:'用户名或密码错误。',403:'登录状态已过期，请重新提交。',409:'用户名已被使用，请换一个。'};
                throw new Error(messages[response.status] || '服务暂时不可用，请稍后重试。');
            }
            if (register) {
                switchMode(false); document.getElementById('password').value = '';
                document.getElementById('confirmPassword').value = ''; status.textContent = '注册成功，请使用刚才的账号登录。';
            } else {
                csrf = null;
                try { sessionStorage.setItem('maoyuWelcomePending', '1'); } catch (error) { /* private mode still allows login */ }
                location.replace('/');
            }
        } catch (error) { status.textContent = error.message; }
        finally { submit.disabled = false; }
    });
});

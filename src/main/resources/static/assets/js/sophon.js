/* ============================================================
   智子外卖 · SOPHON EATS
   前端公共脚本：请求封装、令牌、提示、星空、时钟
   ============================================================ */
(function (global) {
    'use strict';

    var ROLE_KEY = { admin: 'admin_token', user: 'user_token' };
    var INFO_KEY = { admin: 'admin_info', user: 'user_info' };
    var LOGIN_PAGE = { admin: '/admin-login.html', user: '/user-login.html' };

    /* ---------------- Toast ---------------- */
    function toast(msg, type) {
        var stack = document.querySelector('.toast-stack');
        if (!stack) {
            stack = document.createElement('div');
            stack.className = 'toast-stack';
            document.body.appendChild(stack);
        }
        var el = document.createElement('div');
        el.className = 'toast ' + (type === 'ok' ? 'ok' : type === 'err' ? 'err' : '');
        el.textContent = msg;
        stack.appendChild(el);
        setTimeout(function () {
            el.classList.add('out');
            setTimeout(function () { el.remove(); }, 280);
        }, 3200);
    }

    /* ---------------- 令牌与档案 ---------------- */
    function saveSession(role, data) {
        localStorage.setItem(ROLE_KEY[role], data.token);
        var info = Object.assign({}, data);
        delete info.token;
        localStorage.setItem(INFO_KEY[role], JSON.stringify(info));
    }

    function getSession(role) {
        try {
            return JSON.parse(localStorage.getItem(INFO_KEY[role]) || 'null');
        } catch (e) {
            return null;
        }
    }

    function getToken(role) {
        return localStorage.getItem(ROLE_KEY[role]);
    }

    function clearSession(role) {
        localStorage.removeItem(ROLE_KEY[role]);
        localStorage.removeItem(INFO_KEY[role]);
    }

    function requireAuth(role) {
        if (!getToken(role)) {
            location.replace(LOGIN_PAGE[role] + '?next=' + encodeURIComponent(location.pathname));
            return false;
        }
        return true;
    }

    function goLogin(role) {
        clearSession(role);
        location.replace(LOGIN_PAGE[role]);
    }

    /* ---------------- 请求封装 ---------------- */
    async function api(path, options) {
        options = options || {};
        var role = options.role || (path.indexOf('/user') === 0 ? 'user' : 'admin');
        var headers = { 'Content-Type': 'application/json' };
        if (options.auth !== false) {
            var token = getToken(role);
            if (token) headers.token = token;
        }

        var res;
        try {
            res = await fetch(path, {
                method: options.method || 'GET',
                headers: headers,
                body: options.body ? JSON.stringify(options.body) : undefined
            });
        } catch (e) {
            throw new Error('无法连接智子网络，请确认后端服务已启动');
        }

        var data;
        try {
            data = await res.json();
        } catch (e) {
            throw new Error('量子链路返回了无法解析的数据（HTTP ' + res.status + '）');
        }

        if (data.code === 401) {
            clearSession(role);
            if (location.pathname.indexOf(LOGIN_PAGE[role]) === -1) {
                location.replace(LOGIN_PAGE[role] + '?expired=1');
            }
            throw new Error(data.msg || '登录已失效，请重新登录');
        }
        // 统一约定：200 成功，400 参数问题，4001 业务错误，401 未登录
        if (data.code !== 200) {
            throw new Error(data.msg || '操作失败');
        }
        return data;
    }

    /* ---------------- 表单辅助 ---------------- */
    function showError(el, msg) {
        if (!el) return;
        el.textContent = msg;
        el.classList.add('show');
    }

    function hideError(el) {
        if (!el) return;
        el.classList.remove('show');
    }

    function setLoading(btn, loading, label) {
        if (!btn) return;
        btn.classList.toggle('loading', loading);
        btn.disabled = loading;
        var span = btn.querySelector('.btn-label');
        if (span && label) span.textContent = label;
    }

    /* ---------------- 密码强度 ---------------- */
    function strengthOf(pwd) {
        var score = 0;
        if (!pwd) return 0;
        if (pwd.length >= 6) score++;
        if (pwd.length >= 10) score++;
        if (/[A-Za-z]/.test(pwd) && /\d/.test(pwd)) score++;
        if (/[^A-Za-z0-9]/.test(pwd)) score++;
        return Math.min(score, 4);
    }

    function bindStrength(input, bar, textEl) {
        if (!input || !bar) return;
        var names = ['等待输入', '低 · 易被破译', '中 · 可被暴力破译', '高 · 智子加密', '极高 · 面壁级密钥'];
        input.addEventListener('input', function () {
            var s = strengthOf(input.value);
            bar.className = 'strength' + (s ? ' s' + s : '');
            if (textEl) textEl.textContent = '密钥强度 / ' + names[s];
        });
    }

    /* ---------------- 时钟 ---------------- */
    function startClock(el) {
        if (!el) return;
        function tick() {
            var d = new Date();
            var p = function (n) { return String(n).padStart(2, '0'); };
            el.textContent = p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds());
        }
        tick();
        setInterval(tick, 1000);
    }

    /* ---------------- 星空 ---------------- */
    function initStarfield() {
        var canvas = document.getElementById('starfield');
        if (!canvas) return;
        var ctx = canvas.getContext('2d');
        var stars = [];
        var shoot = null;
        var w, h, dpr;

        function resize() {
            dpr = Math.min(window.devicePixelRatio || 1, 2);
            w = canvas.clientWidth;
            h = canvas.clientHeight;
            canvas.width = w * dpr;
            canvas.height = h * dpr;
            ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
            var count = Math.round((w * h) / 9000);
            stars = [];
            for (var i = 0; i < count; i++) {
                stars.push({
                    x: Math.random() * w,
                    y: Math.random() * h,
                    r: Math.random() * 1.25 + 0.25,
                    a: Math.random() * 0.7 + 0.15,
                    s: Math.random() * 0.02 + 0.004,
                    p: Math.random() * Math.PI * 2
                });
            }
        }

        function draw(t) {
            ctx.clearRect(0, 0, w, h);
            for (var i = 0; i < stars.length; i++) {
                var s = stars[i];
                var alpha = s.a + Math.sin(t * s.s + s.p) * 0.18;
                if (alpha < 0.05) alpha = 0.05;
                ctx.beginPath();
                ctx.fillStyle = 'rgba(190, 240, 255,' + alpha + ')';
                ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2);
                ctx.fill();
            }
            if (!shoot && Math.random() < 0.004) {
                shoot = { x: Math.random() * w * 0.8, y: Math.random() * h * 0.4, vx: 5 + Math.random() * 3, vy: 2 + Math.random() * 1.6, life: 1 };
            }
            if (shoot) {
                shoot.x += shoot.vx;
                shoot.y += shoot.vy;
                shoot.life -= 0.012;
                ctx.beginPath();
                var grad = ctx.createLinearGradient(shoot.x, shoot.y, shoot.x - 80, shoot.y - 32);
                grad.addColorStop(0, 'rgba(160, 245, 255,' + shoot.life + ')');
                grad.addColorStop(1, 'rgba(160, 245, 255,0)');
                ctx.strokeStyle = grad;
                ctx.lineWidth = 1.2;
                ctx.moveTo(shoot.x, shoot.y);
                ctx.lineTo(shoot.x - 80, shoot.y - 32);
                ctx.stroke();
                if (shoot.life <= 0 || shoot.x > w + 100) shoot = null;
            }
            requestAnimationFrame(draw);
        }

        resize();
        window.addEventListener('resize', resize);
        requestAnimationFrame(draw);
    }

    /* ---------------- 登录失效提示 ---------------- */
    function boot() {
        initStarfield();
        var params = new URLSearchParams(location.search);
        if (params.get('expired')) {
            setTimeout(function () { toast('登录已失效，请重新完成身份核验', 'err'); }, 300);
        }
        if (params.get('registered')) {
            setTimeout(function () { toast('智子档案已建立，请用新账号接入', 'ok'); }, 300);
        }
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', boot);
    } else {
        boot();
    }

    global.Sophon = {
        api: api,
        toast: toast,
        saveSession: saveSession,
        getSession: getSession,
        getToken: getToken,
        clearSession: clearSession,
        requireAuth: requireAuth,
        goLogin: goLogin,
        showError: showError,
        hideError: hideError,
        setLoading: setLoading,
        bindStrength: bindStrength,
        startClock: startClock
    };
})(window);

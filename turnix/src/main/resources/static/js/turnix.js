/* ========== Turnix · cliente API + STOMP ========== */

const Turnix = (() => {
  const TOKEN_KEY = 'turnix_token';
  const USER_KEY = 'turnix_user';

  const api = {
    base: '',
    token() { return localStorage.getItem(TOKEN_KEY); },
    user()  { try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null'); } catch { return null; } },
    setSession(token, user) {
      localStorage.setItem(TOKEN_KEY, token);
      localStorage.setItem(USER_KEY, JSON.stringify(user));
    },
    clearSession() {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    },
    async req(path, opts = {}) {
      const headers = opts.headers || {};
      if (this.token()) headers['Authorization'] = 'Bearer ' + this.token();
      if (opts.body && !(opts.body instanceof FormData) && !headers['Content-Type'])
        headers['Content-Type'] = 'application/json';
      const res = await fetch(this.base + path, { ...opts, headers });
      const text = await res.text();
      let data = null;
      try { data = text ? JSON.parse(text) : null; } catch { data = text; }
      if (!res.ok) {
        const msg = (data && data.error) ? data.error : (typeof data === 'string' ? data : 'Error ' + res.status);
        throw new Error(msg);
      }
      return data;
    },
    login(usuario, password, rolEsperado) {
      return this.req('/api/auth/login', { method: 'POST', body: JSON.stringify({ usuario, password, rolEsperado }) });
    },
    register(payload) {
      return this.req('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) });
    },
    verifyCode(email, codigo) {
      return this.req('/api/auth/verify', { method: 'POST', body: JSON.stringify({ email, codigo }) });
    },
    resendCode(email) {
      return this.req('/api/auth/resend-code', { method: 'POST', body: JSON.stringify({ email }) });
    },
    me() { return this.req('/api/perfil/me'); },
    actualizarPerfil(p) { return this.req('/api/perfil/me', { method: 'PUT', body: JSON.stringify(p) }); },
    subirFoto(file) {
      const fd = new FormData(); fd.append('file', file);
      return this.req('/api/perfil/foto', { method: 'POST', body: fd });
    },
    fotoUrl(id) { return id ? '/api/perfil/foto/' + id + '?t=' + Date.now() : 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="50" height="50"><rect width="50" height="50" fill="%23ECEFF1"/><text x="50%" y="55%" font-size="22" text-anchor="middle" fill="%2364748B">👤</text></svg>'; },
    cola() { return this.req('/api/turnos'); },
    pedirTurno() { return this.req('/api/turnos/pedir', { method: 'POST' }); },
    llamarSiguiente() { return this.req('/api/turnos/llamar-siguiente', { method: 'POST' }); },
    finalizar(id) { return this.req('/api/turnos/' + id + '/finalizar', { method: 'POST' }); },
    valorar(medicoId, estrellas, comentario, turnoId) {
      return this.req('/api/turnos/valorar', { method: 'POST', body: JSON.stringify({ medicoId, estrellas, comentario, turnoId }) });
    },
    historial() { return this.req('/api/turnos/historial'); },
    mensajesTurno(id) { return this.req('/api/turnos/' + id + '/mensajes'); },
    valoracionesRecibidas() { return this.req('/api/turnos/valoraciones'); },
    enviarMensaje(destinatarioId, contenido) {
      return this.req('/api/chat/enviar', { method: 'POST', body: JSON.stringify({ destinatarioId, contenido }) });
    },
    enviarImagen(destinatarioId, file) {
      const fd = new FormData();
      fd.append('destinatarioId', destinatarioId);
      fd.append('file', file);
      return this.req('/api/chat/imagen', { method: 'POST', body: fd });
    },
    imagenUrl(id) { return '/api/chat/imagen/' + id; }
  };

  // ---------- WebSocket STOMP ----------
  const ws = {
    client: null,
    connected: false,
    subs: [],
    connect(callbacks = {}) {
      if (this.client && this.connected) return Promise.resolve();
      return new Promise((resolve, reject) => {
        const sock = new SockJS('/ws');
        const client = Stomp.over(sock);
        client.debug = () => {};
        client.connect(
          { Authorization: 'Bearer ' + api.token() },
          () => {
            this.client = client;
            this.connected = true;
            client.subscribe('/topic/cola', m => callbacks.onCola && callbacks.onCola(JSON.parse(m.body)));
            client.subscribe('/user/queue/llamada', m => callbacks.onLlamada && callbacks.onLlamada(JSON.parse(m.body)));
            client.subscribe('/user/queue/sistema', m => callbacks.onSistema && callbacks.onSistema(JSON.parse(m.body)));
            client.subscribe('/user/queue/chat', m => callbacks.onChat && callbacks.onChat(JSON.parse(m.body)));
            client.subscribe('/user/queue/chat-self', m => callbacks.onChatSelf && callbacks.onChatSelf(JSON.parse(m.body)));
            client.subscribe('/user/queue/valoracion', m => callbacks.onValoracion && callbacks.onValoracion(JSON.parse(m.body)));
            client.subscribe('/user/queue/webrtc', m => callbacks.onWebRTC && callbacks.onWebRTC(JSON.parse(m.body)));
            resolve();
          },
          (err) => { this.connected = false; reject(err); }
        );
      });
    },
    sendSignal(tipo, para, payload) {
      if (this.client && this.connected) {
        this.client.send('/app/webrtc', {}, JSON.stringify({ tipo, para, payload }));
      }
    },
    disconnect() {
      if (this.client) try { this.client.disconnect(); } catch {}
      this.client = null;
      this.connected = false;
    }
  };

  // ---------- Toast ----------
  function ensureToastContainer() {
    let c = document.querySelector('.toast-container');
    if (!c) { c = document.createElement('div'); c.className = 'toast-container'; document.body.appendChild(c); }
    return c;
  }
  function toast(msg, type = '') {
    const c = ensureToastContainer();
    const el = document.createElement('div');
    el.className = 'toast ' + type;
    el.textContent = msg;
    c.appendChild(el);
    setTimeout(() => el.remove(), 4500);
  }

  return { api, ws, toast };
})();

/* app.js - rebranded updated (5-per-row layout) */
const qs = s => document.querySelector(s);
const qsa = s => document.querySelectorAll(s);

const chatToggle = qs('#chatToggle');
const chatWindow = qs('#chatWindow');
const chatClose = qs('#chatClose');
const chatBody = qs('#chatBody');
const chatInput = qs('#chatInput');
const sendMsg = qs('#sendMsg');

const modal = qs('#modal');
const modalTitle = qs('#modalTitle');
const modalBody = qs('#modalBody');
const modalClose = qs('#modalClose');

const loginBtn = qs('#loginBtn');
const logoutReal = qs('#logoutReal');
const userWrap = qs('#userWrap');
const userNameEl = qs('#userName');
const yearEl = qs('#year');

if (yearEl) yearEl.textContent = new Date().getFullYear();

// AUTH check & UI
(function authCheck(){
  try {
    const data = localStorage.getItem('rdcUser');
    if (!data) {
      window.location.href = 'login.html';
      return;
    }
    const user = JSON.parse(data);
    setLoggedIn(user);
  } catch(e){
    console.error('auth error', e);
    localStorage.removeItem('rdcUser');
    window.location.href = 'login.html';
  }
})();

function setLoggedIn(user){
  if (!user) return;
  userWrap.style.display = 'flex';
  loginBtn.style.display = 'none';
  logoutReal.style.display = 'inline-flex';
  userNameEl.textContent = user.name || user.email || 'User';
}

// logout
if (logoutReal){
  logoutReal.addEventListener('click', () => {
    localStorage.removeItem('rdcUser');
    window.location.href = 'login.html';
  });
}
if (loginBtn){
  loginBtn.addEventListener('click', () => window.location.href = 'login.html');
}

// chat
let messages = [{ text: 'Hello — how can RDC help?', who: 'them' }];

function renderMessages(){
  if (!chatBody) return;
  chatBody.innerHTML = '';
  messages.forEach(m => {
    const wrap = document.createElement('div');
    wrap.className = 'msg ' + (m.who === 'me' ? 'out' : 'in');
    const bubble = document.createElement('div');
    bubble.className = 'bubble';
    bubble.innerHTML = escapeHtml(m.text).replace(/\n/g,'<br>');
    wrap.appendChild(bubble);
    chatBody.appendChild(wrap);
  });
  chatBody.scrollTop = chatBody.scrollHeight;
}

if (chatToggle){
  chatToggle.addEventListener('click', () => chatWindow.classList.toggle('open'));
}
if (chatClose){
  chatClose.addEventListener('click', () => chatWindow.classList.remove('open'));
}

const BACKEND_URL = 'http://localhost:8081/api/chat';

if (sendMsg){
  sendMsg.addEventListener('click', async () => {
    const text = chatInput.value.trim();
    if (!text) return;
    messages.push({ text, who: 'me' });
    chatInput.value = '';
    renderMessages();
    messages.push({ text: 'Typing…', who: 'them', temp:true });
    renderMessages();
    try {
      const res = await fetch(BACKEND_URL, { method:'POST', headers:{'Content-Type':'application/json'}, body: JSON.stringify({ message: text })});
      const data = await res.json();
      messages = messages.filter(m => !m.temp);
      messages.push({ text: data.reply || data.message || 'No response', who: 'them' });
      renderMessages();
    } catch(err){
      messages = messages.filter(m => !m.temp);
      messages.push({ text: '⚠️ Server error', who:'them' });
      renderMessages();
    }
  });
  chatInput.addEventListener('keypress', e => { if (e.key === 'Enter'){ e.preventDefault(); sendMsg.click(); }});
}

qsa('.card').forEach(card => {
  card.addEventListener('click', () => openModule(card.dataset.module));
  card.addEventListener('keypress', e => { if (e.key === 'Enter') card.click(); });
});

function openModule(key){
  modal.classList.add('open');
  modalTitle.textContent = prettify(key);
  modalBody.innerHTML = '<p>Module: <strong>' + prettify(key) + '</strong></p>';
}

if (modalClose) modalClose.addEventListener('click', () => modal.classList.remove('open'));
modal?.addEventListener('click', e => { if (e.target === modal) modal.classList.remove('open'); });

function escapeHtml(str){ if (typeof str !== 'string') return ''; return str.replace(/[&<>"']/g, m => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'})[m]); }
function prettify(k){ return k.split(/(?=[A-Z])|_/).map(s => s.charAt(0).toUpperCase()+s.slice(1)).join(' '); }

renderMessages();

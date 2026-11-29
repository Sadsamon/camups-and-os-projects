import { api, HOME, ROOT, errorText } from './core.js';

const form = document.getElementById('login');
const problem = document.getElementById('problem');
const go = document.getElementById('go');
const password = document.getElementById('password');
const params = new URLSearchParams(location.search);

document.getElementById('toggle').addEventListener('click', (event) => {
  const showing = password.type === 'text';
  password.type = showing ? 'password' : 'text';
  event.target.textContent = showing ? 'Show' : 'Hide';
});

// Already signed in? Go straight to the right page.
api('GET', '/me').then((me) => { location.replace(ROOT + HOME[me.role]); }, () => { /* stay here */ });

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  problem.hidden = true;
  const username = form.username.value.trim();
  if (!username || !password.value) {
    problem.textContent = 'Please type your username and password.';
    problem.hidden = false;
    return;
  }
  go.disabled = true;
  try {
    const me = await api('POST', '/auth/login', { username, password: password.value });
    location.href = ROOT + HOME[me.role];
  } catch (e) {
    problem.textContent = errorText(e);
    problem.hidden = false;
    password.value = '';
    go.disabled = false;
    password.focus();
  }
});

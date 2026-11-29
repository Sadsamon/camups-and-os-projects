import { api, HOME, ROOT } from './core.js';
try {
  const me = await api('GET', '/me');
  document.getElementById('home').href = ROOT + HOME[me.role];
} catch { /* not signed in: the link stays on the start page */ }

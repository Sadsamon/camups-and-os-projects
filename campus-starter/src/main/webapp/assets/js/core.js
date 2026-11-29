/*
 * core.js - helpers shared by every page. No libraries, no build step.
 * All text from the server is inserted with textContent (never innerHTML), so it cannot run as code.
 */
export const ROOT = new URL('../../', import.meta.url).pathname;   // e.g. "/campus/"
export const HOME = { HEADMASTER: 'headmaster/', TEACHER: 'teacher/', STUDENT: 'student/' };
const ROLE_LABEL = { HEADMASTER: 'Headmaster', TEACHER: 'Teacher', STUDENT: 'Student' };

/** Tiny element builder:  h('button', {class: 'btn', onclick: fn}, 'Save') */
export function h(tag, attrs = {}, ...kids) {
  const el = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs || {})) {
    if (value === false || value == null) continue;
    if (key === 'class') el.className = value;
    else if (key.startsWith('on') && typeof value === 'function') el.addEventListener(key.slice(2), value);
    else el.setAttribute(key, value === true ? '' : value);
  }
  for (const kid of kids.flat(Infinity)) {
    if (kid == null || kid === false) continue;
    el.append(kid.nodeType ? kid : document.createTextNode(String(kid)));
  }
  return el;
}

export class ApiError extends Error {
  constructor(status, code, message) { super(message); this.status = status; this.code = code; }
}

const FRIENDLY = {
  400: 'Please check what you typed.', 401: 'Please sign in again.', 403: 'You are not allowed to do that.',
  404: 'That item no longer exists.', 409: 'That conflicts with existing data.', 429: 'Too many attempts. Please wait a little.',
};

/** Calls the REST API. Returns the parsed JSON (or null) and throws ApiError on failure. */
export async function api(method, path, body) {
  const headers = { Accept: 'application/json' };
  if (method !== 'GET') headers['X-Requested-With'] = 'campus';
  let payload;
  if (body !== undefined) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body); }
  let res;
  try {
    res = await fetch(ROOT + 'api' + path, { method, headers, body: payload, credentials: 'same-origin' });
  } catch {
    throw new ApiError(0, 'NETWORK', 'Cannot reach the server. Check your connection and try again.');
  }
  if (res.status === 204) return null;
  let data = null;
  if ((res.headers.get('content-type') || '').includes('json')) { try { data = await res.json(); } catch { data = null; } }
  if (!res.ok) {
    const publicPage = /\/(login|access-denied)\.html$/.test(location.pathname);
    if (res.status === 401 && !path.startsWith('/auth/') && !publicPage) location.href = ROOT + 'login.html';
    throw new ApiError(res.status, data && data.code, (data && data.message) || FRIENDLY[res.status] || 'Something went wrong.');
  }
  return data;
}

/** Loads every page of a paged list (the server allows at most 20 per page). */
export async function loadAll(path) {
  const items = [];
  for (let page = 1; ; page++) {
    const data = await api('GET', `${path}${path.includes('?') ? '&' : '?'}page=${page}&size=20`);
    items.push(...data.items);
    if (page >= data.totalPages) return items;
  }
}

export function toast(message, bad = false) {
  let box = document.getElementById('toasts');
  if (!box) { box = h('div', { id: 'toasts', 'aria-live': 'polite' }); document.body.append(box); }
  const note = h('div', { class: 'toast' + (bad ? ' bad' : ''), role: 'status' }, message);
  box.append(note);
  setTimeout(() => note.remove(), bad ? 6000 : 3500);
}

export const errorText = (error) => (error && error.message) || 'Something went wrong.';

/** Modal form. fields: [{name,label,type,required,options,value,hint,maxlength}]. onSubmit(values) may throw ApiError. */
export function formDialog({ title, intro, fields = [], submit = 'Save', danger = false, onSubmit }) {
  return new Promise((resolve) => {
    let saved = false;
    const dialog = h('dialog');
    const error = h('div', { class: 'form-error', hidden: true, role: 'alert' });
    const inputs = {};
    const rows = fields.map((f) => {
      let input;
      if (f.type === 'select') {
        input = h('select', { name: f.name, required: f.required },
          (f.options || []).map((o) => h('option', { value: o.value }, o.label)));
      } else if (f.type === 'textarea') {
        input = h('textarea', { name: f.name, maxlength: f.maxlength, required: f.required });
      } else {
        input = h('input', { name: f.name, type: f.type || 'text', maxlength: f.maxlength, required: f.required,
          min: f.min, max: f.max, inputmode: f.inputmode, autocomplete: f.autocomplete || 'off' });
      }
      if (f.value != null) input.value = String(f.value);
      inputs[f.name] = input;
      return h('div', { class: 'field' }, h('label', {}, f.label), input, f.hint ? h('div', { class: 'hint' }, f.hint) : null);
    });
    const submitButton = h('button', { class: 'btn' + (danger ? ' danger' : ''), type: 'submit' }, submit);
    const cancel = h('button', { class: 'btn ghost', type: 'button', onclick: () => dialog.close() }, 'Cancel');
    const form = h('form', { novalidate: false }, h('h2', {}, title), intro ? h('p', { class: 'muted' }, intro) : null,
      error, rows, h('div', { class: 'dialog-actions' }, cancel, submitButton));
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      error.hidden = true;
      submitButton.disabled = true;
      const values = {};
      for (const [name, input] of Object.entries(inputs)) values[name] = input.value;
      try {
        await onSubmit(values);
        saved = true;
        dialog.close();
      } catch (e) {
        error.textContent = errorText(e);
        error.hidden = false;
        submitButton.disabled = false;
      }
    });
    dialog.append(form);
    dialog.addEventListener('close', () => { dialog.remove(); resolve(saved); });
    document.body.append(dialog);
    dialog.showModal();
    const first = dialog.querySelector('input, select, textarea') || submitButton;
    first.focus();
  });
}

export const confirmDialog = ({ title, message, confirm = 'Confirm', danger = false, action }) =>
  formDialog({ title, intro: message, submit: confirm, danger, onSubmit: action || (async () => {}) });

export const badge = (status) => {
  const label = { ACTIVE: 'Active', PENDING: 'Pending approval', REJECTED: 'Rejected', DISABLED: 'Disabled' }[status] || status;
  return h('span', { class: 'badge ' + status }, label);
};

/** Table that turns into stacked cards on a phone. columns: [{label,key,render,actions}] */
export function dataTable(columns, rows, emptyText = 'Nothing here yet.') {
  if (!rows.length) return h('div', { class: 'table-wrap' }, h('div', { class: 'empty' }, emptyText));
  const head = h('thead', {}, h('tr', {}, columns.map((c) => h('th', {}, c.actions ? '' : c.label))));
  const body = h('tbody', {}, rows.map((row) => h('tr', {}, columns.map((c) =>
    h('td', { class: c.actions ? 'actions' : '', 'data-label': c.actions ? null : c.label },
      c.render ? c.render(row) : (row[c.key] == null || row[c.key] === '' ? '\u2014' : row[c.key]))))));
  return h('div', { class: 'table-wrap' }, h('table', { class: 'responsive' }, head, body));
}

export function pager(data, onPage) {
  const pages = Math.max(1, data.totalPages || 1);
  return h('div', { class: 'pager' },
    h('span', {}, `${data.total} in total \u00b7 page ${data.page} of ${pages}`),
    h('span', { class: 'row' },
      h('button', { class: 'btn ghost small', disabled: data.page <= 1, onclick: () => onPage(data.page - 1) }, 'Previous'),
      h('button', { class: 'btn ghost small', disabled: data.page >= pages, onclick: () => onPage(data.page + 1) }, 'Next')));
}

export const initials = (name) => (name || '?').split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('');
export const fmtDate = (iso) => new Date(iso).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
export const currentSemester = () => `${new Date().getFullYear()}-FALL`;

export function announcementFeed(items, canDelete, onDelete) {
  if (!items.length) return h('div', { class: 'table-wrap' }, h('div', { class: 'empty' }, 'No announcements yet.'));
  return h('ul', { class: 'feed' }, items.map((a) => h('li', {},
    h('h3', {}, a.title), h('p', {}, a.message),
    h('div', { class: 'meta' },
      h('span', { class: 'badge ' + (a.course ? 'info' : 'ok') }, a.course ? 'Class ' + a.course : 'Whole school'),
      h('span', {}, a.author), h('span', {}, fmtDate(a.createdAt)),
      canDelete(a) ? h('button', { class: 'btn danger small', onclick: () => onDelete(a) }, 'Delete') : null))));
}

/** Everyone can change their own password. */
export function passwordView(view) {
  const message = h('div', { hidden: true });
  const current = h('input', { type: 'password', autocomplete: 'current-password', required: true });
  const next = h('input', { type: 'password', autocomplete: 'new-password', required: true, minlength: 8, maxlength: 64 });
  const again = h('input', { type: 'password', autocomplete: 'new-password', required: true });
  const button = h('button', { class: 'btn', type: 'submit' }, 'Change password');
  const form = h('form', { class: 'card', style: null },
    h('h2', {}, 'Change my password'),
    h('p', { class: 'muted' }, 'Use at least 8 characters with a letter and a digit.'), message,
    h('div', { class: 'field' }, h('label', {}, 'Current password'), current),
    h('div', { class: 'field' }, h('label', {}, 'New password'), next),
    h('div', { class: 'field' }, h('label', {}, 'New password again'), again), button);
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    message.hidden = true;
    const show = (text, ok) => { message.className = ok ? 'form-ok' : 'form-error'; message.textContent = text; message.hidden = false; };
    if (next.value !== again.value) return show('The two new passwords are not the same.', false);
    button.disabled = true;
    try {
      await api('POST', '/me/password', { currentPassword: current.value, newPassword: next.value });
      current.value = next.value = again.value = '';
      show('Password changed.', true);
    } catch (e) { show(errorText(e), false); }
    button.disabled = false;
  });
  view.append(h('div', { class: 'stack', style: null }, h('div', { style: null }, form)));
  form.style.maxWidth = '460px';
}

/**
 * Builds the top bar and tabs for a role page and shows the selected tab.
 * tabs: [{id, label, render(view, ctx)}]. ctx.setBadge(id, n) shows a small counter on a tab.
 */
export async function startApp({ role, tabs }) {
  const me = await api('GET', '/me');
  if (me.role !== role) { location.replace(ROOT + HOME[me.role]); return; }

  const signOut = async () => {
    try { await api('POST', '/auth/logout'); } catch { /* leave anyway */ }
    location.href = ROOT + 'login.html';
  };
  const topbar = document.getElementById('topbar');
  topbar.append(
    h('a', { class: 'brand', href: ROOT + HOME[role] }, h('span', { class: 'logo' }, 'C'), 'Campus'),
    h('span', { class: 'spacer' }),
    h('div', { class: 'user-chip' },
      h('div', { class: 'who' }, h('b', {}, me.fullName), h('span', { class: 'muted small' }, ROLE_LABEL[role])),
      h('span', { class: 'avatar', 'aria-hidden': 'true' }, initials(me.fullName))),
    h('button', { class: 'btn ghost small', onclick: signOut }, 'Sign out'));

  const view = document.getElementById('view');
  const nav = document.getElementById('tabs');
  const buttons = new Map();
  const ctx = {
    me,
    navigate: (id) => { location.hash = id; },
    reload: () => show(),
    setBadge(id, count) {
      const b = buttons.get(id);
      if (!b) return;
      b.querySelector('.count')?.remove();
      if (count > 0) b.append(h('span', { class: 'count' }, count));
    },
  };
  nav.setAttribute('role', 'tablist');
  for (const tab of tabs) {
    const b = h('button', { class: 'tab', role: 'tab', id: 'tab-' + tab.id, onclick: () => ctx.navigate(tab.id) }, tab.label);
    buttons.set(tab.id, b);
    nav.append(b);
  }

  let token = 0;
  async function show() {
    const id = location.hash.slice(1);
    const tab = tabs.find((t) => t.id === id) || tabs[0];
    for (const [tid, b] of buttons) b.setAttribute('aria-selected', String(tid === tab.id));
    const mine = ++token;
    view.replaceChildren(h('p', { class: 'muted' }, 'Loading\u2026'));
    const scratch = h('div');
    try {
      await tab.render(scratch, ctx);
    } catch (e) {
      scratch.replaceChildren(h('div', { class: 'card' }, h('p', { class: 'form-error' }, errorText(e)),
        h('button', { class: 'btn ghost', onclick: show }, 'Try again')));
    }
    if (mine === token) { view.replaceChildren(...scratch.childNodes); }
  }
  window.addEventListener('hashchange', show);
  await show();
  return ctx;
}

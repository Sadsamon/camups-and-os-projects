import { api, h, startApp, dataTable, announcementFeed, passwordView } from './core.js';

async function home(view, ctx) {
  const [profile, courses] = await Promise.all([api('GET', '/student/profile'), api('GET', '/student/courses')]);
  const marked = courses.filter((c) => c.grade != null);
  const average = marked.length ? Math.round(marked.reduce((sum, c) => sum + c.grade, 0) / marked.length) : null;
  const cols = [
    { label: 'Class', render: (c) => h('b', {}, c.courseCode + ' \u00b7 ' + c.courseTitle) }, { label: 'Teacher', render: (c) => c.teacherName || 'Not assigned yet' },
    { label: 'Semester', key: 'semester' },
    { label: 'Mark', render: (c) => c.grade == null ? h('span', { class: 'muted' }, 'Not marked yet') : h('span', { class: 'badge ' + (c.grade >= 60 ? 'ok' : 'bad') }, String(c.grade)) }];
  view.append(
    h('div', { class: 'section-title' }, h('div', {}, h('h1', {}, 'Hello, ' + profile.name), h('p', { class: 'muted' }, 'Your classes and marks.'))),
    h('div', { class: 'stats' },
      h('div', { class: 'stat' }, h('div', { class: 'num' }, courses.length), h('div', { class: 'label' }, 'Classes')),
      h('div', { class: 'stat' }, h('div', { class: 'num' }, average == null ? '\u2014' : average), h('div', { class: 'label' }, 'Average mark')),
      h('div', { class: 'stat' }, h('div', { class: 'num', style: null }, profile.major), h('div', { class: 'label' }, 'Major'))),
    h('div', { class: 'section-title' }, h('h2', {}, 'My classes')),
    dataTable(cols, courses, 'You are not enrolled in any class yet.'),
    h('div', { class: 'section-title' }, h('h2', {}, 'My details')),
    h('div', { class: 'card' }, h('dl', { class: 'kv' },
      h('dt', {}, 'Name'), h('dd', {}, profile.name), h('dt', {}, 'Email'), h('dd', {}, profile.email),
      h('dt', {}, 'Major'), h('dd', {}, profile.major), h('dt', {}, 'Username'), h('dd', {}, profile.username)),
      h('p', { class: 'muted small', style: null }, 'To correct your name or email, ask the headmaster.')));
}

async function announcements(view) {
  const items = await api('GET', '/student/announcements');
  view.append(h('div', { class: 'section-title' }, h('h1', {}, 'Announcements')), announcementFeed(items, () => false, () => {}));
}

startApp({ role: 'STUDENT', tabs: [
  { id: 'home', label: 'My classes', render: home }, { id: 'announcements', label: 'Announcements', render: announcements },
  { id: 'account', label: 'My password', render: (view) => passwordView(view) }] });

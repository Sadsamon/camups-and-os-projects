import { api, h, startApp, dataTable, formDialog, confirmDialog, toast, errorText, announcementFeed, passwordView } from './core.js';

const state = { courseId: null };

async function classes(view, ctx) {
  const list = await api('GET', '/teacher/courses');
  if (state.courseId && list.some((c) => c.id === state.courseId)) return roster(view, ctx, list.find((c) => c.id === state.courseId));
  state.courseId = null;
  view.append(h('div', { class: 'section-title' }, h('div', {}, h('h1', {}, 'My classes'),
    h('p', { class: 'muted' }, 'Classes the headmaster has assigned to you.'))));
  if (!list.length) {
    view.append(h('div', { class: 'table-wrap' }, h('div', { class: 'empty' }, 'No class is assigned to you yet. Ask the headmaster.')));
    return;
  }
  view.append(h('div', { class: 'cards' }, list.map((c) => h('div', { class: 'card' },
    h('span', { class: 'badge info' }, c.code), h('h3', { style: null }, c.title),
    h('p', { class: 'muted' }, c.enrolled + (c.enrolled === 1 ? ' student' : ' students')),
    h('button', { class: 'btn small', onclick: () => { state.courseId = c.id; ctx.reload(); } }, 'Open roster and marks')))));
}

async function roster(view, ctx, course) {
  const rows = await api('GET', `/teacher/courses/${course.id}/roster`);
  const cols = [
    { label: 'Student', render: (r) => h('b', {}, r.studentName) }, { label: 'Semester', key: 'semester' },
    { label: 'Mark (0 to 100)', render: (r) => {
      const input = h('input', { class: 'mark', type: 'number', min: 0, max: 100, inputmode: 'numeric', 'aria-label': 'Mark for ' + r.studentName, value: r.grade == null ? '' : r.grade });
      const save = h('button', { class: 'btn small', onclick: async () => {
        save.disabled = true;
        try {
          await api('PUT', `/teacher/registrations/${r.id}/grade`, { grade: input.value === '' ? null : Number(input.value) });
          toast('Mark saved for ' + r.studentName + '.');
        } catch (e) { toast(errorText(e), true); }
        save.disabled = false;
      } }, 'Save');
      return h('span', { class: 'row', style: null }, input, save);
    } }];
  view.append(
    h('div', { class: 'section-title' }, h('div', {}, h('p', {}, h('a', { href: '#classes', onclick: (e) => { e.preventDefault(); state.courseId = null; ctx.reload(); } }, '\u2190 All classes')),
      h('h1', {}, course.code + ' \u00b7 ' + course.title)),
      h('button', { class: 'btn', onclick: async () => {
        if (await formDialog({ title: 'Announcement for ' + course.code, intro: 'Only the students of this class see it.', submit: 'Publish',
          fields: [{ name: 'title', label: 'Title', required: true, maxlength: 100 }, { name: 'message', label: 'Message', type: 'textarea', required: true, maxlength: 500 }],
          onSubmit: (v) => api('POST', `/teacher/courses/${course.id}/announcements`, v) })) toast('Announcement published.');
      } }, 'Post announcement')),
    dataTable(cols, rows, 'No students are enrolled in this class yet.'));
}

async function announcements(view, ctx) {
  const items = await api('GET', '/teacher/announcements');
  view.append(h('div', { class: 'section-title' }, h('h1', {}, 'Announcements'),
    h('p', { class: 'muted' }, 'School news and the announcements of your classes. Post new ones from a class page.')),
    announcementFeed(items, (a) => a.author === ctx.me.username, (a) => confirmDialog({ title: 'Delete this announcement?', message: a.title, confirm: 'Delete', danger: true,
      action: async () => { await api('DELETE', `/teacher/announcements/${a.id}`); toast('Announcement deleted.'); ctx.reload(); } })));
}

startApp({ role: 'TEACHER', tabs: [
  { id: 'classes', label: 'My classes', render: classes }, { id: 'announcements', label: 'Announcements', render: announcements },
  { id: 'account', label: 'My password', render: (view) => passwordView(view) }] });

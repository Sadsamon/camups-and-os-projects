import { api, h, startApp, dataTable, pager, badge, formDialog, confirmDialog, toast, errorText,
         loadAll, announcementFeed, passwordView, currentSemester } from './core.js';

const state = { teacherFilter: '', studentQuery: '', studentPage: 1 };

/* ---------- Overview ---------- */
async function overview(view, ctx) {
  const [o, pending] = await Promise.all([api('GET', '/admin/overview'), api('GET', '/admin/teachers?status=PENDING')]);
  ctx.setBadge('teachers', o.pendingTeachers);
  const stat = (num, label, alert, go) => h('a', { class: 'stat' + (alert ? ' alert' : ''), href: '#' + go, style: null },
    h('div', { class: 'num' }, num), h('div', { class: 'label' }, label));
  view.append(
    h('div', { class: 'section-title' }, h('div', {}, h('h1', {}, 'Welcome, ' + ctx.me.fullName),
      h('p', { class: 'muted' }, 'Everything about your school in one place.'))),
    h('div', { class: 'stats' },
      stat(o.students, 'Students', false, 'students'), stat(o.teachers, 'Teachers', false, 'teachers'),
      stat(o.pendingTeachers, 'Waiting for approval', o.pendingTeachers > 0, 'teachers'),
      stat(o.courses, 'Classes', false, 'classes'), stat(o.enrollments, 'Enrollments', false, 'enrollments')),
    h('div', { class: 'section-title' }, h('h2', {}, 'Teacher sign-ups waiting for you')),
    pending.length === 0 ? h('div', { class: 'table-wrap' }, h('div', { class: 'empty' }, 'No sign-ups are waiting.'))
      : dataTable(teacherColumns(ctx, true), pending));
}

/* ---------- Teachers ---------- */
function teacherColumns(ctx, short) {
  const decide = (t, status, done) => async () => {
    try { await api('POST', `/admin/teachers/${t.id}/status`, { status }); toast(done); ctx.reload(); }
    catch (e) { toast(errorText(e), true); }
  };
  return [
    { label: 'Name', render: (t) => h('b', {}, t.name) },
    { label: 'Department', key: 'department' }, { label: 'Email', key: 'email' }, { label: 'Username', key: 'username' },
    { label: 'Status', render: (t) => badge(t.status) },
    { actions: true, render: (t) => [
      t.status === 'PENDING' ? h('button', { class: 'btn ok small', onclick: decide(t, 'ACTIVE', t.name + ' approved.') }, 'Approve') : null,
      t.status === 'PENDING' ? h('button', { class: 'btn danger small', onclick: decide(t, 'REJECTED', 'Sign-up rejected.') }, 'Reject') : null,
      !short && t.status === 'ACTIVE' ? h('button', { class: 'btn ghost small', onclick: () => confirmDialog({
        title: 'Disable ' + t.name + '?', message: 'They will be signed out and cannot sign in until you enable them again.',
        confirm: 'Disable', danger: true, action: async () => { await api('POST', `/admin/teachers/${t.id}/status`, { status: 'DISABLED' }); ctx.reload(); } }) }, 'Disable') : null,
      !short && (t.status === 'DISABLED' || t.status === 'REJECTED') ? h('button', { class: 'btn ok small', onclick: decide(t, 'ACTIVE', t.name + ' can sign in now.') }, t.status === 'REJECTED' ? 'Approve' : 'Enable') : null,
      !short ? h('button', { class: 'btn ghost small', onclick: () => resetPassword('teachers', t) }, 'Reset password') : null,
      !short ? h('button', { class: 'btn danger small', onclick: () => confirmDialog({
        title: 'Delete ' + t.name + '?', message: 'The account is removed. Their classes stay but have no teacher.',
        confirm: 'Delete', danger: true, action: async () => { await api('DELETE', `/admin/teachers/${t.id}`); toast('Teacher deleted.'); ctx.reload(); } }) }, 'Delete') : null,
    ] },
  ];
}

function resetPassword(kind, person) {
  return formDialog({ title: 'Reset password for ' + person.name, intro: 'Choose a new password and tell them in person.',
    fields: [{ name: 'newPassword', label: 'New password', type: 'text', required: true, maxlength: 64, hint: 'At least 8 characters with a letter and a digit.' }],
    submit: 'Set password', onSubmit: (v) => api('POST', `/admin/${kind}/${person.id}/reset-password`, { newPassword: v.newPassword }) })
    .then((ok) => ok && toast('Password changed.'));
}

async function teachers(view, ctx) {
  const list = await api('GET', '/admin/teachers' + (state.teacherFilter ? '?status=' + state.teacherFilter : ''));
  const filter = h('select', { class: 'search', 'aria-label': 'Filter by status', onchange: (e) => { state.teacherFilter = e.target.value; ctx.reload(); } },
    [['', 'All teachers'], ['PENDING', 'Waiting for approval'], ['ACTIVE', 'Active'], ['REJECTED', 'Rejected'], ['DISABLED', 'Disabled']]
      .map(([v, l]) => h('option', { value: v, selected: v === state.teacherFilter }, l)));
  view.append(
    h('div', { class: 'section-title' }, h('h1', {}, 'Teachers'),
      h('button', { class: 'btn', onclick: async () => {
        const ok = await formDialog({ title: 'Add a teacher', intro: 'This teacher can sign in straight away.', submit: 'Add teacher',
          fields: [{ name: 'fullName', label: 'Full name', required: true, maxlength: 80 },
            { name: 'email', label: 'Email', type: 'email', required: true, maxlength: 120 },
            { name: 'department', label: 'Department', required: true, maxlength: 60 },
            { name: 'username', label: 'Username', required: true, maxlength: 30, hint: 'Lower-case letters, digits, dot, dash or underscore.' },
            { name: 'password', label: 'First password', required: true, maxlength: 64, hint: 'At least 8 characters with a letter and a digit.' }],
          onSubmit: (v) => api('POST', '/admin/teachers', v) });
        if (ok) { toast('Teacher added.'); ctx.reload(); }
      } }, 'Add teacher')),
    h('div', { class: 'row' }, filter), h('div', { style: null }), dataTable(teacherColumns(ctx, false), list, 'No teachers match this filter.'));
  ctx.setBadge('teachers', (await api('GET', '/admin/overview')).pendingTeachers);
}

/* ---------- Students ---------- */
function studentForm(existing) {
  const fields = [{ name: 'name', label: 'Full name', required: true, maxlength: 80, value: existing && existing.name },
    { name: 'email', label: 'Email', type: 'email', required: true, maxlength: 120, value: existing && existing.email },
    { name: 'major', label: 'Major', required: true, maxlength: 40, value: existing && existing.major }];
  if (!existing) fields.push(
    { name: 'username', label: 'Username', required: true, maxlength: 30, hint: 'The student signs in with this.' },
    { name: 'password', label: 'First password', required: true, maxlength: 64, hint: 'At least 8 characters with a letter and a digit. The student can change it later.' });
  return fields;
}

async function students(view, ctx) {
  const data = await api('GET', `/admin/students?q=${encodeURIComponent(state.studentQuery)}&page=${state.studentPage}&size=10`);
  const search = h('input', { class: 'search', type: 'search', placeholder: 'Search name, email or major', value: state.studentQuery, 'aria-label': 'Search students' });
  let timer;
  search.addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(() => { state.studentQuery = search.value.trim(); state.studentPage = 1; ctx.reload(); }, 400); });
  const cols = [
    { label: 'Name', render: (s) => h('b', {}, s.name) }, { label: 'Email', key: 'email' }, { label: 'Major', key: 'major' },
    { label: 'Username', key: 'username' }, { label: 'Account', render: (s) => s.status ? badge(s.status) : h('span', { class: 'muted' }, 'No login') },
    { actions: true, render: (s) => [
      h('button', { class: 'btn ghost small', onclick: async () => {
        if (await formDialog({ title: 'Edit student', fields: studentForm(s), onSubmit: (v) => api('PUT', `/admin/students/${s.id}`, v) })) { toast('Student updated.'); ctx.reload(); }
      } }, 'Edit'),
      s.status ? h('button', { class: 'btn ghost small', onclick: () => resetPassword('students', s) }, 'Reset password') : null,
      s.status ? h('button', { class: 'btn ghost small', onclick: async () => {
        try { await api('POST', `/admin/students/${s.id}/status`, { status: s.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE' }); ctx.reload(); }
        catch (e) { toast(errorText(e), true); } } }, s.status === 'ACTIVE' ? 'Disable' : 'Enable') : null,
      h('button', { class: 'btn danger small', onclick: () => confirmDialog({ title: 'Delete ' + s.name + '?',
        message: 'The student and the login account are removed. A student with enrollments must be removed from classes first.',
        confirm: 'Delete', danger: true, action: async () => { await api('DELETE', `/admin/students/${s.id}`); toast('Student deleted.'); ctx.reload(); } }) }, 'Delete'),
    ] }];
  const table = dataTable(cols, data.items, 'No students found.');
  if (data.items.length) table.append(pager(data, (p) => { state.studentPage = p; ctx.reload(); }));
  view.append(
    h('div', { class: 'section-title' }, h('h1', {}, 'Students'),
      h('button', { class: 'btn', onclick: async () => {
        if (await formDialog({ title: 'Add a student', intro: 'This creates the student and the login account.', submit: 'Add student',
          fields: studentForm(null), onSubmit: (v) => api('POST', '/admin/students', v) })) { toast('Student added.'); ctx.reload(); }
      } }, 'Add student')),
    h('div', { class: 'row' }, search), h('div', { style: null }), table);
  if (state.studentQuery) search.focus();
}

/* ---------- Classes ---------- */
async function classes(view, ctx) {
  const [list, teacherList] = await Promise.all([api('GET', '/admin/courses'), api('GET', '/admin/teachers?status=ACTIVE')]);
  const form = (c) => [
    { name: 'code', label: 'Class code', required: true, maxlength: 20, value: c && c.code, hint: 'For example CS-101' },
    { name: 'title', label: 'Title', required: true, maxlength: 100, value: c && c.title },
    { name: 'teacherId', label: 'Teacher', type: 'select', value: c && c.teacherId != null ? c.teacherId : '',
      options: [{ value: '', label: 'No teacher yet' }, ...teacherList.map((t) => ({ value: t.id, label: t.name + ' (' + t.department + ')' }))] }];
  const body = (v) => ({ code: v.code, title: v.title, teacherId: v.teacherId === '' ? null : Number(v.teacherId) });
  const cols = [
    { label: 'Code', render: (c) => h('b', {}, c.code) }, { label: 'Title', key: 'title' },
    { label: 'Teacher', render: (c) => c.teacherName || h('span', { class: 'muted' }, 'Not assigned') },
    { label: 'Students', key: 'enrolled' },
    { actions: true, render: (c) => [
      h('button', { class: 'btn ghost small', onclick: async () => {
        if (await formDialog({ title: 'Edit class', fields: form(c), onSubmit: (v) => api('PUT', `/admin/courses/${c.id}`, body(v)) })) { toast('Class updated.'); ctx.reload(); } } }, 'Edit'),
      h('button', { class: 'btn danger small', onclick: () => confirmDialog({ title: 'Delete class ' + c.code + '?',
        message: 'A class that still has students cannot be deleted. Remove the enrollments first.', confirm: 'Delete', danger: true,
        action: async () => { await api('DELETE', `/admin/courses/${c.id}`); toast('Class deleted.'); ctx.reload(); } }) }, 'Delete')] }];
  view.append(h('div', { class: 'section-title' }, h('h1', {}, 'Classes'),
    h('button', { class: 'btn', onclick: async () => {
      if (await formDialog({ title: 'Add a class', submit: 'Add class', fields: form(null), onSubmit: (v) => api('POST', '/admin/courses', body(v)) })) { toast('Class added.'); ctx.reload(); } } }, 'Add class')),
    dataTable(cols, list, 'No classes yet.'));
}

/* ---------- Enrollments ---------- */
async function enrollments(view, ctx) {
  const [list, courseList, studentList] = await Promise.all([api('GET', '/admin/registrations'), api('GET', '/admin/courses'), loadAll('/admin/students')]);
  const cols = [
    { label: 'Student', render: (r) => h('b', {}, r.studentName) },
    { label: 'Class', render: (r) => `${r.courseCode} \u00b7 ${r.courseTitle}` }, { label: 'Teacher', key: 'teacherName' },
    { label: 'Semester', key: 'semester' }, { label: 'Mark', render: (r) => r.grade == null ? h('span', { class: 'muted' }, 'Not marked') : String(r.grade) },
    { actions: true, render: (r) => h('button', { class: 'btn danger small', onclick: () => confirmDialog({ title: 'Remove this enrollment?',
      message: `${r.studentName} will be removed from ${r.courseCode}. Their mark is lost.`, confirm: 'Remove', danger: true,
      action: async () => { await api('DELETE', `/admin/registrations/${r.id}`); toast('Enrollment removed.'); ctx.reload(); } }) }, 'Remove') }];
  view.append(h('div', { class: 'section-title' }, h('h1', {}, 'Enrollments'),
    h('button', { class: 'btn', disabled: !studentList.length || !courseList.length, onclick: async () => {
      if (await formDialog({ title: 'Enroll a student', submit: 'Enroll',
        fields: [{ name: 'studentId', label: 'Student', type: 'select', required: true, options: studentList.map((s) => ({ value: s.id, label: s.name + ' (' + s.major + ')' })) },
          { name: 'courseId', label: 'Class', type: 'select', required: true, options: courseList.map((c) => ({ value: c.id, label: c.code + ' \u00b7 ' + c.title })) },
          { name: 'semester', label: 'Semester', required: true, maxlength: 24, value: currentSemester(), hint: 'Format: 2026-FALL or 2027-SPRING' }],
        onSubmit: (v) => api('POST', '/admin/registrations', { studentId: Number(v.studentId), courseId: Number(v.courseId), semester: v.semester }) })) { toast('Student enrolled.'); ctx.reload(); } } }, 'Enroll student')),
    dataTable(cols, list, 'Nobody is enrolled yet.'));
}

/* ---------- Announcements ---------- */
async function announcements(view, ctx) {
  const items = await api('GET', '/announcements');
  view.append(h('div', { class: 'section-title' }, h('h1', {}, 'School announcements'),
    h('button', { class: 'btn', onclick: async () => {
      if (await formDialog({ title: 'New announcement', intro: 'Everybody in the school can read it.', submit: 'Publish',
        fields: [{ name: 'title', label: 'Title', required: true, maxlength: 100 }, { name: 'message', label: 'Message', type: 'textarea', required: true, maxlength: 500 }],
        onSubmit: (v) => api('POST', '/admin/announcements', v) })) { toast('Announcement published.'); ctx.reload(); } } }, 'New announcement')),
    announcementFeed(items, () => true, (a) => confirmDialog({ title: 'Delete this announcement?', message: a.title, confirm: 'Delete', danger: true,
      action: async () => { await api('DELETE', `/admin/announcements/${a.id}`); toast('Announcement deleted.'); ctx.reload(); } })));
}

startApp({ role: 'HEADMASTER', tabs: [
  { id: 'overview', label: 'Overview', render: overview }, { id: 'teachers', label: 'Teachers', render: teachers },
  { id: 'students', label: 'Students', render: students }, { id: 'classes', label: 'Classes', render: classes },
  { id: 'enrollments', label: 'Enrollments', render: enrollments }, { id: 'announcements', label: 'Announcements', render: announcements },
  { id: 'account', label: 'My password', render: (view) => passwordView(view) }] });

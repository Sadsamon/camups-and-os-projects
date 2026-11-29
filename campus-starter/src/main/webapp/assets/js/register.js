import { api, errorText } from './core.js';

const form = document.getElementById('signup');
const problem = document.getElementById('problem');
const go = document.getElementById('go');

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  problem.hidden = true;
  const fail = (text) => { problem.textContent = text; problem.hidden = false; };
  if (form.password.value !== form.again.value) return fail('The two passwords are not the same.');
  go.disabled = true;
  try {
    await api('POST', '/auth/register-teacher', {
      fullName: form.fullName.value, email: form.email.value, department: form.department.value,
      username: form.username.value, password: form.password.value });
    form.hidden = true;
    document.getElementById('done').hidden = false;
  } catch (e) {
    fail(errorText(e));
    go.disabled = false;
  }
});

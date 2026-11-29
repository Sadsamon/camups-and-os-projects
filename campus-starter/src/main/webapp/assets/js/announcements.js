// Optional demo: shows the titles of new school-wide announcements as they are published.
const state = document.getElementById('state');
const list = document.getElementById('events');
const base = location.pathname.replace(/\/announcements\.html$/, '');
const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
const channel = new WebSocket(protocol + '//' + location.host + base + '/ws/announcements');
channel.onopen = () => { state.textContent = 'Connected. Waiting for news.'; };
channel.onclose = () => { state.textContent = 'Connection closed.'; };
channel.onerror = () => { state.textContent = 'Connection error.'; };
channel.onmessage = (event) => {
  const item = document.createElement('li');
  item.textContent = event.data;           // treated as TEXT, never as HTML
  list.prepend(item);
};

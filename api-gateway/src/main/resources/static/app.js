'use strict';
// Web client. It only talks to the API gateway.
const $ = id => document.getElementById(id);
const time = iso => iso ? new Date(iso).toLocaleTimeString([], {hour: '2-digit', minute: '2-digit'}) : '';
let account = null; // {name, header}, kept only in memory
let locations = [];
let live = null;

const el = (tag, props = {}, ...children) => {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children);
  return node;
};
const isAdmin = () => account?.name === 'admin';

function show(text, error = false) {
  $('message').textContent = text;
  $('message').className = error ? 'error' : '';
}

async function api(method, path, body) {
  const headers = {};
  if (account) headers.Authorization = account.header;
  if (body) headers['Content-Type'] = 'application/json';
  const response = await fetch('/api' + path, {method, headers, body: body && JSON.stringify(body)});
  const text = await response.text();
  if (!response.ok) {
    let message = response.status === 401 ? 'Wrong account or password' : 'Error ' + response.status;
    try { message = JSON.parse(text).message || message; } catch { /* no JSON body */ }
    throw new Error(message);
  }
  return text ? JSON.parse(text) : null;
}

// Runs a user action, shows the result, then refreshes the page data.
async function act(action, done) {
  try {
    const result = await action();
    show(typeof done === 'function' ? done(result) : done);
    return result;
  } catch (e) {
    show(e.message, true);
  } finally {
    await refreshDriver();
  }
}

// ----- availability (public, updated live with Server-Sent Events)

async function loadLocations(selected = $('location').value) {
  locations = await api('GET', '/locations');
  $('location').replaceChildren(...locations.map(l => el('option', {value: l.id, textContent: l.name})));
  if (locations.some(l => l.id === selected)) $('location').value = selected;
  openLocation();
}

function openLocation() {
  live?.close();
  const location = locations.find(l => l.id === $('location').value);
  if (!location) {
    $('spaces').replaceChildren();
    $('counters').textContent = $('pricing').textContent = '';
    return;
  }
  $('pricing').textContent = location.address + '. ' + describe(location.pricing);
  live = new EventSource(`/api/locations/${location.id}/availability/stream`);
  live.addEventListener('availability', e => renderSpaces(JSON.parse(e.data)));
}

function describe(p) {
  const text = {
    HOURLY: () => `${p.hourlyRate} RON per started hour`,
    FLAT_RATE: () => `${p.flatFee} RON flat fee`,
    PEAK_OFF_PEAK: () => `${p.peakRate} RON per hour from ${p.peakStart.slice(0, 5)} to ${p.peakEnd.slice(0, 5)}, otherwise ${p.offPeakRate} RON`,
    DAILY_CAP: () => `${p.hourlyRate} RON per started hour, at most ${p.dailyCap} RON per day`
  }[p.type]();
  return text + (p.freeMinutes ? `, first ${p.freeMinutes} minutes free` : '');
}

function renderSpaces(view) {
  $('counters').textContent = `${view.available} available, ${view.reserved} reserved, ${view.occupied} occupied, `
    + `${view.outOfService} out of service (${view.total} total)`;
  $('spaces').replaceChildren(...view.spaces.map(s => {
    const card = el('div', {className: 'space ' + s.status}, el('strong', {textContent: s.code}),
      el('span', {textContent: s.type.toLowerCase()}),
      el('span', {textContent: s.status.toLowerCase().replaceAll('_', ' ')}));
    const button = (label, action, done) =>
      card.append(el('button', {textContent: label, onclick: () => act(action, done)}), ' ');
    if (account && s.status === 'AVAILABLE') {
      button('Reserve', () => api('POST', '/reservations', {userId: $('user').value, spaceId: s.id}),
        r => `Space ${s.code} is reserved until ${time(r.expiresAt)}`);
      button('Park', () => park(s.id), `Session started on ${s.code}`);
    }
    if (isAdmin()) {
      const path = `/locations/${view.locationId}/spaces/${s.id}`;
      if (s.status === 'AVAILABLE') {
        button('Out of service', () => api('POST', path + '/out-of-service'), `${s.code} is out of service`);
      }
      if (s.status === 'OUT_OF_SERVICE') {
        button('Return to service', () => api('POST', path + '/return-to-service'), `${s.code} is available`);
      }
      if (s.status === 'AVAILABLE' || s.status === 'OUT_OF_SERVICE') {
        button('Remove', async () => { await api('DELETE', path); await loadLocations(); }, `${s.code} was removed`);
      }
    }
    return card;
  }));
}

// ----- driver

const park = spaceId => api('POST', '/sessions', {userId: $('user').value, spaceId});

function table(id, head, rows) {
  $(id).replaceChildren(el('tr', {}, ...head.map(h => el('th', {textContent: h}))),
    ...rows.map(cells => el('tr', {}, ...cells.map(c => el('td', {}, c ?? '')))));
}

async function refreshDriver() {
  if (!account || !$('user').value) return;
  const query = '?userId=' + encodeURIComponent($('user').value);
  try {
    const [reservations, sessions, notifications] = await Promise.all(
      ['/reservations', '/sessions', '/notifications'].map(p => api('GET', p + query)));
    table('reservations', ['Space', 'Until', 'Status', ''], reservations.slice(0, 8).map(r => {
      const actions = el('span');
      if (r.status === 'ACTIVE') {
        actions.append(
          el('button', {textContent: 'Park', onclick: () => act(() => park(r.spaceId), 'Session started on ' + r.spaceCode)}), ' ',
          el('button', {textContent: 'Cancel', className: 'plain',
            onclick: () => act(() => api('POST', `/reservations/${r.id}/cancel`), 'Reservation cancelled')}));
      }
      return [r.spaceCode, time(r.expiresAt), r.status, actions];
    }));
    table('sessions', ['Space', 'Entry', 'Exit', 'Cost', 'Status', ''], sessions.slice(0, 8).map(s => [
      s.spaceCode, time(s.entryTime), time(s.exitTime), s.cost === null ? '' : s.cost.toFixed(2) + ' RON', s.status,
      s.status === 'COMPLETED' ? '' : el('button', {textContent: 'Leave and pay', onclick: () => act(
        () => api('POST', `/sessions/${s.id}/end`, {method: $('method').value}),
        r => `Paid ${r.cost.toFixed(2)} RON by ${r.method}, ${r.transactionId}`)})]));
    $('notifications').replaceChildren(...notifications.slice(0, 8).map(n =>
      el('li', {textContent: `${time(n.sentAt)} [${n.channel}] ${n.message}`})));
  } catch (e) {
    show(e.message, true);
  }
}

// ----- log in

$('login').onsubmit = async e => {
  e.preventDefault();
  const {user, password} = Object.fromEntries(new FormData(e.target));
  account = {name: user, header: 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(user + ':' + password)))};
  try {
    const users = await api('GET', '/users');
    $('user').replaceChildren(...users.map(u =>
      el('option', {value: u.id, textContent: `${u.name} (${u.preferredChannel})`})));
    e.target.reset();
    show('');
    updateLayout();
    await refreshDriver();
  } catch (error) {
    account = null;
    show(error.message, true);
  }
};
$('logout').onclick = () => { account = null; show(''); updateLayout(); };

function updateLayout() {
  $('login').hidden = !!account;
  $('account').hidden = !account;
  $('who').textContent = account ? 'Logged in as ' + account.name : '';
  document.querySelector('.driver').hidden = !account;
  document.querySelector('.admin').hidden = !isAdmin();
  openLocation();
}

// ----- administration

function onSubmit(id, action, done) {
  $(id).onsubmit = async e => {
    e.preventDefault();
    const data = Object.fromEntries([...new FormData(e.target)].filter(([, value]) => value !== ''));
    if (await act(() => action(data), done)) e.target.reset();
    if (id === 'change-pricing') showPricingFields();
  };
}
onSubmit('new-location', async d => {
  const created = await api('POST', '/locations', {...d, pricing: {type: 'HOURLY', hourlyRate: 5}});
  await loadLocations(created.id);
  return created;
}, l => l.name + ' was created');
onSubmit('new-space', async d => {
  const space = await api('POST', `/locations/${$('location').value}/spaces`, d);
  await loadLocations();
  return space;
}, s => 'Space ' + s.code + ' was added');
onSubmit('change-pricing', async d => {
  const location = await api('PUT', `/locations/${$('location').value}/pricing`, d);
  await loadLocations();
  return location;
}, l => 'New pricing: ' + describe(l.pricing));

const pricingType = document.querySelector('#change-pricing [name=type]');
function showPricingFields() {
  document.querySelectorAll('#change-pricing [data-for]').forEach(label => {
    const needed = label.dataset.for.split(' ').includes(pricingType.value);
    label.hidden = !needed;
    label.querySelector('input').disabled = !needed;
    label.querySelector('input').required = needed;
  });
}
pricingType.onchange = showPricingFields;

$('delete-location').onclick = () => {
  const name = $('location').selectedOptions[0]?.textContent;
  if (name && confirm(`Delete ${name} and all its spaces?`)) {
    act(async () => { await api('DELETE', '/locations/' + $('location').value); await loadLocations(); }, name + ' was deleted');
  }
};

$('location').onchange = openLocation;
$('user').onchange = refreshDriver;
setInterval(refreshDriver, 5000); // expired reservations and new notifications
showPricingFields();
loadLocations().catch(e => show(e.message, true));

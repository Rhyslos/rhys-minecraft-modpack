'use strict';
/* Everything here comes from data.js, which the game writes. */
const W = window.WIKI || {items: {}, ways: [], skills: [], mods: {}, icons: {columns: 1, rows: 1}, odds: {}};
const $ = id => document.getElementById(id);
const esc = text => String(text).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'}[c]));
const ids = Object.keys(W.items);
const place = Object.fromEntries(ids.map((id, i) => [id, i]));
const name = id => W.items[id] ? W.items[id].n : id;
const modOf = id => id.split(':')[0];

// Putting it in order

const madeBy = {}, usedIn = {};
for (const way of W.ways) {
  (madeBy[way.r] = madeBy[way.r] || []).push(way);
  for (const part of new Set(way.p.flatMap(part => part.slice(1)))) (usedIn[part] = usedIn[part] || []).push(way);
}
for (const way of W.ways) for (const station of way.s) (usedIn[station] = usedIn[station] || []);

// The usual way comes first. Taking a block apart, or melting failed work, comes last.
const unusual = way => way.k === 'craft' && way.p.length === 1 && way.c >= 4 && /_block$/.test(way.p[0][1] || '') ? 3 : /^Failed work/.test(way.t || '') ? 2 : way.k === 'craft' || way.k === 'cook' ? 1 : 0;
for (const list of Object.values(madeBy)) list.sort((a, b) => unusual(a) - unusual(b));

const guides = {}, boxes = {}, groups = [];
for (const [mod, texts] of Object.entries(W.mods)) {
  for (const page of texts.pages || []) guides[page.id] = page;
  const left = new Set(ids.filter(id => modOf(id) === mod));
  for (const group of texts.groups || []) {
    const found = [];
    for (const wanted of group.items) {
      const full = wanted.includes(':') ? wanted : mod + ':' + wanted;
      const hits = full.includes('*') ? ids.filter(id => fits(full, id)) : W.items[full] ? [full] : [];
      for (const id of hits) if (!found.includes(id) && (!full.includes('*') || left.has(id))) { found.push(id); left.delete(id); }
    }
    if (found.length) groups.push({mod, title: group.title, items: found});
  }
  if (left.size) groups.push({mod, title: 'Other things', items: [...left]});
}
for (const page of W.skills) for (const box of page.boxes) boxes[box.id] = Object.assign(box, {page});

function fits(pattern, id) {
  return new RegExp('^' + pattern.split('*').map(part => part.replace(/[.+?^${}()|[\]\\]/g, '\\$&')).join('.*') + '$').test(id);
}

/** What a mod says about an item. The longest match wins, so one item can differ from its group. */
function text(kind, id) {
  let best = null, length = -1;
  for (const [mod, texts] of Object.entries(W.mods)) {
    for (const [keys, value] of Object.entries(texts[kind] || {})) for (const key of keys.split(' ')) {
      const full = key.includes(':') ? key : mod + ':' + key;
      const size = full === id ? 1000 : full.replace(/\*/g, '').length;
      if (size > length && fits(full, id)) { best = rich(value, mod); length = size; }
    }
  }
  return best;
}

// Small pieces

function icon(id, size = 32) {
  const at = place[id];
  if (at === undefined) return '';
  const {columns, rows} = W.icons;
  return `<span class="i" style="--s:${size}px;background-size:${columns * size}px ${rows * size}px;background-position:${-(at % columns) * size}px ${-Math.floor(at / columns) * size}px"></span>`;
}
const href = id => '#item/' + id;
const link = (id, label) => W.items[id] ? `<a class="link" href="${href(id)}">${icon(id, 16)}${esc(label || name(id))}</a>` : esc(label || id.split(':').pop().replace(/_/g, ' '));
const chip = (id, here) => `<li><a ${here ? 'class="here" aria-current="page"' : ''} href="${href(id)}">${icon(id, 32)}${esc(name(id))}</a></li>`;
const boxLink = box => `<a href="#skill/${box.id}">${esc(box.n)}</a>`;

/** Turns [[item]], [[guide:name|label]], [[skill:page/box]] and {{item}} in the texts into links and recipes. */
function rich(html, mod) {
  const full = id => id.includes(':') ? id : mod + ':' + id;
  return html.replace(/(\{\{[^}]+\}\}\s*)+/g, all => {
    // {{item<part}} picks the recipe that uses that part.
    const found = [...all.matchAll(/\{\{([^}<]+)(?:<([^}]+))?\}\}/g)].map(([, id, part]) => (madeBy[full(id)] || []).filter(way => !part || way.p.some(slot => slot.includes(full(part))))).filter(made => made.length);
    return found.length ? ways(found.map(made => recipe(made[0], true)).join('')) : '';
  }).replace(/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g, (all, target, label) => {
    if (target.startsWith('guide:')) {
      const guide = guides[target.slice(6)];
      return guide ? `<a href="#guide/${guide.id}">${label || esc(guide.title)}</a>` : label || '';
    }
    if (target.startsWith('skill:')) {
      const box = boxes[target.slice(6)];
      return box ? boxLink(box) : label || '';
    }
    return link(full(target), label);
  });
}

// Recipes. A slot that takes several things shows them one after another.

const slots = new Map();
let slotNumber = 0;

function slot(part, big) {
  const size = big ? 'slot big' : 'slot';
  if (!part || !part.length) return `<span class="${size}"></span>`;
  const [count, ...options] = part;
  const number = count > 1 ? `<span class="n">${count}</span>` : '';
  let extra = '';
  if (options.length > 1) { slots.set(++slotNumber, {options, at: 0}); extra = ` data-slot="${slotNumber}"`; }
  return `<a class="${size}"${extra} href="${href(options[0])}" title="${esc(name(options[0]))}" aria-label="${esc(name(options[0]))}">${icon(options[0], 32)}${number}</a>`;
}

if (!matchMedia('(prefers-reduced-motion: reduce)').matches) setInterval(() => {
  for (const element of document.querySelectorAll('[data-slot]')) {
    const state = slots.get(+element.dataset.slot);
    if (element.matches(':hover')) continue;
    state.at = (state.at + 1) % state.options.length;
    const id = state.options[state.at];
    element.href = href(id);
    element.title = name(id);
    element.setAttribute('aria-label', name(id));
    element.querySelector('.i').outerHTML = icon(id, 32);
  }
}, 1300);

const HOW = {
  craft: 'Crafting', cook: 'Furnace and fire', smith: 'Hammering', melt: 'Smelting', dry: 'Drying', split: 'Splitting',
  light: 'Lighting', boil: 'Boiling', bake: 'Baking in the oven', fry: 'Frying in the oven', stew: 'Boiling in the oven', brew: 'Brewing'
};

function words(way) {
  const count = new Map();
  for (const part of way.p) if (part.length) {
    const options = part.slice(1), key = options.join();
    const label = options.length === 1 ? name(options[0]) : options.length < 4 ? options.map(name).join(' or ') : `${name(options[0])} (or ${options.length - 1} others)`;
    count.set(key, {label, n: (count.get(key) ? count.get(key).n : 0) + part[0]});
  }
  return [...count.values()].map(({label, n}) => `${n} × ${esc(label)}`).join(', ');
}

function recipe(way, named) {
  const stand = way.k === 'craft' && way.s.includes('minecraft:armor_stand');
  let input;
  if (way.k === 'craft' && !stand) {
    const width = way.w || (way.p.length <= 4 ? 2 : 3);
    const size = width <= 2 && Math.ceil(way.p.length / width) <= 2 ? 2 : 3;
    const cells = [];
    for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) cells.push(slot(x < width ? way.p[y * width + x] : null));
    input = `<div class="grid" style="--w:${size}">${cells.join('')}</div>`;
    const bench = !way.s.includes('minecraft:crafting_table');
    var where = bench ? 'At the ' + way.s.map(id => link(id)).join(' or ') : size === 2 ? 'In your inventory, or at a ' + link('minecraft:crafting_table') : 'At a ' + link('minecraft:crafting_table');
    if (!way.w && way.p.length > 1) where += '. Any order works.';
  } else {
    input = `<div class="row" style="gap:4px">${way.p.filter(part => part.length).map(part => slot(part)).join('')}</div>`;
    const between = way.k === 'melt' && !way.s.includes('rhys_blacksmithing:bellows') ? ' or ' : ' + ';
    where = stand ? 'Hung on an ' + link('minecraft:armor_stand') + ', with the straps last' : way.k === 'smith' ? way.s.map(id => link(id)).join(', ') : way.s.map(id => link(id)).join(between);
  }
  return `<div class="way">${named ? `<b>${link(way.r)}</b>` : ''}<div class="at">${where}</div><div class="row">${input}<span class="arrow"></span>${slot([way.c, way.r], true)}</div><p class="words">${words(way)}</p>${way.t ? `<p class="note">${esc(way.t)}</p>` : ''}</div>`;
}

let hiddenParts = [];
function some(list, show, draw, wrap) {
  if (list.length <= show + 2) return wrap(list.map(draw).join(''));
  hiddenParts.push(() => wrap(list.map(draw).join('')));
  return `<div data-more="${hiddenParts.length - 1}">${wrap(list.slice(0, show).map(draw).join(''))}<button class="more">Show all ${list.length}</button></div>`;
}
const ways = list => `<div class="ways">${list}</div>`;
const chips = list => `<ul class="chips">${list}</ul>`;

// Pages

function learnNote(id) {
  const all = (W.items[id].b || []).map(box => boxes[box]).filter(box => box);
  if (!all.length || !W.odds.on) return '';
  return all.filter(box => box.rank > 0).map(box => {
    const key = box.key.includes(id);
    const how = box.tries ? (key ? 'When the box is open, just try to make this until it works.' : `Learn it by making ${box.key.slice(0, 3).map(other => link(other)).join(' or ')} first.`) : 'You can make it as soon as the box is open.';
    return `<div class="learn"><p><b>You have to learn this.</b> It's in the box ${boxLink(box)}, under <a href="#skills/${box.page.id}">${esc(box.page.n)}</a>. ${how}</p></div>`;
  }).join('');
}

function itemPage(id) {
  const item = W.items[id];
  if (!item) return missing(id);
  const mod = modOf(id), texts = W.mods[mod];
  const facts = item.f.map(([label, value]) => `<dt>${esc(label)}</dt><dd>${esc(value)}</dd>`).join('');
  const box = `<aside class="box"><div class="pic">${icon(id, 128)}</div><dl>${facts}<dt>From</dt><dd>${esc(texts ? texts.name : mod === 'minecraft' ? 'Minecraft' : mod)}</dd></dl></aside>`;
  const about = text('facts', id);
  let html = `<h1>${esc(item.n)}</h1>${box}`;
  if (about) html += `<p>${about}</p>`;
  html += learnNote(id);

  const find = text('find', id), made = madeBy[id] || [];
  html += '<h2>How to get it</h2>';
  if (find) html += `<h3>Finding it</h3><p>${find}</p>`;
  const kinds = [...new Set(made.map(way => way.k))];
  for (const kind of kinds) html += `<h3>${HOW[kind] || kind}</h3>` + some(made.filter(way => way.k === kind), 6, way => recipe(way), ways);
  if (!find && !made.length) {
    html += mod === 'minecraft' ? `<p>This works like in normal Minecraft. <a href="https://minecraft.wiki/w/${encodeURIComponent(item.n.replace(/ /g, '_'))}">Read about it on the Minecraft Wiki</a>.</p>` : '<p>There is no recipe for this.</p>';
  }

  const use = text('use', id);
  const uses = usedIn[id] || [], station = W.ways.filter(way => way.s[0] === id && way.k !== 'craft' && way.k !== 'cook' || way.s.includes(id) && mod !== 'minecraft');
  if (use || uses.length || station.length) {
    html += '<h2>What to use it for</h2>';
    if (use) html += `<p>${use}</p>`;
    const results = list => [...new Set(list.map(way => way.r))].filter(other => other !== id).sort((a, b) => (modOf(a) === 'minecraft') - (modOf(b) === 'minecraft'));
    const made = results(uses), here = results(station);
    if (made.length) html += `<h3>It's needed for</h3>` + some(made, 24, other => chip(other), chips);
    if (here.length) html += `<h3>Made with its help</h3>` + some(here, 24, other => chip(other), chips);
  }
  return html + seeAlso(id);
}

function seeAlso(id) {
  const mine = groups.filter(group => group.items.includes(id));
  if (!mine.length) return '';
  const mod = mine[0].mod;
  return `<section class="see"><h2>More from ${esc(W.mods[mod].name)}</h2>${groups.filter(group => group.mod === mod).map(group =>
    `<div class="line"><b>${esc(group.title)}</b><span class="links">${group.items.map(other => other === id ? `<b>${esc(name(other))}</b>` : `<a href="${href(other)}">${esc(name(other))}</a>`).join('')}</span></div>`).join('')}</section>`;
}

const RANKS = ['Novice', 'Apprentice', 'Journeyman', 'Expert', 'Master'];
const percent = number => Math.round(number * 100) + '%';

function oddsText() {
  return W.odds.on ? `The first attempt works ${percent(W.odds.first)} of the time, and each failure adds ${percent(W.odds.extra)}. Attempt number ${W.odds.most} always works. You get about half of the materials back when it fails.` : 'Learning is turned off on this server, so everything can be made right away.';
}

function skillsPage(id) {
  const page = W.skills.find(page => page.id === id);
  if (!page) return missing(id);
  const guide = guides[id];
  let html = `<h1>${esc(page.n)} skills</h1><p>Press <kbd>K</kbd> in the game to see the tree. ${oddsText()}</p>`;
  if (guide) html += `<p>New to this? Start with the guide: <a href="#guide/${guide.id}">${esc(guide.title)}</a>.</p>`;
  RANKS.forEach((rank, number) => {
    const all = page.boxes.filter(box => box.rank === number).sort((a, b) => a.x - b.x || a.y - b.y);
    if (all.length) html += `<h2>${rank}</h2><div class="cards">${all.map(card).join('')}</div>`;
  });
  return html;
}

function card(box) {
  const after = box.after.map(id => boxes[id]).filter(box => box).map(box => esc(box.n)).join(' and ');
  return `<a class="card" href="#skill/${box.id}"><b>${esc(box.n)}</b>${esc(box.t)}<span class="icons">${box.things.slice(0, 7).map(id => icon(id, 32)).join('')}</span>${after ? `<small>After ${after}</small>` : ''}</a>`;
}

function skillPage(id) {
  const box = boxes[id];
  if (!box) return missing(id);
  let html = `<h1>${esc(box.n)}</h1><p>${esc(box.t)}</p><p>${RANKS[box.rank]} box under <a href="#skills/${box.page.id}">${esc(box.page.n)}</a>.</p><h2>How to learn it</h2>`;
  const steps = [];
  if (box.rank > 0) {
    const after = box.after.map(id => boxes[id]).filter(box => box);
    if (after.length) steps.push(`Finish ${after.map(boxLink).join(' and ')} first.`);
    if (box.needs) steps.push(`Get hold of ${link(box.needs)}, from ${esc(box.from)}. A friend can make it for you.`);
    const key = box.key.map(id => link(id)).join(' or ');
    steps.push(box.tries ? `Try to make ${key} until it works. ${oddsText()}` : box.get ? `Make or get ${key}. Then the next box opens.` : `Make ${key}. It works the first time.`);
    html += `<ol>${steps.map(step => `<li>${step}</li>`).join('')}</ol>`;
  } else html += '<p>Everyone knows this from the start.</p>';
  html += `<h2>What you can make</h2>${some(box.things, 40, id => chip(id), chips)}`;
  const made = box.key.filter(id => madeBy[id]);
  if (made.length) html += `<h2>Recipe${made.length > 1 ? 's' : ''}</h2>${ways(made.slice(0, 4).map(id => recipe(madeBy[id][0], true)).join(''))}`;
  const next = Object.values(boxes).filter(other => other.after.includes(id));
  if (next.length) html += `<h2>What comes next</h2><div class="cards">${next.map(card).join('')}</div>`;
  return html;
}

function guidePage(id) {
  const guide = guides[id];
  if (!guide) return missing(id);
  const mod = Object.keys(W.mods).find(mod => (W.mods[mod].pages || []).includes(guide));
  return `<h1>${esc(guide.title)}</h1>${rich(guide.html, mod)}`;
}

function modPage(mod) {
  if (!W.mods[mod]) return missing(mod);
  return `<h1>${esc(W.mods[mod].name)}</h1><p>${W.mods[mod].about || ''}</p>${groups.filter(group => group.mod === mod).map(group => `<h2>${esc(group.title)}</h2>${chips(group.items.map(id => chip(id)).join(''))}`).join('')}`;
}

function guideCards() {
  return `<div class="cards">${Object.values(guides).sort((a, b) => a.order - b.order).map(guide => `<a class="card" href="#guide/${guide.id}"><b>${esc(guide.title)}</b>${esc(guide.text)}</a>`).join('')}</div>`;
}

function frontPage() {
  const all = Object.keys(W.mods).filter(mod => groups.some(group => group.mod === mod));
  return `<h1>Rhy's Wiki</h1><p>Everything in your mods, written by the game itself from the recipes you're playing with. Search at the top, or press <kbd>/</kbd>.</p>
    <h2>Guides</h2>${guideCards()}
    <h2>Skill trees</h2><div class="cards">${W.skills.map(page => `<a class="card" href="#skills/${page.id}"><b>${esc(page.n)}</b>${page.boxes.length} boxes<span class="icons">${page.boxes.slice(0, 6).map(box => icon(box.things[0], 32)).join('')}</span></a>`).join('')}</div>
    <h2>Items</h2><div class="cards">${all.map(mod => `<a class="card" href="#mod/${mod}"><b>${esc(W.mods[mod].name)}</b>${esc(W.mods[mod].about || '')}</a>`).join('')}</div>
    <p>In the game: <kbd>/rhylib help</kbd> opens this page, <kbd>/rhylib help tongs</kbd> looks something up, and right-clicking anything in the skill trees opens its page.</p>`;
}

// Search

const index = [
  ...Object.values(guides).map(guide => ({to: '#guide/' + guide.id, n: guide.title, kind: 'Guide', rank: 0})),
  ...Object.values(boxes).map(box => ({to: '#skill/' + box.id, n: box.n, kind: box.page.n + ' skill', rank: 2})),
  ...ids.map(id => ({to: href(id), id, n: name(id), kind: W.mods[modOf(id)] ? W.mods[modOf(id)].name : 'Minecraft', rank: W.mods[modOf(id)] ? 1 : 3}))
].map(hit => Object.assign(hit, {low: hit.n.toLowerCase()}));

function find(typed) {
  const parts = typed.toLowerCase().trim().replace(/_/g, ' ').split(/\s+/).filter(part => part);
  if (!parts.length) return [];
  const whole = parts.join(' ');
  const score = hit => (hit.low === whole ? 0 : hit.low.startsWith(whole) ? 10 : hit.low.includes(whole) ? 20 : 30) + hit.rank;
  return index.filter(hit => parts.every(part => hit.low.includes(part))).sort((a, b) => score(a) - score(b) || a.n.length - b.n.length);
}

const hitRow = hit => `<a href="${hit.to}">${hit.id ? icon(hit.id, 32) : ''}<span>${esc(hit.n)}</span><small>${esc(hit.kind)}</small></a>`;

function searchPage(typed) {
  const hits = find(typed);
  if (!hits.length) return `<h1>Nothing called “${esc(typed)}”</h1><p>Try a shorter word, or look through the guides.</p>${guideCards()}`;
  return `<h1>Search for “${esc(typed)}”</h1><ul class="chips">${hits.slice(0, 120).map(hit => hit.id ? chip(hit.id) : `<li><a href="${hit.to}">${esc(hit.n)} (${esc(hit.kind)})</a></li>`).join('')}</ul>`;
}

const missing = what => `<h1>No page for “${esc(what)}”</h1><p>It may belong to a mod you don't have. Search for it at the top, or start from <a href="#">the front page</a>.</p>`;

// Showing a page

function side(at) {
  const line = (to, label) => `<li><a href="${to}" ${to === at ? 'class="on" aria-current="page"' : ''}>${esc(label)}</a></li>`;
  const all = Object.keys(W.mods).filter(mod => groups.some(group => group.mod === mod));
  $('side').innerHTML = `<h2>Guides</h2><ul>${Object.values(guides).sort((a, b) => a.order - b.order).map(guide => line('#guide/' + guide.id, guide.title)).join('')}</ul>
    <h2>Skill trees</h2><ul>${W.skills.map(page => line('#skills/' + page.id, page.n)).join('')}</ul>
    <h2>Items</h2><ul>${all.map(mod => line('#mod/' + mod, W.mods[mod].name.replace(/^Rhy's | Mod$/g, ''))).join('')}</ul>`;
}

function show() {
  const at = decodeURIComponent(location.hash.slice(1));
  const cut = at.indexOf('/');
  const kind = cut < 0 ? at : at.slice(0, cut), rest = cut < 0 ? '' : at.slice(cut + 1);
  if (kind === 'search') {
    const hits = find(rest);
    if (hits.length && (hits.length === 1 || hits[0].low === rest.toLowerCase().trim().replace(/_/g, ' '))) { location.replace(hits[0].to); return; }
  }
  slots.clear();
  hiddenParts = [];
  const pages = {item: itemPage, skill: skillPage, skills: skillsPage, guide: guidePage, mod: modPage, search: searchPage};
  const html = !window.WIKI ? '<h1>The wiki is empty</h1><p>Open it from the game with <kbd>/rhylib help</kbd>.</p>' : pages[kind] ? pages[kind](rest) : frontPage();
  $('page').innerHTML = html;
  document.title = $('page').querySelector('h1').textContent + (at ? " – Rhy's Wiki" : '');
  side('#' + (kind === 'item' ? 'mod/' + modOf(rest) : kind === 'skill' ? 'skills/' + rest.split('/')[0] : at));
  close();
  scrollTo(0, 0);
}

$('page').addEventListener('click', event => {
  const button = event.target.closest('button.more');
  if (button) { const holder = button.closest('[data-more]'); holder.outerHTML = hiddenParts[+holder.dataset.more](); }
});

let picked = 0;
const input = $('search'), list = $('hits');
function close() { list.hidden = true; }
function suggest() {
  const hits = find(input.value).slice(0, 12);
  picked = 0;
  list.innerHTML = hits.length ? hits.map(hitRow).join('') : '<a>Nothing found</a>';
  list.hidden = !input.value.trim();
  mark();
}
function mark() { [...list.children].forEach((row, i) => row.classList.toggle('on', i === picked)); }
input.addEventListener('input', suggest);
input.addEventListener('focus', suggest);
input.addEventListener('keydown', event => {
  const count = list.children.length;
  if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
    event.preventDefault();
    picked = (picked + (event.key === 'ArrowDown' ? 1 : count - 1)) % count;
    mark();
  } else if (event.key === 'Enter' && input.value.trim()) {
    const row = list.children[picked];
    if (row && row.hasAttribute('href')) location.hash = row.getAttribute('href');
    input.blur();
    close();
  } else if (event.key === 'Escape') { input.blur(); close(); }
});
document.addEventListener('click', event => { if (!event.target.closest('.find') || event.target.closest('#hits a')) close(); });
document.addEventListener('keydown', event => { if (event.key === '/' && document.activeElement !== input) { event.preventDefault(); input.focus(); input.select(); } });
addEventListener('hashchange', show);
show();

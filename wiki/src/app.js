{
const $ = s => document.querySelector(s), items = WIKI.items;
const esc = s => String(s).replace(/[&<>"]/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;'})[c]);
const hash = id => id.replaceAll('_', '-');
const store = {get(k, d) { try { return JSON.parse(localStorage.getItem('bfm-' + k)) ?? d; } catch { return d; } }, set(k, v) { try { localStorage.setItem('bfm-' + k, JSON.stringify(v)); } catch {} }};
const pages = new Map([...GUIDES.map(g => [g.id, {guide: g}]), ...Object.keys(items).filter(i => items[i].g).map(i => [hash(i), {item: i}])]);

// An icon is one square of the sheet, 16 to a row. The size comes from the stylesheet.
const pic = (i, size = '') => { const n = items[i].i; return `<i class="pic${size}" style="background-size:1600% ${WIKI.rows * 100}%;background-position:${n % 16 / 15 * 100}% ${Math.floor(n / 16) / Math.max(1, WIKI.rows - 1) * 100}%"></i>`; };
const link = (i, text) => items[i].g ? `<a class="it" href="#${hash(i)}">${pic(i)}${esc(text || items[i].n)}</a>` : `<span class="it">${pic(i)}${esc(text || items[i].n)}</span>`;
const slot = ([i, n]) => `<${items[i].g ? `a href="#${hash(i)}"` : 'span'} class="slot" title="${esc(items[i].n)}" aria-label="${n > 1 ? n + ' ' : ''}${esc(items[i].n)}">${pic(i)}${n > 1 ? `<u>${n}</u>` : ''}</${items[i].g ? 'a' : 'span'}>`;
const num = n => n.toLocaleString('en-GB');
const seconds = s => `${s} second${s === 1 ? '' : 's'}`;

const HOW = {craft: 'Crafting table', shapeless: 'Crafting, in any order', smelt: 'Furnace', water_mixing: 'Dropped in water'};
function recipe(r) {
  const by = {craft: 'mc-crafting_table', shapeless: 'mc-crafting_table', smelt: 'mc-furnace', water_mixing: 'mc-water_bucket'}[r.t] || r.m;
  const name = r.m ? link(r.m) : esc(HOW[r.t]);
  const ins = r.t === 'craft' ? `<div class="craft">${r.i.map(x => x ? slot(x) : '<span class="slot"></span>').join('')}</div>` : `<div class="ins">${r.i.map(slot).join('')}</div>`;
  const notes = [];
  if (r.s) notes.push(seconds(r.s) + (r.p ? `, ${num(r.p)} NV` : ''));
  if (r.t === 'smelt') notes.push(`Also in a ${r.also}, or an electric furnace at double speed`);
  if (r.i.some(x => x && x[1] === 0)) notes.push('The template is kept');
  if (r.any) notes.push('Any items work, not only cobblestone');
  return `<div class="recipe"><div>${items[by] && !r.m ? pic(by) : ''}<b>${name}</b></div><div>${ins}<span class="arrow"></span><div class="out">${slot(r.o)}</div></div>${notes.map(n => `<p>${n}</p>`).join('')}</div>`;
}
const makes = i => WIKI.recipes.filter(r => r.o[0] === i), uses = i => WIKI.recipes.filter(r => r.i.some(x => x && x[0] === i));

const LAYOUT_NAMES = {};
function layout(name) {
  return `<section class="layout" data-layout="${name}"><div class="head"><h3>…</h3></div><div class="both"><div class="stage"><canvas tabindex="0" role="img" aria-label="3D layout. Use the left and right arrow keys to turn it."></canvas><div class="what">Drag to turn it</div><div class="turn"><button type="button" data-turn="-1" aria-label="Turn left">‹</button><button type="button" data-turn="1" aria-label="Turn right">›</button></div></div><ol class="steps"></ol></div><div class="need"></div></section>`;
}
const matrix = () => MATRIX.map(([ids, ...cells]) => `<tr><td>${ids.map(i => link(i)).join('<br>')}</td>${cells.map((c, k) => `<td data-l="${['Power', 'Hoppers', 'Pipes', 'Redstone', 'Comparator'][k]}" class="${c ? 'yes' : 'no'}">${c || 'No'}</td>`).join('')}</tr>`).join('');
const chains = () => CHAINS.map(([n, line, parts]) => `<div class="chain"><h3>${n}</h3><p>${line}</p>${parts.map(p => Array.isArray(p) ? p.map(i => slot([i, 1])).join('<span class="plus">+</span>') : `<span class="by">${p ? `<span title="${esc(items[p].n)}">${pic(p)}</span>` : ''}<span class="arrow"></span></span>`).join('')}</div>`).join('');
const bars = () => [1, 0].map(make => `<h3>${make ? 'Makes' : 'Uses, while it works'}</h3>${POWER.filter(p => !!p[2] === !!make).map(([i, n]) => `<div class="bar${make ? ' make' : ''}"><span>${link(i)}</span><i style="width:${Math.min(100, n / 1.2)}%"></i><span>${n} NV/t</span></div>`).join('')}`).join('');
const calculator = () => `<div class="calc"><div>${POWER.filter(p => !p[2]).map(([i]) => `<label for="n-${hash(i)}">${pic(i)}<span>${esc(items[i].n)}</span><input id="n-${hash(i)}" data-c="${i}" type="number" min="0" max="999" inputmode="numeric"></label>`).join('')}</div><output id="sum" aria-live="polite"></output></div>`;
const progression = () => WIKI.tabs.map(t => `<h2>${esc(t.n)}</h2>${t.steps.map(s => `<div class="tick"><input type="checkbox" id="t-${s.id}" data-t="${s.id}">${slot([s.i, 1]).replace('class="slot"', 'class="slot" style="width:40px;height:40px"')}<label for="t-${s.id}"><b>${esc(s.n)}</b><small>${esc(s.how)}. ${esc(s.tip)}.</small></label></div>`).join('')}`).join('');

const fill = text => text
  .replace(/\[\[([\w-]+)(?:\|([^\]]+))?\]\]/g, (_, i, t) => link(i, t))
  .replace(/<a class="slot"([^>]*)data-s="(\w+)"><\/a>/g, (_, a, i) => slot([i, 1]))
  .replace(/\{\{(\w+)(?::([\w-]+))?\}\}/g, (_, k, v) => ({layout, matrix, chains, powerbars: bars, calculator, progression, recipe: i => `<div class="recipes" style="margin-bottom:20px">${makes(i).map(recipe).join('')}</div>`})[k](v));

const entry = (href, icon, name, line) => `<li><a href="#${href}">${pic(icon)}<span><b>${esc(name)}</b>${esc(line)}</span></a></li>`;
const foot = `<footer>Written for version ${WIKI.version} on Minecraft 26.4.1. Recipes, names and pictures come straight from the mod. Not an official Minecraft product.</footer>`;
const group = g => `<div class="grid">${Object.keys(items).filter(i => items[i].g === g).map(i => slot([i, 1])).join('')}</div>`;
const home = () => `<section class="hero"><div class="say"><h1>The Big Fat Mod wiki</h1><p class="lead">How every machine works, where to place it, and what it is for.</p><a class="go" href="#getting-started">Start here</a></div><canvas id="hero" role="img" aria-label="A small steam plant with machines, in 3D. Drag to turn it."></canvas></section>
<h2>Guides</h2><ul class="list">${GUIDES.map(g => entry(g.id, g.i, g.n, g.line)).join('')}</ul>
<h2>Everything in the mod</h2>${WIKI.groups.map(g => `<h3>${esc(g)}</h3>${group(g)}`).join('')}${foot}`;

function itemPage(i) {
  const d = items[i], made = makes(i), used = uses(i), from = WIKI.tabs.flatMap(t => t.steps).find(s => s.i === i);
  const facts = [...d.facts.map(f => `<dt>${esc(f[0])}</dt><dd>${esc(f[1])}</dd>`), d.found ? `<dt>Where to find it</dt><dd>${esc(d.found)}</dd>` : '', from ? `<dt>Step in Progression</dt><dd><a href="#progression">${esc(from.n)}</a></dd>` : ''].join('');
  return `<article class="item"><div><p class="crumb">${esc(d.g)}</p><h1>${esc(d.n)}</h1><p class="lead">${esc(d.line)}</p></div>
<aside>${pic(i, ' big')}<dl>${facts}</dl></aside>
<div>${d.text.map(t => `<p>${esc(t)}</p>`).join('')}${d.screen ? `<figure><img class="screen" src="img/screen-${d.screen}.png" alt="The screen of the ${esc(d.n.toLowerCase())}"></figure>` : ''}
${d.guides.length ? `<p>Read more: ${d.guides.map(g => `<a href="#${g}">${esc(pages.get(g).guide.n)}</a>`).join(', ')}</p>` : ''}</div></article>
${made.length ? `<h2>How to make it</h2><div class="recipes">${made.map(recipe).join('')}</div>` : ''}
${d.lay.length ? `<h2>How to place it</h2>${d.lay.map(layout).join('')}` : ''}
${used.length ? `<h2>What it makes</h2><div class="recipes">${used.map(recipe).join('')}</div>` : ''}
${recipesOf(i)}${foot}`;
}
// Everything a machine can do.
function recipesOf(m) {
  const all = WIKI.recipes.filter(r => r.m === m);
  return all.length ? `<h2>All its recipes</h2><div class="recipes">${all.map(recipe).join('')}</div>` : '';
}

let views = [];
function start3D() {
  views.forEach(v => v.stop());
  views = [];
  const here = location.hash;
  layoutsReady.then(() => {
    if (location.hash !== here) return;
    const go = i => i && items[i]?.g && (location.hash = hash(i));
    const make = (canvas, name, o) => {
      if (!self.THREE) return null;
      try { const v = new View3D(canvas, name, o); views.push(v); return v; } catch { return null; }
    };
    const hero = $('#hero');
    if (hero) make(hero, 'small-boiler', {outline: false, onPick: go});
    document.querySelectorAll('.layout').forEach(el => {
      const d = LAYOUTS.layouts[el.dataset.layout], canvas = el.querySelector('canvas'), what = el.querySelector('.what'), steps = el.querySelector('.steps');
      el.querySelector('h3').textContent = d.title;
      const view = make(canvas, el.dataset.layout, {onPick: go, onPoint: i => (what.textContent = i ? items[i]?.n || 'Water' : 'Drag to turn it')});
      if (!view) { what.textContent = 'Your browser can’t show this in 3D. The steps still work.'; }
      steps.innerHTML = d.steps.map(s => `<li><button type="button"><span>${esc(s[0])}</span></button></li>`).join('');
      const buttons = [...steps.querySelectorAll('button')];
      const show = k => { view?.show(k); buttons.forEach((b, j) => j === k ? b.setAttribute('aria-current', 'step') : b.removeAttribute('aria-current')); };
      buttons.forEach((b, k) => b.addEventListener('click', () => show(k)));
      show(d.steps.length - 1);
      el.querySelectorAll('[data-turn]').forEach(b => b.addEventListener('click', () => view?.turn(b.dataset.turn * Math.PI / 4)));
      canvas.addEventListener('keydown', e => { const t = {ArrowLeft: -1, ArrowRight: 1}[e.key]; if (t) { e.preventDefault(); view?.turn(t * .3); } });
      const count = new Map();
      const last = new Map();
      d.steps.forEach(s => s[1].forEach(b => last.set(b.slice(0, 3).join(), b[5])));
      last.forEach(i => { i = i === 'mc-water' ? 'mc-water_bucket' : i; if (items[i] ) count.set(i, (count.get(i) || 0) + 1); });
      el.querySelector('.need').innerHTML = `<b>Blocks</b>${[...count].map(slot).join('')}<em>${d.works ? 'Built and tested in the game, exactly like this.' : 'Shown as it looks in the game.'}</em>`;
    });
  }).catch(() => document.querySelectorAll('.what').forEach(w => (w.textContent = 'The layouts did not load. Reload the page to try again.')));
}

function wire() {
  const sum = $('#sum');
  if (sum) {
    const counts = store.get('calc', {crusher: 2, plate_press: 1, alloy_smelter: 1, electric_furnace: 1});
    const work = () => {
      const total = POWER.filter(p => !p[2]).reduce((n, [i, use]) => n + use * (counts[i] || 0), 0);
      const turbines = Math.ceil(total / 120), boilers = Math.ceil(turbines / 8), height = Math.ceil(Math.min(turbines, 8) * 20 / 40) + 1;
      const coal = per => (total * 1200 / per).toFixed(1);
      sum.innerHTML = total ? `<strong>${num(total)} NV/t</strong><p>when everything runs at once.</p><p><b>With fuel:</b> ${Math.ceil(total / 40)} fuel generator${total > 40 ? 's' : ''}, burning ${coal(64000)} coal a minute.</p><p><b>With steam:</b> ${turbines} turbine${turbines > 1 ? 's' : ''} and ${turbines} firebox${turbines > 1 ? 'es' : ''}, burning ${coal(384000)} coal a minute. ${boilers > 1 ? `That takes ${boilers} boilers.` : `The boiler has to be ${Math.max(2, height)} blocks tall.`}</p>` : '<p>Fill in how many machines you have.</p>';
    };
    document.querySelectorAll('[data-c]').forEach(f => {
      f.value = counts[f.dataset.c] || 0;
      f.addEventListener('input', () => { counts[f.dataset.c] = Math.max(0, Math.min(999, Math.floor(+f.value) || 0)); store.set('calc', counts); work(); });
    });
    work();
  }
  const done = store.get('steps', {});
  document.querySelectorAll('[data-t]').forEach(f => {
    const mark = () => f.parentElement.classList.toggle('done', f.checked);
    f.checked = !!done[f.dataset.t];
    mark();
    f.addEventListener('change', () => { done[f.dataset.t] = f.checked; store.set('steps', done); mark(); });
  });
}

function nav() {
  const now = location.hash.slice(1) || 'home', open = pages.get(now)?.item && items[pages.get(now).item].g;
  const a = (id, icon, name) => `<a href="#${id}"${id === now ? ' class="on" aria-current="page"' : ''}>${pic(icon)}<span>${esc(name)}</span></a>`;
  $('#nav').innerHTML = `${a('home', 'boiler_casing', 'Home')}<b>Guides</b>${GUIDES.map(g => a(g.id, g.i, g.n)).join('')}<b>Blocks and items</b>${WIKI.groups.map(g => `<details${g === open ? ' open' : ''}><summary>${esc(g)}</summary>${Object.keys(items).filter(i => items[i].g === g).map(i => a(hash(i), i, items[i].n)).join('')}</details>`).join('')}`;
}

function show(first) {
  const page = pages.get(location.hash.slice(1)), main = $('#main');
  main.innerHTML = page?.guide ? `<h1>${esc(page.guide.n)}</h1>${fill(page.guide.body)}${foot}` : page ? itemPage(page.item) : home();
  const top = $('#nav').scrollTop;
  nav();
  $('#nav').scrollTop = top;
  const on = $('#nav .on'), box = $('#nav');
  if (on.offsetTop < box.scrollTop || on.offsetTop > box.scrollTop + box.clientHeight - 60) box.scrollTop = on.offsetTop - box.clientHeight / 2;
  menu(false);
  wire();
  start3D();
  if (first !== true) { scrollTo(0, 0); main.focus({preventScroll: true}); }
}

const menu = open => { $('#nav').classList.toggle('open', open); $('#menu').setAttribute('aria-expanded', open); };
$('#menu').addEventListener('click', () => menu(!$('#nav').classList.contains('open')));
$('#nav').addEventListener('click', e => e.target.closest('a') && menu(false));

const all = [...pages].map(([id, p]) => p.guide ? {id, i: p.guide.i, n: p.guide.n, g: 'Guide', t: (p.guide.line + ' ' + p.guide.body).replace(/<[^>]+>|\{\{.*?\}\}/g, ' ')} : {id, i: p.item, n: items[p.item].n, g: items[p.item].g, t: items[p.item].line + ' ' + items[p.item].text.join(' ')});
let pick = 0;
function search() {
  const q = $('#search').value.trim().toLowerCase(), box = $('#found');
  box.hidden = !q;
  const score = p => { const n = p.n.toLowerCase(); return n === q ? 4 : n.startsWith(q) ? 3 : n.includes(q) ? 2 : p.t.toLowerCase().includes(q) ? 1 : 0; };
  const hits = q ? all.map(p => [score(p), p]).filter(h => h[0]).sort((a, b) => b[0] - a[0]).slice(0, 12).map(h => h[1]) : [];
  pick = Math.max(0, Math.min(pick, hits.length - 1));
  box.innerHTML = hits.map((p, k) => `<a href="#${p.id}"${k === pick ? ' class="on"' : ''}>${pic(p.i)}<span>${esc(p.n)}</span><small>${esc(p.g)}</small></a>`).join('') || '<p>Nothing found. Try another word.</p>';
}
$('#search').addEventListener('input', () => { pick = 0; search(); });
$('#search').addEventListener('keydown', e => {
  if (e.key === 'ArrowDown' || e.key === 'ArrowUp') { e.preventDefault(); pick += e.key === 'ArrowDown' ? 1 : -1; search(); }
  if (e.key === 'Enter') { const a = $('#found a.on'); if (a) { location.hash = a.getAttribute('href'); $('#search').value = ''; search(); } }
  if (e.key === 'Escape') { $('#search').value = ''; search(); }
});
$('#found').addEventListener('click', () => { $('#search').value = ''; setTimeout(search); });
document.addEventListener('click', e => { if (!e.target.closest('.find')) $('#found').hidden = true; });
addEventListener('keydown', e => { if (e.key === '/' && !/INPUT/.test(document.activeElement.tagName)) { e.preventDefault(); $('#search').focus(); } });

$('.brand .pic').outerHTML = pic('crusher');
addEventListener('hashchange', show);
show(true);
}

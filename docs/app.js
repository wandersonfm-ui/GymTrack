'use strict';
/* GymTrack — versão web (PWA) para iPhone. Dados ficam no localStorage do aparelho. */

// ---------- Ícones (Material Symbols, paths) ----------
const P = {
  add:'M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z',
  back:'M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z',
  more:'M12 8a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm0 2a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm0 6a2 2 0 1 0 0 4 2 2 0 0 0 0-4z',
  edit:'M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z',
  del:'M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z',
  up:'M4 12l1.41 1.41L11 7.83V20h2V7.83l5.58 5.59L20 12l-8-8-8 8z',
  down:'M20 12l-1.41-1.41L13 16.17V4h-2v12.17l-5.58-5.59L4 12l8 8 8-8z',
  copy:'M16 1H4a2 2 0 0 0-2 2v14h2V3h12V1zm3 4H8a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2zm0 16H8V7h11v14z',
  sparkle:'M19 9l1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9zm-7.5.5L9 4 6.5 9.5 1 12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5zM19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25L19 15z',
  sweep:'M15 16h4v2h-4zm0-8h7v2h-7zm0 4h6v2h-6zM3 18a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2V8H3v10zM14 5h-3l-1-1H6L5 5H2v2h12z',
  play:'M10 16.5l6-4.5-6-4.5v9zM12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 18a8 8 0 1 1 0-16 8 8 0 0 1 0 16z',
  repeat:'M7 7h10v3l4-4-4-4v3H5v6h2V7zm10 10H7v-3l-4 4 4 4v-3h12v-6h-2v4z',
  weight:'M20.57 14.86 22 13.43 20.57 12 17 15.57 8.43 7 12 3.43 10.57 2 9.14 3.43 7.71 2 5.57 4.14 4.14 2.71 2.71 4.14l1.43 1.43L2 7.71l1.43 1.43L2 10.57 3.43 12 7 8.43 15.57 17 12 20.57 13.43 22l1.43-1.43L16.29 22l2.14-2.14 1.43 1.43 1.43-1.43-1.43-1.43L22 16.29z',
  timer:'M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61 1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42A8.96 8.96 0 0 0 12 4a9 9 0 1 0 9 9c0-2.12-.74-4.07-1.97-5.61zM12 20a7 7 0 1 1 0-14 7 7 0 0 1 0 14z',
  check:'M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z',
  okc:'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm-2 15-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z',
  cancel:'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm5 13.59L15.59 17 12 13.41 8.41 17 7 15.59 10.59 12 7 8.41 8.41 7 12 10.59 15.59 7 17 8.41 13.41 12 17 15.59z',
  clock:'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 18a8 8 0 1 1 0-16 8 8 0 0 1 0 16zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z',
  close:'M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z',
  fire:'M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14a8 8 0 0 0 16 0C20 8.61 17.41 3.8 13.5.67zM11.71 19c-1.78 0-3.22-1.4-3.22-3.14 0-1.62 1.05-2.76 2.81-3.12 1.77-.36 3.6-1.21 4.62-2.58.39 1.29.59 2.65.59 4.04 0 2.65-2.15 4.8-4.8 4.8z',
  event:'M16.53 11.06 15.47 10l-4.88 4.88-2.12-2.12-1.06 1.06L10.59 17l5.94-5.94zM19 3h-1V1h-2v2H8V1H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm0 16H5V8h14v11z',
  scale:'M19 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm-7 2a3 3 0 0 1 2.82 2H9.18A3 3 0 0 1 12 5z',
  flag:'M14.4 6 14 4H5v17h2v-7h5.6l.4 2h7V6z',
  person:'M15 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm-9-2V7H4v3H1v2h3v3h2v-3h3v-2H6zm9 4c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z',
  chev:'M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z',
  chevl:'M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z',
  book:'M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z',
  search:'M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z',
  info:'M11 7h2v2h-2zm0 4h2v6h-2zm1-9a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 18a8 8 0 1 1 0-16 8 8 0 0 1 0 16z',
  bulb:'M9 21a1 1 0 0 0 1 1h4a1 1 0 0 0 1-1v-1H9v1zm3-19a7 7 0 0 0-4 12.74V17a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1v-2.26A7 7 0 0 0 12 2z',
  sofa:'M21 9V7a3 3 0 0 0-3-3H6a3 3 0 0 0-3 3v2a3 3 0 0 0-2 2.83V17h1.33L3 19h1l.67-2h14.67l.66 2h1l.67-2H23v-5.17A3 3 0 0 0 21 9zm-10 4H5v-2c0-.55-.45-1-1-1V7c0-1.1.9-2 2-2h5v8zm8-3a1 1 0 0 0-1 1v2h-6V5h5c1.1 0 2 .9 2 2v3z',
  run:'M13.49 5.48a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm-3.6 13.9 1-4.4 2.1 2v6h2v-7.5l-2.1-2 .6-3A7.3 7.3 0 0 0 19 13v-2c-1.9 0-3.5-1-4.3-2.4l-1-1.6c-.4-.6-1-1-1.7-1-.3 0-.5.1-.8.1L6 8.3V13h2V9.6l1.8-.7-1.6 8.1-4.9-1-.4 2 7 1.4z',
  core:'M12 2a2 2 0 1 1 0 4 2 2 0 0 1 0-4zm9 7h-6v13h-2v-6h-2v6H9V9H3V7h18v2z',
  leg:'M4 12V3H2v9c0 2.76 2.24 5 5 5h6v-2H7c-1.66 0-3-1.34-3-3zm18.83 5.24a1.46 1.46 0 0 0-1.66-.84l-1.39.27-3.08-5.69A2 2 0 0 0 14.94 10H11V3.5a2 2 0 0 0-4 0V12c0 1.66 1.34 3 3 3h7l3.41 5.97 2.21-.43c.89-.17 1.37-1.13 1.01-1.96l-.8-1.34z',
  save:'M17 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V7l-4-4zm-5 16a3 3 0 1 1 0-6 3 3 0 0 1 0 6zm3-10H5V5h10v4z',
  share:'M16 5l-1.42 1.42-1.59-1.59V16h-1.98V4.83L9.42 6.42 8 5l4-4 4 4zm4 5v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2h3v2H6v11h12V10h-3V8h3a2 2 0 0 1 2 2z',
  today:'M19 3h-1V1h-2v2H8V1H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm0 16H5V8h14v11zM7 10h5v5H7z',
};
const ic = (n, cls = '') => `<svg viewBox="0 0 24 24" class="${cls}"><path d="${P[n]}"/></svg>`;
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

// ---------- Datas ----------
const pad2 = n => String(n).padStart(2, '0');
const iso = d => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
const parseIso = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
const today = () => { const d = new Date(); d.setHours(0, 0, 0, 0); return d; };
const addDays = (d, n) => { const x = new Date(d); x.setDate(x.getDate() + n); return x; };
const dow = d => ((d.getDay() + 6) % 7) + 1; // 1 = segunda ... 7 = domingo
const DSHORT = ['', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom'];
const DFULL = ['', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado', 'Domingo'];
const MONTHS = ['janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho', 'julho', 'agosto', 'setembro', 'outubro', 'novembro', 'dezembro'];
const longDate = d => `${DFULL[dow(d)]}, ${d.getDate()} de ${MONTHS[d.getMonth()]}`;
const fmtW = w => (Math.round(w * 10) / 10).toLocaleString('pt-BR');
const num = s => { const v = parseFloat(String(s ?? '').replace(',', '.')); return isNaN(v) ? null : v; };
const uid = () => Math.random().toString(36).slice(2) + Date.now().toString(36);

// ---------- Estado ----------
const KEY = 'gymtrack-data';
const emptyPlans = () => Object.fromEntries([1, 2, 3, 4, 5, 6, 7].map(d => [d, { title: '', items: [] }]));
let S = load();
function load() {
  try { const s = JSON.parse(localStorage.getItem(KEY)); if (s && s.plans) return s; } catch (e) {}
  return { profile: { activityLevel: 'Moderado' }, weights: [], plans: emptyPlans(), logs: {} };
}
function save() { localStorage.setItem(KEY, JSON.stringify(S)); }
function commit(fn) { fn(); save(); render(); }

let EX = [], BY = {};
const exImg = p => `https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/${p}`;

// ---------- Regras de fitness ----------
const BIOTYPES = [
  ['Ectomorfo', 'Corpo longilíneo, ombros estreitos e metabolismo acelerado. Tem dificuldade em ganhar peso e massa muscular.',
    'Priorize exercícios compostos, 6–12 repetições, descansos de 90–120 s e cardio moderado. Superávit calórico com boa ingestão de carboidratos.'],
  ['Mesomorfo', 'Estrutura atlética, ombros largos e cintura estreita. Ganha músculo com facilidade e mantém gordura sob controle.',
    'Responde bem a volumes variados: 8–12 repetições, mistura de compostos e isolados, cardio 2–3x por semana.'],
  ['Endomorfo', 'Estrutura mais larga, tendência a acumular gordura e metabolismo mais lento. Ganha força com facilidade.',
    'Treinos com maior densidade: 10–15 repetições, descansos curtos (45–60 s), circuitos e cardio frequente. Controle calórico.'],
];
const GOALS = ['Hipertrofia', 'Emagrecimento', 'Condicionamento', 'Força', 'Saúde'];
const ACTIVITY = [['Sedentário', 1.2], ['Leve', 1.375], ['Moderado', 1.55], ['Intenso', 1.725], ['Atleta', 1.9]];
function age(b) {
  const m = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(b || ''); if (!m) return null;
  const bd = new Date(+m[3], +m[2] - 1, +m[1]); if (isNaN(bd)) return null;
  const t = new Date(); let a = t.getFullYear() - bd.getFullYear();
  if (t.getMonth() < bd.getMonth() || (t.getMonth() === bd.getMonth() && t.getDate() < bd.getDate())) a--;
  return a >= 0 && a < 120 ? a : null;
}
const bmi = p => p.heightCm && p.currentWeight ? p.currentWeight / ((p.heightCm / 100) ** 2) : null;
const bmiLabel = b => b < 18.5 ? 'Abaixo do peso' : b < 25 ? 'Peso normal' : b < 30 ? 'Sobrepeso' : b < 35 ? 'Obesidade grau I' : b < 40 ? 'Obesidade grau II' : 'Obesidade grau III';
function bmr(p) {
  const a = age(p.birthDate); if (!p.heightCm || !p.currentWeight || a == null) return null;
  const base = 10 * p.currentWeight + 6.25 * p.heightCm - 5 * a;
  return Math.round(p.sex === 'Feminino' ? base - 161 : base + 5);
}
const tdee = p => { const b = bmr(p); if (b == null) return null; return Math.round(b * ((ACTIVITY.find(a => a[0] === p.activityLevel) || [0, 1.55])[1])); };
function goalProgress(p) {
  const s = p.startWeight, c = p.currentWeight, g = p.goalWeight;
  if (s == null || c == null || g == null) return null;
  if (s === g) return 1;
  return Math.max(0, Math.min(1, (s - c) / (s - g)));
}

// ---------- Grupos ----------
const GCOLOR = { Peito: '#FF7A59', Costas: '#5AD1FF', Ombros: '#FFC145', 'Bíceps': '#B98CFF', 'Tríceps': '#FF6FB5', Pernas: '#7DE37A',
  Posterior: '#3FC1A5', 'Glúteos': '#FF8FA3', Panturrilha: '#9AD35B', 'Abdômen': '#FFE066', Cardio: '#FF5D5D' };
const gcolor = g => GCOLOR[g] || '#B8F34A';
const gicon = g => g === 'Cardio' ? 'run' : g === 'Abdômen' ? 'core' : ['Pernas', 'Posterior', 'Glúteos', 'Panturrilha'].includes(g) ? 'leg' : 'weight';
const avatar = (g, s = 44) => `<div class="avatar" style="width:${s}px;height:${s}px;background:${gcolor(g)}2e;color:${gcolor(g)}">${ic(gicon(g))}</div>`;

// ---------- Operações ----------
function newItem(ex) {
  return { id: uid(), exerciseCode: ex.code, equipmentCode: ex.code, sets: ex.defaultSets, reps: ex.defaultReps, weight: 0,
    restSec: ex.group === 'Cardio' ? 0 : 60, notes: '' };
}
const plan = d => S.plans[d] || (S.plans[d] = { title: '', items: [] });
const logOf = ds => S.logs[ds] || { status: 'PENDING', doneItems: [] };
const hasWorkout = d => plan(dow(d)).items.length > 0;

function setStatus(d, status) {
  const ds = iso(d), cur = logOf(ds);
  const done = status === 'DONE' ? plan(dow(d)).items.map(i => i.id) : status === 'MISSED' ? [] : cur.doneItems;
  S.logs[ds] = { status, doneItems: done };
}
function toggleItem(d, id) {
  const ds = iso(d), cur = logOf(ds), items = plan(dow(d)).items;
  const done = cur.doneItems.includes(id) ? cur.doneItems.filter(x => x !== id) : [...cur.doneItems, id];
  let status = cur.status;
  if (items.length && items.every(i => done.includes(i.id))) status = 'DONE';
  else if (done.length) status = 'PENDING';
  else if (status === 'DONE') status = 'PENDING';
  S.logs[ds] = { status, doneItems: done };
}
function streak() {
  let d = today(), c = 0;
  if (logOf(iso(d)).status !== 'DONE') d = addDays(d, -1);
  for (let i = 0; i < 365; i++) {
    const st = logOf(iso(d)).status;
    if (st === 'DONE') c++; else if (hasWorkout(d)) break;
    d = addDays(d, -1);
  }
  return c;
}
function logWeight(w, ds = iso(today())) {
  S.weights = S.weights.filter(x => x.date !== ds).concat({ date: ds, weight: w }).sort((a, b) => a.date.localeCompare(b.date));
  S.profile.currentWeight = S.weights[S.weights.length - 1].weight;
  if (S.profile.startWeight == null) S.profile.startWeight = w;
}

const TEMPLATES = [
  ['ABC — Hipertrofia', 'Seg/Qui: Peito, ombro e tríceps · Ter/Sex: Costas e bíceps · Qua/Sáb: Pernas', {
    1: ['A — Peito, Ombros e Tríceps', ['PEI-01', 'PEI-02', 'PEI-05', 'OMB-01', 'OMB-03', 'TRI-01', 'TRI-03']],
    2: ['B — Costas e Bíceps', ['COS-01', 'COS-03', 'COS-05', 'OMB-05', 'BIC-01', 'BIC-03']],
    3: ['C — Pernas e Abdômen', ['PER-01', 'PER-02', 'PER-03', 'POS-01', 'PAN-01', 'ABD-01']],
    4: ['A — Peito, Ombros e Tríceps', ['PEI-03', 'PEI-04', 'PEI-06', 'OMB-02', 'OMB-04', 'TRI-02', 'TRI-04']],
    5: ['B — Costas e Bíceps', ['COS-02', 'COS-04', 'COS-08', 'OMB-07', 'BIC-02', 'BIC-04']],
    6: ['C — Pernas e Glúteos', ['PER-04', 'GLU-01', 'POS-02', 'POS-03', 'GLU-02', 'PAN-02']] }],
  ['Full body — Iniciante', '3x por semana (Seg/Qua/Sex), corpo inteiro com máquinas', {
    1: ['Full body A', ['CAR-02', 'PEI-07', 'COS-01', 'PER-02', 'OMB-02', 'POS-02', 'ABD-02']],
    3: ['Full body B', ['CAR-01', 'PEI-05', 'COS-03', 'PER-03', 'BIC-07', 'TRI-01', 'ABD-01']],
    5: ['Full body C', ['CAR-03', 'PEI-09', 'COS-09', 'PER-08', 'GLU-02', 'PAN-03', 'ABD-05']] }],
  ['Emagrecimento — Circuito', 'Seg a Sex com cardio + musculação em circuito', {
    1: ['Superiores + cardio', ['CAR-01', 'PEI-07', 'COS-01', 'OMB-03', 'TRI-01', 'BIC-06', 'ABD-06']],
    2: ['Inferiores + cardio', ['CAR-02', 'PER-08', 'PER-02', 'POS-02', 'GLU-01', 'PAN-01']],
    3: ['Cardio + core', ['CAR-03', 'CAR-04', 'ABD-02', 'ABD-04', 'ABD-03']],
    4: ['Superiores + cardio', ['CAR-01', 'PEI-09', 'COS-03', 'OMB-01', 'TRI-02', 'BIC-03']],
    5: ['Inferiores + cardio', ['CAR-02', 'PER-06', 'PER-03', 'POS-01', 'GLU-04', 'PAN-02']] }],
];
function applyTemplate(t) {
  S.plans = Object.fromEntries([1, 2, 3, 4, 5, 6, 7].map(d => {
    const spec = t[2][d];
    return [d, spec ? { title: spec[0], items: spec[1].filter(c => BY[c]).map(c => newItem(BY[c])) } : { title: 'Descanso', items: [] }];
  }));
}

// ---------- UI genérica ----------
const overlay = document.getElementById('overlay');
function openSheet(html, onMount) {
  overlay.innerHTML = `<div class="sheet"><div class="grab"></div>${html}</div>`;
  overlay.hidden = false;
  onMount && onMount(overlay.firstElementChild);
}
function closeSheet() { overlay.hidden = true; overlay.innerHTML = ''; }
overlay.addEventListener('click', e => { if (e.target === overlay) closeSheet(); });
function toast(msg) {
  const t = document.getElementById('toast'); t.textContent = msg; t.hidden = false;
  clearTimeout(toast.t); toast.t = setTimeout(() => (t.hidden = true), 1800);
}
function menu(options) { // [[icon,label,fn,danger]]
  openSheet(`<div class="menu">${options.map((o, i) => `<button data-i="${i}" class="${o[3] ? 'danger' : ''}">${ic(o[0])}${esc(o[1])}</button>`).join('')}</div>`, el => {
    el.querySelectorAll('button').forEach(b => b.onclick = () => { closeSheet(); options[+b.dataset.i][2](); });
  });
}
const seriesText = (ex, it) => ex && ex.group === 'Cardio' ? `${it.reps} min` : `${it.sets} × ${it.reps}`;

function itemCard(it, mode, day, date) {
  const ex = BY[it.exerciseCode], g = ex ? ex.group : 'Outro';
  const done = mode === 'check' && logOf(iso(date)).doneItems.includes(it.id);
  const lead = mode === 'check' ? `<div class="check">${ic('check')}</div>` : avatar(g);
  const extra = it.weight > 0 ? `<span class="pill">${ic('weight')}${fmtW(it.weight)} kg</span>`
    : it.restSec > 0 ? `<span class="pill">${ic('timer')}${it.restSec}s</span>` : '';
  const act = mode === 'check' ? `data-act="toggle" data-id="${it.id}" data-date="${iso(date)}"` : `data-act="itemmenu" data-id="${it.id}" data-day="${day}"`;
  return `<div class="item ${done ? 'done' : ''}" ${act}>
    <div class="row">${lead}<div class="grow"><div class="title iname">${esc(ex ? ex.name : it.exerciseCode)}</div>
      <div class="small muted ellip">${esc(ex ? ex.equipment : '')}</div></div>
      ${mode === 'edit' ? `<button class="icon-btn" data-act="itemmenu" data-id="${it.id}" data-day="${day}" aria-label="Opções">${ic('more')}</button>` : ''}</div>
    <div class="meta"><span class="badge">${esc(it.equipmentCode || it.exerciseCode)}</span>
      <span class="pill">${ic('repeat')}${seriesText(ex, it)}</span>${extra}<span class="sp"></span>
      <button class="btn tonal sm" data-act="howto" data-code="${it.exerciseCode}">${ic('play')}Como fazer</button></div>
    ${it.notes ? `<div class="small muted" style="margin-top:6px">📝 ${esc(it.notes)}</div>` : ''}
  </div>`;
}

const SCOLOR = { DONE: 'var(--ok)', MISSED: 'var(--bad)', PENDING: 'var(--line-hi)' };
function dayWorkout(date) {
  const p = plan(dow(date)), lg = logOf(iso(date));
  if (!p.items.length) return `<div class="card"><div class="row"><span style="color:var(--lime)">${ic('sofa')}</span>
    <div class="grow"><div class="title">Dia de descanso</div><div class="small muted">Nenhum treino programado para ${DFULL[dow(date)].toLowerCase()}.</div></div>
    <button class="link" data-act="opensheet" data-day="${dow(date)}">Montar</button></div></div>`;
  const done = p.items.filter(i => lg.doneItems.includes(i.id)).length, pct = Math.round(done * 100 / p.items.length);
  const seg = [['DONE', 'okc', 'Feito', 'var(--ok)'], ['MISSED', 'cancel', 'Não feito', 'var(--bad)'], ['PENDING', 'clock', 'Pendente', 'var(--muted)']]
    .map(([s, i, l, c]) => `<button class="${lg.status === s ? 'on' : ''}" data-act="status" data-s="${s}" data-date="${iso(date)}"><span style="color:${c};display:flex">${ic(i)}</span>${l}</button>`).join('');
  return `<div class="card"><div class="row"><div class="grow"><div class="title">${esc(p.title || 'Treino de ' + DFULL[dow(date)].toLowerCase())}</div>
      <div class="small muted">${done} de ${p.items.length} exercícios concluídos</div></div>
      <div style="font-size:24px;font-weight:900;color:${lg.status === 'MISSED' ? 'var(--bad)' : done ? 'var(--ok)' : 'var(--muted)'}">${pct}%</div></div>
    <div class="progress" style="margin-top:10px"><i style="width:${pct}%"></i></div><div class="seg">${seg}</div></div>
    ${p.items.map(it => itemCard(it, 'check', null, date)).join('')}`;
}

// ---------- Telas ----------
const V = {};
let sheetDay = dow(today());
let calMonth = new Date(today().getFullYear(), today().getMonth(), 1), calSel = today();

V.home = () => {
  const t = today(), p = S.profile, h = new Date().getHours();
  const greet = h >= 5 && h < 12 ? 'Bom dia' : h < 18 && h >= 12 ? 'Boa tarde' : 'Boa noite';
  const ws = addDays(t, 1 - dow(t));
  const weekDone = [0, 1, 2, 3, 4, 5, 6].filter(i => logOf(iso(addDays(ws, i))).status === 'DONE').length;
  const weekPl = [1, 2, 3, 4, 5, 6, 7].filter(d => plan(d).items.length).length;
  const week = [0, 1, 2, 3, 4, 5, 6].map(i => {
    const d = addDays(ws, i), st = logOf(iso(d)).status, isT = iso(d) === iso(t);
    const cls = st === 'DONE' ? 'ok' : st === 'MISSED' ? 'no' : isT ? 'today' : hasWorkout(d) ? 'pl' : '';
    const inner = st === 'DONE' ? ic('check') : st === 'MISSED' ? ic('close') : d.getDate();
    return `<div><span style="opacity:.7">${DSHORT[dow(d)][0]}</span><div class="d ${cls}">${inner}</div></div>`;
  }).join('');
  const complete = p.name && p.heightCm && p.currentWeight;
  const standalone = navigator.standalone || matchMedia('(display-mode: standalone)').matches;
  let goal = '';
  if (p.goalWeight != null && p.currentWeight != null) {
    const diff = Math.abs(p.currentWeight - p.goalWeight), pr = goalProgress(p) || 0;
    goal = `<a class="card tap" href="#/perfil" style="display:block"><div class="row" style="gap:8px"><span style="color:var(--violet);display:flex">${ic('flag')}</span>
      <div class="title grow">Meta de peso</div><b style="color:var(--violet);font-size:14px">${diff < .05 ? 'Meta atingida! 🎉' : `faltam ${fmtW(diff)} kg`}</b></div>
      <div class="progress v" style="margin-top:12px"><i style="width:${pr * 100}%"></i></div>
      <div class="row tiny muted" style="margin-top:6px"><span class="grow">Início ${p.startWeight != null ? fmtW(p.startWeight) : '–'} kg</span><span>Meta ${fmtW(p.goalWeight)} kg</span></div></a>`;
  }
  return `<div class="row" style="margin-top:8px"><div class="grow"><div class="small muted" style="font-weight:600">${longDate(t)}</div>
      <h1 class="hello">${greet}${p.name ? ', ' + esc(p.name.trim().split(' ')[0]) : ''}! 💪</h1></div>
      <a class="me" href="#/perfil">${esc((p.name || '?').trim()[0] || '?').toUpperCase()}</a></div>
    <div class="hero"><div class="stats">
      <div>${ic('fire')}<div class="num">${streak()}</div><div class="lbl">dias seguidos</div></div>
      <div>${ic('event')}<div class="num">${weekDone}/${weekPl}</div><div class="lbl">treinos na semana</div></div>
      <div>${ic('scale')}<div class="num">${p.currentWeight != null ? fmtW(p.currentWeight) : '–'}</div><div class="lbl">kg atual</div></div>
    </div><div class="week">${week}</div></div>
    ${!standalone && /iPhone|iPad|iPod/.test(navigator.userAgent) ? `<div class="ios-hint">📲 <b>Instale no iPhone:</b> toque em <b>Compartilhar</b> ${ic('share', 'inl')} e depois em <b>Adicionar à Tela de Início</b>.</div>` : ''}
    ${!complete ? `<a class="card tap" href="#/perfil" style="display:block"><div class="row"><span style="color:var(--lime);display:flex">${ic('person')}</span>
      <div class="grow"><div class="title">Complete seu perfil</div><div class="small muted">Informe seus dados, meta de peso e biotipo.</div></div>${ic('chev')}</div></a>` : ''}
    ${goal}
    <div class="h2"><span>Treino de hoje</span><button class="link" data-act="opensheet" data-day="${dow(t)}">Editar ficha</button></div>
    ${dayWorkout(t)}
    <a class="card tap" href="#/catalogo" style="display:block;margin-top:16px"><div class="row"><span style="color:var(--cyan);display:flex">${ic('book')}</span>
      <div class="grow"><div class="title">Catálogo de exercícios</div><div class="small muted">${EX.length} exercícios com execução e músculos trabalhados</div></div>${ic('chev')}</div></a>`;
};

V.fichas = () => {
  const d = sheetDay, p = plan(d);
  const days = [1, 2, 3, 4, 5, 6, 7].map(x => `<button class="${x === d ? 'on' : ''} ${x === dow(today()) ? 'today' : ''}" data-act="selday" data-day="${x}">
    <b>${DSHORT[x]}</b><small>${plan(x).items.length || '–'}</small></button>`).join('');
  const groups = [...new Set(p.items.map(i => BY[i.exerciseCode] && BY[i.exerciseCode].group).filter(Boolean))];
  const sets = p.items.reduce((a, i) => a + i.sets, 0);
  return `<div class="top"><h1>Fichas de treino</h1>
      <button class="icon-btn" data-act="templates" aria-label="Modelos prontos">${ic('sparkle')}</button>
      <button class="icon-btn" data-act="fichamenu" aria-label="Mais">${ic('more')}</button></div>
    <div class="days">${days}</div>
    <div class="row" style="margin-bottom:12px"><div class="grow"><div class="daylabel">${DFULL[d]}</div>
      <div class="dayname">${esc(p.title || (p.items.length ? 'Treino de ' + DFULL[d].toLowerCase() : 'Descanso'))}</div>
      ${p.items.length ? `<div class="small muted">${p.items.length} exercícios · ${sets} séries · ${groups.join(' · ')}</div>` : ''}</div>
      <button class="icon-btn" data-act="rename" aria-label="Renomear">${ic('edit')}</button></div>
    ${p.items.length ? p.items.map(it => itemCard(it, 'edit', d)).join('') :
      `<div class="empty"><div class="bubble">${ic('sofa')}</div><div class="title">Nenhum exercício neste dia</div>
       <div class="small muted" style="margin:4px 0 16px">Adicione exercícios do catálogo ou use um modelo pronto.</div>
       <a class="btn" href="#/picker/${d}">Adicionar</a> <button class="btn ghost" data-act="templates">Modelos</button></div>`}
    <a class="fab" href="#/picker/${d}">${ic('add')}Exercício</a>`;
};

let pickQ = '', pickG = null;
function pickerView(title, day) {
  const groups = [...new Set(EX.map(e => e.group))];
  return `<div class="top"><button class="icon-btn" data-act="back" aria-label="Voltar">${ic('back')}</button>
      <div class="grow"><h1 class="sm" style="margin:0">${title}</h1><div class="sub">${EX.length} exercícios no catálogo</div></div></div>
    <label class="search">${ic('search')}<input id="q" type="search" placeholder="Buscar exercício ou músculo" value="${esc(pickQ)}" autocomplete="off"></label>
    <div class="scroll-x"><button class="chip ${pickG ? '' : 'on'}" data-act="group" data-g="">Todos</button>
      ${groups.map(g => `<button class="chip ${pickG === g ? 'on' : ''}" data-act="group" data-g="${g}"><span style="color:${gcolor(g)};display:flex;width:16px">${ic(gicon(g))}</span>${g}</button>`).join('')}</div>
    <div id="list" data-day="${day || ''}">${pickerList(day)}</div>`;
}
const norm = s => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');
function pickerList(day) {
  const q = norm(pickQ.trim());
  const list = EX.filter(e => (!pickG || e.group === pickG) && (!q || [e.name, e.equipment, e.code, e.group, ...e.primaryMuscles].some(x => norm(x).includes(q))));
  if (!list.length) return `<div class="empty"><div class="bubble">${ic('search')}</div><div class="title">Nada encontrado</div><div class="small muted">Tente outro termo ou grupo muscular.</div></div>`;
  return list.map(e => `<div class="card tap" data-act="${day ? 'pick' : 'howto'}" data-code="${e.code}"><div class="row">${avatar(e.group)}
    <div class="grow"><div class="title ellip">${esc(e.name)}</div><div class="small muted ellip">${esc(e.equipment)}</div>
      <div class="row" style="gap:6px;margin-top:4px"><span class="badge">${e.code}</span><span class="small ellip" style="color:${gcolor(e.group)};font-weight:600">${e.primaryMuscles.join(', ')}</span></div></div>
    <button class="icon-btn" data-act="howto" data-code="${e.code}" aria-label="Como executar">${ic('info')}</button>
    ${day ? `<button class="icon-btn" style="background:var(--violet-c);color:var(--on-violet-c)" data-act="pick" data-code="${e.code}" aria-label="Adicionar">${ic('add')}</button>` : ''}
    </div></div>`).join('');
}
V.catalogo = () => pickerView('Catálogo de exercícios', null);
V.picker = day => pickerView(`Adicionar em ${DFULL[day]}`, day);

// Mapa muscular (figura 100 x 200)
function muscleMap(prim, sec) {
  const pair = (m, l, t, r, b, oval = true) => [[m, l, t, r, b, oval], [m, 100 - r, t, 100 - l, b, oval]];
  const sil = [[null, 41, 5, 59, 24, true], [null, 45, 20, 55, 30, false], [null, 33, 28, 67, 92, false], [null, 34, 84, 66, 100, false],
    ...pair(null, 21, 30, 35, 70), ...pair(null, 16, 64, 29, 98), ...pair(null, 15, 94, 26, 106), ...pair(null, 34, 92, 50, 146),
    ...pair(null, 36, 142, 48, 190), ...pair(null, 35, 186, 48, 196)];
  const front = [...pair('Trapézio', 40, 25, 48, 32), ...pair('Ombros (deltoides)', 23, 28, 38, 46), ...pair('Peitoral', 35, 32, 50.5, 50),
    ...pair('Bíceps', 22, 45, 33, 66), ...pair('Antebraços', 17, 66, 28, 94), ['Abdômen', 41, 52, 59, 88, false], ...pair('Abdômen', 35, 55, 41, 84),
    ...pair('Abdutores', 31, 88, 37, 108), ...pair('Quadríceps', 35, 96, 48, 142), ...pair('Adutores', 44.5, 98, 50, 126), ...pair('Panturrilhas', 37, 150, 46, 182)];
  const back = [...pair('Ombros (deltoides)', 23, 28, 38, 46), ['Trapézio', 37, 24, 63, 50, true], ['Pescoço', 45, 20, 55, 28, false],
    ['Meio das costas', 42, 44, 58, 66, true], ...pair('Dorsais (latíssimo)', 34, 44, 46, 78), ['Lombar', 42, 68, 58, 88, false],
    ...pair('Tríceps', 22, 45, 33, 66), ...pair('Antebraços', 17, 66, 28, 94), ...pair('Abdutores', 31, 86, 37, 104), ...pair('Glúteos', 35, 86, 50.5, 110),
    ...pair('Posteriores da coxa', 35.5, 110, 48.5, 144), ...pair('Panturrilhas', 36.5, 146, 47.5, 182)];
  const shape = ([m, l, t, r, b, oval], fill, inset = 0) => {
    l += inset; t += inset; r -= inset; b -= inset;
    return oval ? `<ellipse cx="${(l + r) / 2}" cy="${(t + b) / 2}" rx="${(r - l) / 2}" ry="${(b - t) / 2}" fill="${fill}"/>`
      : `<rect x="${l}" y="${t}" width="${r - l}" height="${b - t}" rx="5" fill="${fill}"/>`;
  };
  const fig = (regions, label) => `<figure><svg viewBox="0 0 100 200" width="110" height="220">
    ${sil.map(r => shape(r, 'var(--card-hii)')).join('')}
    ${regions.map(r => shape(r, prim.includes(r[0]) ? 'var(--lime)' : sec.includes(r[0]) ? 'var(--violet)' : 'var(--line)', .8)).join('')}
    </svg><figcaption>${label}</figcaption></figure>`;
  return `<div class="mmap">${fig(front, 'Frente')}${fig(back, 'Costas')}</div>
    <div class="legend"><span><i style="background:var(--lime)"></i>Principal</span><span><i style="background:var(--violet)"></i>Secundário</span></div>`;
}

let demoTimer = null;
V.ex = (code, day) => {
  const e = BY[code]; if (!e) return '<p>Exercício não encontrado.</p>';
  const mchips = (arr, c) => arr.map(m => `<span class="mchip" style="color:${c};background:${c}26">${esc(m)}</span>`).join(' ');
  return `<div class="top"><button class="icon-btn" data-act="back" aria-label="Voltar">${ic('back')}</button><h1 class="sm">Como executar</h1></div>
    <div class="demo" id="demo">${e.images.map((src, i) => `<img src="${exImg(src)}" alt="${esc(e.name)}" style="opacity:${i ? 0 : 1}" onerror="this.parentNode.classList.add('err')">`).join('')}
      <div class="tag">Posição inicial</div><div class="dots">${e.images.map((_, i) => `<i class="${i ? '' : 'on'}"></i>`).join('')}</div></div>
    <div class="row" style="margin-top:16px">${avatar(e.group)}<div class="grow"><div style="font-size:23px;font-weight:800">${esc(e.name)}</div>
      <div style="color:${gcolor(e.group)};font-weight:700;font-size:14px">${e.group}</div></div></div>
    <div class="chips" style="margin-top:12px"><span class="badge">${e.code}</span><span class="pill">${ic('weight')}${esc(e.equipment)}</span>
      <span class="pill">${ic('event')}${e.level}</span><span class="pill">${ic('repeat')}${e.mechanic}</span></div>
    <div class="h2"><span>Músculos desenvolvidos</span></div>
    <div class="card">${muscleMap(e.primaryMuscles, e.secondaryMuscles)}
      <div class="small muted" style="font-weight:600;margin:14px 0 6px">Principais</div>${mchips(e.primaryMuscles, '#B8F34A')}
      ${e.secondaryMuscles.length ? `<div class="small muted" style="font-weight:600;margin:12px 0 6px">Secundários</div>${mchips(e.secondaryMuscles, '#8B7BFF')}` : ''}</div>
    <div class="h2"><span>Passo a passo</span></div>
    <div class="card">${e.steps.map((s, i) => `<div class="step"><b>${i + 1}</b><div style="padding-top:3px">${esc(s)}</div></div>`).join('')}</div>
    <div class="tip">${ic('bulb')}<div>${esc(e.tip)}</div></div>
    <p class="tiny muted">Imagens e dados musculares: Free Exercise DB (domínio público). Fotos precisam de internet na primeira vez.</p>
    ${day ? `<button class="fab" data-act="pick" data-code="${e.code}" data-day="${day}">${ic('add')}Adicionar à ficha</button>` : ''}`;
};
function startDemo() {
  clearInterval(demoTimer);
  const box = document.getElementById('demo'); if (!box) return;
  const imgs = box.querySelectorAll('img'), dots = box.querySelectorAll('.dots i'), tag = box.querySelector('.tag');
  if (imgs.length < 2) return;
  let f = 0;
  demoTimer = setInterval(() => {
    if (!document.body.contains(box)) return clearInterval(demoTimer);
    f = (f + 1) % imgs.length;
    imgs.forEach((im, i) => (im.style.opacity = i === f ? 1 : 0));
    dots.forEach((d, i) => d.classList.toggle('on', i === f));
    tag.textContent = f === 0 ? 'Posição inicial' : 'Posição final';
  }, 1100);
}

V.agenda = () => {
  const t = today(), m = calMonth, y = m.getFullYear(), mo = m.getMonth();
  const len = new Date(y, mo + 1, 0).getDate(), off = dow(new Date(y, mo, 1)) - 1;
  let cells = [1, 2, 3, 4, 5, 6, 7].map(d => `<div class="wd">${DSHORT[d]}</div>`).join('') + '<div></div>'.repeat(off);
  let done = 0, missed = 0, planned = 0;
  for (let i = 1; i <= len; i++) {
    const d = new Date(y, mo, i), ds = iso(d), st = logOf(ds).status, pl = hasWorkout(d);
    if (st === 'DONE') done++;
    if (pl && d <= t) { planned++; if (st === 'MISSED') missed++; }
    const dot = st === 'DONE' ? 'var(--ok)' : st === 'MISSED' ? 'var(--bad)' : pl ? 'var(--line-hi)' : 'transparent';
    const cls = [st === 'DONE' ? 'ok' : st === 'MISSED' ? 'no' : '', ds === iso(t) ? 'today' : '', ds === iso(calSel) ? 'sel' : ''].join(' ');
    cells += `<button class="${cls}" data-act="calsel" data-date="${ds}">${i}<i style="background:${dot}"></i></button>`;
  }
  const adh = planned ? Math.min(100, Math.round(done * 100 / planned)) : 0;
  return `<div class="top"><h1>Agenda</h1><button class="icon-btn" data-act="caltoday" aria-label="Hoje">${ic('today')}</button></div>
    <div class="card"><div class="cal-head"><button class="icon-btn" data-act="calmove" data-n="-1" aria-label="Mês anterior">${ic('chevl')}</button>
      <b>${MONTHS[mo][0].toUpperCase() + MONTHS[mo].slice(1)} ${y}</b>
      <button class="icon-btn" data-act="calmove" data-n="1" aria-label="Próximo mês">${ic('chev')}</button></div>
      <div class="cal">${cells}</div>
      <div class="legend2"><span><i style="background:var(--ok)"></i>Feito</span><span><i style="background:var(--bad)"></i>Não feito</span><span><i style="background:var(--line-hi)"></i>Programado</span></div></div>
    <div class="stats3"><div class="stat"><div class="v" style="color:var(--ok)">${done}</div><div class="l">Feitos</div></div>
      <div class="stat"><div class="v" style="color:var(--bad)">${missed}</div><div class="l">Não feitos</div></div>
      <div class="stat"><div class="v" style="color:var(--lime)">${adh}%</div><div class="l">Aderência</div></div></div>
    <div class="h2"><span>${longDate(calSel)}</span></div>${dayWorkout(calSel)}`;
};

V.perfil = () => {
  const p = S.profile, b = bmi(p), td = tdee(p), br = bmr(p);
  const f = (id, label, val, type = 'text', extra = '') => `<label class="field"><span>${label}</span><input id="${id}" type="${type}" value="${esc(val ?? '')}" ${extra}></label>`;
  const dec = 'inputmode="decimal"';
  const a = age(p.birthDate);
  let metrics = '';
  if (b) {
    const h = p.heightCm / 100;
    metrics = `<div class="stats3"><div class="stat"><div class="v" style="color:var(--lime)">${b.toFixed(1).replace('.', ',')}</div><div class="l">IMC · ${bmiLabel(b)}</div></div>
      ${td ? `<div class="stat"><div class="v" style="color:var(--violet)">${td}</div><div class="l">kcal/dia (gasto)</div></div>` : ''}</div>
      <p class="small muted">Faixa de peso saudável para sua altura: ${fmtW(18.5 * h * h)} – ${fmtW(24.9 * h * h)} kg${br ? ` · Metabolismo basal: ${br} kcal` : ''}</p>`;
  }
  const chips = (name, list, cur) => `<div class="chips" data-chips="${name}">${list.map(x => `<button type="button" class="chip ${cur === x ? 'on' : ''}" data-v="${x}">${x}</button>`).join('')}</div>`;
  return `<div class="top"><h1>Meu perfil</h1><button class="link" data-act="saveprofile">Salvar</button></div>
    ${metrics}
    <div class="h2"><span>Dados pessoais</span></div>
    <div class="card">${f('name', 'Nome completo', p.name)}
      ${f('birth', 'Nascimento (dd/mm/aaaa)', p.birthDate, 'text', 'inputmode="numeric" maxlength="10"')}
      ${a != null ? `<small class="muted" style="display:block;margin:-6px 0 10px 4px">${a} anos</small>` : ''}
      <label class="field"><span>Sexo</span></label>${chips('sex', ['Masculino', 'Feminino'], p.sex)}<div style="height:12px"></div>
      ${f('phone', 'Telefone', p.phone, 'tel')}${f('email', 'E-mail', p.email, 'email')}${f('gym', 'Academia', p.gym)}</div>
    <div class="h2"><span>Medidas e meta de peso</span></div>
    <div class="card"><div class="two">${f('height', 'Altura (cm)', p.heightCm, 'text', dec)}${f('weight', 'Peso atual (kg)', p.currentWeight != null ? fmtW(p.currentWeight) : '', 'text', dec)}</div>
      ${f('goalw', 'Meta de peso (kg)', p.goalWeight != null ? fmtW(p.goalWeight) : '', 'text', dec)}
      <label class="field"><span>Objetivo</span></label>${chips('goal', GOALS, p.goal)}
      <label class="field" style="margin-top:12px"><span>Nível de atividade</span></label>${chips('activity', ACTIVITY.map(x => x[0]), p.activityLevel)}</div>
    <div class="h2"><span>Biotipo</span></div>
    ${BIOTYPES.map(([n, d, adv]) => `<button type="button" class="biotype ${p.biotype === n ? 'on' : ''}" data-act="biotype" data-v="${n}">
      <div class="row"><div class="title grow">${n}</div><span class="radio"></span></div>
      <div style="margin-top:4px">${d}</div><div class="adv">💡 ${adv}</div></button>`).join('')}
    <button class="btn block" data-act="saveprofile" style="margin-top:8px">${ic('save')}Salvar perfil</button>
    <div class="h2"><span>Evolução do peso</span><button class="btn tonal sm" data-act="addweight">${ic('add')}Registrar</button></div>
    <div class="card">${S.weights.length < 2 ? '<div class="muted small">Registre seu peso ao longo das semanas para acompanhar a evolução até a meta.</div>' : weightChart()}
      ${S.weights.slice(-6).reverse().map(w => `<div class="wrow"><span class="grow muted">${w.date.split('-').reverse().join('/')}</span>
        <b>${fmtW(w.weight)} kg</b><button class="icon-btn" style="width:34px;height:34px" data-act="delweight" data-date="${w.date}" aria-label="Remover">${ic('close')}</button></div>`).join('')}</div>
    <p class="tiny muted" style="text-align:center">Seus dados ficam salvos apenas neste aparelho.</p>`;
};
// Estado temporário dos chips/biotipo do formulário de perfil
let draft = {};
function weightChart() {
  const vals = S.weights.map(w => w.weight), g = S.profile.goalWeight;
  const all = g != null ? [...vals, g] : vals, min = Math.min(...all) - 1, max = Math.max(...all) + 1;
  const W = 300, H = 140, x = i => vals.length === 1 ? W / 2 : i * W / (vals.length - 1), y = v => H - (v - min) / (max - min) * H;
  const grid = [0, 1, 2, 3].map(k => `<line x1="0" x2="${W}" y1="${H * k / 3}" y2="${H * k / 3}" stroke="var(--line)" stroke-width="1"/>`).join('');
  const goalLine = g != null ? `<line x1="0" x2="${W}" y1="${y(g)}" y2="${y(g)}" stroke="var(--violet)" stroke-width="2" stroke-dasharray="7 5"/>` : '';
  const path = vals.map((v, i) => `${i ? 'L' : 'M'}${x(i)},${y(v)}`).join(' ');
  return `<div class="row" style="align-items:stretch;gap:6px"><div class="tiny muted" style="display:flex;flex-direction:column;justify-content:space-between">
    <span>${Math.floor(max)}</span><span>${Math.floor(min)}</span></div>
    <svg viewBox="-6 -6 ${W + 12} ${H + 12}" style="flex:1;height:150px" preserveAspectRatio="none">${grid}${goalLine}
    <path d="${path}" fill="none" stroke="var(--lime)" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" vector-effect="non-scaling-stroke"/>
    ${vals.map((v, i) => `<circle cx="${x(i)}" cy="${y(v)}" r="4" fill="var(--lime)"/>`).join('')}</svg></div>
    ${g != null ? `<div class="tiny" style="color:var(--violet);margin:4px 0 6px">- - - Meta: ${fmtW(g)} kg</div>` : ''}`;
}

// ---------- Diálogos ----------
function itemEditor(item, day, after) {
  const ex = BY[item.exerciseCode], cardio = ex && ex.group === 'Cardio';
  openSheet(`<h3>${esc(ex ? ex.name : 'Exercício')}</h3><div class="small muted" style="margin-bottom:14px">${esc(ex ? ex.equipment : '')}</div>
    <label class="field"><span>Código do equipamento</span><input id="e_code" value="${esc(item.equipmentCode)}"><small>Número/código do aparelho na sua academia</small></label>
    <div class="two">${cardio ? '' : `<label class="field"><span>Séries</span><input id="e_sets" inputmode="numeric" value="${item.sets}"></label>`}
      <label class="field"><span>${cardio ? 'Minutos' : 'Repetições'}</span><input id="e_reps" inputmode="numeric" value="${item.reps}"></label></div>
    <div class="two"><label class="field"><span>${cardio ? 'Carga/nível' : 'Peso (kg)'}</span><input id="e_w" inputmode="decimal" value="${item.weight > 0 ? fmtW(item.weight) : ''}" placeholder="0"></label>
      <label class="field"><span>Descanso (s)</span><input id="e_rest" inputmode="numeric" value="${item.restSec}"></label></div>
    <label class="field"><span>Observações</span><input id="e_notes" value="${esc(item.notes)}"></label>
    <div class="actions"><button class="btn ghost" id="e_cancel">Cancelar</button><button class="btn" id="e_save">Salvar</button></div>`, el => {
    el.querySelector('#e_cancel').onclick = closeSheet;
    el.querySelector('#e_save').onclick = () => {
      const v = id => el.querySelector(id) ? el.querySelector(id).value : '';
      const it = { ...item, equipmentCode: v('#e_code').trim(),
        sets: cardio ? 1 : Math.max(1, parseInt(v('#e_sets')) || item.sets), reps: Math.max(1, parseInt(v('#e_reps')) || item.reps),
        weight: num(v('#e_w')) || 0, restSec: parseInt(v('#e_rest')) || 0, notes: v('#e_notes').trim() };
      const p = plan(day), i = p.items.findIndex(x => x.id === it.id);
      if (i >= 0) p.items[i] = it; else p.items.push(it);
      save(); closeSheet(); after ? after() : render();
      toast('Exercício salvo');
    };
  });
}
function prompt1(title, label, value, mode, onOk) {
  openSheet(`<h3>${title}</h3><label class="field" style="margin-top:12px"><span>${label}</span><input id="p_v" value="${esc(value)}" ${mode}></label>
    <div class="actions"><button class="btn ghost" id="p_c">Cancelar</button><button class="btn" id="p_ok">Salvar</button></div>`, el => {
    el.querySelector('#p_c').onclick = closeSheet;
    el.querySelector('#p_ok').onclick = () => { const v = el.querySelector('#p_v').value; closeSheet(); onOk(v); };
  });
}

// ---------- Eventos ----------
document.addEventListener('click', e => {
  const t = e.target.closest('[data-act]'); if (!t || overlay.contains(t)) return;
  const a = t.dataset.act;
  e.stopPropagation();
  const date = t.dataset.date ? parseIso(t.dataset.date) : null;
  switch (a) {
    case 'back': history.length > 1 ? history.back() : (location.hash = '#/home'); break;
    case 'howto': location.hash = `#/ex/${t.dataset.code}` + (route().name === 'picker' ? `/${route().arg}` : ''); break;
    case 'toggle': commit(() => toggleItem(date, t.dataset.id)); break;
    case 'status': commit(() => setStatus(date, t.dataset.s)); break;
    case 'opensheet': sheetDay = +t.dataset.day; location.hash = '#/fichas'; break;
    case 'selday': sheetDay = +t.dataset.day; render(); break;
    case 'itemmenu': {
      const day = +t.dataset.day, items = plan(day).items, i = items.findIndex(x => x.id === t.dataset.id), it = items[i];
      const opts = [['edit', 'Editar', () => itemEditor(it, day)], ['play', 'Como fazer', () => (location.hash = `#/ex/${it.exerciseCode}`)]];
      if (i > 0) opts.push(['up', 'Mover para cima', () => commit(() => items.splice(i - 1, 0, items.splice(i, 1)[0]))]);
      if (i < items.length - 1) opts.push(['down', 'Mover para baixo', () => commit(() => items.splice(i + 1, 0, items.splice(i, 1)[0]))]);
      opts.push(['del', 'Remover', () => commit(() => items.splice(i, 1)), true]);
      menu(opts); break;
    }
    case 'rename': prompt1('Nome da ficha', 'Ex.: Treino A — Peito e Tríceps', plan(sheetDay).title, '', v => commit(() => (plan(sheetDay).title = v.trim()))); break;
    case 'fichamenu': menu([
      ['copy', 'Copiar ficha para…', () => menu([1, 2, 3, 4, 5, 6, 7].filter(d => d !== sheetDay).map(d => ['copy', `${DFULL[d]} (${plan(d).items.length} ex.)`, () => commit(() => {
        S.plans[d] = { title: plan(sheetDay).title, items: plan(sheetDay).items.map(it => ({ ...it, id: uid() })) }; sheetDay = d; toast('Ficha copiada'); })]))],
      ['sweep', 'Limpar ficha do dia', () => { if (confirm('Remover todos os exercícios de ' + DFULL[sheetDay] + '?')) commit(() => (S.plans[sheetDay] = { title: '', items: [] })); }, true],
    ]); break;
    case 'templates': openSheet(`<h3>Modelos prontos</h3><div class="small muted" style="margin-bottom:12px">Substitui as fichas de toda a semana. Depois ajuste pesos e códigos dos aparelhos.</div>
      ${TEMPLATES.map((tp, i) => `<div class="card tap" data-t="${i}" style="background:var(--card)"><div class="title">${tp[0]}</div><div class="small muted">${tp[1]}</div></div>`).join('')}`, el => {
      el.querySelectorAll('[data-t]').forEach(c => c.onclick = () => { closeSheet(); commit(() => applyTemplate(TEMPLATES[+c.dataset.t])); toast('Modelo aplicado'); });
    }); break;
    case 'group': pickG = t.dataset.g || null; render(); break;
    case 'pick': {
      const day = +(t.dataset.day || route().arg);
      itemEditor(newItem(BY[t.dataset.code]), day, () => { sheetDay = day; location.hash = '#/fichas'; });
      break;
    }
    case 'calsel': calSel = date; render(); break;
    case 'calmove': calMonth = new Date(calMonth.getFullYear(), calMonth.getMonth() + +t.dataset.n, 1); render(); break;
    case 'caltoday': calMonth = new Date(today().getFullYear(), today().getMonth(), 1); calSel = today(); render(); break;
    case 'biotype': draft.biotype = t.dataset.v; document.querySelectorAll('.biotype').forEach(b => b.classList.toggle('on', b === t)); break;
    case 'saveprofile': saveProfile(); break;
    case 'addweight': prompt1('Registrar peso de hoje', 'Peso (kg)', S.profile.currentWeight != null ? fmtW(S.profile.currentWeight) : '', 'inputmode="decimal"',
      v => { const w = num(v); if (w) commit(() => logWeight(w)); }); break;
    case 'delweight': commit(() => (S.weights = S.weights.filter(w => w.date !== t.dataset.date))); break;
  }
});
document.addEventListener('click', e => { // chips do perfil
  const c = e.target.closest('[data-chips] .chip'); if (!c) return;
  const group = c.parentNode; draft[group.dataset.chips] = c.dataset.v;
  group.querySelectorAll('.chip').forEach(x => x.classList.toggle('on', x === c));
});
document.addEventListener('input', e => {
  if (e.target.id === 'q') { pickQ = e.target.value; document.getElementById('list').innerHTML = pickerList(+document.getElementById('list').dataset.day || null); }
  if (e.target.id === 'birth') {
    const d = e.target.value.replace(/\D/g, '').slice(0, 8);
    e.target.value = d.replace(/^(\d{2})(\d)/, '$1/$2').replace(/^(\d{2})\/(\d{2})(\d)/, '$1/$2/$3');
  }
});
function saveProfile() {
  const v = id => document.getElementById(id).value.trim();
  const p = S.profile, w = num(v('weight'));
  const np = { ...p, ...draft, name: v('name'), birthDate: v('birth'), phone: v('phone'), email: v('email'), gym: v('gym'),
    heightCm: num(v('height')), goalWeight: num(v('goalw')) };
  S.profile = np;
  if (w != null && w !== p.currentWeight) logWeight(w); else np.currentWeight = w;
  if (S.profile.startWeight == null) S.profile.startWeight = w;
  draft = {}; save(); render(); toast('Perfil salvo');
}

// ---------- Roteamento ----------
function route() {
  const parts = (location.hash || '#/home').slice(2).split('/');
  return { name: parts[0] || 'home', arg: parts[1], arg2: parts[2] };
}
function render() {
  const r = route(), view = document.getElementById('view');
  const tabs = ['home', 'fichas', 'agenda', 'perfil'];
  document.body.classList.toggle('no-tabs', !tabs.includes(r.name));
  document.querySelectorAll('#tabbar a').forEach(a => a.classList.toggle('on', a.dataset.tab === r.name));
  const focusQ = document.activeElement && document.activeElement.id === 'q';
  let html;
  switch (r.name) {
    case 'fichas': html = V.fichas(); break;
    case 'agenda': html = V.agenda(); break;
    case 'perfil': html = V.perfil(); break;
    case 'catalogo': html = V.catalogo(); break;
    case 'picker': html = V.picker(+r.arg || 1); break;
    case 'ex': html = V.ex(r.arg, r.arg2 ? +r.arg2 : null); break;
    default: html = V.home();
  }
  view.innerHTML = html;
  view.classList.toggle('has-fab', !!view.querySelector('.fab'));
  if (r.name === 'ex') startDemo();
  if (focusQ) { const q = document.getElementById('q'); q && q.focus(); }
}
let lastRoute = '';
window.addEventListener('hashchange', () => {
  const r = route();
  if (!['picker', 'catalogo', 'ex'].includes(r.name)) { pickQ = ''; pickG = null; }
  if (r.name !== 'perfil') draft = {};
  closeSheet(); render();
  if (location.hash !== lastRoute) window.scrollTo(0, 0);
  lastRoute = location.hash;
});

// ---------- Início ----------
fetch('exercises.json').then(r => r.json()).then(list => {
  EX = list; BY = Object.fromEntries(list.map(e => [e.code, e]));
  render();
});
if ('serviceWorker' in navigator && location.protocol !== 'file:') navigator.serviceWorker.register('sw.js').catch(() => {});

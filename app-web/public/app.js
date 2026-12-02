/* =====================================================================
   app.js – interface do relatório (MPV)
   Modo "servidor": conversa com a API Java (/api/...) ligada ao MySQL.
   Modo "público" : (GitHub Pages) lê dados.json e calcula em JavaScript.
   ===================================================================== */
const VARS = [
  { col: 'teor_agua', nome: 'Teor de água', un: 'g/100 g', dec: 2 },
  { col: 'solidos_soluveis', nome: 'Sólidos solúveis', un: '°Brix', dec: 2 },
  { col: 'cloreto', nome: 'Cloreto', un: '%', dec: 5 },
  { col: 'cafeina', nome: 'Cafeína', un: '% b.s.', dec: 2 },
  { col: 'acido_clorogenico', nome: 'Ácido clorogênico', un: '% b.s.', dec: 2 },
  { col: 'peneira_16', nome: 'Peneira 16', un: '%', dec: 2 },
  { col: 'peneira_17', nome: 'Peneira 17', un: '%', dec: 2 },
  { col: 'peneira_18', nome: 'Peneira 18', un: '%', dec: 2 },
  { col: 'peneira_19', nome: 'Peneira 19', un: '%', dec: 2 },
];
const VMAP = Object.fromEntries(VARS.map(v => [v.col, v]));
const CORES = { cafe: '#5b3a29', cafe2: '#8a5a3c', laranja: '#d6601c', ok: '#63be7b', at: '#ffd966', fa: '#f8696b', ods: '#bf8b2e' };

let MODO = 'publico';
Chart.defaults.maintainAspectRatio = false;
Chart.defaults.font.family = '"Segoe UI", Arial, sans-serif';
let AMOSTRAS = [];
const graficos = {};

// ------------------------------------------------------------------ utilidades
const $ = s => document.querySelector(s);
const fmt = (x, d = 2) => (x === null || x === undefined || isNaN(x)) ? '–'
  : Number(x).toLocaleString('pt-BR', { minimumFractionDigits: d, maximumFractionDigits: d });
const toast = (msg, erro = false) => {
  const t = $('#toast'); t.textContent = msg; t.className = 'toast show' + (erro ? ' erro' : '');
  setTimeout(() => t.className = 'toast', 2600);
};
const grafico = (id, cfg) => {
  if (graficos[id]) graficos[id].destroy();
  graficos[id] = new Chart(document.getElementById(id), cfg);
};
const vetor = (col, lista = AMOSTRAS) => lista.map(a => a[col]).filter(v => v !== null && v !== undefined);
const produtores = () => [...new Set(AMOSTRAS.map(a => a.codigo_amostra))].sort();
const porProdutor = cod => AMOSTRAS.filter(a => a.codigo_amostra === cod);
const aproveitamento = a => ['peneira_16', 'peneira_17', 'peneira_18', 'peneira_19'].reduce((s, c) => s + (a[c] || 0), 0);
const graudos = a => ['peneira_17', 'peneira_18', 'peneira_19'].reduce((s, c) => s + (a[c] || 0), 0);

async function api(caminho, opcoes) {
  const r = await fetch(caminho, opcoes);
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j.erro || ('HTTP ' + r.status));
  return j;
}

// ------------------------------------------------------------------ inicialização
async function iniciar() {
  try {
    const s = await api('api/status');
    MODO = s.modo === 'servidor' ? 'servidor' : 'publico';
  } catch (e) { MODO = 'publico'; }

  montarFormulario();
  const m = $('#modo');
  if (MODO === 'servidor') {
    m.textContent = '● Conectado ao MySQL (Java)'; m.className = 'modo servidor';
  } else {
    m.textContent = '● Versão pública (dados exportados)'; m.className = 'modo publico';
    $('#avisoSomenteLeitura').classList.remove('oculto');
    $('#form').querySelectorAll('input,button').forEach(el => el.disabled = true);
  }
  montarSelects();
  montarCriterios();
  ligarAbas();
  await carregar();
}

async function carregar() {
  try {
    AMOSTRAS = MODO === 'servidor' ? await api('api/amostras') : await (await fetch('dados.json')).json();
  } catch (e) {
    toast('Não foi possível carregar os dados: ' + e.message, true);
    AMOSTRAS = [];
  }
  desenharTudo();
}

function desenharTudo() {
  desenharTabelaDados();
  desenharEstatistica();
  desenharFrequencia();
  desenharProdutor();
  desenharRegressao();
  desenharDiagnostico();   // também preenche os KPIs e gráficos do Início
}

function ligarAbas() {
  document.querySelectorAll('#abas button').forEach(b => b.addEventListener('click', () => {
    document.querySelectorAll('#abas button').forEach(x => x.classList.remove('ativa'));
    document.querySelectorAll('.aba').forEach(x => x.classList.remove('ativa'));
    b.classList.add('ativa');
    document.getElementById(b.dataset.aba).classList.add('ativa');
    Object.values(graficos).forEach(g => g.resize());
  }));
}

function montarSelects() {
  const ops = VARS.map(v => `<option value="${v.col}">${v.nome} (${v.un})</option>`).join('');
  ['#selFreq', '#selProdutor', '#selX', '#selY'].forEach(s => $(s).innerHTML = ops);
  $('#selFreq').value = 'peneira_16'; $('#selProdutor').value = 'peneira_16';
  $('#selX').value = 'peneira_16'; $('#selY').value = 'peneira_18';
  $('#selFreq').onchange = desenharFrequencia;
  $('#selProdutor').onchange = desenharProdutor;
  $('#selX').onchange = desenharRegressao; $('#selY').onchange = desenharRegressao;
}

// ------------------------------------------------------------------ DADOS (CRUD)
function montarFormulario() {
  $('#camposNumericos').innerHTML = VARS.map(v =>
    `<label>${v.nome} (${v.un})<input name="${v.col}" inputmode="decimal" placeholder="${v.dec === 5 ? '0,02000' : '0,00'}"></label>`).join('');
  $('#btnLimpar').onclick = limparFormulario;
  $('#form').onsubmit = async e => {
    e.preventDefault();
    const f = new FormData(e.target), id = f.get('registro');
    const corpo = new URLSearchParams();
    for (const [k, v] of f.entries()) if (k !== 'registro') corpo.append(k, v);
    try {
      await api(id ? `api/amostras/${id}` : 'api/amostras', {
        method: id ? 'PUT' : 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' }, body: corpo
      });
      toast(id ? 'Amostra alterada!' : 'Amostra incluída!');
      limparFormulario();
      await carregar();
    } catch (err) { toast(err.message, true); }
  };
  $('#busca').oninput = desenharTabelaDados;
}

function limparFormulario() {
  $('#form').reset(); $('#form').registro.value = ''; $('#tituloForm').textContent = 'Nova amostra';
}

function editar(id) {
  const a = AMOSTRAS.find(x => x.id === id); if (!a) return;
  const f = $('#form');
  f.registro.value = a.id; f.codigo_amostra.value = a.codigo_amostra;
  VARS.forEach(v => f[v.col].value = a[v.col] === null ? '' : String(a[v.col]).replace('.', ','));
  $('#tituloForm').textContent = `Alterando amostra id ${a.id}`;
  f.scrollIntoView({ behavior: 'smooth' });
}

async function excluir(id) {
  if (!confirm(`Excluir a amostra de id ${id}? Esta ação não pode ser desfeita.`)) return;
  try { await api(`api/amostras/${id}`, { method: 'DELETE' }); toast('Amostra excluída.'); await carregar(); }
  catch (err) { toast(err.message, true); }
}

function desenharTabelaDados() {
  const filtro = ($('#busca').value || '').trim().toUpperCase();
  const lista = AMOSTRAS.filter(a => a.codigo_amostra.toUpperCase().includes(filtro));
  $('#qtd').textContent = lista.length;
  const ro = MODO !== 'servidor' ? 'disabled' : '';
  $('#tabelaDados').innerHTML =
    `<tr><th>Id</th><th>Código</th>${VARS.map(v => `<th>${v.nome}</th>`).join('')}<th>Ações</th></tr>` +
    lista.map(a => `<tr><td>${a.id}</td><td>${a.codigo_amostra}</td>${VARS.map(v => `<td>${fmt(a[v.col], v.dec)}</td>`).join('')}
      <td><button class="mini" ${ro} onclick="editar(${a.id})">Editar</button>
          <button class="mini perigo" ${ro} onclick="excluir(${a.id})">Excluir</button></td></tr>`).join('');
}

// ------------------------------------------------------------------ ESTATÍSTICA
let ESTAT = [];

async function obterEstatisticas() {
  if (MODO === 'servidor') {
    const lista = await api('api/estatisticas');
    return lista.map(e => ({ ...e, moda: { valores: e.moda, vezes: e.freq_moda } }));
  }
  return VARS.map(v => {
    const x = vetor(v.col);
    return { coluna: v.col, nome: v.nome, unidade: v.un, ...Stats.resumo(x), frequencia: Stats.frequencia(x) };
  });
}

async function desenharEstatistica() {
  try { ESTAT = await obterEstatisticas(); } catch (e) { toast(e.message, true); return; }
  $('#origemCalculo').textContent = MODO === 'servidor' ? '· calculado em Java (servidor), a partir do MySQL' : '· calculado em JavaScript (navegador)';
  const modaTxt = (m, d) => !m.valores.length ? 'amodal' : (m.valores.length > 3 ? `multimodal (${m.vezes}x)` : m.valores.map(x => fmt(x, d)).join('; ') + ` (${m.vezes}x)`);
  $('#tabelaDescritiva').innerHTML =
    '<tr><th>Variável</th><th>n</th><th>Média</th><th>Mediana</th><th>Moda</th><th>Mínimo</th><th>Máximo</th><th>Amplitude</th><th>Variância</th><th>Desvio padrão</th><th>CV (%)</th></tr>' +
    ESTAT.map(e => {
      const d = VMAP[e.coluna].dec;
      return `<tr><td>${e.nome} (${e.unidade})</td><td>${e.n}</td><td>${fmt(e.media, d)}</td><td>${fmt(e.mediana, d)}</td>
        <td>${modaTxt(e.moda, d)}</td><td>${fmt(e.minimo, d)}</td><td>${fmt(e.maximo, d)}</td><td>${fmt(e.amplitude, d)}</td>
        <td>${fmt(e.variancia, d === 5 ? 8 : 4)}</td><td>${fmt(e.desvio_padrao, d)}</td><td>${fmt(e.cv, 1)}</td></tr>`;
    }).join('');
  desenharFrequencia();
}

function desenharFrequencia() {
  const col = $('#selFreq').value, e = ESTAT.find(x => x.coluna === col);
  if (!e) return;
  const d = VMAP[col].dec === 5 ? 5 : 2;
  const fr = e.frequencia;
  $('#tabelaFreq').innerHTML = '<tr><th>Classe</th><th>fi</th><th>fr (%)</th><th>Fi</th><th>Fr (%)</th></tr>' +
    fr.map((c, i) => `<tr><td>${fmt(c.li, d)} ⊢ ${fmt(c.ls, d)}${i === fr.length - 1 ? ' (incl.)' : ''}</td><td>${c.fi}</td><td>${fmt(c.fr)}</td><td>${c.Fi}</td><td>${fmt(c.Fr)}</td></tr>`).join('') +
    `<tr><td><b>Total</b></td><td><b>${e.n}</b></td><td><b>100,00</b></td><td></td><td></td></tr>`;
  grafico('gHistograma', {
    type: 'bar',
    data: { labels: fr.map(c => `${fmt(c.li, d)}–${fmt(c.ls, d)}`), datasets: [{ label: 'Nº de amostras', data: fr.map(c => c.fi), backgroundColor: CORES.cafe2, barPercentage: 1, categoryPercentage: .95 }] },
    options: { plugins: { legend: { display: false }, title: { display: true, text: `Histograma – ${e.nome} (${e.unidade})` } },
      scales: { y: { beginAtZero: true, ticks: { precision: 0 }, title: { display: true, text: 'Frequência' } } } }
  });
}

function desenharProdutor() {
  const col = $('#selProdutor').value, v = VMAP[col];
  const cods = produtores();
  const medias = cods.map(c => { const x = vetor(col, porProdutor(c)); return x.length ? Stats.media(x) : null; });
  const geral = Stats.media(vetor(col));
  grafico('gProdutor', {
    type: 'bar',
    data: { labels: cods, datasets: [
      { type: 'line', label: `Média geral (${fmt(geral, v.dec)})`, data: cods.map(() => geral), borderColor: CORES.laranja, borderDash: [6, 4], pointRadius: 0 },
      { label: `Média – ${v.nome}`, data: medias, backgroundColor: CORES.cafe }] },
    options: { plugins: { title: { display: true, text: `Média de ${v.nome.toLowerCase()} por produtor (${v.un})` } }, scales: { y: { beginAtZero: true } } }
  });
  const ok = medias.map((m, i) => [cods[i], m]).filter(p => p[1] !== null).sort((a, b) => b[1] - a[1]);
  if (ok.length) {
    const [maior, menor] = [ok[0], ok[ok.length - 1]];
    $('#textoProdutor').textContent = `Maior média: ${maior[0]} (${fmt(maior[1], v.dec)} ${v.un}). Menor média: ${menor[0]} (${fmt(menor[1], v.dec)} ${v.un}). ` +
      `Diferença: ${fmt(maior[1] - menor[1], v.dec)} ${v.un}` + (menor[1] > 0 ? ` (${fmt(maior[1] / menor[1], 1)} vezes).` : '.');
  }
}

// ------------------------------------------------------------------ REGRESSÃO
async function desenharRegressao() {
  const cx = $('#selX').value, cy = $('#selY').value;
  let R;
  try {
    if (MODO === 'servidor') R = await api(`api/regressao?x=${cx}&y=${cy}`);
    else {
      const pares = AMOSTRAS.filter(a => a[cx] != null && a[cy] != null);
      R = Stats.regressao(pares.map(a => a[cx]), pares.map(a => a[cy]));
    }
  } catch (e) { $('#textoRegressao').textContent = e.message; return; }
  const X = VMAP[cx], Y = VMAP[cy];
  const xs = R.pontos.map(p => p[0]), x0 = Math.min(...xs), x1 = Math.max(...xs);
  grafico('gRegressao', {
    type: 'scatter',
    data: { datasets: [
      { label: 'Amostras', data: R.pontos.map(p => ({ x: p[0], y: p[1] })), backgroundColor: 'rgba(31,94,168,.7)', pointRadius: 5 },
      { type: 'line', label: 'Reta ajustada', data: [{ x: x0, y: R.a * x0 + R.b }, { x: x1, y: R.a * x1 + R.b }], borderColor: CORES.laranja, borderWidth: 3, pointRadius: 0 }] },
    options: { plugins: { title: { display: true, text: `${Y.nome} × ${X.nome}` } },
      scales: { x: { title: { display: true, text: `${X.nome} (${X.un})` } }, y: { title: { display: true, text: `${Y.nome} (${Y.un})` } } } }
  });
  const sinal = R.a >= 0 ? 'positivo: quando X aumenta, Y tende a aumentar' : 'negativo: quando X aumenta, Y tende a diminuir';
  $('#textoRegressao').innerHTML = `
    <div class="eq">ŷ = ${fmt(R.a, 4)}·x ${R.b >= 0 ? '+' : '−'} ${fmt(Math.abs(R.b), 4)}</div>
    <div>n = <b>${R.n}</b> pares · r = <b>${fmt(R.r, 4)}</b> · R² = <b>${fmt(R.r2, 4)}</b></div>
    <ul>
      <li><b>Coeficiente angular (a = ${fmt(R.a, 4)}):</b> a cada 1 ${X.un} a mais em ${X.nome.toLowerCase()}, ${Y.nome.toLowerCase()} varia em média ${fmt(R.a, 4)} ${Y.un}.</li>
      <li><b>Sinal ${sinal}.</b></li>
      <li><b>Coeficiente linear (b = ${fmt(R.b, 4)}):</b> valor estimado de Y quando X = 0 (ponto de partida da reta).</li>
      <li><b>Correlação ${R.forca}</b> (|r| = ${fmt(Math.abs(R.r))}). R² = ${fmt(R.r2 * 100, 1)}% da variação de Y é explicada por X.</li>
    </ul>
    <p class="nota">${MODO === 'servidor' ? 'Cálculo feito em Java no servidor, com dados do MySQL.' : 'Cálculo feito em JavaScript no navegador.'}</p>`;
}

// ------------------------------------------------------------------ DIAGNÓSTICO DE QUALIDADE
const CRITERIOS = [
  { id: 'F1', nome: 'Umidade acima do limite', regra: 'FALHA se a média de teor de água > limite', un: 'g/100 g', padrao: 12.5,
    valor: c => Stats.media(vetor('teor_agua', porProdutor(c))), falha: (v, l) => v > l,
    acao: 'Medir a umidade antes de armazenar e manter local seco e ventilado.', quem: 'Todos os produtores' },
  { id: 'F2', nome: 'Poucos grãos graúdos (P17–P19)', regra: 'FALHA se a média de P17+P18+P19 < limite', un: '%', padrao: 50,
    valor: c => Stats.media(porProdutor(c).map(graudos)), falha: (v, l) => v < l,
    acao: 'Classificar por peneira antes da venda e revisar nutrição/manejo com a assistência técnica.', quem: 'Produtores + assistência técnica' },
  { id: 'F3', nome: 'Sólidos solúveis abaixo do mínimo', regra: 'FALHA se a média de sólidos solúveis < limite', un: '°Brix', padrao: null,
    valor: c => Stats.media(vetor('solidos_soluveis', porProdutor(c))), falha: (v, l) => v < l,
    acao: 'Comparar ponto de colheita e secagem com os produtores de melhor resultado.', quem: 'Produtor + técnico' },
  { id: 'F4', nome: 'Lote desuniforme', regra: 'FALHA se (máx − mín) da peneira 16 entre repetições > limite', un: 'p.p.', padrao: 10,
    valor: c => { const x = vetor('peneira_16', porProdutor(c)); return x.length ? Math.max(...x) - Math.min(...x) : null; }, falha: (v, l) => v > l,
    acao: 'Padronizar colheita, secagem e amostragem com um checklist simples.', quem: 'Produtores afetados' },
  { id: 'F5', nome: 'Baixo aproveitamento dos grãos (ODS 12)', regra: 'FALHA se a média de P16+P17+P18+P19 < limite', un: '%', padrao: 80,
    valor: c => Stats.media(porProdutor(c).map(aproveitamento)), falha: (v, l) => v < l,
    acao: 'Reduzir a fração de grãos miúdos: manejo, colheita no ponto certo e destinação dos miúdos a mercados alternativos.', quem: 'Produtores + cooperativa' },
];
const limites = {};

function montarCriterios() {
  $('#criterios').innerHTML = CRITERIOS.map(c => `<div class="criterio"><b>${c.id} – ${c.nome}</b><p>${c.regra}</p>
    Limite: <input type="number" step="0.1" id="lim_${c.id}"> ${c.un}</div>`).join('') +
    `<div class="criterio"><b>Situação</b><p>0 falhas = Conforme · 1 = Atenção · 2 ou mais = Crítico</p></div>`;
  CRITERIOS.forEach(c => $(`#lim_${c.id}`).oninput = () => { limites[c.id] = parseFloat($(`#lim_${c.id}`).value); desenharDiagnostico(); });
}

function desenharDiagnostico() {
  if (!AMOSTRAS.length) return;
  CRITERIOS.forEach(c => {
    if (limites[c.id] === undefined || isNaN(limites[c.id])) {
      const s = vetor('solidos_soluveis');
      limites[c.id] = c.padrao !== null ? c.padrao : Math.round((Stats.media(s) - Stats.desvio(s)) * 10) / 10;
      $(`#lim_${c.id}`).value = limites[c.id];
    }
  });
  const linhas = produtores().map(cod => {
    const r = { cod };
    CRITERIOS.forEach(c => { const v = c.valor(cod); r[c.id] = { v, falha: v !== null && c.falha(v, limites[c.id]) }; });
    r.total = CRITERIOS.filter(c => r[c.id].falha).length;
    r.situacao = r.total >= 2 ? 'Crítico' : (r.total === 1 ? 'Atenção' : 'Conforme');
    r.aprov = Stats.media(porProdutor(cod).map(aproveitamento));
    return r;
  }).sort((a, b) => b.total - a.total || a.aprov - b.aprov);

  $('#tabelaDiag').innerHTML = '<tr><th>Ranking</th><th>Produtor</th>' + CRITERIOS.map(c => `<th>${c.id}<br><small>${c.nome}</small></th>`).join('') + '<th>Falhas</th><th>Situação</th></tr>' +
    linhas.map((r, i) => `<tr><td>${i + 1}º</td><td><b>${r.cod}</b></td>` + CRITERIOS.map(c =>
      `<td><span class="chip ${r[c.id].falha ? 'falha' : 'ok'}">${r[c.id].falha ? 'FALHA' : 'OK'}</span><br><small>${fmt(r[c.id].v, 1)} ${c.un}</small></td>`).join('') +
      `<td><b>${r.total}</b></td><td><span class="chip ${r.situacao}">${r.situacao}</span></td></tr>`).join('');

  // Pareto
  const cont = CRITERIOS.map(c => ({ c, n: linhas.filter(r => r[c.id].falha).length })).sort((a, b) => b.n - a.n);
  const total = cont.reduce((s, x) => s + x.n, 0);
  let ac = 0; const acum = cont.map(x => { ac += x.n; return total ? 100 * ac / total : 0; });
  grafico('gPareto', {
    type: 'bar',
    data: { labels: cont.map(x => `${x.c.id} ${x.c.nome}`), datasets: [
      { type: 'line', label: '% acumulado', data: acum, borderColor: CORES.laranja, yAxisID: 'y2', tension: .1 },
      { label: 'Nº de produtores com a falha', data: cont.map(x => x.n), backgroundColor: CORES.cafe }] },
    options: { scales: { y: { beginAtZero: true, ticks: { precision: 0 } }, y2: { position: 'right', min: 0, max: 100, grid: { display: false }, ticks: { callback: v => v + '%' } },
      x: { ticks: { callback: function (v) { return this.getLabelForValue(v).slice(0, 22) + '…'; } } } } }
  });

  // indicadores ODS 12
  const aprov = linhas.map(r => r.aprov), metaA = limites.F5;
  const mediaA = Stats.media(aprov), comMeta = Stats.media(aprov.map(a => Math.max(a, metaA)));
  const pior = [...linhas].sort((a, b) => a.aprov - b.aprov)[0], melhor = [...linhas].sort((a, b) => b.aprov - a.aprov)[0];
  $('#indicadoresOds').innerHTML = `
    <div class="ind"><span>Aproveitamento médio dos grãos (P16–P19)</span><b>${fmt(mediaA, 1)}%</b></div>
    <div class="ind"><span>Perda média de valor (grãos abaixo da peneira 16)</span><b>${fmt(100 - mediaA, 1)}%</b></div>
    <div class="ind"><span>Produtores abaixo da meta de ${fmt(metaA, 0)}%</span><b>${linhas.filter(r => r.F5.falha).length} de ${linhas.length}</b></div>
    <div class="ind"><span>Melhor aproveitamento</span><b>${melhor.cod} (${fmt(melhor.aprov, 1)}%)</b></div>
    <div class="ind"><span>Pior aproveitamento</span><b>${pior.cod} (${fmt(pior.aprov, 1)}%)</b></div>
    <div class="ind"><span>Ganho se todos atingirem a meta</span><b>+${fmt(comMeta - mediaA, 1)} p.p.</b></div>
    <p class="nota">Meta 12.2 (uso eficiente dos recursos) e 12.3 (reduzir perdas ao longo da produção).</p>`;

  // ações
  $('#tabelaAcoes').innerHTML = '<tr><th>Falha</th><th>O quê / Como</th><th>Onde (produtores afetados)</th><th>Quem</th><th>Ocorrências</th></tr>' +
    cont.map(x => `<tr><td><b>${x.c.id}</b> ${x.c.nome}</td><td style="text-align:left">${x.c.acao}</td>
      <td>${linhas.filter(r => r[x.c.id].falha).map(r => r.cod).join(', ') || 'Nenhum no momento (ação preventiva)'}</td><td>${x.c.quem}</td><td>${x.n}</td></tr>`).join('');

  // KPIs e gráficos do Início
  const conformes = linhas.filter(r => r.situacao === 'Conforme').length;
  $('#kpis').innerHTML = [
    [AMOSTRAS.length, 'amostras analisadas'], [linhas.length, 'produtores'],
    [fmt(mediaA, 1) + '%', 'aproveitamento médio dos grãos'],
    [fmt(100 * conformes / linhas.length, 0) + '%', 'produtores conformes'],
    [cont[0].c.id, 'falha mais frequente: ' + cont[0].c.nome]].map(k => `<div class="kpi"><b>${k[0]}</b><span>${k[1]}</span></div>`).join('');
  const cods = produtores();
  grafico('gAproveitamento', {
    type: 'bar',
    data: { labels: cods, datasets: [
      { type: 'line', label: `Meta (${fmt(metaA, 0)}%)`, data: cods.map(() => metaA), borderColor: CORES.laranja, borderDash: [6, 4], pointRadius: 0 },
      { label: 'Aproveitamento (%)', data: cods.map(c => linhas.find(r => r.cod === c).aprov),
        backgroundColor: cods.map(c => linhas.find(r => r.cod === c).F5.falha ? CORES.fa : CORES.cafe) }] },
    options: { scales: { y: { beginAtZero: true, max: 100 } } }
  });
  grafico('gSituacao', {
    type: 'doughnut',
    data: { labels: ['Conforme', 'Atenção', 'Crítico'], datasets: [{ data: ['Conforme', 'Atenção', 'Crítico'].map(s => linhas.filter(r => r.situacao === s).length), backgroundColor: [CORES.ok, CORES.at, CORES.fa] }] },
    options: { plugins: { legend: { position: 'right' } } }
  });
}

iniciar();

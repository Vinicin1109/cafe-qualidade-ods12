/* =====================================================================
   stats.js – estatística descritiva e regressão linear em JavaScript.
   Usado na versão pública (GitHub Pages), onde não há servidor Java.
   Mesmos critérios da classe Estatistica.java:
   variância e desvio padrão AMOSTRAIS (n - 1), frequências por Sturges.
   ===================================================================== */
const Stats = (() => {
  const media = v => v.reduce((s, x) => s + x, 0) / v.length;

  const mediana = v => {
    const o = [...v].sort((a, b) => a - b), n = o.length;
    return n % 2 ? o[(n - 1) / 2] : (o[n / 2 - 1] + o[n / 2]) / 2;
  };

  // lista de modas (vazia = amodal) e quantas vezes aparecem
  const moda = v => {
    const cont = new Map();
    [...v].sort((a, b) => a - b).forEach(x => {
      const k = Math.round(x * 100000) / 100000;
      cont.set(k, (cont.get(k) || 0) + 1);
    });
    const max = Math.max(...cont.values());
    if (max <= 1) return { valores: [], vezes: 1 };
    return { valores: [...cont].filter(([, c]) => c === max).map(([k]) => k), vezes: max };
  };

  const minimo = v => Math.min(...v);
  const maximo = v => Math.max(...v);
  const variancia = v => { const m = media(v); return v.reduce((s, x) => s + (x - m) ** 2, 0) / (v.length - 1); };
  const desvio = v => Math.sqrt(variancia(v));

  const resumo = v => ({
    n: v.length, media: media(v), mediana: mediana(v), moda: moda(v),
    minimo: minimo(v), maximo: maximo(v), amplitude: maximo(v) - minimo(v),
    variancia: variancia(v), desvio_padrao: desvio(v), cv: desvio(v) / media(v) * 100
  });

  // tabela de frequência – regra de Sturges
  const frequencia = v => {
    const n = v.length, k = Math.round(1 + 3.322 * Math.log10(n));
    const min = minimo(v), max = maximo(v);
    const h = (max - min) / k || 1;
    let acum = 0;
    return Array.from({ length: k }, (_, i) => {
      const li = min + i * h, ls = min + (i + 1) * h, ultima = i === k - 1;
      const fi = v.filter(x => x >= li - 1e-9 && (x < ls - 1e-9 || (ultima && x <= ls + 1e-9))).length;
      acum += fi;
      return { li, ls, fi, fr: 100 * fi / n, Fi: acum, Fr: 100 * acum / n };
    });
  };

  // regressão linear simples: y = a·x + b
  const regressao = (x, y) => {
    const mx = media(x), my = media(y);
    let sxy = 0, sxx = 0, syy = 0;
    x.forEach((xi, i) => { sxy += (xi - mx) * (y[i] - my); sxx += (xi - mx) ** 2; syy += (y[i] - my) ** 2; });
    const a = sxy / sxx, b = my - a * mx, r = sxy / Math.sqrt(sxx * syy);
    return { n: x.length, a, b, r, r2: r * r, forca: forca(r), pontos: x.map((xi, i) => [xi, y[i]]) };
  };

  const forca = r => {
    const a = Math.abs(r);
    if (a >= 0.9) return 'muito forte';
    if (a >= 0.7) return 'forte';
    if (a >= 0.5) return 'moderada';
    if (a >= 0.3) return 'fraca';
    return 'muito fraca/desprezível';
  };

  return { media, mediana, moda, minimo, maximo, variancia, desvio, resumo, frequencia, regressao, forca };
})();

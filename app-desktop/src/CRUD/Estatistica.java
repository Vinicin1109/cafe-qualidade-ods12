package CRUD;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Funções de estatística descritiva e regressão linear simples.
// Variância e desvio padrão são AMOSTRAIS (divisor n - 1).
public class Estatistica {

    public static double media(double[] v) {
        double soma = 0;
        for (double x : v) soma += x;
        return soma / v.length;
    }

    public static double mediana(double[] v) {
        double[] o = v.clone();
        Arrays.sort(o);
        int n = o.length;
        return (n % 2 == 1) ? o[n / 2] : (o[n / 2 - 1] + o[n / 2]) / 2.0;
    }

    // devolve os valores que mais se repetem (lista vazia = amodal)
    public static List<Double> moda(double[] v) {
        Map<Double, Integer> cont = new LinkedHashMap<>();
        double[] o = v.clone();
        Arrays.sort(o);
        for (double x : o) {
            double k = Math.round(x * 100000.0) / 100000.0; // evita erro de arredondamento
            cont.put(k, cont.getOrDefault(k, 0) + 1);
        }
        int max = 0;
        for (int c : cont.values()) max = Math.max(max, c);
        List<Double> modas = new ArrayList<>();
        if (max <= 1) return modas; // nenhum valor se repete
        for (Map.Entry<Double, Integer> e : cont.entrySet())
            if (e.getValue() == max) modas.add(e.getKey());
        return modas;
    }

    public static int frequenciaModa(double[] v) {
        List<Double> m = moda(v);
        if (m.isEmpty()) return 1;
        int c = 0;
        for (double x : v) if (Math.abs(x - m.get(0)) < 1e-9) c++;
        return c;
    }

    public static double minimo(double[] v) {
        double m = v[0];
        for (double x : v) m = Math.min(m, x);
        return m;
    }

    public static double maximo(double[] v) {
        double m = v[0];
        for (double x : v) m = Math.max(m, x);
        return m;
    }

    public static double amplitude(double[] v) {
        return maximo(v) - minimo(v);
    }

    public static double variancia(double[] v) {
        double m = media(v), s = 0;
        for (double x : v) s += (x - m) * (x - m);
        return s / (v.length - 1);
    }

    public static double desvioPadrao(double[] v) {
        return Math.sqrt(variancia(v));
    }

    // coeficiente de variação em %
    public static double cv(double[] v) {
        return desvioPadrao(v) / media(v) * 100.0;
    }

    // ---------- regressão linear simples: y = a*x + b ----------

    public static double correlacao(double[] x, double[] y) {
        double mx = media(x), my = media(y), sxy = 0, sxx = 0, syy = 0;
        for (int i = 0; i < x.length; i++) {
            sxy += (x[i] - mx) * (y[i] - my);
            sxx += (x[i] - mx) * (x[i] - mx);
            syy += (y[i] - my) * (y[i] - my);
        }
        return sxy / Math.sqrt(sxx * syy);
    }

    // coeficiente angular (a)
    public static double inclinacao(double[] x, double[] y) {
        double mx = media(x), my = media(y), sxy = 0, sxx = 0;
        for (int i = 0; i < x.length; i++) {
            sxy += (x[i] - mx) * (y[i] - my);
            sxx += (x[i] - mx) * (x[i] - mx);
        }
        return sxy / sxx;
    }

    // coeficiente linear / intercepto (b)
    public static double intercepto(double[] x, double[] y) {
        return media(y) - inclinacao(x, y) * media(x);
    }

    // classificação da força da correlação (|r|)
    public static String forca(double r) {
        double a = Math.abs(r);
        if (a >= 0.9) return "muito forte";
        if (a >= 0.7) return "forte";
        if (a >= 0.5) return "moderada";
        if (a >= 0.3) return "fraca";
        return "muito fraca/desprezível";
    }

    // ---------- tabela de frequência (regra de Sturges) ----------

    public static class Classe {
        public double li, ls;   // limite inferior e superior
        public int fi;          // frequência absoluta
        public double fr;       // frequência relativa (%)
        public int Fi;          // frequência acumulada
        public double Fr;       // frequência relativa acumulada (%)
    }

    public static List<Classe> tabelaFrequencia(double[] v) {
        int n = v.length;
        int k = (int) Math.round(1 + 3.322 * Math.log10(n)); // Sturges
        double min = minimo(v), max = maximo(v);
        double h = (max - min) / k;
        if (h == 0) h = 1;

        List<Classe> lista = new ArrayList<>();
        int acum = 0;
        for (int i = 0; i < k; i++) {
            Classe c = new Classe();
            c.li = min + i * h;
            c.ls = min + (i + 1) * h;
            for (double x : v) {
                boolean ultima = (i == k - 1);
                // intervalo [li, ls) ; a última classe inclui o máximo
                if (x >= c.li - 1e-9 && (x < c.ls - 1e-9 || (ultima && x <= c.ls + 1e-9))) c.fi++;
            }
            acum += c.fi;
            c.Fi = acum;
            c.fr = 100.0 * c.fi / n;
            c.Fr = 100.0 * c.Fi / n;
            lista.add(c);
        }
        return lista;
    }
}

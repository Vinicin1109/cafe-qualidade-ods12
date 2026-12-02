package CRUD;

import BancoDados.BancoDados;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;

// Tela de análise estatística das amostras de café (lê direto do MySQL)
public class TelaEstatisticas extends JFrame {

    // ----- variáveis numéricas da tabela amostras_cafe -----
    static final String[] NOMES = {
        "Teor de água", "Sólidos solúveis", "Cloreto", "Cafeína", "Ác. clorogênico",
        "Peneira 16", "Peneira 17", "Peneira 18", "Peneira 19"
    };
    static final String[] UNIDADES = {
        "g/100g", "°Brix", "%", "% b.s.", "% b.s.", "%", "%", "%", "%"
    };
    static final int[] CASAS = { 4, 4, 6, 4, 4, 4, 4, 4, 4 }; // casas decimais na tabela

    private final BancoDados db = new BancoDados();
    private List<AmostraCafe> dados = new ArrayList<>();

    // componentes
    private final DefaultTableModel modeloDescritiva = new DefaultTableModel(
            new String[] { "Variável", "Unid.", "n", "Média", "Mediana", "Moda", "Mínimo", "Máximo",
                           "Amplitude", "Variância", "Desvio padrão", "CV (%)" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modeloFreq = new DefaultTableModel(
            new String[] { "Classe", "fi", "fr (%)", "Fi", "Fr (%)" }, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JComboBox<String> cbFreq = new JComboBox<>(NOMES);
    private final JComboBox<String> cbProdutor = new JComboBox<>(NOMES);
    private final JComboBox<String> cbX = new JComboBox<>(NOMES);
    private final JComboBox<String> cbY = new JComboBox<>(NOMES);
    private final Graficos.Colunas graficoFreq = new Graficos.Colunas();
    private final Graficos.Colunas graficoProdutor = new Graficos.Colunas();
    private final Graficos.Dispersao graficoRegressao = new Graficos.Dispersao();
    private final JTextArea txtRegressao = new JTextArea();
    private final JTextArea txtProdutor = new JTextArea();
    private final JLabel lblInfo = new JLabel();

    public TelaEstatisticas() {
        setTitle("Estatísticas - Qualidade do Café");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1150, 720);
        setLocationRelativeTo(null);

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Estatística Descritiva", abaDescritiva());
        abas.addTab("Tabela de Frequência", abaFrequencia());
        abas.addTab("Comparação por Produtor", abaProdutor());
        abas.addTab("Regressão Linear", abaRegressao());

        JPanel topo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton bAtualizar = new JButton("Atualizar dados do banco");
        bAtualizar.addActionListener(e -> carregar());
        topo.add(bAtualizar);
        topo.add(lblInfo);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(topo, BorderLayout.NORTH);
        getContentPane().add(abas, BorderLayout.CENTER);

        // padrão da regressão: X = peneira 16, Y = peneira 18
        cbX.setSelectedIndex(5);
        cbY.setSelectedIndex(7);
        cbProdutor.setSelectedIndex(5);
        cbFreq.setSelectedIndex(5);

        carregar();
    }

    // ================== leitura do banco ==================

    // permite usar a tela com dados já carregados (ex.: testes)
    public void setDados(List<AmostraCafe> lista) {
        this.dados = lista;
        atualizarTudo();
    }

    private void carregar() {
        db.ConectarBancoDados();
        if (db.status) {
            dados = db.SelectDados("select * from amostras_cafe order by codigo_amostra, id;");
            db.FecharTransacao();
        }
        atualizarTudo();
    }

    private void atualizarTudo() {
        lblInfo.setText("   Registros carregados: " + dados.size()
                + "   |   variância e desvio padrão amostrais (n − 1)");
        atualizarDescritiva();
        atualizarFrequencia();
        atualizarProdutor();
        atualizarRegressao();
    }

    // valor da variável i para uma amostra
    static BigDecimal valor(AmostraCafe a, int i) {
        switch (i) {
            case 0: return a.teorAgua;
            case 1: return a.solidosSoluveis;
            case 2: return a.cloreto;
            case 3: return a.cafeina;
            case 4: return a.acidoClorogenico;
            case 5: return a.peneira16;
            case 6: return a.peneira17;
            case 7: return a.peneira18;
            default: return a.peneira19;
        }
    }

    // vetor com os valores não nulos da variável i
    private double[] vetor(int i) {
        List<Double> l = new ArrayList<>();
        for (AmostraCafe a : dados) if (valor(a, i) != null) l.add(valor(a, i).doubleValue());
        double[] v = new double[l.size()];
        for (int k = 0; k < v.length; k++) v[k] = l.get(k);
        return v;
    }

    static String num(double v, int casas) {
        return String.format("%." + casas + "f", v).replace('.', ',');
    }

    // ================== aba 1: descritiva ==================

    private JPanel abaDescritiva() {
        JTable t = new JTable(modeloDescritiva);
        t.setRowHeight(24);
        t.getColumnModel().getColumn(0).setPreferredWidth(130);
        t.getColumnModel().getColumn(5).setPreferredWidth(150);
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(t), BorderLayout.CENTER);
        JLabel nota = new JLabel("  Moda: valor(es) que mais se repete(m); entre parênteses, quantas vezes. "
                + "CV = desvio padrão / média × 100.");
        p.add(nota, BorderLayout.SOUTH);
        return p;
    }

    private void atualizarDescritiva() {
        modeloDescritiva.setRowCount(0);
        for (int i = 0; i < NOMES.length; i++) {
            double[] v = vetor(i);
            if (v.length < 2) continue;
            int c = CASAS[i];
            List<Double> modas = Estatistica.moda(v);
            String moda;
            if (modas.isEmpty()) moda = "amodal";
            else {
                StringBuilder sb = new StringBuilder();
                for (int k = 0; k < modas.size(); k++) {
                    if (k > 0) sb.append("; ");
                    sb.append(num(modas.get(k), c == 6 ? 5 : 2));
                }
                sb.append(" (").append(Estatistica.frequenciaModa(v)).append("x)");
                moda = sb.toString();
            }
            modeloDescritiva.addRow(new Object[] {
                NOMES[i], UNIDADES[i], v.length,
                num(Estatistica.media(v), c), num(Estatistica.mediana(v), c), moda,
                num(Estatistica.minimo(v), c), num(Estatistica.maximo(v), c),
                num(Estatistica.amplitude(v), c), num(Estatistica.variancia(v), c + 2),
                num(Estatistica.desvioPadrao(v), c), num(Estatistica.cv(v), 2)
            });
        }
    }

    // ================== aba 2: frequência ==================

    private JPanel abaFrequencia() {
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("Variável:"));
        controles.add(cbFreq);
        JButton bSalvar = new JButton("Salvar gráfico (PNG)");
        bSalvar.addActionListener(e -> salvar(graficoFreq, "histograma"));
        controles.add(bSalvar);
        controles.add(new JLabel("   Nº de classes pela regra de Sturges: k = 1 + 3,322·log(n)"));
        cbFreq.addActionListener(e -> atualizarFrequencia());

        JTable t = new JTable(modeloFreq);
        t.setRowHeight(24);
        t.getColumnModel().getColumn(0).setPreferredWidth(170);
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(420, 300));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sp, graficoFreq);
        split.setDividerLocation(440);

        JPanel p = new JPanel(new BorderLayout());
        p.add(controles, BorderLayout.NORTH);
        p.add(split, BorderLayout.CENTER);
        return p;
    }

    private void atualizarFrequencia() {
        int i = cbFreq.getSelectedIndex();
        double[] v = vetor(i);
        modeloFreq.setRowCount(0);
        if (v.length < 2) return;
        int c = (CASAS[i] == 6) ? 5 : 2;
        List<Estatistica.Classe> classes = Estatistica.tabelaFrequencia(v);
        String[] rot = new String[classes.size()];
        double[] fi = new double[classes.size()];
        for (int k = 0; k < classes.size(); k++) {
            Estatistica.Classe cl = classes.get(k);
            String fecha = (k == classes.size() - 1) ? "]" : ")";
            String faixa = "[" + num(cl.li, c) + " ; " + num(cl.ls, c) + fecha;
            modeloFreq.addRow(new Object[] { faixa, cl.fi, num(cl.fr, 2), cl.Fi, num(cl.Fr, 2) });
            rot[k] = num(cl.li, c) + "–" + num(cl.ls, c);
            fi[k] = cl.fi;
        }
        modeloFreq.addRow(new Object[] { "Total", v.length, "100,00", "", "" });
        graficoFreq.setDados("Distribuição de frequências – " + NOMES[i] + " (" + UNIDADES[i] + ")",
                "Classes de " + NOMES[i].toLowerCase() + " (" + UNIDADES[i] + ")",
                "Frequência absoluta (nº de amostras)", rot, fi, null, "", true);
    }

    // ================== aba 3: média por produtor ==================

    private JPanel abaProdutor() {
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("Variável:"));
        controles.add(cbProdutor);
        JButton bSalvar = new JButton("Salvar gráfico (PNG)");
        bSalvar.addActionListener(e -> salvar(graficoProdutor, "media_por_produtor"));
        controles.add(bSalvar);
        cbProdutor.addActionListener(e -> atualizarProdutor());

        txtProdutor.setEditable(false);
        txtProdutor.setFont(new Font("Monospaced", Font.PLAIN, 13));
        JScrollPane sp = new JScrollPane(txtProdutor);
        sp.setPreferredSize(new Dimension(100, 90));

        JPanel p = new JPanel(new BorderLayout());
        p.add(controles, BorderLayout.NORTH);
        p.add(graficoProdutor, BorderLayout.CENTER);
        p.add(sp, BorderLayout.SOUTH);
        return p;
    }

    private void atualizarProdutor() {
        int i = cbProdutor.getSelectedIndex();
        Map<String, List<Double>> grupos = new LinkedHashMap<>();
        for (AmostraCafe a : dados) {
            if (valor(a, i) == null) continue;
            if (!grupos.containsKey(a.codigoAmostra)) grupos.put(a.codigoAmostra, new ArrayList<Double>());
            grupos.get(a.codigoAmostra).add(valor(a, i).doubleValue());
        }
        if (grupos.isEmpty()) return;
        String[] rot = new String[grupos.size()];
        double[] med = new double[grupos.size()];
        int k = 0;
        String maiorCod = "", menorCod = "";
        double maior = -Double.MAX_VALUE, menor = Double.MAX_VALUE;
        for (Map.Entry<String, List<Double>> e : grupos.entrySet()) {
            double s = 0;
            for (double x : e.getValue()) s += x;
            rot[k] = e.getKey();
            med[k] = s / e.getValue().size();
            if (med[k] > maior) { maior = med[k]; maiorCod = e.getKey(); }
            if (med[k] < menor) { menor = med[k]; menorCod = e.getKey(); }
            k++;
        }
        double geral = Estatistica.media(vetor(i));
        graficoProdutor.setDados("Média de " + NOMES[i].toLowerCase() + " por produtor",
                "Produtor (código da amostra)", NOMES[i] + " (" + UNIDADES[i] + ")",
                rot, med, geral, "Média geral", true);
        int c = (CASAS[i] == 6) ? 5 : 2;
        txtProdutor.setText(
              " Maior média : " + maiorCod + " = " + num(maior, c) + " " + UNIDADES[i] + "\n"
            + " Menor média : " + menorCod + " = " + num(menor, c) + " " + UNIDADES[i] + "\n"
            + " Diferença entre o maior e o menor produtor: " + num(maior - menor, c) + " " + UNIDADES[i]
            + (menor > 0 ? String.format("  (%.1f vezes)", maior / menor).replace('.', ',') : ""));
    }

    // ================== aba 4: regressão ==================

    private JPanel abaRegressao() {
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("X (independente):"));
        controles.add(cbX);
        controles.add(new JLabel("   Y (dependente):"));
        controles.add(cbY);
        JButton bSalvar = new JButton("Salvar gráfico (PNG)");
        bSalvar.addActionListener(e -> salvar(graficoRegressao, "regressao"));
        controles.add(bSalvar);
        cbX.addActionListener(e -> atualizarRegressao());
        cbY.addActionListener(e -> atualizarRegressao());

        txtRegressao.setEditable(false);
        txtRegressao.setLineWrap(true);
        txtRegressao.setWrapStyleWord(true);
        txtRegressao.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JScrollPane sp = new JScrollPane(txtRegressao);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, graficoRegressao, sp);
        split.setDividerLocation(720);

        JPanel p = new JPanel(new BorderLayout());
        p.add(controles, BorderLayout.NORTH);
        p.add(split, BorderLayout.CENTER);
        return p;
    }

    private void atualizarRegressao() {
        int ix = cbX.getSelectedIndex(), iy = cbY.getSelectedIndex();
        List<double[]> pares = new ArrayList<>();
        for (AmostraCafe a : dados)
            if (valor(a, ix) != null && valor(a, iy) != null)
                pares.add(new double[] { valor(a, ix).doubleValue(), valor(a, iy).doubleValue() });
        if (pares.size() < 3) { txtRegressao.setText("Dados insuficientes."); return; }
        double[] x = new double[pares.size()], y = new double[pares.size()];
        for (int k = 0; k < x.length; k++) { x[k] = pares.get(k)[0]; y[k] = pares.get(k)[1]; }

        double a = Estatistica.inclinacao(x, y);
        double b = Estatistica.intercepto(x, y);
        double r = Estatistica.correlacao(x, y);
        String nx = NOMES[ix] + " (" + UNIDADES[ix] + ")", ny = NOMES[iy] + " (" + UNIDADES[iy] + ")";

        graficoRegressao.setDados("Regressão linear: " + NOMES[iy] + " × " + NOMES[ix], nx, ny, x, y);

        String sinal = a >= 0
            ? "POSITIVO: quando X aumenta, Y tende a aumentar."
            : "NEGATIVO: quando X aumenta, Y tende a diminuir.";
        txtRegressao.setText(
              "RESULTADOS\n\n"
            + "n = " + x.length + " pares\n"
            + "Y (dependente) = " + ny + "\n"
            + "X (independente) = " + nx + "\n\n"
            + "Equação: ŷ = " + num(a, 4) + "·x " + (b >= 0 ? "+ " : "− ") + num(Math.abs(b), 4) + "\n\n"
            + "Coeficiente angular (a) = " + num(a, 4) + "\n"
            + "Coeficiente linear (b) = " + num(b, 4) + "\n"
            + "Correlação de Pearson (r) = " + num(r, 4) + "\n"
            + "Coef. de determinação (R²) = " + num(r * r, 4) + "\n\n"
            + "INTERPRETAÇÃO\n\n"
            + "• Sinal " + sinal + "\n\n"
            + "• a: a cada 1 unidade a mais em " + NOMES[ix].toLowerCase() + ", "
            + NOMES[iy].toLowerCase() + " varia em média " + num(a, 4) + " " + UNIDADES[iy] + ".\n\n"
            + "• b: valor estimado de " + NOMES[iy].toLowerCase() + " quando X = 0 ("
            + num(b, 4) + " " + UNIDADES[iy] + ").\n\n"
            + "• Correlação " + Estatistica.forca(r) + " (|r| = " + num(Math.abs(r), 2) + ").\n\n"
            + "• R² = " + num(r * r * 100, 1) + "%: parcela da variação de Y explicada por X.");
        txtRegressao.setCaretPosition(0);
    }

    // ================== salvar gráfico ==================

    private void salvar(Graficos.Base g, String nome) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(nome + ".png"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            if (!f.getName().toLowerCase().endsWith(".png")) f = new File(f.getPath() + ".png");
            try {
                g.salvarPNG(f, 1200, 700);
                JOptionPane.showMessageDialog(this, "Gráfico salvo em:\n" + f.getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao salvar: " + ex.getMessage());
            }
            g.repaint();
        }
    }
}

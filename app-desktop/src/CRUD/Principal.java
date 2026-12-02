package CRUD;
import BancoDados.BancoDados; // importando a classe BancoDados
import java.util.ArrayList;   // lista dinâmica de objetos
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel; // gerencia os dados exibidos no JTable
import javax.swing.table.TableRowSorter;    // ordena/filtra o JTable sem mexer na fonte

public class Principal extends javax.swing.JFrame { // herdando formulario

    private BancoDados db = new BancoDados(); // objeto do tipo BancoDados
    private String sql = "";                  // guarda a query a ser executada

    public Principal() {
        initComponents();
        MostraDados(); // mostra a tabela atual no grid de dados
    }

    // =====================================================================
    // Montagem da tela (layout absoluto - setBounds(x, y, largura, altura))
    // =====================================================================
    private void initComponents() {

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("CRUD MySql - Qualidade do Café");
        setResizable(false);
        getContentPane().setLayout(null);

        // ---------- painel com os campos ----------
        jPanel1 = new javax.swing.JPanel(null);
        jPanel1.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(51, 0, 204), 1, true));
        jPanel1.setBounds(10, 10, 1010, 190);
        getContentPane().add(jPanel1);

        tId               = campo();
        tCodigoAmostra    = campo();
        tTeorAgua         = campo();
        tSolidosSoluveis  = campo();
        tCloreto          = campo();
        tCafeina          = campo();
        tAcidoClorogenico = campo();
        tPeneira16        = campo();
        tPeneira17        = campo();
        tPeneira18        = campo();
        tPeneira19        = campo();

        // linha 1
        addCampo("Id:",                20, 20,  tId,               100);
        addCampo("Código Amostra:",   260, 20,  tCodigoAmostra,    150);
        // linha 2
        addCampo("Teor Água:",         20, 60,  tTeorAgua,         100);
        addCampo("Sólidos Solúveis:", 260, 60,  tSolidosSoluveis,  100);
        addCampo("Cloreto:",          520, 60,  tCloreto,          100);
        // linha 3
        addCampo("Cafeína:",           20, 100, tCafeina,          100);
        addCampo("Ác. Clorogênico:",  260, 100, tAcidoClorogenico, 100);
        // linha 4
        addCampo("Peneira 16:",        20, 140, tPeneira16,        100);
        addCampo("Peneira 17:",       260, 140, tPeneira17,        100);
        addCampo("Peneira 18:",       520, 140, tPeneira18,        100);
        addCampo("Peneira 19:",       760, 140, tPeneira19,        100);

        // ---------- botões ----------
        bInsert     = botao("Insert",          20, 220, 100);
        bUpdate     = botao("Update",         140, 220, 100);
        bTodos      = botao("Carregar Dados", 260, 220, 150);
        bDelete     = botao("Delete",          20, 275, 100);
        bBuscar     = botao("Buscar",         140, 275, 100);
        bEstatisticas = botao("Estatísticas", 260, 275, 150);
        bBuscaQuery = botao("Buscar",         930, 245,  90);

        bInsert.addActionListener(evt -> bInsertActionPerformed(evt));
        bUpdate.addActionListener(evt -> bUpdateActionPerformed(evt));
        bTodos.addActionListener(evt -> bTodosActionPerformed(evt));
        bDelete.addActionListener(evt -> bDeleteActionPerformed(evt));
        bBuscar.addActionListener(evt -> bBuscarActionPerformed(evt));
        bEstatisticas.addActionListener(evt -> new TelaEstatisticas().setVisible(true));
        bBuscaQuery.addActionListener(evt -> bBuscaQueryActionPerformed(evt));

        // ---------- pesquisa manual ----------
        lblQuery = new JLabel("Pesquisa manual. Defina sua pesquisa por uma Query");
        lblQuery.setForeground(new java.awt.Color(0, 0, 153));
        lblQuery.setBounds(440, 215, 400, 20);
        getContentPane().add(lblQuery);

        tQuery = new javax.swing.JTextArea(5, 20);
        jScrollPane1 = new javax.swing.JScrollPane(tQuery);
        jScrollPane1.setBounds(440, 237, 477, 64);
        getContentPane().add(jScrollPane1);

        // ---------- grid ----------
        gridDados = new javax.swing.JTable();
        gridDados.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 51, 204), 1, true));
        gridDados.setModel(new DefaultTableModel(
            new Object[][] {},
            new String[] {
                "Id", "Código", "Teor Água", "Sól. Solúveis", "Cloreto", "Cafeína",
                "Ác. Clorogênico", "Peneira 16", "Peneira 17", "Peneira 18", "Peneira 19"
            }
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; } // grid só leitura
        });
        gridDados.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        gridDados.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                gridDadosMouseClicked(evt);
            }
        });
        gridDados.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                gridDadosKeyPressed(evt);
            }
        });
        jScrollPane2 = new javax.swing.JScrollPane(gridDados);
        jScrollPane2.setBounds(10, 325, 1010, 325);
        getContentPane().add(jScrollPane2);

        // ---------- status ----------
        lblStatus = new JLabel("Status Banco de dados: ");
        lblStatus.setBounds(10, 660, 400, 20);
        getContentPane().add(lblStatus);

        getContentPane().setPreferredSize(new java.awt.Dimension(1030, 690));
        pack();
        setLocationRelativeTo(null);
    }

    // cria um campo de texto padrão
    private JTextField campo() {
        JTextField t = new JTextField();
        t.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 1, true));
        return t;
    }

    // adiciona label + campo no painel
    private void addCampo(String texto, int x, int y, JTextField campo, int largura) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new java.awt.Font("Tahoma", 1, 12));
        lbl.setBounds(x, y, 115, 22);
        jPanel1.add(lbl);
        campo.setBounds(x + 115, y, largura, 22);
        jPanel1.add(campo);
    }

    // cria um botão padrão
    private javax.swing.JButton botao(String texto, int x, int y, int largura) {
        javax.swing.JButton b = new javax.swing.JButton(texto);
        b.setFont(new java.awt.Font("Tahoma", 1, 13));
        b.setForeground(new java.awt.Color(0, 0, 204));
        b.setBounds(x, y, largura, 41);
        getContentPane().add(b);
        return b;
    }

    // =====================================================================
    // Auxiliares para montar a query
    // =====================================================================

    // número: aceita vírgula ou ponto; campo vazio vira NULL
    private String num(JTextField t) {
        String v = t.getText().trim().replace(",", ".");
        if (v.equals("")) return "NULL";
        try {
            new java.math.BigDecimal(v); // valida se é número
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido: " + t.getText());
        }
        return v;
    }

    // texto: entre aspas simples
    private String txt(JTextField t) {
        return "'" + t.getText().trim().replace("'", "''") + "'";
    }

    // =====================================================================
    // Botões
    // =====================================================================

    private void bInsertActionPerformed(java.awt.event.ActionEvent evt) {
        // botão insert
        if (tCodigoAmostra.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Informe o código da amostra!");
            return;
        }

        try {
            // o id é AUTO_INCREMENT, então só vai na query se for digitado
            String colId = tId.getText().trim().equals("") ? "" : "id, ";
            String valId = tId.getText().trim().equals("") ? "" : num(tId) + ", ";

            this.sql = "insert into amostras_cafe ("
                    + colId
                    + "codigo_amostra, teor_agua, solidos_soluveis, cloreto, cafeina, "
                    + "acido_clorogenico, peneira_16, peneira_17, peneira_18, peneira_19) "
                    + "values ("
                    + valId
                    + txt(tCodigoAmostra)    + ", "
                    + num(tTeorAgua)         + ", "
                    + num(tSolidosSoluveis)  + ", "
                    + num(tCloreto)          + ", "
                    + num(tCafeina)          + ", "
                    + num(tAcidoClorogenico) + ", "
                    + num(tPeneira16)        + ", "
                    + num(tPeneira17)        + ", "
                    + num(tPeneira18)        + ", "
                    + num(tPeneira19)        + ");";
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
            this.sql = "";
            return;
        }

        db.ConectarBancoDados(); // abre o banco
        if (db.TransacaoSQl(this.sql)) {
            JOptionPane.showMessageDialog(this, "Dados incluídos com sucesso!");
        }
        db.FecharTransacao();    // fecha o banco

        this.sql = "";
        LimpaCampos();
        MostraDados(); // atualiza o grid
    }

    private void bUpdateActionPerformed(java.awt.event.ActionEvent evt) {
        // botão update
        if (tId.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Selecione uma amostra no grid!");
            return;
        }

        try {
            this.sql = "update amostras_cafe set "
                    + "codigo_amostra = "    + txt(tCodigoAmostra)    + ", "
                    + "teor_agua = "         + num(tTeorAgua)         + ", "
                    + "solidos_soluveis = "  + num(tSolidosSoluveis)  + ", "
                    + "cloreto = "           + num(tCloreto)          + ", "
                    + "cafeina = "           + num(tCafeina)          + ", "
                    + "acido_clorogenico = " + num(tAcidoClorogenico) + ", "
                    + "peneira_16 = "        + num(tPeneira16)        + ", "
                    + "peneira_17 = "        + num(tPeneira17)        + ", "
                    + "peneira_18 = "        + num(tPeneira18)        + ", "
                    + "peneira_19 = "        + num(tPeneira19)        + " "
                    + "where id = "          + num(tId)               + ";";
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
            this.sql = "";
            return;
        }

        db.ConectarBancoDados();
        if (db.TransacaoSQl(this.sql)) {
            JOptionPane.showMessageDialog(this, "Alteração executada com sucesso!");
        }
        db.FecharTransacao();

        this.sql = "";
        MostraDados();
    }

    private void bDeleteActionPerformed(java.awt.event.ActionEvent evt) {
        // botão delete
        if (tId.getText().trim().equals("")) {
            JOptionPane.showMessageDialog(this, "Selecione uma amostra no grid!");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this,
                "Excluir a amostra de id " + tId.getText() + "?", "Confirmação",
                JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) return;

        try {
            this.sql = "delete from amostras_cafe where id = " + num(tId) + ";";
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
            this.sql = "";
            return;
        }

        db.ConectarBancoDados();
        if (db.TransacaoSQl(this.sql)) {
            JOptionPane.showMessageDialog(this, "Exclusão realizada com sucesso!");
        }
        db.FecharTransacao();

        this.sql = "";
        LimpaCampos();
        MostraDados();
    }

    private void bBuscarActionPerformed(java.awt.event.ActionEvent evt) {
        // busca pelo código da amostra (ex: AG24-001) - traz todas as repetições
        String codigo = JOptionPane.showInputDialog(this, "Digite o código da amostra (ex: AG24-001)");

        if (codigo != null && !codigo.trim().equals("")) {
            this.sql = "select * from amostras_cafe "
                    + "where codigo_amostra = '" + codigo.trim().replace("'", "''") + "';";
            MostraDados();
        }
    }

    private void bTodosActionPerformed(java.awt.event.ActionEvent evt) {
        MostraDados(); // carrega todos os registros
    }

    private void bBuscaQueryActionPerformed(java.awt.event.ActionEvent evt) {
        // pesquisa manual
        // SELECT -> mostra no grid | INSERT/UPDATE/DELETE -> executa e recarrega o grid
        String query = tQuery.getText().trim();
        if (query.equals("")) return;

        if (query.toLowerCase().startsWith("select")) {
            this.sql = query;
            MostraDados();
        } else {
            db.ConectarBancoDados();
            if (db.status && db.TransacaoSQl(query)) {
                JOptionPane.showMessageDialog(this, "Comando executado com sucesso!");
            }
            db.FecharTransacao();
            this.sql = "";
            MostraDados(); // recarrega o grid com todos os dados
        }
    }

    // =====================================================================
    // Grid
    // =====================================================================

    private void gridDadosMouseClicked(java.awt.event.MouseEvent evt) {
        if (gridDados.getRowCount() > 0) {
            sobeDadosdoGrid(gridDados.getSelectedRow());
        }
    }

    private void gridDadosKeyPressed(java.awt.event.KeyEvent evt) {
        if (gridDados.getRowCount() > 0) {
            int pos = gridDados.getSelectedRow();
            if (evt.getKeyCode() == 40 && pos + 1 < gridDados.getRowCount()) { // seta para baixo
                sobeDadosdoGrid(pos + 1);
            } else if (evt.getKeyCode() == 38) {                                // seta para cima
                sobeDadosdoGrid(pos - 1);
            }
        }
    }

    // valor da célula como texto (NULL vira vazio)
    private String cel(int linha, int coluna) {
        Object v = gridDados.getValueAt(linha, coluna);
        return v == null ? "" : v.toString();
    }

    // pega os dados da linha do grid e joga para os campos
    public void sobeDadosdoGrid(int pos) {
        if (pos >= 0) {
            tId.setText(cel(pos, 0));
            tCodigoAmostra.setText(cel(pos, 1));
            tTeorAgua.setText(cel(pos, 2));
            tSolidosSoluveis.setText(cel(pos, 3));
            tCloreto.setText(cel(pos, 4));
            tCafeina.setText(cel(pos, 5));
            tAcidoClorogenico.setText(cel(pos, 6));
            tPeneira16.setText(cel(pos, 7));
            tPeneira17.setText(cel(pos, 8));
            tPeneira18.setText(cel(pos, 9));
            tPeneira19.setText(cel(pos, 10));
        }
    }

    public void LimpaCampos() {
        for (JTextField t : new JTextField[] { tId, tCodigoAmostra, tTeorAgua, tSolidosSoluveis,
                tCloreto, tCafeina, tAcidoClorogenico, tPeneira16, tPeneira17, tPeneira18, tPeneira19 }) {
            t.setText("");
        }
    }

    public void MostraDados() {
        db.ConectarBancoDados();

        // status do banco (Open/Close)
        lblStatus.setText("Banco de dados: Desconectado!");
        if (db.status)
            lblStatus.setText("Banco de dados: Conectado!");

        if (db.status) {
            if (this.sql.equals(""))
                this.sql = "select * from amostras_cafe;";

            ArrayList<AmostraCafe> amostras = db.SelectDados(this.sql);

            DefaultTableModel modelo = (DefaultTableModel) gridDados.getModel();
            gridDados.setRowSorter(new TableRowSorter<>(modelo));
            modelo.setNumRows(0);

            for (AmostraCafe a : amostras) {
                modelo.addRow(new Object[] {
                    a.id,
                    a.codigoAmostra,
                    a.teorAgua,
                    a.solidosSoluveis,
                    a.cloreto,
                    a.cafeina,
                    a.acidoClorogenico,
                    a.peneira16,
                    a.peneira17,
                    a.peneira18,
                    a.peneira19
                });
            }
            db.FecharTransacao();
        }
        this.sql = ""; // limpa a query
    }

    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            java.util.logging.Logger.getLogger(Principal.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(() -> new Principal().setVisible(true));
    }

    // Componentes da tela
    private javax.swing.JButton bBuscaQuery;
    private javax.swing.JButton bBuscar;
    private javax.swing.JButton bEstatisticas;
    private javax.swing.JButton bDelete;
    private javax.swing.JButton bInsert;
    private javax.swing.JButton bTodos;
    private javax.swing.JButton bUpdate;
    private javax.swing.JTable gridDados;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private JLabel lblQuery;
    private JLabel lblStatus;
    private javax.swing.JTextArea tQuery;
    private JTextField tId;
    private JTextField tCodigoAmostra;
    private JTextField tTeorAgua;
    private JTextField tSolidosSoluveis;
    private JTextField tCloreto;
    private JTextField tCafeina;
    private JTextField tAcidoClorogenico;
    private JTextField tPeneira16;
    private JTextField tPeneira17;
    private JTextField tPeneira18;
    private JTextField tPeneira19;
}

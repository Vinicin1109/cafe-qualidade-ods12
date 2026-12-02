package BancoDados;

import CRUD.AmostraCafe;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import javax.swing.JOptionPane;

public class BancoDados {

    // >>> AJUSTE AQUI com o mesmo usuário/senha que você já usava <<<
    private final String url     = "jdbc:mysql://localhost:3306/qualidade_cafe";
    private final String usuario = "root";
    private final String senha   = "";

    private Connection conexao;
    private Statement  stmt;
    public  boolean    status = false; // true = conectado

    // abre a conexão com o banco
    public void ConectarBancoDados() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conexao = DriverManager.getConnection(url, usuario, senha);
            stmt = conexao.createStatement();
            status = true;
        } catch (ClassNotFoundException | SQLException e) {
            status = false;
            JOptionPane.showMessageDialog(null, "Erro ao conectar: " + e.getMessage());
        }
    }

    // executa insert / update / delete
    public boolean TransacaoSQl(String sql) {
        try {
            stmt.executeUpdate(sql);
            return true;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Erro na transação: " + e.getMessage());
            return false;
        }
    }

    // executa um select e devolve a lista de amostras
    public ArrayList<AmostraCafe> SelectDados(String sql) {
        ArrayList<AmostraCafe> lista = new ArrayList<>();
        try (ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                AmostraCafe a = new AmostraCafe();
                a.id               = rs.getInt("id");
                a.codigoAmostra    = rs.getString("codigo_amostra");
                a.teorAgua         = rs.getBigDecimal("teor_agua");
                a.solidosSoluveis  = rs.getBigDecimal("solidos_soluveis");
                a.cloreto          = rs.getBigDecimal("cloreto");
                a.cafeina          = rs.getBigDecimal("cafeina");
                a.acidoClorogenico = rs.getBigDecimal("acido_clorogenico");
                a.peneira16        = rs.getBigDecimal("peneira_16");
                a.peneira17        = rs.getBigDecimal("peneira_17");
                a.peneira18        = rs.getBigDecimal("peneira_18");
                a.peneira19        = rs.getBigDecimal("peneira_19");
                lista.add(a);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Erro na consulta: " + e.getMessage()
                    + "\n(a pesquisa manual precisa trazer todas as colunas, ex: SELECT * ...)");
        }
        return lista;
    }

    // fecha a conexão
    public void FecharTransacao() {
        try {
            if (stmt != null)    stmt.close();
            if (conexao != null) conexao.close();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Erro ao fechar: " + e.getMessage());
        }
    }
}

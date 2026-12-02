package web;

import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Acesso ao MySQL (tabela amostras_cafe) usando JDBC puro.
 * As consultas usam PreparedStatement (evita SQL Injection).
 */
public class Db {

    /** Colunas numéricas da tabela, na ordem em que aparecem. */
    public static final String[] COLUNAS = {
        "teor_agua", "solidos_soluveis", "cloreto", "cafeina", "acido_clorogenico",
        "peneira_16", "peneira_17", "peneira_18", "peneira_19"
    };

    /** Nome amigável e unidade de cada coluna. */
    public static final Map<String, String[]> ROTULOS = new LinkedHashMap<String, String[]>();
    static {
        ROTULOS.put("teor_agua",         new String[] { "Teor de água", "g/100 g" });
        ROTULOS.put("solidos_soluveis",  new String[] { "Sólidos solúveis", "°Brix" });
        ROTULOS.put("cloreto",           new String[] { "Cloreto", "%" });
        ROTULOS.put("cafeina",           new String[] { "Cafeína", "% b.s." });
        ROTULOS.put("acido_clorogenico", new String[] { "Ácido clorogênico", "% b.s." });
        ROTULOS.put("peneira_16",        new String[] { "Peneira 16", "%" });
        ROTULOS.put("peneira_17",        new String[] { "Peneira 17", "%" });
        ROTULOS.put("peneira_18",        new String[] { "Peneira 18", "%" });
        ROTULOS.put("peneira_19",        new String[] { "Peneira 19", "%" });
    }

    private final String url, usuario, senha;

    public Db(String arquivoConfig) throws Exception {
        Properties p = new Properties();
        InputStream in = new FileInputStream(arquivoConfig);
        try { p.load(in); } finally { in.close(); }
        url = p.getProperty("db.url");
        usuario = p.getProperty("db.usuario", "root");
        senha = p.getProperty("db.senha", "");
        String driver = p.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
        Class.forName(driver);
    }

    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, usuario, senha);
    }

    /** Uma linha da tabela: id, código e os valores numéricos (podem ser null). */
    public static class Amostra {
        public int id;
        public String codigo;
        public Map<String, BigDecimal> valores = new LinkedHashMap<String, BigDecimal>();
    }

    public List<Amostra> listar() throws SQLException {
        List<Amostra> lista = new ArrayList<Amostra>();
        Connection c = conectar();
        try {
            Statement st = c.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM amostras_cafe ORDER BY codigo_amostra, id");
            while (rs.next()) {
                Amostra a = new Amostra();
                a.id = rs.getInt("id");
                a.codigo = rs.getString("codigo_amostra");
                for (String col : COLUNAS) a.valores.put(col, rs.getBigDecimal(col));
                lista.add(a);
            }
        } finally {
            c.close();
        }
        return lista;
    }

    public int contar() throws SQLException {
        Connection c = conectar();
        try {
            ResultSet rs = c.createStatement().executeQuery("SELECT COUNT(*) FROM amostras_cafe");
            rs.next();
            return rs.getInt(1);
        } finally {
            c.close();
        }
    }

    /** INSERT; devolve o id gerado. */
    public int inserir(String codigo, Map<String, BigDecimal> v) throws SQLException {
        StringBuilder sql = new StringBuilder("INSERT INTO amostras_cafe (codigo_amostra");
        for (String col : COLUNAS) sql.append(", ").append(col);
        sql.append(") VALUES (?");
        for (int i = 0; i < COLUNAS.length; i++) sql.append(", ?");
        sql.append(")");
        Connection c = conectar();
        try {
            PreparedStatement ps = c.prepareStatement(sql.toString(), Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, codigo);
            preencher(ps, v, 2);
            ps.executeUpdate();
            ResultSet k = ps.getGeneratedKeys();
            return k.next() ? k.getInt(1) : -1;
        } finally {
            c.close();
        }
    }

    /** UPDATE; devolve quantas linhas mudaram. */
    public int atualizar(int id, String codigo, Map<String, BigDecimal> v) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE amostras_cafe SET codigo_amostra = ?");
        for (String col : COLUNAS) sql.append(", ").append(col).append(" = ?");
        sql.append(" WHERE id = ?");
        Connection c = conectar();
        try {
            PreparedStatement ps = c.prepareStatement(sql.toString());
            ps.setString(1, codigo);
            preencher(ps, v, 2);
            ps.setInt(2 + COLUNAS.length, id);
            return ps.executeUpdate();
        } finally {
            c.close();
        }
    }

    /** DELETE; devolve quantas linhas foram apagadas. */
    public int excluir(int id) throws SQLException {
        Connection c = conectar();
        try {
            PreparedStatement ps = c.prepareStatement("DELETE FROM amostras_cafe WHERE id = ?");
            ps.setInt(1, id);
            return ps.executeUpdate();
        } finally {
            c.close();
        }
    }

    private void preencher(PreparedStatement ps, Map<String, BigDecimal> v, int inicio) throws SQLException {
        for (int i = 0; i < COLUNAS.length; i++) {
            BigDecimal x = v.get(COLUNAS[i]);
            if (x == null) ps.setNull(inicio + i, Types.DECIMAL);
            else ps.setBigDecimal(inicio + i, x);
        }
    }
}

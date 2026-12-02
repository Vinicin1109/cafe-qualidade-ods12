package web;

/** Ajudante mínimo para montar JSON sem bibliotecas externas. */
public class Json {

    private final StringBuilder sb = new StringBuilder();
    private boolean precisaVirgula = false;

    public static String texto(String s) {
        if (s == null) return "null";
        StringBuilder o = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"':  o.append("\\\""); break;
                case '\\': o.append("\\\\"); break;
                case '\n': o.append("\\n"); break;
                case '\r': o.append("\\r"); break;
                case '\t': o.append("\\t"); break;
                default:
                    if (ch < 0x20) o.append(String.format("\\u%04x", (int) ch));
                    else o.append(ch);
            }
        }
        return o.append('"').toString();
    }

    public static String numero(Double d) {
        if (d == null || d.isNaN() || d.isInfinite()) return "null";
        return String.valueOf(d);
    }

    public Json abreObjeto() { virgula(); sb.append('{'); precisaVirgula = false; return this; }
    public Json fechaObjeto() { sb.append('}'); precisaVirgula = true; return this; }
    public Json abreLista() { virgula(); sb.append('['); precisaVirgula = false; return this; }
    public Json fechaLista() { sb.append(']'); precisaVirgula = true; return this; }

    public Json chave(String k) { virgula(); sb.append(texto(k)).append(':'); precisaVirgula = false; return this; }
    public Json valor(String s) { virgula(); sb.append(texto(s)); precisaVirgula = true; return this; }
    public Json valor(Double d) { virgula(); sb.append(numero(d)); precisaVirgula = true; return this; }
    public Json valor(int i) { virgula(); sb.append(i); precisaVirgula = true; return this; }
    public Json valor(boolean b) { virgula(); sb.append(b); precisaVirgula = true; return this; }
    public Json bruto(String json) { virgula(); sb.append(json); precisaVirgula = true; return this; }

    public Json par(String k, String v) { return chave(k).valor(v); }
    public Json par(String k, Double v) { return chave(k).valor(v); }
    public Json par(String k, int v) { return chave(k).valor(v); }
    public Json par(String k, boolean v) { return chave(k).valor(v); }

    private void virgula() { if (precisaVirgula) sb.append(','); }

    @Override public String toString() { return sb.toString(); }
}

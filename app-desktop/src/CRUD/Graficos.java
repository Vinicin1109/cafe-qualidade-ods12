package CRUD;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

// Gráficos desenhados com Java2D puro (não precisa de biblioteca extra).
public class Graficos {

    static final Color AZUL   = new Color(31, 94, 168);
    static final Color LARANJ = new Color(214, 96, 28);
    static final Color GRADE  = new Color(225, 225, 225);
    static final Color TEXTO  = new Color(60, 60, 60);

    // escala "bonita" para os eixos
    static double[] escala(double min, double max, int marcas) {
        if (max == min) { max = min + 1; }
        double bruto = (max - min) / marcas;
        double mag = Math.pow(10, Math.floor(Math.log10(bruto)));
        double r = bruto / mag;
        double passo = (r <= 1 ? 1 : r <= 2 ? 2 : r <= 2.5 ? 2.5 : r <= 5 ? 5 : 10) * mag;
        double ini = Math.floor(min / passo) * passo;
        double fim = Math.ceil(max / passo) * passo;
        return new double[] { ini, fim, passo };
    }

    static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
        String s = String.format("%.3f", v).replace('.', ',');
        while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
        return s;
    }

    // classe base: título, eixos e exportação para PNG
    public static abstract class Base extends JPanel {
        protected String titulo = "", rotX = "", rotY = "";
        protected int mE = 70, mD = 25, mT = 45, mB = 60; // margens

        public Base() { setBackground(Color.WHITE); }

        public void salvarPNG(File arq, int larg, int alt) throws Exception {
            BufferedImage img = new BufferedImage(larg, alt, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, larg, alt);
            desenhar(g, larg, alt);
            g.dispose();
            ImageIO.write(img, "png", arq);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            desenhar((Graphics2D) g0, getWidth(), getHeight());
        }

        protected void desenhar(Graphics2D g, int w, int h) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(TEXTO);
            g.setFont(new Font("SansSerif", Font.BOLD, 15));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(titulo, (w - fm.stringWidth(titulo)) / 2, 25);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            fm = g.getFontMetrics();
            g.drawString(rotX, mE + (w - mE - mD - fm.stringWidth(rotX)) / 2, h - 12);
            AffineTransform t = g.getTransform();
            g.rotate(-Math.PI / 2);
            g.drawString(rotY, -(mT + (h - mT - mB + fm.stringWidth(rotY)) / 2), 18);
            g.setTransform(t);
            conteudo(g, w, h);
        }

        protected abstract void conteudo(Graphics2D g, int w, int h);

        // desenha grade horizontal + rótulos do eixo Y; devolve {ini, fim}
        protected double[] eixoY(Graphics2D g, int w, int h, double min, double max) {
            double[] e = escala(min, max, 6);
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            FontMetrics fm = g.getFontMetrics();
            for (double v = e[0]; v <= e[1] + e[2] / 2; v += e[2]) {
                int y = py(v, e[0], e[1], h);
                g.setColor(GRADE);
                g.drawLine(mE, y, w - mD, y);
                g.setColor(TEXTO);
                String s = fmt(v);
                g.drawString(s, mE - 6 - fm.stringWidth(s), y + 4);
            }
            g.setColor(TEXTO);
            g.drawLine(mE, mT, mE, h - mB);
            g.drawLine(mE, h - mB, w - mD, h - mB);
            return new double[] { e[0], e[1] };
        }

        protected int py(double v, double ini, double fim, int h) {
            return (int) Math.round(h - mB - (v - ini) / (fim - ini) * (h - mT - mB));
        }
    }

    // ---------------- gráfico de colunas ----------------
    public static class Colunas extends Base {
        private String[] rotulos = new String[0];
        private double[] valores = new double[0];
        private Double linhaRef = null;     // ex.: média geral
        private String nomeRef = "";
        private boolean rotulosInclinados = false;

        public void setDados(String titulo, String rotX, String rotY, String[] rotulos, double[] valores,
                             Double linhaRef, String nomeRef, boolean inclinados) {
            this.titulo = titulo; this.rotX = rotX; this.rotY = rotY;
            this.rotulos = rotulos; this.valores = valores;
            this.linhaRef = linhaRef; this.nomeRef = nomeRef;
            this.rotulosInclinados = inclinados;
            this.mB = inclinados ? 85 : 60;
            repaint();
        }

        @Override
        protected void conteudo(Graphics2D g, int w, int h) {
            if (valores.length == 0) return;
            double max = 0;
            for (double v : valores) max = Math.max(max, v);
            if (linhaRef != null) max = Math.max(max, linhaRef);
            double[] e = eixoY(g, w, h, 0, max * 1.08);

            int n = valores.length;
            double larguraFaixa = (double) (w - mE - mD) / n;
            int larguraBarra = (int) Math.max(4, larguraFaixa * 0.7);
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < n; i++) {
                int cx = (int) (mE + larguraFaixa * (i + 0.5));
                int y = py(valores[i], e[0], e[1], h);
                g.setColor(AZUL);
                g.fillRect(cx - larguraBarra / 2, y, larguraBarra, h - mB - y);
                // valor em cima da barra
                g.setColor(TEXTO);
                String sv = fmt(Math.round(valores[i] * 10) / 10.0);
                if (larguraBarra >= fm.stringWidth(sv) - 6)
                    g.drawString(sv, cx - fm.stringWidth(sv) / 2, y - 4);
                // rótulo do eixo X
                String r = rotulos[i];
                if (rotulosInclinados) {
                    AffineTransform t = g.getTransform();
                    g.translate(cx + 4, h - mB + 8);
                    g.rotate(-Math.PI / 4);
                    g.drawString(r, -fm.stringWidth(r), 0);
                    g.setTransform(t);
                } else {
                    g.drawString(r, cx - fm.stringWidth(r) / 2, h - mB + 16);
                }
            }
            if (linhaRef != null) {
                int y = py(linhaRef, e[0], e[1], h);
                g.setColor(LARANJ);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] { 8f, 5f }, 0f));
                g.drawLine(mE, y, w - mD, y);
                g.setStroke(new BasicStroke(1f));
                String s = nomeRef + " = " + fmt(Math.round(linhaRef * 100) / 100.0);
                int sx = mE + 8;
                g.setColor(Color.WHITE);
                g.fillRect(sx - 3, y - 20, fm.stringWidth(s) + 6, 15);
                g.setColor(LARANJ);
                g.drawString(s, sx, y - 8);
            }
        }
    }

    // ---------------- dispersão + reta de regressão ----------------
    public static class Dispersao extends Base {
        private double[] x = new double[0], y = new double[0];
        private double a, b, r;

        public void setDados(String titulo, String rotX, String rotY, double[] x, double[] y) {
            this.titulo = titulo; this.rotX = rotX; this.rotY = rotY;
            this.x = x; this.y = y;
            if (x.length > 1) {
                a = Estatistica.inclinacao(x, y);
                b = Estatistica.intercepto(x, y);
                r = Estatistica.correlacao(x, y);
            }
            repaint();
        }

        @Override
        protected void conteudo(Graphics2D g, int w, int h) {
            if (x.length < 2) return;
            double[] ex = escala(Estatistica.minimo(x), Estatistica.maximo(x), 7);
            double x0 = Estatistica.minimo(x), x1 = Estatistica.maximo(x); // reta só no intervalo dos dados
            double yMin = Math.min(Estatistica.minimo(y), Math.min(a * x0 + b, a * x1 + b));
            double yMax = Math.max(Estatistica.maximo(y), Math.max(a * x0 + b, a * x1 + b));
            double[] ey = eixoY(g, w, h, yMin, yMax);

            // eixo X
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            FontMetrics fm = g.getFontMetrics();
            for (double v = ex[0]; v <= ex[1] + ex[2] / 2; v += ex[2]) {
                int px = px(v, ex, w);
                g.setColor(GRADE);
                g.drawLine(px, mT, px, h - mB);
                g.setColor(TEXTO);
                String s = fmt(v);
                g.drawString(s, px - fm.stringWidth(s) / 2, h - mB + 16);
            }

            // pontos
            g.setColor(new Color(31, 94, 168, 190));
            for (int i = 0; i < x.length; i++) {
                int cx = px(x[i], ex, w), cy = py(y[i], ey[0], ey[1], h);
                g.fillOval(cx - 4, cy - 4, 9, 9);
            }

            // reta ajustada
            g.setColor(LARANJ);
            g.setStroke(new BasicStroke(2.5f));
            g.drawLine(px(x0, ex, w), py(a * x0 + b, ey[0], ey[1], h),
                       px(x1, ex, w), py(a * x1 + b, ey[0], ey[1], h));
            g.setStroke(new BasicStroke(1f));

            // caixa com a equação
            String l1 = "ŷ = " + String.format("%.4f", a).replace('.', ',') + "x "
                    + (b >= 0 ? "+ " : "− ") + String.format("%.4f", Math.abs(b)).replace('.', ',');
            String l2 = "r = " + String.format("%.4f", r).replace('.', ',')
                    + "   R² = " + String.format("%.4f", r * r).replace('.', ',');
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            fm = g.getFontMetrics();
            int bw = Math.max(fm.stringWidth(l1), fm.stringWidth(l2)) + 16;
            int bx = w - mD - bw - 8, by = mT + 8;
            g.setColor(new Color(255, 255, 255, 230));
            g.fillRect(bx, by, bw, 44);
            g.setColor(TEXTO);
            g.drawRect(bx, by, bw, 44);
            g.setColor(LARANJ);
            g.drawString(l1, bx + 8, by + 18);
            g.setColor(TEXTO);
            g.drawString(l2, bx + 8, by + 36);
        }

        private int px(double v, double[] ex, int w) {
            return (int) Math.round(mE + (v - ex[0]) / (ex[1] - ex[0]) * (w - mE - mD));
        }
    }
}

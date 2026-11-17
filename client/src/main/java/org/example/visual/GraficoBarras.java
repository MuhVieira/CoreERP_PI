package org.example.visual;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/**
 * Gráfico de barras simples, desenhado à mão (o Swing não tem gráficos prontos).
 *
 * <p>Cada grupo tem um rótulo embaixo e uma ou mais barras (séries). Valores negativos
 * não são desenhados. Barras marcadas como "previstas" ficam mais claras, com contorno tracejado.</p>
 *
 * <pre>{@code
 * new GraficoBarras(List.of("01", "02", "03"),
 *         List.of(new GraficoBarras.Serie("Lucro", Tema.ACAO_PRIMARIA, new double[]{420, 380, 610})), 0);
 * }</pre>
 */
public class GraficoBarras extends JComponent {

    /**
     * Uma série de barras.
     *
     * @param nome    nome na legenda
     * @param cor     cor das barras
     * @param valores um valor por grupo
     */
    public record Serie(String nome, Color cor, double[] valores) { }

    private final List<String> rotulos;
    private final List<Serie> series;
    private final int primeiroPrevisto;

    /**
     * Cria o gráfico.
     *
     * @param rotulos          rótulo de cada grupo (eixo de baixo)
     * @param series           as séries
     * @param primeiroPrevisto índice do primeiro grupo "previsto" (desenhado claro);
     *                         use o tamanho da lista para não ter previstos
     */
    public GraficoBarras(List<String> rotulos, List<Serie> series, int primeiroPrevisto) {
        this.rotulos = rotulos;
        this.series = series;
        this.primeiroPrevisto = primeiroPrevisto;
        setPreferredSize(new Dimension(400, 200));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_LEGENDA));
        FontMetrics fm = g2.getFontMetrics();

        double maximo = 1;
        for (Serie s : series) {
            for (double v : s.valores()) {
                maximo = Math.max(maximo, v);
            }
        }
        int legenda = series.size() > 1 ? 24 : 0;
        int base = getHeight() - fm.getHeight() - 6;
        int topo = legenda + 6;
        int altura = base - topo;

        // linhas de grade
        g2.setColor(Tema.BORDA);
        for (int i = 0; i <= 3; i++) {
            int y = base - altura * i / 3;
            g2.drawLine(0, y, getWidth(), y);
        }

        int grupos = rotulos.size();
        double larguraGrupo = (double) getWidth() / grupos;
        int larguraBarra = (int) Math.max(4, Math.min(28, (larguraGrupo * 0.7) / series.size()));
        for (int i = 0; i < grupos; i++) {
            double inicio = i * larguraGrupo + (larguraGrupo - larguraBarra * series.size()) / 2;
            for (int s = 0; s < series.size(); s++) {
                Serie serie = series.get(s);
                double v = i < serie.valores().length ? serie.valores()[i] : 0;
                if (v <= 0) {
                    continue;
                }
                int h = (int) Math.round(altura * v / maximo);
                int x = (int) inicio + s * larguraBarra;
                boolean previsto = i >= primeiroPrevisto;
                Color cor = serie.cor();
                if (previsto) {
                    g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 70));
                    g2.fillRoundRect(x + 1, base - h, larguraBarra - 2, h, 6, 6);
                    g2.setColor(cor);
                    g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{3f, 3f}, 0f));
                    g2.drawRoundRect(x + 1, base - h, larguraBarra - 3, h - 1, 6, 6);
                    g2.setStroke(new BasicStroke(1f));
                } else {
                    g2.setColor(cor);
                    g2.fillRoundRect(x + 1, base - h, larguraBarra - 2, h, 6, 6);
                }
            }
            String r = rotulos.get(i);
            g2.setColor(Tema.TEXTO_3);
            g2.drawString(r, (int) (i * larguraGrupo + (larguraGrupo - fm.stringWidth(r)) / 2), getHeight() - 4);
        }

        // legenda
        if (legenda > 0) {
            int x = 0;
            for (Serie s : series) {
                g2.setColor(s.cor());
                g2.fillRoundRect(x, 4, 10, 10, 3, 3);
                g2.setColor(Tema.TEXTO_2);
                g2.drawString(s.nome(), x + 16, 4 + fm.getAscent() - 1);
                x += 16 + fm.stringWidth(s.nome()) + 20;
            }
            if (primeiroPrevisto < grupos) {
                g2.setColor(Tema.TEXTO_3);
                g2.drawString("claro = previsto", x, 4 + fm.getAscent() - 1);
            }
        }
        g2.dispose();
    }
}

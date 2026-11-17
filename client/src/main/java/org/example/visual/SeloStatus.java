package org.example.visual;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Selo de status: fundo claro + ponto colorido + texto escuro.
 *
 * <p>Regra do design: o status <b>nunca</b> é mostrado só pela cor; o texto sempre aparece.</p>
 *
 * <pre>{@code
 * new SeloStatus("Em produção", SeloStatus.Tom.AZUL);
 * }</pre>
 */
public class SeloStatus extends JComponent {

    /** Os tons de status do design e quando usar cada um. */
    public enum Tom {
        /** Aguardando, pendente, acabando. */
        AMBAR(0xFEF3C7, 0x8A3B0A, 0xD97706, 0xFCD98A),
        /** Em produção. */
        AZUL(0xDBEAFE, 0x1E3F9E, 0x2563EB, 0xB5D0FB),
        /** Pronto. */
        ROXO(0xEDE9FE, 0x5B21B6, 0x7C3AED, 0xD4C9FC),
        /** Em rota, aguardando retirada. */
        CIANO(0xCFFAFE, 0x135A70, 0x0891B2, 0x9CEBF5),
        /** Concluído, pago, ok. */
        VERDE(0xDCFCE7, 0x166534, 0x16A34A, 0xAEEBC3),
        /** Cancelado, atrasado, bloqueado, ruptura. */
        VERMELHO(0xFEE2E2, 0x991B1B, 0xDC2626, 0xFBC2C2),
        /** Inativo. */
        CINZA(0xEEF1F5, 0x4A5868, 0x94A3B8, 0xD3DBE3);

        final Color fundo, texto, ponto, borda;

        Tom(int fundo, int texto, int ponto, int borda) {
            this.fundo = new Color(fundo);
            this.texto = new Color(texto);
            this.ponto = new Color(ponto);
            this.borda = new Color(borda);
        }
    }

    private String texto;
    private Tom tom;
    private Icone icone;

    /**
     * Cria o selo.
     *
     * @param texto o status por extenso, ex.: "Aguardando pagamento"
     * @param tom   a cor do status
     */
    public SeloStatus(String texto, Tom tom) {
        this.texto = texto;
        this.tom = tom;
        setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_LEGENDA));
    }

    /**
     * Cria uma etiqueta com ícone no lugar do ponto (ex.: "Sem lactose" com o triângulo de alerta).
     *
     * @param texto o texto da etiqueta
     * @param tom   a cor
     * @param icone o ícone que substitui o ponto
     */
    public SeloStatus(String texto, Tom tom, Icone icone) {
        this(texto, tom);
        this.icone = icone;
    }

    /**
     * Troca o status mostrado.
     *
     * @param texto o novo texto
     * @param tom   o novo tom
     */
    public void setStatus(String texto, Tom tom) {
        this.texto = texto;
        this.tom = tom;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension((icone != null ? 24 : 22) + fm.stringWidth(texto) + 10, 24);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Dimension d = getPreferredSize();
        int h = d.height;
        int y0 = (getHeight() - h) / 2;

        g2.setColor(tom.fundo);
        g2.fillRoundRect(0, y0, d.width - 1, h - 1, h, h);
        g2.setColor(tom.borda);
        g2.drawRoundRect(0, y0, d.width - 1, h - 1, h, h);

        if (icone != null) {
            icone.icone(12, tom.texto).paintIcon(this, g2, 8, y0 + (h - 12) / 2);
        } else {
            g2.setColor(tom.ponto);
            g2.fillOval(10, y0 + (h - 6) / 2, 6, 6);
        }

        g2.setColor(tom.texto);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texto, icone != null ? 24 : 22, y0 + (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}

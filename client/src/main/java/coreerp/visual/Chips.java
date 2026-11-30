package coreerp.visual;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Filtros em "pílula" do design ({@code Todos 8 · Recorrentes 4 · ...}).
 * Só um fica marcado por vez; o marcado fica azul-marinho.
 *
 * <pre>{@code
 * Chips filtros = new Chips(texto -> filtrar(texto));
 * filtros.adicionar("Todos", 8, null);
 * filtros.adicionar("Ruptura prevista", 2, SeloStatus.Tom.VERMELHO);
 * }</pre>
 */
public class Chips extends JPanel {

    private final List<Chip> chips = new ArrayList<>();
    private final Consumer<String> aoEscolher;

    /**
     * Cria o grupo de filtros.
     *
     * @param aoEscolher chamado com o texto do filtro escolhido (pode ser {@code null})
     */
    public Chips(Consumer<String> aoEscolher) {
        super(new LinhaQueQuebra(Tema.SP_2, Tema.SP_2));
        this.aoEscolher = aoEscolher;
        setOpaque(false);
    }

    /**
     * Acrescenta um filtro. O primeiro já vem marcado.
     *
     * @param texto      o nome do filtro
     * @param quantidade o número ao lado, ou {@code null}
     * @param ponto      cor do ponto à esquerda, ou {@code null} para não ter ponto
     * @return este grupo, para encadear
     */
    public Chips adicionar(String texto, Integer quantidade, SeloStatus.Tom ponto) {
        Chip chip = new Chip(texto, quantidade, ponto);
        chip.addActionListener(e -> marcar(chip));
        chips.add(chip);
        add(chip);
        if (chips.size() == 1) {
            chip.setSelected(true);
        }
        return this;
    }

    /**
     * Escolhe um filtro como se a pessoa tivesse clicado nele (ex.: o botão "Ver produtos" de um
     * alerta escolhe "Margem abaixo do mínimo").
     *
     * @param texto o texto do chip, sem a quantidade
     */
    public void escolher(String texto) {
        chips.stream().filter(c -> c.texto.equals(texto)).findFirst().ifPresent(this::marcar);
    }

    private void marcar(Chip escolhido) {
        for (Chip c : chips) {
            c.setSelected(c == escolhido);
        }
        if (aoEscolher != null) {
            aoEscolher.accept(escolhido.texto);
        }
    }

    /** Um filtro. */
    private static final class Chip extends JToggleButton {

        private final String texto;
        private final Integer quantidade;
        private final SeloStatus.Tom ponto;

        Chip(String texto, Integer quantidade, SeloStatus.Tom ponto) {
            this.texto = texto;
            this.quantidade = quantidade;
            this.ponto = ponto;
            setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        private String rotuloCompleto() {
            return quantidade == null ? texto : texto + "  " + quantidade;
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int largura = 12 + (ponto != null ? 12 : 0) + fm.stringWidth(rotuloCompleto()) + 12;
            return new Dimension(largura, 32);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            boolean marcado = isSelected();
            g2.setColor(marcado ? Tema.AZUL_MARINHO_900 : (getModel().isRollover() ? Tema.SUPERFICIE_SUAVE : Tema.SUPERFICIE));
            g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            if (!marcado) {
                g2.setColor(ponto == SeloStatus.Tom.VERMELHO ? new Color(0xFBC2C2) : Tema.BORDA_FORTE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            }
            int x = 12;
            if (ponto != null) {
                g2.setColor(marcado ? Color.WHITE : ponto.ponto);
                g2.fillOval(x, h / 2 - 3, 6, 6);
                x += 12;
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int base = (h - fm.getHeight()) / 2 + fm.getAscent();
            Color corTexto = marcado ? Color.WHITE : (ponto == SeloStatus.Tom.VERMELHO ? Tema.ACAO_PERIGO : Tema.TEXTO_1);
            g2.setColor(corTexto);
            g2.drawString(texto, x, base);
            if (quantidade != null) {
                int xq = x + fm.stringWidth(texto + "  ");
                g2.setColor(marcado ? new Color(255, 255, 255, 190) : Tema.TEXTO_3);
                g2.drawString(String.valueOf(quantidade), xq, base);
            }
            g2.dispose();
        }
    }
}

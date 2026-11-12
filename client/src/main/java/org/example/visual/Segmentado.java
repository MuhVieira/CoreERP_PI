package org.example.visual;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Controle segmentado do design ({@code [Hoje | Amanhã]}, {@code [Todos | Insumos | Embalagens]}):
 * uma caixa cinza com as opções, a escolhida em branco.
 */
public class Segmentado extends JPanel {

    private final List<Opcao> opcoes = new ArrayList<>();
    private final Consumer<String> aoEscolher;

    /**
     * Cria o controle.
     *
     * @param aoEscolher chamado com o texto da opção escolhida (pode ser {@code null})
     * @param textos     as opções, a primeira já vem escolhida
     */
    public Segmentado(Consumer<String> aoEscolher, String... textos) {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        this.aoEscolher = aoEscolher;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
        for (String t : textos) {
            Opcao o = new Opcao(t);
            o.addActionListener(e -> escolher(o));
            opcoes.add(o);
            add(o);
        }
        if (!opcoes.isEmpty()) {
            opcoes.get(0).setSelected(true);
        }
    }

    /**
     * Marca uma opção sem avisar o {@code aoEscolher} (para mostrar o valor que já está salvo).
     *
     * @param texto o texto da opção
     */
    public void selecionar(String texto) {
        for (Opcao o : opcoes) {
            o.setSelected(o.getText().equals(texto));
        }
        repaint();
    }

    private void escolher(Opcao escolhida) {
        for (Opcao o : opcoes) {
            o.setSelected(o == escolhida);
        }
        repaint();
        if (aoEscolher != null) {
            aoEscolher.accept(escolhida.getText());
        }
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.SUPERFICIE_SUAVE);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), Tema.RAIO_MEDIO * 2, Tema.RAIO_MEDIO * 2);
        g2.dispose();
    }

    /** Uma opção do controle. */
    private static final class Opcao extends JToggleButton {

        Opcao(String texto) {
            super(texto);
            setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 28, 30);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(new Color(11, 37, 69, 20));
                g2.fillRoundRect(0, 1, getWidth(), getHeight() - 1, 12, 12);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 1, 12, 12);
            }
            g2.setFont(isSelected() ? Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_PEQUENO) : getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(isSelected() ? Tema.AZUL_MARINHO_900 : Tema.TEXTO_2);
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}

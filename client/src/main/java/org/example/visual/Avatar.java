package org.example.visual;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Círculo com a inicial de uma pessoa (lista de clientes, novo pedido).
 */
public class Avatar extends JComponent {

    private final String inicial;
    private final int tamanho;
    private final Color fundo;
    private final Color texto;

    /**
     * Avatar azul-claro, como na lista de clientes.
     *
     * @param nome    o nome da pessoa (usa a primeira letra)
     * @param tamanho o diâmetro em pixels
     */
    public Avatar(String nome, int tamanho) {
        this(nome, tamanho, Tema.AZUL_50, Tema.AZUL_700);
    }

    /**
     * Avatar com cores escolhidas.
     *
     * @param nome    o nome da pessoa
     * @param tamanho o diâmetro em pixels
     * @param fundo   cor do círculo
     * @param texto   cor da letra
     */
    public Avatar(String nome, int tamanho, Color fundo, Color texto) {
        this.inicial = nome == null || nome.isBlank() ? "?" : nome.substring(0, 1).toUpperCase();
        this.tamanho = tamanho;
        this.fundo = fundo;
        this.texto = texto;
        setPreferredSize(new Dimension(tamanho, tamanho));
        setMinimumSize(getPreferredSize());
        setMaximumSize(getPreferredSize());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int x = (getWidth() - tamanho) / 2, y = (getHeight() - tamanho) / 2;
        g2.setColor(fundo);
        g2.fillOval(x, y, tamanho, tamanho);
        g2.setColor(texto);
        g2.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, tamanho * 0.4f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(inicial, x + (tamanho - fm.stringWidth(inicial)) / 2, y + (tamanho - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}

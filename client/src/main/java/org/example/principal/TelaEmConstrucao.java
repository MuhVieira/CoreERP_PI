package org.example.principal;

import org.example.visual.Tema;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Tela provisória para os módulos que ainda não foram feitos.
 *
 * <p>Igual à área de conteúdo do protótipo: fundo listrado com borda tracejada e uma
 * etiqueta dizendo que a tela ainda está em construção.</p>
 */
public class TelaEmConstrucao extends JPanel implements Tela {

    private final Modulo modulo;

    /**
     * Cria a tela provisória.
     *
     * @param modulo o módulo que ainda não tem tela
     */
    public TelaEmConstrucao(Modulo modulo) {
        super(new GridBagLayout());
        this.modulo = modulo;
        setOpaque(false);

        JLabel etiqueta = new JLabel("conteúdo de " + modulo.getRotulo() + "  ·  em construção");
        etiqueta.setFont(Tema.fonteMono(Tema.FS_LEGENDA));
        etiqueta.setForeground(Tema.TEXTO_3);
        etiqueta.setOpaque(true);
        etiqueta.setBackground(Tema.SUPERFICIE);
        etiqueta.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(etiqueta);
    }

    @Override
    public void acaoPrincipal() {
        JOptionPane.showMessageDialog(this,
                "A tela de " + modulo.getRotulo() + " ainda está em construção.",
                modulo.getAcaoPrincipal(), JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D forma = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1,
                Tema.RAIO_GRANDE * 2, Tema.RAIO_GRANDE * 2);

        // Listras diagonais (repeating-linear-gradient do protótipo)
        g2.setClip(forma);
        g2.setColor(Tema.SUPERFICIE);
        g2.fill(forma);
        g2.setColor(new Color(0xF4F7F9));
        g2.setStroke(new BasicStroke(10));
        for (int x = -getHeight(); x < getWidth() + getHeight(); x += 28) {
            g2.drawLine(x, getHeight(), x + getHeight(), 0);
        }
        g2.setClip(null);

        // Borda tracejada
        g2.setColor(Tema.BORDA_FORTE);
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 4f}, 0f));
        g2.draw(forma);
        g2.dispose();
    }
}

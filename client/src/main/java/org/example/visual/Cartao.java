package org.example.visual;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * Card do design: fundo branco, borda de 1px e cantos de 12px, sem sombra.
 *
 * <p>Use para agrupar o conteúdo de uma tela (uma tabela, um formulário, um resumo).</p>
 */
public class Cartao extends JPanel {

    /** Cria um card com {@link BorderLayout} e espaçamento interno de 20px. */
    public Cartao() {
        this(new BorderLayout());
    }

    /**
     * Cria um card com o layout indicado e espaçamento interno de 20px.
     *
     * @param layout como os componentes de dentro serão posicionados
     */
    public Cartao(LayoutManager layout) {
        super(layout);
        setOpaque(false); // o fundo arredondado é pintado no paintComponent
        setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, Tema.SP_5, Tema.SP_5, Tema.SP_5));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int raio = Tema.RAIO_GRANDE * 2;
        g2.setColor(Tema.SUPERFICIE);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, raio, raio);
        g2.setColor(Tema.BORDA);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, raio, raio);
        g2.dispose();
    }
}

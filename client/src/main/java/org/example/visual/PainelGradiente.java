package org.example.visual;

import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.LayoutManager;
import java.awt.geom.Point2D;

/**
 * Painel pintado com o gradiente da marca ({@code --gradient-brand}).
 *
 * <p>Usado só na sidebar e em destaques, como manda o design. O cálculo do ângulo
 * segue a mesma regra do CSS, então o gradiente fica igual ao do protótipo.</p>
 */
public class PainelGradiente extends JPanel {

    /**
     * Cria o painel com o gerenciador de layout indicado.
     *
     * @param layout como os componentes de dentro serão posicionados
     */
    public PainelGradiente(LayoutManager layout) {
        super(layout);
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        int w = getWidth();
        int h = getHeight();

        // No CSS, 0° aponta para cima e o ângulo gira no sentido horário.
        double rad = Math.toRadians(Tema.GRADIENTE_MARCA_ANGULO);
        double dx = Math.sin(rad);
        double dy = -Math.cos(rad);
        // Comprimento da linha do gradiente, pela fórmula do CSS
        double comprimento = Math.abs(w * dx) + Math.abs(h * dy);
        double cx = w / 2.0;
        double cy = h / 2.0;
        Point2D inicio = new Point2D.Double(cx - dx * comprimento / 2, cy - dy * comprimento / 2);
        Point2D fim = new Point2D.Double(cx + dx * comprimento / 2, cy + dy * comprimento / 2);

        g2.setPaint(new LinearGradientPaint(inicio, fim,
                Tema.GRADIENTE_MARCA_POSICOES, Tema.GRADIENTE_MARCA_CORES));
        g2.fillRect(0, 0, w, h);
        g2.dispose();
    }
}

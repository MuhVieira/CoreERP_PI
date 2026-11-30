package coreerp.visual;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

/**
 * Um {@link FlowLayout} que informa a altura certa quando os itens quebram de linha.
 *
 * <p>O {@code FlowLayout} comum já quebra os itens, mas pede a altura de uma linha só: o que vai
 * para a segunda linha fica escondido. Este calcula a altura com a largura que o painel tem de
 * verdade, então os filtros de status aparecem todos mesmo numa janela estreita. O espaço
 * vertical fica só entre as linhas, sem margem em cima e embaixo.</p>
 */
public class LinhaQueQuebra extends FlowLayout {

    /**
     * Itens alinhados à esquerda.
     *
     * @param espacoHorizontal espaço entre os itens, em pixels
     * @param espacoVertical   espaço entre as linhas, em pixels
     */
    public LinhaQueQuebra(int espacoHorizontal, int espacoVertical) {
        super(FlowLayout.LEFT, espacoHorizontal, espacoVertical);
    }

    @Override
    public Dimension preferredLayoutSize(Container alvo) {
        return tamanho(alvo, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container alvo) {
        Dimension minimo = tamanho(alvo, false);
        minimo.width -= getHgap() + 1;
        return minimo;
    }

    private Dimension tamanho(Container alvo, boolean preferido) {
        synchronized (alvo.getTreeLock()) {
            int larguraDisponivel = larguraDoPai(alvo);
            Insets margens = alvo.getInsets();
            int limite = larguraDisponivel - margens.left - margens.right - 2 * getHgap();

            Dimension total = new Dimension(0, 0);
            int larguraDaLinha = 0;
            int alturaDaLinha = 0;
            for (Component c : alvo.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                Dimension d = preferido ? c.getPreferredSize() : c.getMinimumSize();
                if (larguraDaLinha > 0 && larguraDaLinha + getHgap() + d.width > limite) {
                    juntarLinha(total, larguraDaLinha, alturaDaLinha);
                    larguraDaLinha = 0;
                    alturaDaLinha = 0;
                }
                larguraDaLinha += (larguraDaLinha > 0 ? getHgap() : 0) + d.width;
                alturaDaLinha = Math.max(alturaDaLinha, d.height);
            }
            juntarLinha(total, larguraDaLinha, alturaDaLinha);
            total.width += margens.left + margens.right;
            total.height += margens.top + margens.bottom;
            return total;
        }
    }

    /**
     * Posiciona os itens e, se a largura que o painel recebeu pede outra altura (mais ou menos
     * linhas do que a calculada antes), pede um novo layout para a tela abrir espaço para elas.
     *
     * @param alvo o painel
     */
    @Override
    public void layoutContainer(Container alvo) {
        super.layoutContainer(alvo);
        int alturaCerta;
        synchronized (alvo.getTreeLock()) {
            for (Component c : alvo.getComponents()) {
                c.setLocation(c.getX(), c.getY() - getVgap());
            }
            alturaCerta = tamanho(alvo, true).height;
        }
        if (alvo.getWidth() > 0 && alturaCerta != alvo.getHeight() && alvo instanceof JComponent j) {
            SwingUtilities.invokeLater(j::revalidate);
        }
    }

    private static int larguraDoPai(Container alvo) {
        Container c = alvo;
        while (c.getSize().width == 0 && c.getParent() != null) {
            c = c.getParent();
        }
        int largura = c.getSize().width;
        return largura == 0 ? Integer.MAX_VALUE : largura;
    }

    private void juntarLinha(Dimension total, int larguraDaLinha, int alturaDaLinha) {
        total.width = Math.max(total.width, larguraDaLinha);
        if (total.height > 0) {
            total.height += getVgap();
        }
        total.height += alturaDaLinha;
    }
}

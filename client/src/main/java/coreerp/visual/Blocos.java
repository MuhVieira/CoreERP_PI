package coreerp.visual;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;

/**
 * Atalhos para montar as telas sem repetir código de layout.
 *
 * <pre>{@code
 * JPanel pagina = Blocos.coluna(Tema.SP_5,
 *         new Alerta(...),
 *         Blocos.grade(4, Tema.SP_4, card1, card2, card3, card4),
 *         tabela.emCartao(filtros, null));
 * }</pre>
 */
public final class Blocos {

    private Blocos() {
    }

    /**
     * Empilha os itens de cima para baixo, com um espaço entre eles.
     *
     * @param espaco espaço em pixels entre os itens
     * @param itens  os componentes
     * @return o painel transparente
     */
    public static JPanel coluna(int espaco, JComponent... itens) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < itens.length; i++) {
            if (i > 0) {
                p.add(Box.createVerticalStrut(espaco));
            }
            itens[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(itens[i]);
        }
        return p;
    }

    /**
     * Coloca os itens lado a lado, alinhados à esquerda. Se não couberem na largura, os últimos
     * descem para a linha de baixo, em vez de ficarem escondidos.
     *
     * @param espaco espaço em pixels entre os itens
     * @param itens  os componentes
     * @return o painel transparente
     */
    public static JPanel linha(int espaco, JComponent... itens) {
        JPanel p = new JPanel(new LinhaQueQuebra(0, Tema.SP_2)) {
            @Override
            public Dimension getMaximumSize() { // dentro de uma coluna, não estica na altura
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        for (int i = 0; i < itens.length; i++) {
            if (i > 0) {
                p.add(Box.createHorizontalStrut(espaco));
            }
            p.add(itens[i]);
        }
        return p;
    }

    /**
     * Divide a largura em partes iguais (ex.: 4 cards de indicador lado a lado).
     *
     * @param colunas quantas colunas
     * @param espaco  espaço entre as colunas
     * @param itens   os componentes
     * @return o painel transparente
     */
    public static JPanel grade(int colunas, int espaco, JComponent... itens) {
        JPanel p = new JPanel(new GridLayout(0, colunas, espaco, espaco)) {
            @Override
            public Dimension getMaximumSize() { // estica na largura, mas não na altura
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        for (JComponent c : itens) {
            p.add(c);
        }
        return p;
    }

    /**
     * Um à esquerda (que estica) e outro à direita (do tamanho dele).
     *
     * @param esquerda o componente que ocupa o espaço que sobra
     * @param direita  o componente encostado à direita
     * @return o painel transparente
     */
    public static JPanel esquerdaDireita(JComponent esquerda, JComponent direita) {
        JPanel p = new JPanel(new BorderLayout(Tema.SP_4, 0));
        p.setOpaque(false);
        if (esquerda != null) {
            p.add(esquerda, BorderLayout.CENTER);
        }
        if (direita != null) {
            p.add(direita, BorderLayout.EAST);
        }
        return p;
    }

    /**
     * Deixa uma página comprida rolar na vertical (ex.: o Dashboard).
     *
     * @param conteudo a página
     * @return o painel com barra de rolagem
     */
    public static JScrollPane rolavel(JComponent conteudo) {
        JPanel topo = new PainelQueAcompanhaLargura();
        topo.setOpaque(false);
        topo.add(conteudo, BorderLayout.NORTH); // não estica o conteúdo na altura
        return rolagem(topo);
    }

    /**
     * Página que ocupa a altura toda quando há espaço e rola quando a janela é baixa (ex.: o
     * Financeiro, com indicadores em cima e a tabela embaixo). Numa janela baixa, a tabela fica
     * com a altura que ela pede, em vez de sumir.
     *
     * @param conteudo a página, que estica na altura quando sobra espaço
     * @return o painel com barra de rolagem
     */
    public static JScrollPane rolavelQueEstica(JComponent conteudo) {
        JPanel topo = new PainelQueAcompanhaLargura();
        topo.setOpaque(false);
        topo.add(conteudo, BorderLayout.CENTER);
        return rolagem(topo);
    }

    private static JScrollPane rolagem(JPanel topo) {
        JScrollPane s = new JScrollPane(topo);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    /**
     * Texto com fonte e cor do design.
     *
     * @param texto   o texto
     * @param peso    o peso da fonte
     * @param tamanho o tamanho em pixels
     * @param cor     a cor
     * @return o rótulo
     */
    public static JLabel texto(String texto, Tema.Peso peso, float tamanho, Color cor) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.fonte(peso, tamanho));
        l.setForeground(cor);
        return l;
    }

    /**
     * Título de card ("Pedidos", "Itens", "Pagamentos").
     *
     * @param texto o título
     * @return o rótulo
     */
    public static JLabel tituloCartao(String texto) {
        return texto(texto, Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1);
    }

    /**
     * Rótulo de seção em caixa alta ("CLIENTES RECENTES", "EXEMPLO DO EFEITO").
     *
     * @param texto o rótulo
     * @return o rótulo
     */
    public static JLabel rotuloSecao(String texto) {
        return texto(texto.toUpperCase(), Tema.Peso.SEMINEGRITO, Tema.FS_ROTULO_GRUPO + 0.5f, Tema.TEXTO_3);
    }

    /**
     * Texto que quebra linha sozinho dentro de uma largura.
     *
     * @param texto   o texto
     * @param largura a largura máxima em pixels
     * @param cor     a cor
     * @return o rótulo
     */
    public static JLabel paragrafo(String texto, int largura, Color cor) {
        JLabel l = new JLabel("<html><div style='width:" + largura + "px'>" + texto + "</div></html>");
        l.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_PEQUENO));
        l.setForeground(cor);
        return l;
    }

    /**
     * Texto azul clicável ("Ver histórico de pedidos", "Voltar para pedidos").
     *
     * @param texto o texto do link
     * @param icone ícone ao lado (à esquerda), ou {@code null}
     * @param acao  o que fazer no clique
     * @return o rótulo clicável
     */
    public static JLabel link(String texto, Icone icone, Runnable acao) {
        JLabel l = texto(texto, Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.LINK);
        if (icone != null) {
            l.setIcon(icone.icone(16, Tema.LINK));
            l.setIconTextGap(6);
        }
        l.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        l.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                acao.run();
            }

            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                l.setForeground(Tema.AZUL_MARINHO_900);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                l.setForeground(Tema.LINK);
            }
        });
        return l;
    }

    /**
     * Linha divisória de 1px.
     *
     * @return o separador
     */
    public static JComponent divisoria() {
        JPanel p = new JPanel();
        p.setBackground(Tema.BORDA);
        p.setPreferredSize(new Dimension(1, 1));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return p;
    }

    /**
     * Linha "rótulo ........ valor" (resumos de pedido e de pagamentos).
     *
     * @param rotulo o nome, ex.: "Subtotal"
     * @param valor  o valor formatado, ex.: "R$ 468,00"
     * @param forte  {@code true} para destacar (ex.: "Total")
     * @return o painel da linha
     */
    public static JPanel linhaValor(String rotulo, String valor, boolean forte) {
        JLabel r = texto(rotulo, forte ? Tema.Peso.SEMINEGRITO : Tema.Peso.REGULAR, Tema.FS_CORPO,
                forte ? Tema.TEXTO_1 : Tema.TEXTO_2);
        JLabel v = texto(valor, forte ? Tema.Peso.SEMINEGRITO : Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1);
        JPanel p = esquerdaDireita(r, v);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return p;
    }

    /**
     * Painel que, dentro de uma barra de rolagem, ocupa sempre a largura visível
     * (só rola na vertical). Sem isso, o conteúdo largo seria cortado à direita.
     */
    private static final class PainelQueAcompanhaLargura extends JPanel implements Scrollable {

        PainelQueAcompanhaLargura() {
            super(new BorderLayout());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visivel, int orientacao, int direcao) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visivel, int orientacao, int direcao) {
            return visivel.height - 32;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}

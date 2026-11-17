package org.example.visual;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;

/**
 * Cabeçalho de página do design: breadcrumb, título, subtítulo e a ação principal à direita.
 *
 * <pre>
 *  Operação › Pedidos
 *  Pedidos                                   [ Novo pedido ]
 *  Encomendas de hoje e dos próximos dias
 * </pre>
 */
public class CabecalhoPagina extends JPanel {

    private final JLabel caminho = new JLabel();
    private final JLabel titulo = new JLabel();
    private final JLabel subtitulo = new JLabel();
    private final JPanel areaAcao = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));

    /** Cria o cabeçalho vazio; preencha com {@link #mostrar}. */
    public CabecalhoPagina() {
        super(new BorderLayout(Tema.SP_6, 0));
        setBackground(Tema.SUPERFICIE);
        // Espaçamento do design (28 40 24 40) e borda inferior de 1px
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.BORDA),
                BorderFactory.createEmptyBorder(28, Tema.SP_10, Tema.SP_6, Tema.SP_10)));

        caminho.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_PEQUENO));
        caminho.setForeground(Tema.TEXTO_3);
        titulo.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_TITULO_PAGINA));
        titulo.setForeground(Tema.TEXTO_1);
        subtitulo.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_CORPO));
        subtitulo.setForeground(Tema.TEXTO_2);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        for (JLabel l : new JLabel[]{caminho, titulo, subtitulo}) {
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        textos.add(caminho);
        textos.add(Box.createVerticalStrut(10));
        textos.add(titulo);
        textos.add(Box.createVerticalStrut(Tema.SP_1));
        textos.add(subtitulo);

        areaAcao.setOpaque(false);
        JPanel alinharEmBaixo = new JPanel(new BorderLayout());
        alinharEmBaixo.setOpaque(false);
        alinharEmBaixo.add(areaAcao, BorderLayout.SOUTH);

        add(textos, BorderLayout.CENTER);
        add(alinharEmBaixo, BorderLayout.EAST);
    }

    /**
     * Mostra os textos da página atual.
     *
     * @param grupo     grupo do menu, ex.: "Operação"
     * @param pagina    nome da página, ex.: "Pedidos"
     * @param descricao frase curta abaixo do título
     * @param acao      botão da ação principal, ou {@code null} se a página não tiver
     */
    public void mostrar(String grupo, String pagina, String descricao, JButton acao) {
        mostrar(grupo + "  ›  " + pagina, pagina, descricao, acao);
    }

    /**
     * Mostra os textos da página atual, com caminho e título livres
     * (ex.: caminho "Operação › Pedidos › Novo pedido" e título "Novo pedido").
     *
     * @param caminhoCompleto o breadcrumb já montado
     * @param textoTitulo     o título grande
     * @param descricao       frase curta abaixo do título
     * @param direita         o que vai à direita (um botão, os passos...), ou {@code null}
     */
    public void mostrar(String caminhoCompleto, String textoTitulo, String descricao, JComponent direita) {
        caminho.setText(caminhoCompleto);
        titulo.setText(textoTitulo);
        subtitulo.setText(descricao);
        areaAcao.removeAll();
        if (direita != null) {
            areaAcao.add(direita);
        }
        revalidate();
        repaint();
    }
}

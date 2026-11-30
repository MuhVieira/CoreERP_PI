package coreerp.visual;

import javax.swing.JLabel;
import javax.swing.JTextField;
import java.awt.Dimension;

/**
 * Atalhos para criar campos de formulário no padrão do design.
 */
public final class Campos {

    private static final int TAMANHO_DA_BUSCA = 80;

    private Campos() {
    }

    /**
     * Deixa um campo de texto (ou de senha) com a altura e o visual do design.
     *
     * @param campo       o campo ({@code JTextField} ou {@code JPasswordField})
     * @param placeholder texto cinza que aparece com o campo vazio (só com a FlatLaf)
     * @param <T>         o tipo do campo
     * @return o mesmo campo, para encadear
     */
    public static <T extends JTextField> T estilizar(T campo, String placeholder) {
        campo.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_CORPO));
        campo.setForeground(Tema.TEXTO_1);
        campo.putClientProperty("JTextField.placeholderText", placeholder);
        campo.putClientProperty("JComponent.minimumHeight", Tema.ALTURA_CONTROLE);
        campo.setPreferredSize(new Dimension(campo.getPreferredSize().width, Tema.ALTURA_CONTROLE));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.ALTURA_CONTROLE));
        return campo;
    }

    /**
     * Campo de busca com a lupa à esquerda.
     *
     * @param placeholder o texto cinza, ex.: "Buscar produto"
     * @param largura     largura em pixels
     * @return o campo pronto
     */
    public static JTextField busca(String placeholder, int largura) {
        JTextField campo = Digitacao.limitar(estilizar(new JTextField(), placeholder), TAMANHO_DA_BUSCA);
        campo.putClientProperty("JTextField.leadingIcon", Icone.SEARCH.icone(16, Tema.TEXTO_3));
        campo.putClientProperty("JTextField.showClearButton", true);
        campo.setPreferredSize(new Dimension(largura, Tema.ALTURA_CONTROLE));
        campo.setMaximumSize(new Dimension(largura, Tema.ALTURA_CONTROLE));
        return campo;
    }

    /**
     * Rótulo que fica acima de um campo ("Usuário", "Senha").
     *
     * @param texto o nome do campo
     * @return o rótulo pronto
     */
    public static JLabel rotulo(String texto) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
        rotulo.setForeground(Tema.TEXTO_1);
        return rotulo;
    }
}

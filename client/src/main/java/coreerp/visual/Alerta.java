package coreerp.visual;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;

/**
 * Faixa de pendência que fica no topo das telas ("Pendência visível", princípio 3 do design).
 *
 * <pre>{@code
 * new Alerta(Alerta.Tipo.ATENCAO, "2 produtos estão com margem abaixo de 55%.", null, "Ver produtos");
 * }</pre>
 */
public class Alerta extends JPanel {

    /** O tom do alerta. */
    public enum Tipo {
        /** Âmbar: algo precisa de atenção logo. */
        ATENCAO(0xFEF3C7, 0xFCD98A, 0x8A3B0A, 0xD97706),
        /** Vermelho: algo está bloqueado ou vai faltar. */
        PERIGO(0xFEE2E2, 0xFBC2C2, 0x991B1B, 0xDC2626),
        /** Azul: informação. */
        INFORMACAO(0xEAF4FB, 0xB5D0FB, 0x1E3F9E, 0x0369A1);

        final Color fundo, borda, texto, icone;

        Tipo(int fundo, int borda, int texto, int icone) {
            this.fundo = new Color(fundo);
            this.borda = new Color(borda);
            this.texto = new Color(texto);
            this.icone = new Color(icone);
        }
    }

    private final Tipo tipo;
    private JButton botao;

    /**
     * Cria o alerta.
     *
     * @param tipo      o tom (atenção, perigo, informação)
     * @param titulo    a frase principal, ex.: "2 itens com ruptura prevista nos próximos 7 dias"
     * @param detalhe   uma segunda linha menor, ou {@code null}
     * @param textoAcao texto do botão à direita, ou {@code null} para não ter botão
     */
    public Alerta(Tipo tipo, String titulo, String detalhe, String textoAcao) {
        super(new BorderLayout(Tema.SP_4, 0));
        this.tipo = tipo;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        Icone simbolo = tipo == Tipo.INFORMACAO ? Icone.INFO : Icone.TRIANGLE_ALERT;
        JPanel areaIcone = new JPanel(new GridBagLayout());
        areaIcone.setOpaque(false);
        areaIcone.add(simbolo.rotulo(20, tipo.icone));

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(Box.createVerticalGlue());
        JLabel l1 = new JLabel(titulo);
        l1.setFont(Tema.fonte(detalhe != null ? Tema.Peso.SEMINEGRITO : Tema.Peso.MEDIO, Tema.FS_CORPO));
        l1.setForeground(tipo.texto);
        textos.add(l1);
        if (detalhe != null) {
            JLabel l2 = new JLabel(detalhe);
            l2.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_PEQUENO));
            l2.setForeground(tipo.texto);
            textos.add(Box.createVerticalStrut(2));
            textos.add(l2);
        }
        textos.add(Box.createVerticalGlue());

        add(areaIcone, BorderLayout.WEST);
        add(textos, BorderLayout.CENTER);

        if (textoAcao != null) {
            botao = new Botao(textoAcao, Botao.Estilo.SECUNDARIO).pequeno();
            botao.setForeground(tipo.texto);
            JPanel centralizar = new JPanel(new GridBagLayout()); // centraliza o botão na altura
            centralizar.setOpaque(false);
            centralizar.add(botao);
            add(centralizar, BorderLayout.EAST);
        }
    }

    /**
     * Aviso azul de que a tela mostra dados de exemplo, e não os da loja. Vai no topo das telas
     * que ainda não buscam no servidor, para ninguém confundir os números com os de verdade.
     *
     * @param ondeEstaoOsReais uma linha curta dizendo onde ficam os dados de verdade, ex.: "Os
     *                         clientes da loja aparecem em cada pedido."
     * @return o aviso pronto
     */
    public static Alerta dadosDeExemplo(String ondeEstaoOsReais) {
        return new Alerta(Tipo.INFORMACAO, "Dados de exemplo: esta tela ainda não usa o servidor", ondeEstaoOsReais, null);
    }

    /**
     * O botão de ação do alerta, para ligar o que ele faz.
     *
     * @return o botão, ou {@code null} se o alerta não tiver botão
     */
    public JButton getBotao() {
        return botao;
    }

    @Override
    public java.awt.Dimension getMaximumSize() {
        return new java.awt.Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int r = Tema.RAIO_GRANDE * 2;
        g2.setColor(tipo.fundo);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, r, r);
        g2.setColor(tipo.borda);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, r, r);
        g2.dispose();
    }
}

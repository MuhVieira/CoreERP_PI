package coreerp.visual;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Card de indicador do design: rótulo com ícone, valor grande e uma linha de apoio.
 *
 * <pre>
 *  ↗ A pagar até 31/10
 *  R$ 5.766,20
 *  10 contas pendentes
 * </pre>
 */
public class CartaoIndicador extends Cartao {

    private static final float TAMANHO_DO_VALOR = 24f;
    private static final float MENOR_TAMANHO_DO_VALOR = 15f;

    private final JLabel valor = new JLabel();
    private final JLabel apoio = new JLabel();
    private Color corBorda = Tema.BORDA;

    /**
     * Cria o indicador.
     *
     * @param icone     ícone ao lado do rótulo
     * @param rotulo    o que o número mede, ex.: "Faturamento"
     * @param textoValor o número já formatado, ex.: "R$ 11.010,00"
     * @param textoApoio linha menor embaixo, ex.: "vs. R$ 9.840,00 no mês passado"
     */
    public CartaoIndicador(Icone icone, String rotulo, String textoValor, String textoApoio) {
        super(null);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titulo = new JLabel(rotulo);
        titulo.setIcon(icone.icone(14, Tema.TEXTO_2));
        titulo.setIconTextGap(6);
        titulo.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
        titulo.setForeground(Tema.TEXTO_2);

        valor.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, TAMANHO_DO_VALOR));
        valor.setForeground(Tema.TEXTO_1);
        apoio.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_LEGENDA));
        apoio.setForeground(Tema.TEXTO_3);

        for (JLabel l : new JLabel[]{titulo, valor, apoio}) {
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        add(titulo);
        add(Box.createVerticalStrut(6));
        add(valor);
        add(Box.createVerticalStrut(6));
        add(apoio);
        mostrar(textoValor, textoApoio);
    }

    /**
     * Atualiza o número (ex.: quando o período muda).
     *
     * @param textoValor o número formatado
     * @param textoApoio a linha de apoio
     */
    public void mostrar(String textoValor, String textoApoio) {
        valor.setText(textoValor);
        apoio.setText(textoApoio);
    }

    /**
     * Pinta o valor de uma cor (ex.: verde para "a receber", vermelho para "atrasados").
     *
     * @param cor  a cor do número
     * @param borda a cor da borda do card, ou {@code null} para manter a padrão
     * @return este card, para encadear
     */
    public CartaoIndicador destacar(Color cor, Color borda) {
        valor.setForeground(cor);
        if (borda != null) {
            corBorda = borda;
        }
        return this;
    }

    /**
     * Antes de posicionar, diminui a fonte do valor até ele caber inteiro na largura do cartão:
     * um valor em reais nunca aparece cortado com reticências.
     */
    @Override
    public void doLayout() {
        int livre = getWidth() - getInsets().left - getInsets().right;
        float tamanho = TAMANHO_DO_VALOR;
        Font fonte = Tema.fonte(Tema.Peso.SEMINEGRITO, tamanho);
        while (livre > 0 && tamanho > MENOR_TAMANHO_DO_VALOR
                && valor.getFontMetrics(fonte).stringWidth(valor.getText()) > livre) {
            tamanho -= 1f;
            fonte = Tema.fonte(Tema.Peso.SEMINEGRITO, tamanho);
        }
        if (!fonte.equals(valor.getFont())) {
            valor.setFont(fonte);
        }
        super.doLayout();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int r = Tema.RAIO_GRANDE * 2;
        g2.setColor(Tema.SUPERFICIE);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, r, r);
        g2.setColor(corBorda);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, r, r);
        g2.dispose();
    }
}

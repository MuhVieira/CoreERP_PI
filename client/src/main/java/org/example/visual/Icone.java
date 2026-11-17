package org.example.visual;

import javax.swing.Icon;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.InputStream;

/**
 * Os ícones Lucide do protótipo, desenhados a partir da fonte {@code lucide.ttf}.
 *
 * <p>Cada ícone é um caractere da fonte. Para usar:</p>
 *
 * <pre>{@code
 * botao.setIcon(Icone.PLUS.icone(16));                  // cor do texto do componente
 * JLabel alerta = Icone.TRIANGLE_ALERT.rotulo(20, Tema.ACAO_PERIGO);
 * }</pre>
 *
 * <p>Os nomes são os mesmos do design ({@code icon-shopping-bag} vira {@link #SHOPPING_BAG}).
 * Para um ícone novo, procure o código em {@code codepoints.json} do pacote
 * {@code lucide-static} e acrescente uma linha aqui. Licença: ISC (arquivo
 * {@code fontes/LICENCA-LUCIDE.txt}).</p>
 */
public enum Icone {

    LAYOUT_DASHBOARD(0xE1C1),
    SHOPPING_BAG(0xE15B),
    CHEF_HAT(0xE2AC),
    CAKE_SLICE(0xE4B9),
    PACKAGE(0xE129),
    USERS(0xE1A4),
    TRUCK(0xE194),
    WALLET(0xE204),
    SETTINGS(0xE154),
    LOG_OUT(0xE10E),
    PLUS(0xE13D),
    CHEVRON_RIGHT(0xE06F),
    CHEVRON_LEFT(0xE06E),
    CHEVRON_DOWN(0xE06D),
    ARROW_RIGHT(0xE049),
    ARROW_LEFT(0xE048),
    TRIANGLE_ALERT(0xE193),
    LOCK(0xE10B),
    SEARCH(0xE151),
    CALENDAR(0xE063),
    CLOCK(0xE087),
    BAN(0xE051),
    CIRCLE_ALERT(0xE077),
    CHECK(0xE06C),
    USER_PLUS(0xE1A2),
    PACKAGE_PLUS(0xE268),
    ALARM_CLOCK(0xE03A),
    PHONE(0xE133),
    PENCIL(0xE1F9),
    BUILDING_2(0xE290),
    STORE(0xE3E4),
    PRINTER(0xE141),
    X(0xE1B2),
    MINUS(0xE11C),
    ARROW_UP_RIGHT(0xE04D),
    ARROW_DOWN_LEFT(0xE043),
    CIRCLE_CHECK(0xE226),
    BANKNOTE(0xE052),
    CREDIT_CARD(0xE0AA),
    QR_CODE(0xE1DF),
    PERCENT(0xE132),
    INFO(0xE0F9),
    MAP_PIN(0xE111),
    BIKE(0xE1D2),
    TAG(0xE17F),
    PAPERCLIP(0xE12D),
    SHIELD(0xE158),
    HISTORY(0xE1F5),
    USER(0xE19F),
    HAND_COINS(0xE5B8),
    SCALE(0xE212),
    PLAY(0xE13C),
    UNDO_2(0xE2A1),
    MESSAGE_SQUARE_TEXT(0xE575),
    REPEAT(0xE146),
    CLIPBOARD_LIST(0xE086),
    SPARKLES(0xE412),
    CHART_COLUMN(0xE2A3),
    TRENDING_UP(0xE191),
    LIGHTBULB(0xE1C2),
    ARROW_LEFT_RIGHT(0xE24A),
    FILE_TEXT(0xE0CC),
    CIRCLE_DOLLAR_SIGN(0xE47D),
    PARTY_POPPER(0xE343),
    LANDMARK(0xE23A),
    SLIDERS_HORIZONTAL(0xE29A),
    RECEIPT(0xE3D3),
    EYE(0xE0BA),
    EYE_OFF(0xE0BB),
    KEY_ROUND(0xE4A3),
    CIRCLE_PLUS(0xE081),
    ARROW_UP(0xE04A),
    ARROW_DOWN(0xE042),
    REFRESH_CW(0xE145),
    DOWNLOAD(0xE0B2),
    SMARTPHONE(0xE163);

    private static Font fonte;
    private static boolean tentouCarregar;

    private final char codigo;

    Icone(int codigo) {
        this.codigo = (char) codigo;
    }

    private static synchronized Font fonte(float tamanho) {
        if (!tentouCarregar) {
            tentouCarregar = true;
            try (InputStream in = Icone.class.getResourceAsStream("/fontes/lucide.ttf")) {
                if (in != null) {
                    fonte = Font.createFont(Font.TRUETYPE_FONT, in);
                }
            } catch (Exception e) {
                System.err.println("Não foi possível carregar os ícones: " + e.getMessage());
            }
        }
        return fonte == null ? null : fonte.deriveFont(tamanho);
    }

    /**
     * Ícone que pinta com a cor do texto do componente onde está
     * (muda junto quando o texto muda de cor, como no menu).
     *
     * @param tamanho tamanho em pixels (o design usa 14, 16, 18 e 20)
     * @return o ícone para {@code setIcon}
     */
    public Icon icone(int tamanho) {
        return new IconeFonte(this, tamanho, null);
    }

    /**
     * Ícone com cor fixa.
     *
     * @param tamanho tamanho em pixels
     * @param cor     a cor do ícone
     * @return o ícone para {@code setIcon}
     */
    public Icon icone(int tamanho, Color cor) {
        return new IconeFonte(this, tamanho, cor);
    }

    /**
     * Um {@link JLabel} só com o ícone.
     *
     * @param tamanho tamanho em pixels
     * @param cor     a cor do ícone
     * @return o rótulo pronto para adicionar num painel
     */
    public JLabel rotulo(int tamanho, Color cor) {
        return new JLabel(icone(tamanho, cor));
    }

    /** Desenha um caractere da fonte Lucide como um {@link Icon} do Swing. */
    private static final class IconeFonte implements Icon {

        private final Icone icone;
        private final int tamanho;
        private final Color cor;

        IconeFonte(Icone icone, int tamanho, Color cor) {
            this.icone = icone;
            this.tamanho = tamanho;
            this.cor = cor;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Font f = fonte(tamanho);
            if (f == null) {
                return; // sem a fonte, o ícone simplesmente não aparece
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setFont(f);
            Color pintar = cor != null ? cor : (c != null ? c.getForeground() : Tema.TEXTO_1);
            if (c != null && !c.isEnabled() && cor == null) {
                pintar = Tema.CINZA_400;
            }
            g2.setColor(pintar);
            FontMetrics fm = g2.getFontMetrics();
            String s = String.valueOf(icone.codigo);
            int largura = fm.stringWidth(s);
            int baseY = y + (tamanho - (fm.getAscent() + fm.getDescent())) / 2 + fm.getAscent();
            g2.drawString(s, x + (tamanho - largura) / 2, baseY);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return tamanho;
        }

        @Override
        public int getIconHeight() {
            return tamanho;
        }
    }
}

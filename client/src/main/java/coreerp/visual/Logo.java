package coreerp.visual;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * A logo do CoreERP (ícone + "Core" em branco + "ERP" em azul-claro), para fundo escuro.
 *
 * <p>A imagem fica em {@code resources/imagens/logo-coreerp.png}, com fundo transparente.
 * Ela é desenhada na altura pedida, mantendo a proporção. Se o arquivo não for encontrado,
 * aparece o texto "CoreERP" no lugar, para a tela nunca ficar sem a marca.</p>
 */
public final class Logo {

    private static final BufferedImage IMAGEM = carregar();

    private Logo() {
    }

    /**
     * Cria a logo numa altura.
     *
     * @param altura altura em pixels (a largura acompanha a proporção da imagem)
     * @return o componente com a logo
     */
    public static JComponent criar(int altura) {
        if (IMAGEM == null) {
            JLabel texto = new JLabel("CoreERP");
            texto.setFont(Tema.fonte(Tema.Peso.NEGRITO, altura * 0.6f));
            texto.setForeground(Color.WHITE);
            return texto;
        }
        int largura = Math.round(altura * (float) IMAGEM.getWidth() / IMAGEM.getHeight());
        JComponent logo = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.drawImage(IMAGEM, 0, (getHeight() - altura) / 2, largura, altura, null);
                g2.dispose();
            }
        };
        Dimension tamanho = new Dimension(largura, altura);
        logo.setPreferredSize(tamanho);
        logo.setMinimumSize(tamanho);
        logo.setMaximumSize(tamanho);
        logo.setToolTipText("CoreERP");
        return logo;
    }

    private static BufferedImage carregar() {
        try (InputStream arquivo = Logo.class.getResourceAsStream("/imagens/logo-coreerp.png")) {
            return arquivo == null ? null : ImageIO.read(arquivo);
        } catch (IOException e) {
            return null;
        }
    }
}

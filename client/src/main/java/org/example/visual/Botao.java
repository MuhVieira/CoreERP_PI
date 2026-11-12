package org.example.visual;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Botão do design system do CoreERP.
 *
 * <p>O botão é pintado à mão (cantos de 8px, cor por estilo, hover), então fica igual
 * com ou sem a FlatLaf. O texto deve começar com um verbo, como manda o design:
 * "Registrar pagamento", "Entrar", "Enviar para produção".</p>
 *
 * <pre>{@code
 * Botao salvar = new Botao("Salvar cliente", Botao.Estilo.PRIMARIO);
 * salvar.addActionListener(e -> ...);
 * }</pre>
 */
public class Botao extends JButton {

    /** Os tipos de botão do design. */
    public enum Estilo {
        /** Ação principal da tela: fundo verde-água, texto branco. Use um só por área. */
        PRIMARIO,
        /** Ação secundária: fundo branco com borda. */
        SECUNDARIO,
        /** Ação que cancela ou desfaz algo: fundo vermelho. */
        PERIGO,
        /** Ação de cancelar menos forte: fundo branco, borda e texto vermelhos ("Cancelar pedido"). */
        SECUNDARIO_PERIGO,
        /** Botão discreto sobre o gradiente (ex.: "Sair" na sidebar). */
        SOBRE_MARCA
    }

    private final Estilo estilo;
    private boolean pequeno;

    /**
     * Cria um botão.
     *
     * @param texto  o texto, começando com verbo
     * @param estilo o tipo do botão
     */
    public Botao(String texto, Estilo estilo) {
        super(texto);
        this.estilo = estilo;
        setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_CORPO));
        setForeground(corDoTexto());
        setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        setContentAreaFilled(false); // quem pinta o fundo é o paintComponent abaixo
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setIconTextGap(Tema.SP_2);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /**
     * Cria um botão com ícone à esquerda do texto.
     *
     * @param texto  o texto, começando com verbo
     * @param icone  o ícone Lucide, ex.: {@link Icone#PLUS}
     * @param estilo o tipo do botão
     */
    public Botao(String texto, Icone icone, Estilo estilo) {
        this(texto, estilo);
        setIcon(icone.icone(16));
    }

    /**
     * Deixa o botão menor (34px, texto de 13px), para dentro de tabelas e alertas.
     *
     * @return este botão, para encadear
     */
    public Botao pequeno() {
        pequeno = true;
        setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_PEQUENO));
        setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        return this;
    }

    private Color corDoTexto() {
        return switch (estilo) {
            case PRIMARIO, PERIGO, SOBRE_MARCA -> Color.WHITE;
            case SECUNDARIO -> Tema.TEXTO_1;
            case SECUNDARIO_PERIGO -> Tema.ACAO_PERIGO;
        };
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        int altura = estilo == Estilo.SOBRE_MARCA ? 32 : pequeno ? 34 : Tema.ALTURA_CONTROLE + 2; // design: 40px no cabeçalho
        return new Dimension(d.width, altura);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        boolean emCima = getModel().isRollover() && isEnabled();
        boolean apertado = getModel().isPressed();
        int raio = Tema.RAIO_MEDIO * 2;
        int w = getWidth();
        int h = getHeight();

        switch (estilo) {
            case PRIMARIO -> {
                g2.setColor(!isEnabled() ? Tema.BORDA_FORTE : (emCima || apertado) ? Tema.ACAO_PRIMARIA_HOVER : Tema.ACAO_PRIMARIA);
                g2.fillRoundRect(0, 0, w, h, raio, raio);
            }
            case PERIGO -> {
                g2.setColor(!isEnabled() ? Tema.BORDA_FORTE : (emCima || apertado) ? Tema.ACAO_PERIGO_HOVER : Tema.ACAO_PERIGO);
                g2.fillRoundRect(0, 0, w, h, raio, raio);
            }
            case SECUNDARIO, SECUNDARIO_PERIGO -> {
                boolean perigo = estilo == Estilo.SECUNDARIO_PERIGO;
                g2.setColor(emCima ? (perigo ? new Color(0xFEF2F2) : Tema.SUPERFICIE_SUAVE) : Tema.SUPERFICIE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, raio, raio);
                g2.setColor(perigo ? new Color(0xF3B4B4) : Tema.BORDA_FORTE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, raio, raio);
            }
            case SOBRE_MARCA -> {
                if (emCima || apertado) {
                    g2.setColor(new Color(255, 255, 255, 31)); // rgba(255,255,255,.12)
                    g2.fillRoundRect(0, 0, w, h, Tema.RAIO_PEQUENO * 2, Tema.RAIO_PEQUENO * 2);
                }
            }
        }

        // Anel de foco azul quando o botão é alcançado pelo teclado (Tab)
        if (isFocusOwner() && estilo != Estilo.SOBRE_MARCA) {
            g2.setColor(new Color(3, 105, 161, 110));
            g2.drawRoundRect(1, 1, w - 3, h - 3, raio, raio);
        }
        g2.dispose();

        super.paintComponent(g); // pinta o texto por cima do fundo
    }
}

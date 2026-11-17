package org.example.visual;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * O design system do CoreERP traduzido para Java.
 *
 * <p>Cada constante aqui corresponde a um token do arquivo {@code tokens/coreerp.css}
 * do design (ex.: {@code --action-primary} vira {@link #ACAO_PRIMARIA}). As telas
 * <b>nunca</b> escrevem cores ou tamanhos soltos: usam sempre o {@code Tema}, assim como
 * as telas do design só usavam {@code var(--...)}. Se uma cor mudar, muda só aqui.</p>
 *
 * <p>Antes de abrir qualquer janela, chame {@link #instalar()} uma vez.</p>
 */
public final class Tema {

    private Tema() {
        // só constantes e métodos estáticos: ninguém cria um Tema
    }

    // ------------------------------------------------------------------
    // Cores da marca (gradiente azul-marinho → verde-água)
    // ------------------------------------------------------------------

    /** {@code --navy-950} */
    public static final Color AZUL_MARINHO_950 = new Color(0x071A33);
    /** {@code --navy-900}: a cor mais escura da marca. */
    public static final Color AZUL_MARINHO_900 = new Color(0x0B2545);
    /** {@code --blue-700}: links e foco. */
    public static final Color AZUL_700 = new Color(0x0369A1);
    /** {@code --blue-50} */
    public static final Color AZUL_50 = new Color(0xEAF4FB);
    /** {@code --teal-800}: hover da ação primária. */
    public static final Color VERDE_AGUA_800 = new Color(0x115E59);
    /** {@code --teal-700}: ação primária. */
    public static final Color VERDE_AGUA_700 = new Color(0x0F766E);
    /** {@code --teal-50} */
    public static final Color VERDE_AGUA_50 = new Color(0xF0FDFA);

    /** Cores do {@code --gradient-brand}, de cima para baixo. */
    public static final Color[] GRADIENTE_MARCA_CORES = {
            new Color(0x0B2545), new Color(0x0C3A66), new Color(0x0B6F80), new Color(0x0D9488)
    };
    /** Posição de cada cor do gradiente (0 = início, 1 = fim). */
    public static final float[] GRADIENTE_MARCA_POSICOES = {0f, 0.45f, 0.82f, 1f};
    /** Ângulo do gradiente, igual ao CSS ({@code linear-gradient(165deg, ...)}). */
    public static final double GRADIENTE_MARCA_ANGULO = 165;

    // ------------------------------------------------------------------
    // Neutros e cores com significado
    // ------------------------------------------------------------------

    /** {@code --bg-app}: fundo da área de conteúdo. */
    public static final Color FUNDO_APP = new Color(0xF7F9FB);
    /** {@code --surface}: cards, cabeçalho, campos. */
    public static final Color SUPERFICIE = Color.WHITE;
    /** {@code --surface-muted} */
    public static final Color SUPERFICIE_SUAVE = new Color(0xF1F4F7);
    /** {@code --border}: borda de 1px dos cards. */
    public static final Color BORDA = new Color(0xE4E9EE);
    /** {@code --border-strong}: borda de campos e linhas tracejadas. */
    public static final Color BORDA_FORTE = new Color(0xD3DBE3);
    /** {@code --gray-400}: borda de campo com o mouse em cima. */
    public static final Color CINZA_400 = new Color(0x8A97A6);
    /** {@code --text-1}: texto principal. */
    public static final Color TEXTO_1 = new Color(0x0F1C2E);
    /** {@code --text-2}: texto secundário (subtítulos). */
    public static final Color TEXTO_2 = new Color(0x4A5868);
    /** {@code --text-3}: texto de apoio (breadcrumb, legendas). */
    public static final Color TEXTO_3 = new Color(0x64748B);

    /** {@code --action-primary}: botão principal ("Registrar pagamento", "Entrar"). */
    public static final Color ACAO_PRIMARIA = VERDE_AGUA_700;
    /** {@code --action-primary-hover} */
    public static final Color ACAO_PRIMARIA_HOVER = VERDE_AGUA_800;
    /** {@code --action-danger}: ações que cancelam algo. */
    public static final Color ACAO_PERIGO = new Color(0xB91C1C);
    /** {@code --action-danger-hover} */
    public static final Color ACAO_PERIGO_HOVER = new Color(0x991B1B);
    /** {@code --link} e cor do anel de foco. */
    public static final Color LINK = AZUL_700;

    // Textos sobre o gradiente (sidebar e painel do login)
    /** Subtítulo sobre o gradiente ("Sabor &amp; Magia Confeitaria"). */
    public static final Color MARCA_TEXTO_SUAVE = new Color(0xBFE0E6);
    /** Rótulo dos grupos do menu ("OPERAÇÃO"). */
    public static final Color MARCA_TEXTO_GRUPO = new Color(0x9CC9D3);
    /** Item do menu que não está selecionado. */
    public static final Color MARCA_TEXTO_ITEM = new Color(0xDDECF1);

    // ------------------------------------------------------------------
    // Espaçamento (escala base 4), raios e alturas
    // ------------------------------------------------------------------

    /** 4px */  public static final int SP_1 = 4;
    /** 8px */  public static final int SP_2 = 8;
    /** 12px */ public static final int SP_3 = 12;
    /** 16px */ public static final int SP_4 = 16;
    /** 20px */ public static final int SP_5 = 20;
    /** 24px */ public static final int SP_6 = 24;
    /** 32px */ public static final int SP_8 = 32;
    /** 40px */ public static final int SP_10 = 40;
    /** 48px */ public static final int SP_12 = 48;

    /** {@code --r-sm} */ public static final int RAIO_PEQUENO = 6;
    /** {@code --r-md}: botões e campos. */ public static final int RAIO_MEDIO = 8;
    /** {@code --r-lg}: cards. */ public static final int RAIO_GRANDE = 12;
    /** {@code --r-xl} */ public static final int RAIO_EXTRA = 16;

    /** {@code --h-control}: altura de botões e campos no desktop. */
    public static final int ALTURA_CONTROLE = 38;
    /** Largura da sidebar aberta. */
    public static final int LARGURA_SIDEBAR = 264;

    // ------------------------------------------------------------------
    // Tipografia (Geist e Geist Mono)
    // ------------------------------------------------------------------

    /** Pesos da fonte usados no design. */
    public enum Peso {
        /** 400 */ REGULAR,
        /** 500 */ MEDIO,
        /** 600: títulos e botões. */ SEMINEGRITO,
        /** 700: a marca "CoreERP". */ NEGRITO
    }

    /** Tamanhos da escala tipográfica ({@code --fs-*}), em pixels. */
    public static final float FS_TITULO_PAGINA = 26f, FS_H1 = 22f, FS_H2 = 18f, FS_H3 = 15f,
            FS_CORPO = 14f, FS_PEQUENO = 13f, FS_LEGENDA = 12f, FS_ROTULO_GRUPO = 11f;

    private static final Map<Peso, Font> FONTES = new EnumMap<>(Peso.class);
    private static Font fonteMono;

    /**
     * Fonte Geist no peso e tamanho pedidos.
     *
     * @param peso    o peso (regular, médio, seminegrito, negrito)
     * @param tamanho o tamanho em pixels, ex.: {@link #FS_CORPO}
     * @return a fonte pronta para {@code setFont}
     */
    public static Font fonte(Peso peso, float tamanho) {
        Font base = FONTES.get(peso);
        if (base == null) { // Geist não carregou: usa a fonte padrão do sistema
            int estilo = (peso == Peso.SEMINEGRITO || peso == Peso.NEGRITO) ? Font.BOLD : Font.PLAIN;
            return new Font(Font.SANS_SERIF, estilo, Math.round(tamanho));
        }
        return base.deriveFont(tamanho);
    }

    /**
     * Fonte Geist Mono, para códigos como {@code #1052}, NF e SKU.
     *
     * @param tamanho o tamanho em pixels
     * @return a fonte monoespaçada
     */
    public static Font fonteMono(float tamanho) {
        return fonteMono != null ? fonteMono.deriveFont(tamanho) : new Font(Font.MONOSPACED, Font.PLAIN, Math.round(tamanho));
    }

    // ------------------------------------------------------------------
    // Instalação
    // ------------------------------------------------------------------

    /**
     * Prepara o visual do sistema. Chamar uma vez, no {@code main}, antes de abrir janelas.
     *
     * <ol>
     *   <li>liga a suavização do texto;</li>
     *   <li>carrega as fontes Geist da pasta {@code resources/fontes};</li>
     *   <li>aplica a FlatLaf, se ela estiver no projeto, com as cores do design.</li>
     * </ol>
     */
    public static void instalar() {
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");

        carregarFontes();

        // Fonte padrão de todos os componentes (campos, tabelas, menus...)
        UIManager.put("defaultFont", fonte(Peso.REGULAR, FS_CORPO));

        if (!aplicarFlatLaf()) {
            aplicarVisualDoSistema();
        }
        ajustarComponentes();
    }

    private static void carregarFontes() {
        carregar(Peso.REGULAR, "Geist-Regular.ttf");
        carregar(Peso.MEDIO, "Geist-Medium.ttf");
        carregar(Peso.SEMINEGRITO, "Geist-SemiBold.ttf");
        carregar(Peso.NEGRITO, "Geist-Bold.ttf");
        fonteMono = lerFonte("GeistMono-Regular.ttf");
    }

    private static void carregar(Peso peso, String arquivo) {
        Font fonte = lerFonte(arquivo);
        if (fonte != null) {
            FONTES.put(peso, fonte);
        }
    }

    private static Font lerFonte(String arquivo) {
        try (InputStream in = Tema.class.getResourceAsStream("/fontes/" + arquivo)) {
            if (in == null) {
                System.err.println("Fonte não encontrada: " + arquivo);
                return null;
            }
            Font fonte = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(fonte);
            return fonte;
        } catch (Exception e) {
            System.err.println("Não foi possível carregar a fonte " + arquivo + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Liga a FlatLaf pelo nome da classe. Assim o projeto compila mesmo sem a FlatLaf:
     * se a dependência for removida do pom.xml, este método só devolve {@code false}.
     */
    private static boolean aplicarFlatLaf() {
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void aplicarVisualDoSistema() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignorado) {
            // fica com o visual padrão do Java
        }
        // Sem a FlatLaf, a fonte padrão precisa ser aplicada componente por componente
        Font corpo = fonte(Peso.REGULAR, FS_CORPO);
        for (Object chave : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (chave.toString().endsWith(".font")) {
                UIManager.put(chave, corpo);
            }
        }
    }

    /** Ajustes que deixam campos, tabelas e barras de rolagem com a cara do design. */
    private static void ajustarComponentes() {
        // Fundo e texto
        UIManager.put("Panel.background", FUNDO_APP);
        UIManager.put("Label.foreground", TEXTO_1);

        // Cantos arredondados (só fazem efeito com a FlatLaf)
        UIManager.put("Component.arc", RAIO_MEDIO * 2);
        UIManager.put("TextComponent.arc", RAIO_MEDIO * 2);
        UIManager.put("Button.arc", RAIO_MEDIO * 2);

        // Bordas e foco: borda cinza, foco azul ({@code --focus-ring})
        UIManager.put("Component.borderColor", BORDA_FORTE);
        UIManager.put("Component.hoverBorderColor", CINZA_400);
        UIManager.put("Component.focusedBorderColor", LINK);
        UIManager.put("Component.focusColor", new Color(3, 105, 161, 72));
        UIManager.put("Component.focusWidth", 3);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.error.borderColor", ACAO_PERIGO);
        UIManager.put("Component.error.focusedBorderColor", ACAO_PERIGO);
        UIManager.put("Component.error.focusedColor", new Color(185, 28, 28, 56));

        // Campos de texto
        UIManager.put("TextComponent.selectionBackground", new Color(0xCCE4F4));
        UIManager.put("TextComponent.selectionForeground", TEXTO_1);
        UIManager.put("TextField.placeholderForeground", TEXTO_3);

        // Tabelas (as listagens das telas)
        UIManager.put("Table.rowHeight", 40);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", BORDA);
        UIManager.put("Table.selectionBackground", AZUL_50);
        UIManager.put("Table.selectionForeground", TEXTO_1);
        UIManager.put("TableHeader.background", SUPERFICIE_SUAVE);
        UIManager.put("TableHeader.foreground", TEXTO_2);
        UIManager.put("TableHeader.height", 36);

        // Barras de rolagem discretas
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", FUNDO_APP);
        UIManager.put("ScrollPane.border", javax.swing.BorderFactory.createEmptyBorder());

        // Abas (JTabbedPane): sublinhado verde-água na aba escolhida
        UIManager.put("TabbedPane.underlineColor", ACAO_PRIMARIA);
        UIManager.put("TabbedPane.inactiveUnderlineColor", BORDA_FORTE);
        UIManager.put("TabbedPane.selectedForeground", TEXTO_1);
        UIManager.put("TabbedPane.foreground", TEXTO_2);
        UIManager.put("TabbedPane.hoverColor", SUPERFICIE_SUAVE);
        UIManager.put("TabbedPane.focusColor", SUPERFICIE);
        UIManager.put("TabbedPane.selectedBackground", SUPERFICIE);
        UIManager.put("TabbedPane.background", SUPERFICIE);
        UIManager.put("TabbedPane.contentAreaColor", BORDA);
        UIManager.put("TabbedPane.tabHeight", 46);
        UIManager.put("TabbedPane.underlineHeight", 2);
        UIManager.put("TabbedPane.tabInsets", new java.awt.Insets(0, 16, 0, 16));
        UIManager.put("TabbedPane.font", fonte(Peso.MEDIO, FS_CORPO));

        // Listas de opções (JComboBox) e caixas de marcar
        UIManager.put("ComboBox.background", SUPERFICIE);
        UIManager.put("ComboBox.buttonBackground", SUPERFICIE);
        UIManager.put("ComboBox.minimumWidth", 72);
        UIManager.put("CheckBox.icon.selectedBackground", ACAO_PRIMARIA);
        UIManager.put("CheckBox.icon.checkmarkColor", Color.WHITE);
        UIManager.put("CheckBox.icon.selectedBorderColor", ACAO_PRIMARIA);
        UIManager.put("CheckBox.arc", 8);

        // Caixas de mensagem (JOptionPane)
        UIManager.put("OptionPane.background", SUPERFICIE);
        UIManager.put("OptionPane.messageFont", fonte(Peso.REGULAR, FS_CORPO));
        UIManager.put("OptionPane.buttonFont", fonte(Peso.SEMINEGRITO, FS_CORPO));
    }
}

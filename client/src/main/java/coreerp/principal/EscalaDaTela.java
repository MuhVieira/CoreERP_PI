package coreerp.principal;

import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.awt.Insets;
import java.awt.MouseInfo;
import java.awt.PointerInfo;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * Ajusta o tamanho do CoreERP à resolução da tela onde a estação abre.
 *
 * <p>As telas foram desenhadas para 1440 × 900. Numa tela de alta resolução sem a escala do
 * sistema (comum no Linux, onde o Java não lê a escala do Wayland), tudo fica pequeno demais.
 * A escala do Java ({@value #PROPRIEDADE_JAVA2D}) amplia letras, espaços e desenhos por igual,
 * mas só vale se for definida antes de o Java abrir a primeira janela e, no Linux, só aceita
 * números inteiros. Por isso a estação mede a tela, escolhe o maior inteiro em que ainda cabem
 * as 1440 × 900 do design e, se ele passar de 1, abre de novo com essa escala.</p>
 *
 * <p>No Windows e no macOS, quando o sistema já amplia a tela, o Java segue o sistema e nada
 * muda. Para escolher a escala na mão (ex.: no projetor da apresentação), use
 * {@code -Dcoreerp.zoom=2}; {@code -Dcoreerp.zoom=1} desliga o ajuste.</p>
 */
public final class EscalaDaTela {

    /** Propriedade para escolher a escala na mão, de 1 a {@value #ESCALA_MAXIMA}. */
    public static final String PROPRIEDADE_ZOOM = "coreerp.zoom";

    /** Propriedade do próprio Java com a escala de toda a interface. */
    static final String PROPRIEDADE_JAVA2D = "sun.java2d.uiScale";

    /** Largura das pranchetas do design. */
    static final int LARGURA_DO_DESIGN = 1440;

    /** Altura das pranchetas do design. */
    static final int ALTURA_DO_DESIGN = 900;

    /** A maior escala aceita, para um valor digitado errado não abrir uma janela gigante. */
    static final int ESCALA_MAXIMA = 4;

    private EscalaDaTela() {
    }

    /**
     * Abre o programa de novo com a escala da tela, quando ela precisa passar de 1.
     *
     * <p>A estação nova recebe os mesmos argumentos e configurações ({@code -Dcoreerp.servidor}...)
     * e esta espera ela fechar. Não reabre quando a escala já foi definida, quando não há tela
     * (testes) ou quando o programa está no modo de depuração, porque a estação nova não teria
     * o depurador ligado.</p>
     *
     * @param principal a classe com o {@code main}, ex.: {@code AppCliente.class}
     * @param args      os argumentos recebidos pelo {@code main}
     * @return {@code true} se a estação ampliada rodou e já fechou (o {@code main} só termina);
     *         {@code false} se o programa deve seguir abrindo neste mesmo processo
     */
    public static boolean reabrirAmpliada(Class<?> principal, String[] args) {
        List<String> argumentosDoJava = ManagementFactory.getRuntimeMXBean().getInputArguments();
        if (System.getProperty(PROPRIEDADE_JAVA2D) != null || GraphicsEnvironment.isHeadless()
                || emDepuracao(argumentosDoJava)) {
            return false;
        }
        GraphicsConfiguration tela = telaDoUsuario();
        int escala = escolherEscala(System.getProperty(PROPRIEDADE_ZOOM), tela.getDefaultTransform().getScaleX(),
                tela.getBounds().width, tela.getBounds().height);
        if (escala <= 1) {
            return false;
        }
        String java = ProcessHandle.current().info().command()
                .orElse(System.getProperty("java.home") + "/bin/java");
        List<String> comando = comandoAmpliado(java, argumentosDoJava, System.getProperty("java.class.path"),
                principal.getName(), args, escala);
        try {
            Process estacao = new ProcessBuilder(comando).inheritIO().start();
            Runtime.getRuntime().addShutdownHook(new Thread(estacao::destroy));
            estacao.waitFor();
            return true;
        } catch (IOException e) {
            System.err.println("Não foi possível abrir o CoreERP ampliado (" + e.getMessage() + "). Abrindo sem ampliar.");
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return true;
        }
    }

    /**
     * A tela em que o usuário está: a do ponteiro do mouse ou, sem ele, a tela principal.
     *
     * @return a configuração da tela
     */
    public static GraphicsConfiguration telaDoUsuario() {
        try {
            PointerInfo ponteiro = MouseInfo.getPointerInfo();
            if (ponteiro != null) {
                return ponteiro.getDevice().getDefaultConfiguration();
            }
        } catch (HeadlessException | SecurityException _) {
        }
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
    }

    /**
     * A área livre da tela, sem a barra de tarefas e os painéis do sistema.
     *
     * @param tela a tela
     * @return a área, nas coordenadas já ampliadas
     */
    public static Rectangle areaLivre(GraphicsConfiguration tela) {
        Rectangle area = tela.getBounds();
        Insets bordas = Toolkit.getDefaultToolkit().getScreenInsets(tela);
        return new Rectangle(area.x + bordas.left, area.y + bordas.top,
                area.width - bordas.left - bordas.right, area.height - bordas.top - bordas.bottom);
    }

    /**
     * Escolhe a escala do Java para a tela.
     *
     * @param zoomDigitado      o valor de {@value #PROPRIEDADE_ZOOM}, ou {@code null}
     * @param escalaDoSistema   quanto o sistema já amplia a tela (1.0 quando não amplia)
     * @param largura           a largura da tela, em pixels
     * @param altura            a altura da tela, em pixels
     * @return o zoom digitado, se for um inteiro de 1 a {@value #ESCALA_MAXIMA}; 1 se o sistema já
     *         amplia; senão, o maior inteiro em que a tela ainda tem 1440 × 900 livres
     */
    static int escolherEscala(String zoomDigitado, double escalaDoSistema, int largura, int altura) {
        Integer digitado = lerZoom(zoomDigitado);
        if (digitado != null) {
            return digitado;
        }
        if (escalaDoSistema > 1.0) {
            return 1;
        }
        int cabe = Math.min(largura / LARGURA_DO_DESIGN, altura / ALTURA_DO_DESIGN);
        return Math.clamp(cabe, 1, ESCALA_MAXIMA);
    }

    /**
     * O tamanho em que a janela abre: o do design, ou a área livre se ela for menor.
     *
     * @param larguraLivre a largura livre da tela
     * @param alturaLivre  a altura livre da tela
     * @return o tamanho da janela
     */
    static Dimension tamanhoDaJanela(int larguraLivre, int alturaLivre) {
        return new Dimension(Math.min(LARGURA_DO_DESIGN, larguraLivre), Math.min(ALTURA_DO_DESIGN, alturaLivre));
    }

    /**
     * Monta o comando que abre a estação de novo, com a escala.
     *
     * @param java             o executável do Java em uso
     * @param argumentosDoJava as opções do Java em uso, ex.: {@code -Dcoreerp.servidor=...}
     * @param classpath        o classpath em uso
     * @param principal        o nome da classe com o {@code main}
     * @param args             os argumentos do programa
     * @param escala           a escala escolhida
     * @return o comando completo
     */
    static List<String> comandoAmpliado(String java, List<String> argumentosDoJava, String classpath,
                                        String principal, String[] args, int escala) {
        List<String> comando = new ArrayList<>();
        comando.add(java);
        comando.addAll(argumentosDoJava);
        comando.add("-D" + PROPRIEDADE_JAVA2D + "=" + escala);
        comando.add("-cp");
        comando.add(classpath);
        comando.add(principal);
        comando.addAll(List.of(args));
        return comando;
    }

    /**
     * Diz se o programa está rodando com o depurador ligado.
     *
     * @param argumentosDoJava as opções do Java em uso
     * @return {@code true} se alguma opção liga o JDWP, o protocolo do depurador
     */
    static boolean emDepuracao(List<String> argumentosDoJava) {
        return argumentosDoJava.stream().anyMatch(a -> a.contains("jdwp"));
    }

    private static Integer lerZoom(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            int zoom = Integer.parseInt(texto.trim());
            return zoom >= 1 && zoom <= ESCALA_MAXIMA ? zoom : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

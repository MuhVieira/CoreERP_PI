package coreerp.comum;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.rmi.Remote;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Combinados de rede entre o servidor e as estações: portas, nomes no registro RMI
 * e o endereço que cada máquina anuncia para as outras.
 *
 * <p>Fica no {@code shared} porque os dois lados precisam usar os mesmos valores.</p>
 *
 * <table>
 *   <caption>Portas (liberar no firewall)</caption>
 *   <tr><th>Porta</th><th>Máquina</th><th>Para quê</th></tr>
 *   <tr><td>1099</td><td>servidor</td><td>registro RMI e chamadas das estações</td></tr>
 *   <tr><td>1100</td><td>estação</td><td>avisos de mudança vindos do servidor</td></tr>
 * </table>
 */
public final class Rede {

    /** Porta do servidor: o registro RMI e os objetos publicados usam a mesma. */
    public static final int PORTA_SERVIDOR = 1099;

    /** Porta da estação, onde ela recebe os avisos de mudança do servidor. */
    public static final int PORTA_ESTACAO = 1100;

    /** Propriedade com o IP do servidor, usada pelas estações ({@code -Dcoreerp.servidor=192.168.0.10}). */
    public static final String PROPRIEDADE_SERVIDOR = "coreerp.servidor";

    /** Propriedade para trocar a porta do servidor ({@code -Dcoreerp.porta=1099}). */
    public static final String PROPRIEDADE_PORTA = "coreerp.porta";

    /** Propriedade para trocar a porta de avisos da estação ({@code -Dcoreerp.porta.estacao=1100}). */
    public static final String PROPRIEDADE_PORTA_ESTACAO = "coreerp.porta.estacao";

    /** Propriedade do próprio Java com o IP que esta máquina anuncia nas conexões RMI. */
    public static final String PROPRIEDADE_HOSTNAME_RMI = "java.rmi.server.hostname";

    private static final List<String> INTERFACES_IGNORADAS = List.of(
            "docker", "veth", "virbr", "br-", "vbox", "virtualbox", "vmware", "hyper-v", "vethernet");

    private Rede() {
    }

    /**
     * Nome com que um contrato é publicado no registro RMI.
     *
     * @param contrato a interface remota, ex.: {@code UsuarioRemoto.class}
     * @return o nome simples da interface, ex.: {@code "UsuarioRemoto"}
     */
    public static String nomeNoRegistro(Class<? extends Remote> contrato) {
        return contrato.getSimpleName();
    }

    /**
     * Porta do servidor, lida de {@value #PROPRIEDADE_PORTA} ou {@link #PORTA_SERVIDOR}.
     *
     * @return a porta configurada
     */
    public static int portaDoServidor() {
        return lerPorta(PROPRIEDADE_PORTA, PORTA_SERVIDOR);
    }

    /**
     * Porta da estação para receber avisos do servidor, lida de {@value #PROPRIEDADE_PORTA_ESTACAO}
     * ou {@link #PORTA_ESTACAO}.
     *
     * @return a porta configurada
     */
    public static int portaDaEstacao() {
        return lerPorta(PROPRIEDADE_PORTA_ESTACAO, PORTA_ESTACAO);
    }

    private static int lerPorta(String propriedade, int padrao) {
        String valor = System.getProperty(propriedade);
        if (valor == null || valor.isBlank()) {
            return padrao;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Porta inválida em -D" + propriedade + ": " + valor, e);
        }
    }

    /**
     * Define o IP que esta máquina anuncia nas conexões RMI e devolve esse IP.
     *
     * <p>Se {@value #PROPRIEDADE_HOSTNAME_RMI} já foi passada na linha de comando, ela vale.
     * Senão, usa o primeiro IPv4 da rede local (ex.: 192.168.x.x) de uma placa ligada,
     * pulando as placas virtuais (Docker, VirtualBox, Hyper-V). Sem isso, o Linux costuma
     * anunciar {@code 127.0.1.1}, e as outras máquinas não conseguem responder.</p>
     *
     * @return o IP anunciado, ou o endereço de loopback se a máquina não estiver em rede
     */
    public static String prepararEnderecoDestaMaquina() {
        String definido = System.getProperty(PROPRIEDADE_HOSTNAME_RMI);
        if (definido != null && !definido.isBlank()) {
            return definido;
        }
        Optional<String> ipDaRede = ipDaRedeLocal();
        if (ipDaRede.isEmpty()) {
            return InetAddress.getLoopbackAddress().getHostAddress();
        }
        System.setProperty(PROPRIEDADE_HOSTNAME_RMI, ipDaRede.get());
        return ipDaRede.get();
    }

    private static Optional<String> ipDaRedeLocal() {
        try {
            return NetworkInterface.networkInterfaces()
                    .filter(Rede::placaUtil)
                    .flatMap(NetworkInterface::inetAddresses)
                    .filter(endereco -> endereco instanceof Inet4Address)
                    .filter(InetAddress::isSiteLocalAddress)
                    .map(InetAddress::getHostAddress)
                    .findFirst();
        } catch (SocketException e) {
            return Optional.empty();
        }
    }

    private static boolean placaUtil(NetworkInterface placa) {
        try {
            if (!placa.isUp() || placa.isLoopback() || placa.isVirtual()) {
                return false;
            }
        } catch (SocketException e) {
            return false;
        }
        String nomes = (placa.getName() + " " + placa.getDisplayName()).toLowerCase(Locale.ROOT);
        return INTERFACES_IGNORADAS.stream().noneMatch(nomes::contains);
    }
}

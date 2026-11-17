package coreerp.servidor;

import coreerp.comum.Rede;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.remoto.UsuarioRemotoProvisorio;

import java.rmi.RemoteException;

/**
 * Ponto de entrada do servidor: a máquina que guarda o PostgreSQL e atende as 2 estações.
 *
 * <p>Ao iniciar, cria o registro RMI na porta {@link Rede#PORTA_SERVIDOR} e publica os
 * módulos. As estações se conectam com {@code -Dcoreerp.servidor=<IP mostrado no console>}.
 * O processo continua rodando até ser fechado (Ctrl+C ou o botão de parar da IDE).</p>
 *
 * <p>Opções de linha de comando:</p>
 * <ul>
 *   <li>{@code -Djava.rmi.server.hostname=192.168.0.10}: força o IP anunciado às estações
 *       (sem ela, o IP da rede local é descoberto sozinho)</li>
 *   <li>{@code -Dcoreerp.porta=1099}: troca a porta</li>
 * </ul>
 */
public class AppServidor {

    private AppServidor() {
    }

    /**
     * Inicia o servidor.
     *
     * @param args não usados
     * @throws RemoteException se a porta já estiver em uso
     */
    public static void main(String[] args) throws RemoteException {
        String ip = Rede.prepararEnderecoDestaMaquina();
        ServidorRmi servidor = ServidorRmi.iniciar(Rede.portaDoServidor());

        publicarModulos(servidor);

        Runtime.getRuntime().addShutdownHook(new Thread(servidor::close));

        System.out.println("Servidor do CoreERP no ar.");
        System.out.println("  IP:     " + ip);
        System.out.println("  Porta:  " + servidor.porta());
        System.out.println("  Módulos: " + String.join(", ", servidor.nomesPublicados()));
        System.out.println("Nas estações: -D" + Rede.PROPRIEDADE_SERVIDOR + "=" + ip);
    }

    /**
     * Publica na rede um objeto para cada contrato do {@code shared}.
     * Cada módulo novo entra aqui com uma linha.
     *
     * @param servidor o registro RMI já iniciado
     * @throws RemoteException se algum objeto não puder ser publicado
     */
    static void publicarModulos(ServidorRmi servidor) throws RemoteException {
        servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());
    }
}

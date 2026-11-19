package coreerp.servidor;

import coreerp.comum.Rede;

import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registro RMI do servidor: é aqui que cada módulo fica disponível para as estações.
 *
 * <p>O registro e todos os objetos publicados usam a <b>mesma porta</b>
 * ({@link Rede#PORTA_SERVIDOR}), então basta liberar uma porta no firewall do servidor.</p>
 *
 * <p>Uso no {@code AppServidor}:</p>
 * <pre>{@code
 * ServidorRmi servidor = ServidorRmi.iniciar(Rede.portaDoServidor());
 * servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());
 * }</pre>
 */
public final class ServidorRmi implements AutoCloseable {

    private final int porta;
    private final Registry registro;
    private final Map<String, Remote> publicados = new LinkedHashMap<>();

    private ServidorRmi(int porta, Registry registro) {
        this.porta = porta;
        this.registro = registro;
    }

    /**
     * Cria o registro RMI nesta máquina.
     *
     * @param porta a porta do registro e dos objetos publicados
     * @return o servidor pronto para publicar os módulos
     * @throws RemoteException se a porta já estiver em uso (outro servidor aberto, por exemplo)
     */
    public static ServidorRmi iniciar(int porta) throws RemoteException {
        return new ServidorRmi(porta, LocateRegistry.createRegistry(porta));
    }

    /**
     * Deixa uma implementação disponível na rede com o nome do seu contrato.
     *
     * @param contrato     a interface remota do {@code shared}, ex.: {@code UsuarioRemoto.class}
     * @param implementacao o objeto do servidor que atende as chamadas
     * @param <T>          o tipo do contrato
     * @throws RemoteException se não for possível exportar o objeto
     */
    public synchronized <T extends Remote> void publicar(Class<T> contrato, T implementacao) throws RemoteException {
        String nome = Rede.nomeNoRegistro(contrato);
        Remote anterior = publicados.remove(nome);
        if (anterior != null) {
            desexportar(anterior);
        }
        Remote stub = UnicastRemoteObject.exportObject(implementacao, porta);
        registro.rebind(nome, stub);
        publicados.put(nome, implementacao);
    }

    /**
     * Porta em que o registro está ouvindo.
     *
     * @return a porta
     */
    public int porta() {
        return porta;
    }

    /**
     * Nomes publicados até agora, na ordem de publicação.
     *
     * @return os nomes no registro, ex.: {@code [UsuarioRemoto]}
     */
    public synchronized List<String> nomesPublicados() {
        return List.copyOf(publicados.keySet());
    }

    /** Tira todos os objetos da rede e fecha o registro. */
    @Override
    public synchronized void close() {
        for (Map.Entry<String, Remote> publicado : publicados.entrySet()) {
            try {
                registro.unbind(publicado.getKey());
            } catch (RemoteException | NotBoundException _) {
            }
            desexportar(publicado.getValue());
        }
        publicados.clear();
        desexportar(registro);
    }

    private static void desexportar(Remote objeto) {
        try {
            UnicastRemoteObject.unexportObject(objeto, true);
        } catch (NoSuchObjectException _) {
        }
    }
}

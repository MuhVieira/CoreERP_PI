package coreerp.principal;

import coreerp.comum.Rede;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.rmi.ConnectException;
import java.rmi.ConnectIOException;
import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;

/**
 * Representante de um contrato remoto na estação, que só procura o servidor na hora da chamada.
 *
 * <p>Com isso a estação abre mesmo com o servidor desligado (a tela mostra o erro de rede
 * na primeira chamada) e volta a funcionar sozinha quando o servidor é reiniciado,
 * sem precisar fechar e abrir o CoreERP.</p>
 *
 * <p>Uma chamada só é repetida quando ela comprovadamente <b>não chegou</b> ao servidor
 * (conexão recusada ou objeto antigo, de antes de reiniciar). Assim nenhuma operação,
 * como gravar um pedido, roda duas vezes.</p>
 *
 * @param <T> o contrato remoto, ex.: {@code UsuarioRemoto}
 */
final class RemotoSobDemanda<T extends Remote> implements InvocationHandler {

    private final Class<T> contrato;
    private final String endereco;
    private final int porta;
    private T alvo;

    private RemotoSobDemanda(Class<T> contrato, String endereco, int porta) {
        this.contrato = contrato;
        this.endereco = endereco;
        this.porta = porta;
    }

    /**
     * Cria o representante do contrato.
     *
     * @param contrato a interface remota do {@code shared}
     * @param endereco IP ou nome do servidor
     * @param porta    porta do registro RMI no servidor
     * @param <T>      o tipo do contrato
     * @return um objeto que implementa o contrato e repassa as chamadas ao servidor
     */
    static <T extends Remote> T criar(Class<T> contrato, String endereco, int porta) {
        RemotoSobDemanda<T> representante = new RemotoSobDemanda<>(contrato, endereco, porta);
        Object proxy = Proxy.newProxyInstance(contrato.getClassLoader(), new Class<?>[]{contrato}, representante);
        return contrato.cast(proxy);
    }

    @Override
    public Object invoke(Object proxy, Method metodo, Object[] argumentos) throws Throwable {
        if (metodo.getDeclaringClass() == Object.class) {
            return metodoDeObject(proxy, metodo, argumentos);
        }
        boolean jaEstavaConectado = conectado();
        try {
            return chamar(metodo, argumentos);
        } catch (ConnectException | ConnectIOException | NoSuchObjectException naoChegou) {
            esquecerAlvo();
            if (!jaEstavaConectado) {
                throw naoChegou;
            }
            return chamar(metodo, argumentos);
        }
    }

    private Object chamar(Method metodo, Object[] argumentos) throws Throwable {
        try {
            return metodo.invoke(alvo(), argumentos);
        } catch (InvocationTargetException e) {
            Throwable causa = e.getCause();
            if (causa instanceof RemoteException) {
                esquecerAlvo();
            }
            throw causa;
        }
    }

    private synchronized boolean conectado() {
        return alvo != null;
    }

    private synchronized void esquecerAlvo() {
        alvo = null;
    }

    private synchronized T alvo() throws RemoteException {
        if (alvo == null) {
            String nome = Rede.nomeNoRegistro(contrato);
            try {
                alvo = contrato.cast(LocateRegistry.getRegistry(endereco, porta).lookup(nome));
            } catch (NotBoundException e) {
                throw new RemoteException("O servidor em " + endereco + ":" + porta + " não publicou o " + nome + ".", e);
            }
        }
        return alvo;
    }

    private Object metodoDeObject(Object proxy, Method metodo, Object[] argumentos) {
        return switch (metodo.getName()) {
            case "equals" -> proxy == argumentos[0];
            case "hashCode" -> System.identityHashCode(proxy);
            default -> contrato.getSimpleName() + " em " + endereco + ":" + porta;
        };
    }
}

package coreerp.servidor;

import coreerp.comum.NotificacaoRemoto;
import coreerp.comum.OuvinteDeMudancas;
import coreerp.comum.TipoMudanca;

import java.rmi.RemoteException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mantém a lista de estações conectadas e envia os avisos de mudança em segundo plano.
 *
 * <p>O envio roda fora da thread da chamada RMI para que uma estação lenta ou desconectada
 * nunca atrase quem acabou de salvar uma alteração. Estações que não respondem mais são
 * removidas automaticamente da lista.</p>
 */
public final class CentralDeNotificacoes implements NotificacaoRemoto, AutoCloseable {

    private final Set<OuvinteDeMudancas> ouvintes = new CopyOnWriteArraySet<>();
    private final ExecutorService envio = Executors.newCachedThreadPool(tarefa -> {
        Thread thread = new Thread(tarefa, "coreerp-notificacao");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public void inscrever(OuvinteDeMudancas ouvinte) throws RemoteException {
        if (ouvinte != null) {
            ouvintes.add(ouvinte);
        }
    }

    @Override
    public void desinscrever(OuvinteDeMudancas ouvinte) throws RemoteException {
        if (ouvinte != null) {
            ouvintes.remove(ouvinte);
        }
    }

    /**
     * Avisa todas as estações inscritas que os dados daquela área mudaram.
     *
     * @param tipo a área que mudou
     */
    public void notificar(TipoMudanca tipo) {
        if (tipo == null || ouvintes.isEmpty() || envio.isShutdown()) {
            return;
        }
        for (OuvinteDeMudancas ouvinte : ouvintes) {
            envio.execute(() -> avisar(ouvinte, tipo));
        }
    }

    /**
     * Quantas estações estão inscritas no momento.
     *
     * @return o número de ouvintes ativos
     */
    public int quantidadeInscritos() {
        return ouvintes.size();
    }

    private void avisar(OuvinteDeMudancas ouvinte, TipoMudanca tipo) {
        try {
            ouvinte.mudou(tipo);
        } catch (RemoteException e) {
            ouvintes.remove(ouvinte);
        }
    }

    @Override
    public void close() {
        ouvintes.clear();
        envio.shutdownNow();
    }
}

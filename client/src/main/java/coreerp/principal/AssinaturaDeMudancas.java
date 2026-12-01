package coreerp.principal;

import coreerp.comum.NotificacaoRemoto;
import coreerp.comum.OuvinteDeMudancas;
import coreerp.comum.Rede;
import coreerp.comum.TipoMudanca;

import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.server.ExportException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Mantém a inscrição desta estação nos avisos de mudança do servidor (callback RMI).
 *
 * <p>Exporta um {@link OuvinteDeMudancas} na porta {@link Rede#portaDaEstacao()} (ou em uma porta
 * livre se duas estações estiverem rodando na mesma máquina) e renova a inscrição periodicamente,
 * para que a estação volte a receber avisos sozinha se o servidor for reiniciado.</p>
 */
final class AssinaturaDeMudancas implements AutoCloseable {

    private static final long SEGUNDOS_DE_RENOVACAO = 30;

    private final NotificacaoRemoto servidor;
    private final OuvinteDeMudancas ouvinte;
    private final OuvinteDeMudancas stub;
    private final ScheduledExecutorService agenda;
    private volatile boolean fechada;

    private AssinaturaDeMudancas(NotificacaoRemoto servidor, OuvinteDeMudancas ouvinte,
                                 OuvinteDeMudancas stub) {
        this.servidor = servidor;
        this.ouvinte = ouvinte;
        this.stub = stub;
        this.agenda = Executors.newSingleThreadScheduledExecutor(tarefa -> {
            Thread thread = new Thread(tarefa, "coreerp-assinatura-mudancas");
            thread.setDaemon(true);
            return thread;
        });
        this.agenda.scheduleWithFixedDelay(this::inscreverSemFalhar, 0, SEGUNDOS_DE_RENOVACAO, TimeUnit.SECONDS);
    }

    /**
     * Inicia a assinatura contra o servidor. Se não for possível exportar o callback, devolve
     * {@code null} e a estação continua funcionando normalmente sem os avisos em tempo real.
     *
     * @param servidor     o contrato remoto de notificações
     * @param aoMudar      ação chamada quando chega um aviso do servidor (fora da EDT)
     * @return a assinatura ativa, ou {@code null} se não foi possível exportar o ouvinte
     */
    static AssinaturaDeMudancas iniciar(NotificacaoRemoto servidor, Consumer<TipoMudanca> aoMudar) {
        Objects.requireNonNull(servidor, "servidor");
        Objects.requireNonNull(aoMudar, "aoMudar");
        OuvinteDeMudancas ouvinte = aoMudar::accept;
        try {
            OuvinteDeMudancas stub = exportar(ouvinte, Rede.portaDaEstacao());
            return new AssinaturaDeMudancas(servidor, ouvinte, stub);
        } catch (RemoteException e) {
            return null;
        }
    }

    private static OuvinteDeMudancas exportar(OuvinteDeMudancas ouvinte, int porta) throws RemoteException {
        try {
            return (OuvinteDeMudancas) UnicastRemoteObject.exportObject(ouvinte, porta);
        } catch (ExportException portaOcupada) {
            if (porta == 0) {
                throw portaOcupada;
            }
            return (OuvinteDeMudancas) UnicastRemoteObject.exportObject(ouvinte, 0);
        }
    }

    private void inscreverSemFalhar() {
        if (fechada) {
            return;
        }
        try {
            servidor.inscrever(stub);
        } catch (RemoteException _) {
        }
    }

    @Override
    public void close() {
        if (fechada) {
            return;
        }
        fechada = true;
        agenda.shutdownNow();
        try {
            servidor.desinscrever(stub);
        } catch (RemoteException _) {
        }
        try {
            UnicastRemoteObject.unexportObject(ouvinte, true);
        } catch (NoSuchObjectException _) {
        }
    }
}

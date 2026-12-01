package coreerp.servidor;

import coreerp.comum.NotificacaoRemoto;
import coreerp.comum.OuvinteDeMudancas;
import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.comum.TipoMudanca;
import org.junit.jupiter.api.Test;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificacaoPelaRedeTest {

    public interface ContratoTeste extends Remote {
        String listar() throws RemoteException;
        void salvar(boolean falhar) throws RemoteException;
    }

    @Test
    void avisaTodasAsEstacoesApenasQuandoUmaEscritaDaCerto() throws Exception {
        int porta = 11991;
        ContratoTeste alvo = new ContratoTeste() {
            @Override
            public String listar() {
                return "ok";
            }

            @Override
            public void salvar(boolean falhar) {
                if (falhar) {
                    throw new RegraDeNegocioException("regra impediu");
                }
            }
        };

        try (CentralDeNotificacoes central = new CentralDeNotificacoes();
             ServidorRmi servidor = ServidorRmi.iniciar(porta)) {
            servidor.publicar(NotificacaoRemoto.class, central);
            servidor.publicar(ContratoTeste.class,
                    NotificadorDeMudancas.envolver(ContratoTeste.class, alvo, TipoMudanca.PEDIDOS, central::notificar));

            Registry reg = LocateRegistry.getRegistry("localhost", porta);
            NotificacaoRemoto notificacoes = (NotificacaoRemoto) reg.lookup(Rede.nomeNoRegistro(NotificacaoRemoto.class));
            ContratoTeste contrato = (ContratoTeste) reg.lookup(Rede.nomeNoRegistro(ContratoTeste.class));

            BlockingQueue<TipoMudanca> estacao1 = new LinkedBlockingQueue<>();
            BlockingQueue<TipoMudanca> estacao2 = new LinkedBlockingQueue<>();
            OuvinteDeMudancas ouvinte1 = estacao1::add;
            OuvinteDeMudancas ouvinte2 = estacao2::add;
            OuvinteDeMudancas stub1 = (OuvinteDeMudancas) UnicastRemoteObject.exportObject(ouvinte1, 0);
            OuvinteDeMudancas stub2 = (OuvinteDeMudancas) UnicastRemoteObject.exportObject(ouvinte2, 0);

            try {
                notificacoes.inscrever(stub1);
                notificacoes.inscrever(stub2);

                assertEquals("ok", contrato.listar());
                assertNull(estacao1.poll(150, TimeUnit.MILLISECONDS));

                assertThrows(RegraDeNegocioException.class, () -> contrato.salvar(true));
                assertNull(estacao1.poll(150, TimeUnit.MILLISECONDS));

                contrato.salvar(false);
                assertEquals(TipoMudanca.PEDIDOS, estacao1.poll(2, TimeUnit.SECONDS));
                assertEquals(TipoMudanca.PEDIDOS, estacao2.poll(2, TimeUnit.SECONDS));

                notificacoes.desinscrever(stub2);
                contrato.salvar(false);
                assertEquals(TipoMudanca.PEDIDOS, estacao1.poll(2, TimeUnit.SECONDS));
                assertNull(estacao2.poll(150, TimeUnit.MILLISECONDS));
            } finally {
                UnicastRemoteObject.unexportObject(ouvinte1, true);
                UnicastRemoteObject.unexportObject(ouvinte2, true);
            }
        }
    }

    @Test
    void removeEstacaoQueNaoRespondeMaisSemAtrapalharAsOutras() throws Exception {
        try (CentralDeNotificacoes central = new CentralDeNotificacoes()) {
            BlockingQueue<TipoMudanca> saudavel = new LinkedBlockingQueue<>();
            OuvinteDeMudancas caida = _ -> {
                throw new RemoteException("estação fechada");
            };
            OuvinteDeMudancas ativa = saudavel::add;

            central.inscrever(caida);
            central.inscrever(ativa);
            assertEquals(2, central.quantidadeInscritos());

            central.notificar(TipoMudanca.ESTOQUE);

            assertEquals(TipoMudanca.ESTOQUE, saudavel.poll(2, TimeUnit.SECONDS));
            long limite = System.currentTimeMillis() + 2000;
            while (central.quantidadeInscritos() > 1 && System.currentTimeMillis() < limite) {
                Thread.sleep(20);
            }
            assertEquals(1, central.quantidadeInscritos());
        }
    }
}

package coreerp.principal;

import coreerp.comum.NotificacaoRemoto;
import coreerp.comum.OuvinteDeMudancas;
import coreerp.comum.TipoMudanca;
import org.junit.jupiter.api.Test;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaLogadaMudancaTest {

    @Test
    void pedidosAvisaPedidosCozinhaDashboardFinanceiroEstoqueEClientes() {
        assertTrue(AreaLogada.moduloInteressado(Modulo.PEDIDOS, TipoMudanca.PEDIDOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.COZINHA, TipoMudanca.PEDIDOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.DASHBOARD, TipoMudanca.PEDIDOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.FINANCEIRO, TipoMudanca.PEDIDOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.ESTOQUE, TipoMudanca.PEDIDOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.CLIENTES, TipoMudanca.PEDIDOS));
        assertFalse(AreaLogada.moduloInteressado(Modulo.FORNECEDORES, TipoMudanca.PEDIDOS));
        assertFalse(AreaLogada.moduloInteressado(Modulo.RH, TipoMudanca.PEDIDOS));
    }

    @Test
    void usuariosAvisaApenasRhEConfiguracoes() {
        assertTrue(AreaLogada.moduloInteressado(Modulo.RH, TipoMudanca.USUARIOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.CONFIGURACOES, TipoMudanca.USUARIOS));
        assertFalse(AreaLogada.moduloInteressado(Modulo.PEDIDOS, TipoMudanca.USUARIOS));
        assertFalse(AreaLogada.moduloInteressado(Modulo.COZINHA, TipoMudanca.USUARIOS));
    }

    @Test
    void produtosEEstoqueAvisamConfiguracoesPorCausaDoCardapioDeAdicionais() {
        assertTrue(AreaLogada.moduloInteressado(Modulo.CONFIGURACOES, TipoMudanca.PRODUTOS));
        assertTrue(AreaLogada.moduloInteressado(Modulo.CONFIGURACOES, TipoMudanca.ESTOQUE));
        assertTrue(AreaLogada.moduloInteressado(Modulo.PRODUTOS, TipoMudanca.PRODUTOS));
        assertFalse(AreaLogada.moduloInteressado(Modulo.RH, TipoMudanca.PRODUTOS));
    }

    @Test
    void assinaturaSeInscreveRecebeAvisoESeDesinscreveAoFechar() throws Exception {
        CopyOnWriteArrayList<OuvinteDeMudancas> inscritos = new CopyOnWriteArrayList<>();
        CountDownLatch inscreveu = new CountDownLatch(1);
        NotificacaoRemoto servidorFalso = new NotificacaoRemoto() {
            @Override
            public void inscrever(OuvinteDeMudancas ouvinte) {
                inscritos.add(ouvinte);
                inscreveu.countDown();
            }

            @Override
            public void desinscrever(OuvinteDeMudancas ouvinte) {
                inscritos.remove(ouvinte);
            }
        };

        BlockingQueue<TipoMudanca> recebidos = new LinkedBlockingQueue<>();
        AssinaturaDeMudancas assinatura = AssinaturaDeMudancas.iniciar(servidorFalso, recebidos::add);
        assertNotNull(assinatura);
        try {
            assertTrue(inscreveu.await(2, TimeUnit.SECONDS));
            assertEquals(1, inscritos.size());

            inscritos.get(0).mudou(TipoMudanca.CLIENTES);
            assertEquals(TipoMudanca.CLIENTES, recebidos.poll(2, TimeUnit.SECONDS));
        } finally {
            assinatura.close();
        }
        assertTrue(inscritos.isEmpty());
    }
}

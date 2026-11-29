package coreerp.servidor;

import coreerp.pagamento.dao.PagamentoHibernateDAO;
import coreerp.pagamento.model.Pagamento;
import coreerp.pagamento.service.PagamentoService;
import coreerp.pagamento.service.TaxasDePagamento;
import coreerp.pedido.dao.PedidoHibernateDAO;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.Pedido;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes contra o PostgreSQL de verdade. Só rodam com {@code -Dcoreerp.banco.testar=true}, porque
 * nem toda máquina do grupo tem o banco instalado. Usam a mesma configuração do servidor
 * ({@link ConfiguracaoBanco#lerDoAmbiente()}).
 */
@EnabledIfSystemProperty(named = "coreerp.banco.testar", matches = "true")
class PersistenciaPostgresTest {

    @Test
    void entidadesDoPersistenceXmlBatemComAsTabelasDoBanco() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            assertTrue(persistencia.descricaoDoBanco().startsWith("PostgreSQL"));
        }
    }

    @Test
    void leOsDadosDeTesteDoBanco() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            long insumos = persistencia.consultar(em ->
                    em.createQuery("select count(i) from Insumo i", Long.class).getSingleResult());
            long produtos = persistencia.consultar(em ->
                    em.createQuery("select count(p) from Produto p", Long.class).getSingleResult());

            assertTrue(insumos > 0, "a tabela insumo está vazia: rode o 03_dados.sql");
            assertTrue(produtos > 0, "a tabela produto está vazia: rode o 03_dados.sql");
        }
    }

    /**
     * Lê as 3 pessoas da loja que o {@code 03_dados.sql} grava, como no escopo (seção 1.1 e RN01):
     * José e Leonor no papel Operacional e Lucas, que acumula Administrativo e Super Admin, no
     * Super Admin. Funcionários cadastrados depois pela tela vêm em seguida e não atrapalham.
     */
    @Test
    void leOsTresFuncionariosDaLojaComOsPapeisDoEscopo() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            List<Funcionario> funcionarios = persistencia.consultar(em ->
                    em.createQuery("select f from Funcionario f order by f.idFuncionario", Funcionario.class)
                            .setMaxResults(3).getResultList());

            assertEquals(3, funcionarios.size(), "a tabela funcionario não tem os 3 da loja: rode o 03_dados.sql");
            assertEquals(List.of("jose", "leonor", "lucas"), funcionarios.stream().map(Funcionario::getLogin).toList());
            assertEquals(List.of(Papel.OPERACIONAL, Papel.OPERACIONAL, Papel.SUPER_ADMIN),
                    funcionarios.stream().map(Funcionario::getPapel).toList());
            assertEquals(List.of("Produção", "Atendimento", "Administrativo"),
                    funcionarios.stream().map(f -> f.getSetor().getNome()).toList());
            assertEquals(List.of("Confeiteiro Chefe", "Atendente", "Gerente Administrativo"),
                    funcionarios.stream().map(f -> f.getCargo().getNome()).toList());
        }
    }

    /**
     * Lê os pedidos de exemplo com o cliente, o endereço e os itens. O {@code 03_dados.sql} grava a
     * venda de balcão como {@code PRONTA_ENTREGA}, e o pedido 1 é o bolo de aniversário da Ana
     * (1 bolo de R$ 89,90 e 12 brigadeiros de R$ 8,50).
     */
    @Test
    void leOsPedidosComClienteEnderecoEItens() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            List<Pedido> pedidos = persistencia.consultar(em ->
                    em.createQuery("select p from Pedido p order by p.idPedido", Pedido.class).getResultList());

            assertFalse(pedidos.isEmpty(), "a tabela pedido está vazia: rode o 03_dados.sql");
            assertTrue(pedidos.stream().allMatch(p -> p.getCliente() != null && !p.getItens().isEmpty()));
            assertTrue(pedidos.stream().anyMatch(p -> p.getTipoPedido() == TipoPedido.BALCAO));
            assertEquals(new BigDecimal("191.90"), pedidos.get(0).calcularTotal());
            assertEquals(pedidos.get(0).getCliente().getIdCliente(),
                    pedidos.get(0).getEndereco().getCliente().getIdCliente());
        }
    }

    /**
     * Lê os pagamentos de exemplo pelo {@link PagamentoService}. No {@code 03_dados.sql}, o pedido 3
     * tem um sinal de R$ 153,00 no Pix e a quitação de R$ 153,00 no crédito, com taxa de R$ 5,36.
     */
    @Test
    void leOsPagamentosDoPedidoComATaxa() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            PagamentoService pagamentos = new PagamentoService(new PagamentoHibernateDAO(persistencia.fabrica()),
                    new PedidoHibernateDAO(persistencia.fabrica()), TaxasDePagamento.padrao(), Clock.systemDefaultZone());

            List<Pagamento> doPedido3 = pagamentos.listarDoPedido(3);

            assertEquals(2, doPedido3.size(), "o pedido 3 não tem os 2 pagamentos: rode o 03_dados.sql");
            assertEquals(new BigDecimal("306.00"), pagamentos.totalPago(3));
            assertEquals(new BigDecimal("5.36"), doPedido3.get(1).getTaxaAplicada());
            assertEquals(new BigDecimal("147.64"), doPedido3.get(1).getValorLiquido());
        }
    }
}

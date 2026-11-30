package coreerp.financeiro.dao;

import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.model.ContaPagar;
import coreerp.financeiro.model.ContaReceber;
import coreerp.pagamento.dao.PagamentoHibernateDAO;
import coreerp.pedido.dao.PedidoHibernateDAO;
import coreerp.servidor.ConfiguracaoBanco;
import coreerp.servidor.Persistencia;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * O Financeiro lido do PostgreSQL de verdade, com os dados do {@code 03_dados.sql}: as despesas da
 * tabela {@code despesa} e as contas a receber pelos pedidos e pagamentos. Só roda com
 * {@code -Dcoreerp.banco.testar=true} e não grava nada.
 */
@EnabledIfSystemProperty(named = "coreerp.banco.testar", matches = "true")
class FinanceiroPostgresTest {

    private Persistencia persistencia;

    @BeforeEach
    void conectar() {
        persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente());
    }

    @AfterEach
    void fechar() {
        persistencia.close();
    }

    @Test
    void despesasDoBancoComCategoriaSetorESituacao() {
        List<ContaPagar> despesas = new ContaPagarHibernateDAO(persistencia.fabrica()).listarTodas();

        assertFalse(despesas.isEmpty(), "sem despesas: rode o 03_dados.sql");
        ContaPagar aluguel = despesas.get(0);
        assertEquals("Aluguel", aluguel.getDescricao());
        assertEquals(CategoriaDespesa.ALUGUEL, aluguel.getCategoria());
        assertEquals(SituacaoConta.PAGA, aluguel.getSituacao());
        assertEquals(new BigDecimal("2400.00"), aluguel.getValor());
        assertEquals(4, aluguel.getIdSetor());
    }

    @Test
    void cadaPedidoDoBancoEhUmaContaAReceber() {
        ContaReceberPelosPedidosDAO dao = new ContaReceberPelosPedidosDAO(
                new PedidoHibernateDAO(persistencia.fabrica())::listarPedidos,
                new PagamentoHibernateDAO(persistencia.fabrica())::listarTodos,
                (idPedido, valor, forma, tipo) -> {
                    throw new AssertionError("este teste não grava pagamentos");
                });

        List<ContaReceber> contas = dao.listarTodas();

        assertFalse(contas.isEmpty(), "sem pedidos: rode o 03_dados.sql");
        assertEquals(contas.size(), contas.stream().map(ContaReceber::getIdPedido).distinct().count());
        for (ContaReceber conta : contas) {
            BigDecimal esperado = conta.getSituacao() == SituacaoConta.CANCELADA ? BigDecimal.ZERO
                    : conta.getValorTotal().subtract(conta.getValorRecebido()).max(BigDecimal.ZERO);
            assertEquals(esperado, conta.getSaldo());
        }
        assertEquals(1, contas.stream().filter(c -> c.getSituacao() == SituacaoConta.CANCELADA).count());
    }
}

package coreerp.dashboard.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.DiaDoResultadoDTO;
import coreerp.dashboard.ProdutoVendidoDTO;
import coreerp.dashboard.ResultadoDoPeriodoDTO;
import coreerp.dashboard.SaldoAReceberDTO;
import coreerp.pedido.StatusPedido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ResultadoServiceTest {

    private static final LocalDate PRIMEIRO = LocalDate.of(2026, 11, 1);
    private static final LocalDate ULTIMO = LocalDate.of(2026, 11, 30);

    private final CenarioDoResultado cenario = new CenarioDoResultado();
    private final ResultadoService service = cenario.service();

    @Test
    void resultadoDoMesComAsContasFeitasAMao() {
        ResultadoDoPeriodoDTO mes = service.resultadoEntre(PRIMEIRO, ULTIMO);

        assertEquals(3, mes.pedidos());
        assertEquals(1, mes.entregas());
        assertEquals(2, mes.retiradas());
        assertEquals(new BigDecimal("175.00"), mes.faturamento());
        assertEquals(new BigDecimal("19.50"), mes.custoInsumos());
        assertEquals(new BigDecimal("155.50"), mes.lucroBruto());
        assertEquals(new BigDecimal("2.55"), mes.taxasDePagamento());
        assertEquals(new BigDecimal("10.00"), mes.custoDeEntrega());
        assertEquals(new BigDecimal("100.00"), mes.gastosGerais());
        assertEquals(new BigDecimal("42.95"), mes.lucroLiquido());
        assertEquals(new BigDecimal("88.9"), mes.margemBruta());
        assertEquals(new BigDecimal("58.33"), mes.ticketMedio());
    }

    @Test
    void contagemPorStatusIncluiOCanceladoQueFicaForaDasContas() {
        ResultadoDoPeriodoDTO mes = service.resultadoEntre(PRIMEIRO, ULTIMO);

        assertEquals(1, mes.quantosEm(StatusPedido.PRONTO));
        assertEquals(1, mes.quantosEm(StatusPedido.CONCLUIDO));
        assertEquals(1, mes.quantosEm(StatusPedido.CANCELADO));
        assertEquals(1, mes.quantosEm(StatusPedido.AGUARDANDO_PAGAMENTO));
        assertEquals(0, mes.quantosEm(StatusPedido.EM_ROTA));
    }

    @Test
    void cadaDiaDoPeriodoTemOFaturamentoEOLucroBruto() {
        List<DiaDoResultadoDTO> dias = service.resultadoEntre(PRIMEIRO, ULTIMO).dias();

        assertEquals(30, dias.size());
        assertEquals(new DiaDoResultadoDTO(ULTIMO, new BigDecimal("145.00"), new BigDecimal("125.50")), dias.get(29));
        assertEquals(new DiaDoResultadoDTO(LocalDate.of(2026, 11, 28), new BigDecimal("30.00"), new BigDecimal("30.00")),
                dias.get(27));
        assertEquals(new DiaDoResultadoDTO(PRIMEIRO, new BigDecimal("0.00"), new BigDecimal("0.00")), dias.get(0));
    }

    @Test
    void produtosDoQueMaisFaturouParaOQueMenosFaturou() {
        List<ProdutoVendidoDTO> produtos = service.resultadoEntre(PRIMEIRO, ULTIMO).produtos();

        assertEquals(List.of(
                new ProdutoVendidoDTO(1, "Bolo", 2, new BigDecimal("100.00"), new BigDecimal("12.00")),
                new ProdutoVendidoDTO(2, "Brigadeiro", 15, new BigDecimal("30.00"), new BigDecimal("7.50")),
                new ProdutoVendidoDTO(3, "Torta", 1, new BigDecimal("30.00"), new BigDecimal("0.00"))), produtos);
        assertEquals(new BigDecimal("88.0"), produtos.get(0).margem());
        assertEquals(new BigDecimal("0.50"), produtos.get(1).custoUnitario());
    }

    @Test
    void diaSemPedidoEGastoDaZero() {
        ResultadoDoPeriodoDTO vazio = service.resultadoEntre(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1));

        assertEquals(0, vazio.pedidos());
        assertEquals(new BigDecimal("0.00"), vazio.lucroLiquido());
        assertEquals(new BigDecimal("0.0"), vazio.margemBruta());
        assertEquals(new BigDecimal("0.00"), vazio.ticketMedio());
    }

    @Test
    void saldosAReceberDosPedidosEmAbertoDeQualquerData() {
        List<SaldoAReceberDTO> saldos = service.saldosAReceber();

        assertEquals(List.of(4, 5), saldos.stream().map(SaldoAReceberDTO::idPedido).toList());
        assertEquals(new BigDecimal("50.00"), saldos.get(0).saldo());
        assertEquals(new BigDecimal("6.00"), saldos.get(1).saldo());
        assertEquals("Davi", saldos.get(0).cliente());
    }

    @Test
    void periodoErradoERecusado() {
        assertThrows(RegraDeNegocioException.class, () -> service.resultadoEntre(ULTIMO, PRIMEIRO));
        assertThrows(RegraDeNegocioException.class, () -> service.resultadoEntre(null, ULTIMO));
        assertEquals("Escolha um período de até 366 dias.", assertThrows(RegraDeNegocioException.class,
                () -> service.resultadoEntre(LocalDate.of(2025, 1, 1), ULTIMO)).getMessage());
    }
}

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
import coreerp.cliente.model.Cliente;
import coreerp.insumo.model.Insumo;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.enums.TipoPersonalizacao;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.model.Personalizacao;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ResultadoServiceTest {

    private static final LocalDate PRIMEIRO = LocalDate.of(2026, 11, 1);
    private static final LocalDate ULTIMO = LocalDate.of(2026, 11, 30);

    private final CenarioDoResultado cenario = new CenarioDoResultado();
    private final ResultadoService service = cenario.service();

    @Test
    void personalizacaoSomaOCustoDoIngredienteAcrescentadoEDescontaODoTirado() {
        Insumo farinha = insumo(1, "Farinha", "2.0000");
        Insumo ovo = insumo(2, "Ovo", "0.9000");
        Insumo granulado = insumo(3, "Granulado", "0.0300");
        Produto bolo = new Produto(1, "Bolo", new BigDecimal("50.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("3.000")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2.000")));
        ItemPedido personalizado = new ItemPedido(1, 2, new BigDecimal("50.00"));
        personalizado.adicionarPersonalizacao(new Personalizacao(3, "Granulado", TipoPersonalizacao.ADICIONAR,
                new BigDecimal("20.000"), new BigDecimal("1.00")));
        personalizado.adicionarPersonalizacao(new Personalizacao(2, "Ovo", TipoPersonalizacao.REMOVER,
                new BigDecimal("2.000"), BigDecimal.ZERO));
        Pedido pedido = new Pedido();
        pedido.setIdPedido(1);
        pedido.setCliente(new Cliente("Ana", "52998224725", null));
        pedido.setDataHoraPedido(ULTIMO.atTime(10, 0));
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.adicionarItem(personalizado);
        ResultadoService comInsumos = new ResultadoService(() -> List.of(pedido), id -> List.of(), List::of,
                () -> List.of(bolo), (inicio, fim) -> BigDecimal.ZERO, () -> List.of(granulado));

        ResultadoDoPeriodoDTO dia = comInsumos.resultadoEntre(ULTIMO, ULTIMO);

        assertEquals(new BigDecimal("102.00"), dia.faturamento());
        assertEquals(new BigDecimal("13.20"), dia.custoInsumos());
    }

    private static Insumo insumo(int id, String nome, String custo) {
        Insumo insumo = new Insumo(nome, "un", BigDecimal.ONE, new BigDecimal(custo));
        insumo.setIdInsumo(id);
        return insumo;
    }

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

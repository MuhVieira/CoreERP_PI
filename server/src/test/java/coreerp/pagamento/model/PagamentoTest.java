package coreerp.pagamento.model;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PagamentoTest {

    private static final LocalDateTime HOJE = LocalDateTime.of(2026, 11, 27, 10, 30);

    private static Pagamento pagamento(String valor, FormaPagamento forma, String percentual) {
        return new Pagamento(1, valor == null ? null : new BigDecimal(valor), forma, TipoPagamento.QUITACAO,
                percentual == null ? null : new BigDecimal(percentual), HOJE);
    }

    @Test
    void descontaATaxaDaFormaDePagamentoNoValorLiquido() {
        Pagamento pagamento = pagamento("150.00", FormaPagamento.CARTAO_DEBITO, "2");

        assertEquals(new BigDecimal("150.00"), pagamento.getValorPago());
        assertEquals(new BigDecimal("3.00"), pagamento.getTaxaAplicada());
        assertEquals(new BigDecimal("147.00"), pagamento.getValorLiquido());
    }

    @Test
    void arredondaATaxaComDuasCasasComoNosDadosDoBanco() {
        assertEquals(new BigDecimal("5.36"), pagamento("153.00", FormaPagamento.CARTAO_CREDITO, "3.5").getTaxaAplicada());
        assertEquals(new BigDecimal("4.20"), pagamento("419.50", FormaPagamento.BOLETO, "1").getTaxaAplicada());
        assertEquals(new BigDecimal("2.16"), pagamento("144.00", FormaPagamento.CARTAO_DEBITO, "1.5").getTaxaAplicada());
    }

    @Test
    void formaSemTaxaDeixaOLiquidoIgualAoValorPago() {
        Pagamento pagamento = pagamento("44.95", FormaPagamento.PIX, "0");

        assertEquals(new BigDecimal("0.00"), pagamento.getTaxaAplicada());
        assertEquals(new BigDecimal("44.95"), pagamento.getValorLiquido());
    }

    @Test
    void guardaOValorComDuasCasas() {
        assertEquals(new BigDecimal("50.00"), pagamento("50", FormaPagamento.DINHEIRO, "0").getValorPago());
        assertEquals(new BigDecimal("10.50"), pagamento("10.500", FormaPagamento.DINHEIRO, "0").getValorPago());
    }

    @Test
    void guardaOPedidoOTipoEADataEHora() {
        Pagamento pagamento = new Pagamento(7, new BigDecimal("112.40"), FormaPagamento.PIX, TipoPagamento.SINAL,
                BigDecimal.ZERO, HOJE);

        assertEquals(7, pagamento.getIdPedido());
        assertEquals(TipoPagamento.SINAL, pagamento.getTipoPagamento());
        assertEquals(FormaPagamento.PIX, pagamento.getFormaPagamento());
        assertEquals(HOJE, pagamento.getDataHoraPagamento());
    }

    @Test
    void recusaValorVazioZeroOuNegativo() {
        assertThrows(RegraDeNegocioException.class, () -> pagamento(null, FormaPagamento.PIX, "0"));
        assertThrows(RegraDeNegocioException.class, () -> pagamento("0.00", FormaPagamento.PIX, "0"));
        assertThrows(RegraDeNegocioException.class, () -> pagamento("-10.00", FormaPagamento.PIX, "0"));
    }

    @Test
    void recusaValorComMaisDeDuasCasas() {
        assertThrows(RegraDeNegocioException.class, () -> pagamento("10.005", FormaPagamento.PIX, "0"));
    }

    @Test
    void recusaFormaTipoOuDataQueFaltam() {
        assertThrows(RegraDeNegocioException.class, () -> pagamento("10.00", null, "0"));
        assertThrows(RegraDeNegocioException.class, () -> new Pagamento(1, BigDecimal.TEN, FormaPagamento.PIX,
                null, BigDecimal.ZERO, HOJE));
        assertThrows(RegraDeNegocioException.class, () -> new Pagamento(1, BigDecimal.TEN, FormaPagamento.PIX,
                TipoPagamento.SINAL, BigDecimal.ZERO, null));
    }

    @Test
    void recusaTaxaForaDeZeroACem() {
        assertThrows(RegraDeNegocioException.class, () -> pagamento("10.00", FormaPagamento.PIX, null));
        assertThrows(RegraDeNegocioException.class, () -> pagamento("10.00", FormaPagamento.PIX, "-1"));
        assertThrows(RegraDeNegocioException.class, () -> pagamento("10.00", FormaPagamento.PIX, "100.01"));
    }

    @Test
    void formasDePagamentoSaoAsMesmasDoCheckDoBanco() {
        List<String> doBanco = List.of("DINHEIRO", "PIX", "CARTAO_CREDITO", "CARTAO_DEBITO", "BOLETO");

        assertEquals(doBanco, Arrays.stream(FormaPagamento.values()).map(Enum::name).toList());
    }

    @Test
    void tiposDePagamentoSaoOsMesmosDosDadosDoBanco() {
        List<String> doBanco = List.of("SINAL", "INTEGRAL", "QUITACAO");

        assertEquals(doBanco, Arrays.stream(TipoPagamento.values()).map(Enum::name).toList());
    }
}

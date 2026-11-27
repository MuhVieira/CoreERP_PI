package coreerp.pagamento.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TaxasDePagamentoTest {

    private static Map<FormaPagamento, BigDecimal> todasCom(String percentual) {
        Map<FormaPagamento, BigDecimal> taxas = new EnumMap<>(FormaPagamento.class);
        for (FormaPagamento forma : FormaPagamento.values()) {
            taxas.put(forma, new BigDecimal(percentual));
        }
        return taxas;
    }

    @Test
    void padraoTemAsTaxasDosDadosDoBanco() {
        TaxasDePagamento taxas = TaxasDePagamento.padrao();

        assertEquals(0, taxas.percentualDe(FormaPagamento.DINHEIRO).signum());
        assertEquals(0, taxas.percentualDe(FormaPagamento.PIX).signum());
        assertEquals(0, new BigDecimal("3.5").compareTo(taxas.percentualDe(FormaPagamento.CARTAO_CREDITO)));
        assertEquals(0, new BigDecimal("1.5").compareTo(taxas.percentualDe(FormaPagamento.CARTAO_DEBITO)));
        assertEquals(0, BigDecimal.ONE.compareTo(taxas.percentualDe(FormaPagamento.BOLETO)));
    }

    @Test
    void recusaQuandoFaltaATaxaDeUmaForma() {
        Map<FormaPagamento, BigDecimal> taxas = todasCom("1");
        taxas.remove(FormaPagamento.BOLETO);

        assertThrows(RegraDeNegocioException.class, () -> new TaxasDePagamento(taxas));
        assertThrows(RegraDeNegocioException.class, () -> new TaxasDePagamento(null));
    }

    @Test
    void recusaTaxaForaDeZeroACem() {
        assertThrows(RegraDeNegocioException.class, () -> new TaxasDePagamento(todasCom("-0.5")));
        assertThrows(RegraDeNegocioException.class, () -> new TaxasDePagamento(todasCom("101")));
    }

    @Test
    void naoMudaQuandoOMapaDeOrigemMuda() {
        Map<FormaPagamento, BigDecimal> origem = todasCom("2");
        TaxasDePagamento taxas = new TaxasDePagamento(origem);
        origem.put(FormaPagamento.PIX, new BigDecimal("50"));

        assertEquals(new BigDecimal("2"), taxas.percentualDe(FormaPagamento.PIX));
        assertThrows(UnsupportedOperationException.class,
                () -> taxas.percentuais().put(FormaPagamento.PIX, BigDecimal.ZERO));
    }
}

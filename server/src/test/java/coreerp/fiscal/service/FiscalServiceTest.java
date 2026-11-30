package coreerp.fiscal.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.service.CenarioDoResultadoPublico;
import coreerp.fiscal.NotaFiscalDTO;
import coreerp.fiscal.ResumoFiscalDTO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FiscalServiceTest {

    private static final LocalDate PRIMEIRO = LocalDate.of(2026, 11, 1);
    private static final LocalDate ULTIMO = LocalDate.of(2026, 11, 30);

    private static Pedido pedidoNo(StatusPedido status) {
        Pedido pedido = new Pedido();
        if (status == StatusPedido.CONCLUIDO) {
            pedido.avancarPara(StatusPedido.EM_PRODUCAO);
            pedido.avancarPara(StatusPedido.PRONTO);
            pedido.avancarPara(StatusPedido.CONCLUIDO);
        }
        return pedido;
    }

    @Test
    void resumoComImpostoEstimadoPelaAliquota() {
        FiscalService service = new FiscalService(CenarioDoResultadoPublico.service(),
                (inicio, fim) -> new BigDecimal("100"), id -> null, EmissorFiscal.NENHUM);

        ResumoFiscalDTO resumo = service.resumo(PRIMEIRO, ULTIMO, new BigDecimal("6"));

        assertEquals(new BigDecimal("175.00"), resumo.receitas());
        assertEquals(new BigDecimal("100.00"), resumo.despesas());
        assertEquals(new BigDecimal("6.00"), resumo.aliquota());
        assertEquals(new BigDecimal("10.50"), resumo.impostoEstimado());
        assertEquals(new BigDecimal("64.50"), resumo.resultado());
    }

    @Test
    void aliquotaForaDeZeroACemERecusada() {
        FiscalService service = new FiscalService(CenarioDoResultadoPublico.service(),
                (inicio, fim) -> BigDecimal.ZERO, id -> null, EmissorFiscal.NENHUM);

        assertEquals("Informe a alíquota em porcentagem, de 0 a 100.", assertThrows(RegraDeNegocioException.class,
                () -> service.resumo(PRIMEIRO, ULTIMO, new BigDecimal("100.01"))).getMessage());
        assertThrows(RegraDeNegocioException.class, () -> service.resumo(PRIMEIRO, ULTIMO, null));
    }

    @Test
    void semEmissorLigadoANotaERecusadaComMensagemClara() {
        FiscalService service = new FiscalService(CenarioDoResultadoPublico.service(), (inicio, fim) -> BigDecimal.ZERO,
                id -> id == 1 ? pedidoNo(StatusPedido.CONCLUIDO) : id == 2 ? pedidoNo(StatusPedido.AGUARDANDO_PAGAMENTO) : null,
                EmissorFiscal.NENHUM);

        assertEquals("A emissão de nota ainda não está ligada a um emissor (SEFAZ).",
                assertThrows(RegraDeNegocioException.class, () -> service.emitirNota(1)).getMessage());
        assertEquals("Só dá para emitir a nota de um pedido concluído.",
                assertThrows(RegraDeNegocioException.class, () -> service.emitirNota(2)).getMessage());
        assertEquals("O pedido #3 não foi encontrado.",
                assertThrows(RegraDeNegocioException.class, () -> service.emitirNota(3)).getMessage());
    }

    @Test
    void comEmissorLigadoDevolveANota() {
        NotaFiscalDTO nota = new NotaFiscalDTO(1, "123", "3".repeat(44), LocalDateTime.of(2026, 11, 30, 12, 0));
        FiscalService service = new FiscalService(CenarioDoResultadoPublico.service(), (inicio, fim) -> BigDecimal.ZERO,
                id -> pedidoNo(StatusPedido.CONCLUIDO), pedido -> nota);

        assertEquals(nota, service.emitirNota(1));
    }
}

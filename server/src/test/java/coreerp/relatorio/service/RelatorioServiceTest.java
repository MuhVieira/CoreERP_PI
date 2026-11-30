package coreerp.relatorio.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.service.CenarioDoResultadoPublico;
import coreerp.relatorio.MargemDoPedidoDTO;
import coreerp.relatorio.TipoDeRelatorio;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RelatorioServiceTest {

    private static final LocalDate PRIMEIRO = LocalDate.of(2026, 11, 1);
    private static final LocalDate ULTIMO = LocalDate.of(2026, 11, 30);

    private final RelatorioService service = new RelatorioService(CenarioDoResultadoPublico.service());

    @Test
    void margemDeCadaPedidoPelaRn05() {
        List<MargemDoPedidoDTO> margens = service.margemPorPedido(PRIMEIRO, ULTIMO);

        assertEquals(List.of(2, 1, 5), margens.stream().map(MargemDoPedidoDTO::idPedido).toList());
        MargemDoPedidoDTO entrega = margens.get(1);
        assertEquals(new BigDecimal("135.00"), entrega.receita());
        assertEquals(new BigDecimal("17.00"), entrega.custoInsumos());
        assertEquals(new BigDecimal("2.10"), entrega.taxas());
        assertEquals(new BigDecimal("10.00"), entrega.custoEntrega());
        assertEquals(new BigDecimal("105.90"), entrega.lucro());
        assertEquals(new BigDecimal("78.4"), entrega.margem());
    }

    @Test
    void csvComPontoEVirgulaEVirgulaDecimal() {
        assertEquals("""
                produto;quantidade;receita;custo_insumos;lucro_bruto;margem_percentual
                Bolo;2;100,00;12,00;88,00;88,0
                Brigadeiro;15;30,00;7,50;22,50;75,0
                Torta;1;30,00;0,00;30,00;100,0
                """, service.exportarCsv(TipoDeRelatorio.VENDAS_POR_PRODUTO, PRIMEIRO, ULTIMO));
        assertEquals("""
                pedido;cliente;data;receita;custo_insumos;taxas;custo_entrega;lucro;margem_percentual
                2;Bia;28/11/2026 14:00;30,00;0,00;0,45;0,00;29,55;98,5
                1;Ana;30/11/2026 10:00;135,00;17,00;2,10;10,00;105,90;78,4
                5;Eva;30/11/2026 11:00;10,00;2,50;0,00;0,00;7,50;75,0
                """, service.exportarCsv(TipoDeRelatorio.MARGEM_POR_PEDIDO, PRIMEIRO, ULTIMO));
        String porDia = service.exportarCsv(TipoDeRelatorio.VENDAS_POR_DIA, LocalDate.of(2026, 11, 29), ULTIMO);
        assertEquals("dia;faturamento;lucro_bruto\n29/11/2026;0,00;0,00\n30/11/2026;145,00;125,50\n", porDia);
    }

    @Test
    void semTipoOuComPeriodoErradoERecusado() {
        assertThrows(RegraDeNegocioException.class, () -> service.exportarCsv(null, PRIMEIRO, ULTIMO));
        assertThrows(RegraDeNegocioException.class, () -> service.margemPorPedido(ULTIMO, PRIMEIRO));
    }
}

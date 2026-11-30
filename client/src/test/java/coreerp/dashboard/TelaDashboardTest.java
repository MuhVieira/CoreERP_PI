package coreerp.dashboard;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TelaDashboardTest {

    private static ResultadoDoPeriodoDTO resultado(int pedidos, String faturamento) {
        LocalDate hoje = LocalDate.of(2026, 11, 30);
        BigDecimal zero = new BigDecimal("0.00");
        return new ResultadoDoPeriodoDTO(hoje, hoje, pedidos, 0, pedidos, new BigDecimal(faturamento), zero, zero, zero,
                zero, Map.of(), List.of(), List.of());
    }

    @Test
    void textoDosPedidosComOTicketMedio() {
        assertEquals("nenhum pedido no período", TelaDashboard.textoDosPedidos(resultado(0, "0.00")));
        assertEquals("1 pedido · ticket médio R$ 95,00", TelaDashboard.textoDosPedidos(resultado(1, "95.00")));
        assertEquals("3 pedidos · ticket médio R$ 58,33", TelaDashboard.textoDosPedidos(resultado(3, "175.00")));
    }
}

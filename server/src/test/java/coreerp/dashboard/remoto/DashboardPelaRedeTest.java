package coreerp.dashboard.remoto;

import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.DashboardRemoto;
import coreerp.dashboard.PainelDTO;
import coreerp.dashboard.PeriodoDoPainel;
import coreerp.dashboard.service.CenarioDoResultadoPublico;
import coreerp.servidor.ServidorRmi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * O painel pela rede, com RMI de verdade numa porta livre e o relógio do servidor fixo em 30/11/2026.
 */
class DashboardPelaRedeTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private ServidorRmi servidor;
    private DashboardRemoto remoto;

    @BeforeEach
    void subirServidor() throws Exception {
        Clock relogio = Clock.fixed(LocalDateTime.of(2026, 11, 30, 18, 0).atZone(FUSO).toInstant(), FUSO);
        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(DashboardRemoto.class, new DashboardRemotoImpl(CenarioDoResultadoPublico.service(), relogio));
        remoto = (DashboardRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(DashboardRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void periodosContadosPeloDiaDoServidor() throws Exception {
        PainelDTO hoje = remoto.painel(PeriodoDoPainel.HOJE);
        PainelDTO semana = remoto.painel(PeriodoDoPainel.SETE_DIAS);
        PainelDTO mes = remoto.painel(PeriodoDoPainel.MES);

        assertEquals(LocalDate.of(2026, 11, 30), hoje.resultado().inicio());
        assertEquals(2, hoje.resultado().pedidos());
        assertEquals(new BigDecimal("145.00"), hoje.resultado().faturamento());
        assertEquals(new BigDecimal("0.00"), hoje.resultado().gastosGerais());
        assertEquals(LocalDate.of(2026, 11, 24), semana.resultado().inicio());
        assertEquals(7, semana.resultado().dias().size());
        assertEquals(new BigDecimal("42.95"), mes.resultado().lucroLiquido());
        assertEquals(new BigDecimal("56.00"), mes.totalAReceber());
        assertEquals(LocalDateTime.of(2026, 11, 30, 18, 0), mes.calculadoEm());
    }

    @Test
    void resultadoEntreDatasERecusaPeloServidor() throws Exception {
        assertEquals(new BigDecimal("175.00"), remoto.resultadoEntre(LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)).faturamento());
        assertThrows(RegraDeNegocioException.class, () -> remoto.painel(null));
        assertThrows(RegraDeNegocioException.class, () -> remoto.resultadoEntre(LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 11, 1)));
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

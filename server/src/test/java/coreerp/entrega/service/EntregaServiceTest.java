package coreerp.entrega.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.entrega.dao.EntregaEmMemoriaDAO;
import coreerp.entrega.model.Entrega;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntregaServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 15, 0);

    private final Map<Integer, Pedido> pedidos = new HashMap<>();
    private final List<Integer> emRota = new ArrayList<>();
    private EntregaEmMemoriaDAO dao;
    private EntregaService service;

    @BeforeEach
    void preparar() {
        dao = new EntregaEmMemoriaDAO();
        service = new EntregaService(dao, pedidos::get, Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));
        pedidos.put(8, pedido(8, FormaEntrega.ENTREGA, StatusPedido.PRONTO));
        pedidos.put(9, pedido(9, FormaEntrega.RETIRADA, StatusPedido.PRONTO));
        pedidos.put(10, pedido(10, FormaEntrega.ENTREGA, StatusPedido.EM_PRODUCAO));
    }

    @Test
    void saidaGravaAEntregaComAHoraDoServidorEPassaOPedidoParaEmRota() {
        Entrega entrega = service.registrarSaida(8, "  Diego Martins  ", new BigDecimal("9"), new BigDecimal("14.00"),
                emRota::add);

        assertTrue(entrega.getIdEntrega() > 0);
        assertEquals("Diego Martins", entrega.getEntregador());
        assertEquals(new BigDecimal("9.00"), entrega.getCustoEntrega());
        assertEquals(new BigDecimal("14.00"), entrega.getTaxaCobradaCliente());
        assertEquals(AGORA, entrega.getDataHoraSaida());
        assertEquals(List.of(8), emRota);
        assertEquals(entrega, service.buscarDoPedido(8));
    }

    @Test
    void valoresVaziosValemZero() {
        Entrega entrega = service.registrarSaida(8, "Diego", null, null, emRota::add);

        assertEquals(new BigDecimal("0.00"), entrega.getCustoEntrega());
        assertEquals(new BigDecimal("0.00"), entrega.getTaxaCobradaCliente());
    }

    @Test
    void entregaCombinadaAntesECompletadaNaSaidaSemCriarOutra() {
        dao.salvar(new Entrega(8, "Diego", new BigDecimal("9.00"), new BigDecimal("14.00")));

        Entrega entrega = service.registrarSaida(8, "Rafael", new BigDecimal("10.00"), new BigDecimal("14.00"),
                emRota::add);

        assertEquals(1, dao.listarTodas().size());
        assertEquals("Rafael", entrega.getEntregador());
        assertEquals(AGORA, entrega.getDataHoraSaida());
    }

    @Test
    void recusasDizemOMotivo() {
        assertEquals("O pedido #99 não foi encontrado.", motivo(99, "Diego", "0", "0"));
        assertEquals("O pedido #9 é de retirada no balcão: não sai para entrega.", motivo(9, "Diego", "0", "0"));
        assertEquals("O pedido #10 precisa estar pronto para sair para entrega.", motivo(10, "Diego", "0", "0"));
        assertEquals("Informe quem vai levar o pedido.", motivo(8, "  ", "0", "0"));
        assertEquals("O nome do entregador pode ter até 120 letras.", motivo(8, "x".repeat(121), "0", "0"));
        assertEquals("O custo da entrega não pode ser negativo.", motivo(8, "Diego", "-1", "0"));
        assertEquals("A taxa de entrega não pode ser negativa.", motivo(8, "Diego", "0", "-0.01"));
        assertTrue(dao.listarTodas().isEmpty());
        assertTrue(emRota.isEmpty());
    }

    @Test
    void naoSaiDuasVezes() {
        service.registrarSaida(8, "Diego", BigDecimal.ONE, BigDecimal.TEN, emRota::add);

        assertEquals("O pedido #8 já saiu para entrega em 30/11/2026 às 15:00.", motivo(8, "Diego", "0", "0"));
        assertEquals(1, dao.listarTodas().size());
    }

    @Test
    void pedidoQueRecusaOEmRotaDesfazAEntregaNova() {
        assertThrows(RegraDeNegocioException.class, () -> service.registrarSaida(8, "Diego", BigDecimal.ONE,
                BigDecimal.TEN, id -> {
                    throw new RegraDeNegocioException("Não é possível mudar o pedido.");
                }));

        assertNull(service.buscarDoPedido(8));
    }

    @Test
    void pedidoQueRecusaOEmRotaDevolveAEntregaCombinadaComoEstava() {
        dao.salvar(new Entrega(8, "Diego", new BigDecimal("9.00"), new BigDecimal("14.00")));

        assertThrows(RegraDeNegocioException.class, () -> service.registrarSaida(8, "Rafael", BigDecimal.ONE,
                BigDecimal.TEN, id -> {
                    throw new RegraDeNegocioException("Não é possível mudar o pedido.");
                }));

        Entrega combinada = service.buscarDoPedido(8);
        assertEquals("Diego", combinada.getEntregador());
        assertEquals(new BigDecimal("9.00"), combinada.getCustoEntrega());
        assertNull(combinada.getDataHoraSaida());
    }

    @Test
    void periodoTrazSoAsQueSairamNosDiasPedidos() {
        Entrega antiga = new Entrega(1, "Diego", BigDecimal.ZERO, BigDecimal.ZERO);
        antiga.registrarSaida("Diego", BigDecimal.ZERO, BigDecimal.ZERO, LocalDateTime.of(2026, 10, 21, 15, 30));
        dao.salvar(antiga);
        dao.salvar(new Entrega(2, "Diego", BigDecimal.ZERO, BigDecimal.ZERO));
        Entrega novembro = service.registrarSaida(8, "Diego", BigDecimal.ZERO, BigDecimal.ZERO, emRota::add);

        assertEquals(List.of(novembro), service.listarDoPeriodo(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
        assertEquals(List.of(antiga, novembro), service.listarDoPeriodo(LocalDate.of(2026, 10, 21), LocalDate.of(2026, 11, 30)));
        assertThrows(RegraDeNegocioException.class, () -> service.listarDoPeriodo(LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 11, 1)));
        assertThrows(RegraDeNegocioException.class, () -> service.listarDoPeriodo(null, LocalDate.of(2026, 11, 1)));
    }

    private String motivo(int idPedido, String entregador, String custo, String taxa) {
        return assertThrows(RegraDeNegocioException.class, () -> service.registrarSaida(idPedido, entregador,
                new BigDecimal(custo), new BigDecimal(taxa), emRota::add)).getMessage();
    }

    private static Pedido pedido(int id, FormaEntrega forma, StatusPedido status) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(id);
        pedido.setFormaEntrega(forma);
        pedido.avancarPara(StatusPedido.EM_PRODUCAO);
        if (status == StatusPedido.PRONTO) {
            pedido.avancarPara(StatusPedido.PRONTO);
        }
        return pedido;
    }
}

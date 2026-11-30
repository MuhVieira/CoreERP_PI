package coreerp.financeiro.remoto;

import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.ContaPagarDTO;
import coreerp.financeiro.ContaReceberDTO;
import coreerp.financeiro.FinanceiroRemoto;
import coreerp.financeiro.FluxoDeCaixaDTO;
import coreerp.financeiro.NovaDespesaDTO;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.dao.ContaPagarEmMemoriaDAO;
import coreerp.financeiro.dao.ContaReceberEmMemoriaDAO;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.financeiro.service.ContaPagarService;
import coreerp.financeiro.service.ContaReceberService;
import coreerp.financeiro.service.FluxoDeCaixaService;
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
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

/**
 * O Financeiro chamado pela rede, com RMI de verdade numa porta livre: confere que os DTOs
 * e a {@link RegraDeNegocioException} chegam inteiros na estação.
 */
class FinanceiroPelaRedeTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 18);

    private ServidorRmi servidor;
    private ContaReceberService contasReceber;
    private FinanceiroRemoto remoto;
    private long lucas;

    @BeforeEach
    void subirServidor() throws Exception {
        Clock relogio = Clock.fixed(HOJE.atStartOfDay(FUSO).toInstant(), FUSO);
        ContaPagarEmMemoriaDAO pagarDAO = new ContaPagarEmMemoriaDAO();
        ContaReceberEmMemoriaDAO receberDAO = new ContaReceberEmMemoriaDAO();
        contasReceber = new ContaReceberService(receberDAO, relogio);
        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        usuarios.dao.adicionarSetor("Produção");
        lucas = usuarios.lucas.getIdFuncionario();
        FinanceiroRemotoImpl impl = new FinanceiroRemotoImpl(new ContaPagarService(pagarDAO, usuarios.dao, relogio), contasReceber,
                new FluxoDeCaixaService(pagarDAO, receberDAO, relogio, new BigDecimal("5000.00"), new BigDecimal("3000.00")));

        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(FinanceiroRemoto.class, impl);
        remoto = (FinanceiroRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(FinanceiroRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void lancarEPagarDespesaPelaRede() throws Exception {
        ContaPagarDTO nova = remoto.lancarDespesa(lucas, new NovaDespesaDTO("Energia · Enel", "Enel",
                CategoriaDespesa.ENERGIA, new BigDecimal("650.00"), HOJE.plusDays(3), null));
        ContaPagarDTO paga = remoto.pagarConta(lucas, nova.id(), "Pix");

        assertEquals(SituacaoConta.PENDENTE, nova.situacao());
        assertEquals(SituacaoConta.PAGA, paga.situacao());
        assertEquals(HOJE, paga.pagaEm());
        assertEquals(1, remoto.listarContasPagar().size());
    }

    @Test
    void erroDeRegraChegaNaEstacaoComAMensagem() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.lancarDespesa(lucas, new NovaDespesaDTO("Gás", null, CategoriaDespesa.GAS,
                        BigDecimal.ZERO, HOJE, null)));

        assertEquals("O valor da despesa deve ser maior que zero.", erro.getMessage());
    }

    @Test
    void contaDoPedidoApareceERecebeSaldoPelaRede() throws Exception {
        contasReceber.gerarParaPedido(1043, "Patrícia Oliveira", "Bolo de casamento",
                new BigDecimal("1800.00"), HOJE.plusDays(4));
        long id = remoto.listarContasReceber().get(0).id();

        ContaReceberDTO conta = remoto.receberConta(id, new BigDecimal("900.00"), "Pix");

        assertEquals(1043, conta.idPedido());
        assertEquals(new BigDecimal("900.00"), conta.saldo());
        assertEquals("Pix", conta.formaUltimoRecebimento());
    }

    @Test
    void fluxoDeCaixaPelaRede() throws Exception {
        FluxoDeCaixaDTO fluxo = remoto.fluxoDeCaixa(HOJE.minusDays(9), HOJE.plusDays(11));

        assertEquals(3, fluxo.semanas().size());
        assertEquals(new BigDecimal("5000.00"), fluxo.saldoHoje());
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

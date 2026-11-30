package coreerp.parametro.remoto;

import java.util.List;
import coreerp.parametro.TaxaDePagamentoDTO;
import coreerp.pagamento.FormaPagamento;
import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.parametro.ParametroRemoto;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.parametro.dao.ParametrosEmMemoriaDAO;
import coreerp.parametro.service.ParametroService;
import coreerp.servidor.ServidorRmi;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Os parâmetros chamados pela rede, com RMI de verdade numa porta livre: confere que o padrão e o
 * percentual novo chegam na estação, que o papel é conferido no servidor e que a
 * {@link RegraDeNegocioException} chega com a mensagem.
 */
class ParametroPelaRedeTest {

    private ServidorRmi servidor;
    private ParametroRemoto remoto;
    private ParametrosEmMemoriaDAO dao;
    private Funcionario gerente;
    private Funcionario atendente;

    @BeforeEach
    void subirServidor() throws Exception {
        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        gerente = usuarios.gravar("José Almeida", "jose", "senha-do-jose", Papel.ADMINISTRATIVO);
        atendente = usuarios.gravar("Leonor Martins", "leonor", "senha-da-leonor", Papel.OPERACIONAL);
        dao = new ParametrosEmMemoriaDAO();

        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(ParametroRemoto.class, new ParametroRemotoImpl(new ParametroService(dao, usuarios.dao)));
        remoto = (ParametroRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(ParametroRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void semMudancaChegaOSinalDe50PorCentoEmTodaEncomenda() throws Exception {
        ParametrosDoPedidoDTO parametros = remoto.buscarParametrosDoPedido();

        assertEquals(new BigDecimal("50"), parametros.percentualSinal());
        assertEquals(new BigDecimal("0.00"), parametros.valorMinimoGrandeEncomenda());
    }

    @Test
    void oPercentualQueOGerenteMudaChegaNaProximaBusca() throws Exception {
        remoto.alterarPercentualSinal(gerente.getIdFuncionario(), new BigDecimal("30.50"));

        ParametrosDoPedidoDTO parametros = remoto.buscarParametrosDoPedido();

        assertEquals(new BigDecimal("30.5"), parametros.percentualSinal());
        assertEquals(new BigDecimal("0.00"), parametros.valorMinimoGrandeEncomenda());
    }

    @Test
    void atendenteChegaComoRegraDeNegocioENadaMuda() throws Exception {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.alterarPercentualSinal(atendente.getIdFuncionario(), new BigDecimal("10")));

        assertEquals("Só um usuário Administrativo pode alterar o percentual do sinal.", erro.getMessage());
        assertNull(dao.buscarPercentualSinal());
        assertEquals(new BigDecimal("50"), remoto.buscarParametrosDoPedido().percentualSinal());
    }

    @Test
    void idQueNaoCabeNumIntNaoViraOutroUsuario() {
        long idAlem = (1L << 32) + gerente.getIdFuncionario();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.alterarPercentualSinal(idAlem, new BigDecimal("10")));

        assertEquals("Só um usuário Administrativo pode alterar o percentual do sinal.", erro.getMessage());
        assertNull(dao.buscarPercentualSinal());
    }

    @Test
    void percentualForaDeZeroACemChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.alterarPercentualSinal(gerente.getIdFuncionario(), new BigDecimal("120")));

        assertEquals("O percentual do sinal deve ficar entre 0 e 100.", erro.getMessage());
    }

    @Test
    void percentualVazioChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.alterarPercentualSinal(gerente.getIdFuncionario(), null));

        assertEquals("Informe o percentual do sinal.", erro.getMessage());
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    @Test
    void valorDaGrandeEncomendaETaxasPelaRede() throws Exception {
        remoto.alterarValorMinimoGrandeEncomenda(gerente.getIdFuncionario(), new BigDecimal("300"));
        remoto.alterarTaxaDePagamento(gerente.getIdFuncionario(), FormaPagamento.CARTAO_CREDITO, new BigDecimal("3.15"));

        assertEquals(new BigDecimal("300.00"), remoto.buscarParametrosDoPedido().valorMinimoGrandeEncomenda());
        List<TaxaDePagamentoDTO> taxas = remoto.buscarTaxasDePagamento();
        assertEquals(List.of(FormaPagamento.values()), taxas.stream().map(TaxaDePagamentoDTO::forma).toList());
        assertEquals(new TaxaDePagamentoDTO(FormaPagamento.CARTAO_CREDITO, new BigDecimal("3.15")),
                taxas.stream().filter(t -> t.forma() == FormaPagamento.CARTAO_CREDITO).findFirst().orElseThrow());
        assertEquals("Só um usuário Administrativo pode alterar as taxas de pagamento.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.alterarTaxaDePagamento(
                        atendente.getIdFuncionario(), FormaPagamento.PIX, BigDecimal.ONE)).getMessage());
    }
}

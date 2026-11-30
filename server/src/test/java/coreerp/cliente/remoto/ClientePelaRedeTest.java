package coreerp.cliente.remoto;

import coreerp.cliente.ClienteDTO;
import coreerp.cliente.ClienteRemoto;
import coreerp.cliente.EnderecoDTO;
import coreerp.cliente.NovoClienteDTO;
import coreerp.cliente.NovoEnderecoDTO;
import coreerp.cliente.dao.ClienteEmMemoriaDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.cliente.service.ClienteService;
import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.servidor.ServidorRmi;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.usuario.service.ConferenciaDePapel;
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
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Os clientes chamados pela rede, com RMI de verdade numa porta livre: confere a lista com o
 * resumo dos pedidos, o cadastro rápido do novo pedido e o endereço novo da entrega, e que a
 * {@link RegraDeNegocioException} chega com a mensagem.
 */
class ClientePelaRedeTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 15, 0);

    private final List<Pedido> pedidos = new ArrayList<>();
    private ClienteEmMemoriaDAO dao;
    private ServidorRmi servidor;
    private ClienteRemoto remoto;
    private Cliente mariana;

    @BeforeEach
    void subirServidor() throws Exception {
        dao = new ClienteEmMemoriaDAO();
        mariana = new Cliente("Mariana Souza", "32165498791", LocalDate.of(1990, 4, 12));
        mariana.adicionarEndereco(new Endereco("13330010", "Rua Pedro Gonçalves", "120", "Apto 3",
                "Centro", "Indaiatuba", "SP"));
        mariana.adicionarTelefone(new TelefoneCliente("19984213307"));
        mariana.adicionarTelefone(new TelefoneCliente("1938751234"));
        dao.salvar(mariana);
        dao.salvar(new Cliente("Buffet Encanto Festas Ltda", "11222333000181", null));

        Clock relogio = Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO);
        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        servidor.publicar(ClienteRemoto.class, new ClienteRemotoImpl(new ClienteService(dao), () -> pedidos, relogio,
                new ConferenciaDePapel(usuarios.dao), (id, acao) -> { }));
        remoto = (ClienteRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(ClienteRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void listaEmOrdemAlfabeticaComTelefonesEnderecosEOResumoDosPedidos() throws Exception {
        pedidos.add(pedido(mariana, AGORA.minusDays(2), "120.00"));
        pedidos.add(pedido(mariana, AGORA.minusMonths(3), "45.50"));
        pedidos.add(pedido(mariana, AGORA.minusMonths(14), "300.00"));
        Pedido cancelado = pedido(mariana, AGORA.minusDays(1), "999.00");
        cancelado.cancelar();
        pedidos.add(cancelado);

        List<ClienteDTO> clientes = remoto.listarClientes();

        assertEquals(List.of("Buffet Encanto Festas Ltda", "Mariana Souza"), clientes.stream().map(ClienteDTO::nome).toList());
        ClienteDTO buffet = clientes.get(0);
        assertTrue(buffet.empresa());
        assertEquals(0, buffet.pedidos());
        assertNull(buffet.ultimoPedido());
        assertEquals(new BigDecimal("0.00"), buffet.totalGasto());

        ClienteDTO dto = clientes.get(1);
        assertEquals(mariana.getIdCliente(), dto.id());
        assertEquals("32165498791", dto.cpfCnpj());
        assertFalse(dto.empresa());
        assertEquals(List.of("19984213307", "1938751234"), dto.telefones());
        assertEquals(List.of(new EnderecoDTO(mariana.getEnderecos().get(0).getIdEndereco(), "13330010",
                "Rua Pedro Gonçalves", "120", "Apto 3", "Centro", "Indaiatuba", "SP")), dto.enderecos());
        assertEquals("Rua Pedro Gonçalves, 120 - Apto 3 - Centro, Indaiatuba/SP", dto.enderecos().get(0).porExtenso());
        assertEquals(3, dto.pedidos());
        assertEquals(2, dto.pedidosNosUltimos12Meses());
        assertFalse(dto.recorrente());
        assertEquals(AGORA.minusDays(2), dto.ultimoPedido());
        assertEquals(new BigDecimal("465.50"), dto.totalGasto());
    }

    @Test
    void tresPedidosNosUltimos12MesesFazemOClienteRecorrente() throws Exception {
        pedidos.add(pedido(mariana, AGORA.minusDays(2), "10.00"));
        pedidos.add(pedido(mariana, AGORA.minusMonths(6), "10.00"));
        pedidos.add(pedido(mariana, AGORA.minusMonths(12), "10.00"));

        assertTrue(remoto.listarClientes().get(1).recorrente());
    }

    @Test
    void cadastroRapidoGravaONomeODocumentoEOTelefoneSoComOsDigitos() throws Exception {
        ClienteDTO novo = remoto.cadastrar(new NovoClienteDTO(" Beatriz Santos ", "456.123.789-55", "(19) 99876-5432"));

        assertTrue(novo.id() > 0);
        assertEquals("Beatriz Santos", novo.nome());
        assertEquals("45612378955", novo.cpfCnpj());
        assertEquals(List.of("19998765432"), novo.telefones());
        assertEquals(List.of(), novo.enderecos());
        assertEquals(0, novo.pedidos());
        assertEquals(3, remoto.listarClientes().size());
    }

    @Test
    void cadastroRapidoRecusaComAMensagemDaRegra() throws Exception {
        RegraDeNegocioException semTelefone = assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrar(new NovoClienteDTO("Beatriz", "45612378955", "")));
        assertEquals("Digite o telefone com o DDD, por exemplo (19) 98111-0003.", semTelefone.getMessage());

        RegraDeNegocioException cpfErrado = assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrar(new NovoClienteDTO("Beatriz", "456.123.789-50", "19998765432")));
        assertEquals("O CPF 456.123.789-50 não é válido: confira os dígitos.", cpfErrado.getMessage());

        RegraDeNegocioException telefoneDeOutro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrar(new NovoClienteDTO("Beatriz", "45612378955", "(19) 98421-3307")));
        assertEquals("O telefone (19) 98421-3307 já é do cliente Mariana Souza.", telefoneDeOutro.getMessage());

        assertThrows(RegraDeNegocioException.class, () -> remoto.cadastrar(null));
        assertEquals(2, remoto.listarClientes().size());
    }

    @Test
    void enderecoNovoEntraNoClienteEVoltaComOIdentificador() throws Exception {
        EnderecoDTO novo = remoto.adicionarEndereco(mariana.getIdCliente(), new NovoEnderecoDTO("13334-170",
                " Av. Presidente Vargas ", "850", "", "Cidade Nova", "Indaiatuba", "sp"));

        assertTrue(novo.id() > 0);
        assertEquals(new EnderecoDTO(novo.id(), "13334170", "Av. Presidente Vargas", "850", null, "Cidade Nova",
                "Indaiatuba", "SP"), novo);
        assertEquals(2, remoto.listarClientes().get(1).enderecos().size());
        assertEquals(novo, remoto.listarClientes().get(1).enderecos().get(1));
    }

    @Test
    void enderecoErradoOuDeClienteQueNaoExisteChegaComAMensagem() {
        RegraDeNegocioException cep = assertThrows(RegraDeNegocioException.class,
                () -> remoto.adicionarEndereco(mariana.getIdCliente(), new NovoEnderecoDTO("1333", "Rua A", "1", null,
                        "Centro", "Indaiatuba", "SP")));
        assertEquals("O CEP \"1333\" deve ter 8 dígitos.", cep.getMessage());

        RegraDeNegocioException semCliente = assertThrows(RegraDeNegocioException.class,
                () -> remoto.adicionarEndereco(99, new NovoEnderecoDTO("13330010", "Rua A", "1", null,
                        "Centro", "Indaiatuba", "SP")));
        assertEquals("O cliente #99 não foi encontrado.", semCliente.getMessage());
        assertThrows(RegraDeNegocioException.class, () -> remoto.adicionarEndereco(mariana.getIdCliente(), null));
    }

    private static Pedido pedido(Cliente cliente, LocalDateTime quando, String total) {
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setDataHoraPedido(quando);
        pedido.adicionarItem(new ItemPedido(1, 1, new BigDecimal(total)));
        return pedido;
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

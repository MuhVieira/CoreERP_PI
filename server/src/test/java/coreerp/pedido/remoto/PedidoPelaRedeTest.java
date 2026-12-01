package coreerp.pedido.remoto;

import coreerp.cliente.dao.ClienteEmMemoriaDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.FaltaInsumoDTO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.ItemPedidoDTO;
import coreerp.pedido.NovoItemDTO;
import coreerp.pedido.NovoPedidoDTO;
import coreerp.pedido.PedidoDTO;
import coreerp.pedido.PedidoRemoto;
import coreerp.pedido.PersonalizacaoDTO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.service.ParametrosDoPedido;
import coreerp.pedido.service.PedidoService;
import coreerp.pedido.service.ProducaoDoPedido;
import coreerp.producao.model.FaltaInsumo;
import coreerp.insumo.model.Insumo;
import coreerp.produto.dao.AdicionalEmMemoriaDAO;
import coreerp.produto.dao.ProdutoEmMemoriaDAO;
import coreerp.produto.model.Adicional;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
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
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Os pedidos chamados pela rede, com RMI de verdade numa porta livre: confere que o pedido é
 * montado com o cliente e o preço do cadastro, que os DTOs chegam inteiros na estação e que a
 * {@link RegraDeNegocioException} chega com a mensagem.
 */
class PedidoPelaRedeTest {

    private long lucas;

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 27, 15, 0);
    private static final LocalDateTime ENTREGA_COMBINADA = AGORA.plusDays(2).withHour(14);

    private final Map<Integer, BigDecimal> pagos = new HashMap<>();
    private final List<FaltaInsumo> faltas = new ArrayList<>();
    private ServidorRmi servidor;
    private PedidoRemoto remoto;
    private Cliente mariana;
    private Cliente beatriz;
    private Produto bolo;
    private Produto torta;
    private Funcionario gerente;
    private final AdicionalEmMemoriaDAO cardapio = new AdicionalEmMemoriaDAO();
    private final Map<Integer, Insumo> insumos = new HashMap<>();
    private Insumo limao;
    private Insumo merengue;
    private Adicional chantilly;

    @BeforeEach
    void subirServidor() throws Exception {
        ClienteEmMemoriaDAO clientes = new ClienteEmMemoriaDAO();
        mariana = new Cliente("Mariana Souza", "32165498791", LocalDate.of(1990, 4, 12));
        mariana.adicionarEndereco(new Endereco("13330010", "Rua Pedro Gonçalves", "120", "apto 3",
                "Jardim Primavera", "Indaiatuba", "SP"));
        mariana.adicionarTelefone(new TelefoneCliente("11984213307"));
        clientes.salvar(mariana);
        beatriz = new Cliente("Beatriz Santos", "98765432100", LocalDate.of(1985, 8, 3));
        beatriz.adicionarEndereco(new Endereco("13330020", "Rua das Flores", "45", null,
                "Centro", "Indaiatuba", "SP"));
        clientes.salvar(beatriz);

        ProdutoEmMemoriaDAO produtos = new ProdutoEmMemoriaDAO();
        bolo = new Produto(0, "Bolo de festa 2 kg", new BigDecimal("240.00"));
        produtos.salvar(bolo);
        torta = new Produto(0, "Torta de limão", new BigDecimal("95.00"));
        limao = insumo(1, "Limão", "g");
        merengue = insumo(2, "Merengue", "g");
        torta.adicionarItemReceita(new ItemReceita(limao, new BigDecimal("200")));
        torta.adicionarItemReceita(new ItemReceita(merengue, new BigDecimal("150")));
        produtos.salvar(torta);
        chantilly = new Adicional(insumo(3, "Chantilly", "g"), new BigDecimal("50.000"), new BigDecimal("4.50"));
        cardapio.salvar(chantilly);

        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        lucas = usuarios.lucas.getIdFuncionario();
        gerente = usuarios.gravar("José Almeida", "jose", "senha-do-jose", Papel.ADMINISTRATIVO);

        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        PedidoService service = new PedidoService(new PedidoEmMemoriaDAO(), this::totalPago, new ProducaoFalsa(),
                ParametrosDoPedido.padrao(), usuarios.dao, relogio);
        PedidoRemotoImpl impl = new PedidoRemotoImpl(service, this::totalPago, clientes, produtos, cardapio,
                insumos::get);

        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(PedidoRemoto.class, impl);
        remoto = (PedidoRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(PedidoRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void registraPedidoDeBalcaoComOPrecoDoCadastroEAObservacaoDoItem() throws Exception {
        PedidoDTO pedido = remoto.registrar(new NovoPedidoDTO(beatriz.getIdCliente(), TipoPedido.BALCAO,
                FormaEntrega.RETIRADA, 0, null, "  ", List.of(new NovoItemDTO(torta.getIdProduto(), 2, " sem lactose "))));

        assertTrue(pedido.id() > 0);
        assertEquals("Beatriz Santos", pedido.cliente());
        assertNull(pedido.telefone());
        assertEquals(AGORA, pedido.dataHora());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.status());
        assertNull(pedido.endereco());
        assertNull(pedido.bairro());
        assertNull(pedido.observacoes());
        assertEquals(List.of(new ItemPedidoDTO(torta.getIdProduto(), "Torta de limão", 2, new BigDecimal("95.00"),
                new BigDecimal("190.00"), "sem lactose")), pedido.itens());
        assertEquals(new BigDecimal("190.00"), pedido.total());
        assertEquals(new BigDecimal("0.00"), pedido.sinalMinimo());
        assertEquals(new BigDecimal("190.00"), pedido.saldoDevedor());
    }

    @Test
    void encomendaDeEntregaVoltaComEnderecoTelefoneESinalDe50PorCento() throws Exception {
        PedidoDTO pedido = encomendaDaMariana();

        assertEquals("11984213307", pedido.telefone());
        assertEquals("Rua Pedro Gonçalves, 120 - apto 3 - Jardim Primavera, Indaiatuba/SP", pedido.endereco());
        assertEquals("Jardim Primavera", pedido.bairro());
        assertEquals("Festa às 14h", pedido.observacoes());
        assertEquals(new BigDecimal("335.00"), pedido.total());
        assertEquals(new BigDecimal("167.50"), pedido.sinalMinimo());
    }

    @Test
    void oPedidoMostraOTotalPagoEOSaldo() throws Exception {
        int id = encomendaDaMariana().id();
        pagos.put(id, new BigDecimal("200.00"));

        PedidoDTO pedido = remoto.buscar(id);

        assertEquals(new BigDecimal("200.00"), pedido.totalPago());
        assertEquals(new BigDecimal("135.00"), pedido.saldoDevedor());
    }

    @Test
    void produtoQueNaoExisteChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(
                new NovoPedidoDTO(beatriz.getIdCliente(), TipoPedido.BALCAO, FormaEntrega.RETIRADA, 0, null, null,
                        List.of(new NovoItemDTO(99, 1, null)))));

        assertEquals("O produto #99 não foi encontrado.", erro.getMessage());
    }

    @Test
    void clienteQueNaoExisteChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(
                new NovoPedidoDTO(99, TipoPedido.BALCAO, FormaEntrega.RETIRADA, 0, null, null,
                        List.of(new NovoItemDTO(bolo.getIdProduto(), 1, null)))));

        assertEquals("O cliente #99 não foi encontrado.", erro.getMessage());
    }

    @Test
    void enderecoDeOutroClienteNaoEntraNoPedido() {
        int enderecoDaBeatriz = beatriz.getEnderecos().get(0).getIdEndereco();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(
                new NovoPedidoDTO(mariana.getIdCliente(), TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA,
                        enderecoDaBeatriz, ENTREGA_COMBINADA, null, List.of(new NovoItemDTO(bolo.getIdProduto(), 1, null)))));

        assertEquals("O endereço de entrega não é um dos endereços do cliente.", erro.getMessage());
    }

    @Test
    void entregaSemEnderecoChegaComAMensagemDoService() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(
                new NovoPedidoDTO(mariana.getIdCliente(), TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, 0, ENTREGA_COMBINADA, null,
                        List.of(new NovoItemDTO(bolo.getIdProduto(), 1, null)))));

        assertEquals("Informe o endereço de entrega.", erro.getMessage());
    }

    @Test
    void liberarSemSinalChegaComoRegraDeNegocio() throws Exception {
        int id = encomendaDaMariana().id();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.liberarParaProducao(id, lucas, false));

        assertTrue(erro.getMessage().startsWith("Falta o sinal"), erro.getMessage());
    }

    @Test
    void pedidoLiberadoApareceNaFilaDaCozinha() throws Exception {
        int id = encomendaDaMariana().id();
        int balcao = remoto.registrar(new NovoPedidoDTO(beatriz.getIdCliente(), TipoPedido.BALCAO,
                FormaEntrega.RETIRADA, 0, null, null, List.of(new NovoItemDTO(torta.getIdProduto(), 1, null)))).id();
        pagos.put(id, new BigDecimal("167.50"));

        remoto.liberarParaProducao(id, lucas, false);

        assertEquals(List.of(id), remoto.listarPorStatus(StatusPedido.EM_PRODUCAO).stream().map(PedidoDTO::id).toList());
        assertEquals(List.of(id, balcao), remoto.listarPedidos().stream().map(PedidoDTO::id).toList());
    }

    @Test
    void listarSemStatusChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.listarPorStatus(null));

        assertEquals("Informe o status dos pedidos.", erro.getMessage());
    }

    @Test
    void faltaDeInsumoChegaParaOAlertaDaTela() throws Exception {
        int id = encomendaDaMariana().id();
        faltas.add(new FaltaInsumo(1, "Farinha de trigo", "g", new BigDecimal("2000"), new BigDecimal("1500")));

        List<FaltaInsumoDTO> encontradas = remoto.verificarFaltas(id);

        assertEquals(1, encontradas.size());
        assertEquals("Farinha de trigo", encontradas.get(0).insumo());
        assertEquals(new BigDecimal("500"), encontradas.get(0).faltante());
    }

    @Test
    void oPedidoAndaAteAConclusaoComExcecaoDeSaldo() throws Exception {
        int id = encomendaDaMariana().id();
        pagos.put(id, new BigDecimal("167.50"));
        remoto.liberarParaProducao(id, lucas, false);
        remoto.marcarComoPronto(id, lucas);
        remoto.sairParaEntrega(id, lucas);

        remoto.concluirComExcecao(id, gerente.getIdFuncionario(), "Cliente paga o restante na segunda");

        assertEquals(StatusPedido.CONCLUIDO, remoto.buscar(id).status());
    }

    @Test
    void quemAutorizaComNumeroForaDoIntNaoEstaCadastrado() throws Exception {
        int id = encomendaDaMariana().id();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.concluirComExcecao(id, Long.MAX_VALUE, "Teste"));

        assertEquals("O usuário que autorizou a exceção de saldo não está cadastrado.", erro.getMessage());
    }

    @Test
    void cancelarDepoisDaProducaoDevolveAPerda() throws Exception {
        int id = encomendaDaMariana().id();
        pagos.put(id, new BigDecimal("167.50"));
        remoto.liberarParaProducao(id, lucas, false);

        assertEquals(ProducaoFalsa.PERDA, remoto.cancelar(id, lucas));
        assertEquals(StatusPedido.CANCELADO, remoto.buscar(id).status());
    }

    @Test
    void pedidoCanceladoChegaSemSaldoNemSinalParaCobrar() throws Exception {
        int id = encomendaDaMariana().id();
        pagos.put(id, new BigDecimal("50.00"));

        remoto.cancelar(id, lucas);
        PedidoDTO cancelado = remoto.buscar(id);

        assertEquals(StatusPedido.CANCELADO, cancelado.status());
        assertEquals(new BigDecimal("50.00"), cancelado.totalPago());
        assertEquals(new BigDecimal("0.00"), cancelado.saldoDevedor());
        assertEquals(new BigDecimal("0.00"), cancelado.sinalMinimo());
    }

    @Test
    void pedidoQueNaoExisteChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.buscar(404));

        assertEquals("O pedido #404 não foi encontrado.", erro.getMessage());
    }

    @Test
    void personalizacaoVemDoCardapioEDaFichaComOPrecoDoServidorParaTodasAsUnidades() throws Exception {
        PedidoDTO pedido = remoto.registrar(new NovoPedidoDTO(beatriz.getIdCliente(), TipoPedido.BALCAO,
                FormaEntrega.RETIRADA, 0, null, null, List.of(new NovoItemDTO(torta.getIdProduto(), 2, null,
                        List.of(chantilly.getIdAdicional(), chantilly.getIdAdicional()), List.of(merengue.getIdInsumo())))));

        ItemPedidoDTO item = pedido.itens().getFirst();
        assertEquals(new BigDecimal("99.50"), item.precoUnitario());
        assertEquals(new BigDecimal("199.00"), item.subtotal());
        assertNull(item.observacao());
        assertEquals(List.of(new PersonalizacaoDTO(true, "Chantilly", new BigDecimal("4.50")),
                new PersonalizacaoDTO(false, "Merengue", BigDecimal.ZERO)), item.personalizacoes());
        assertEquals("com Chantilly, sem Merengue", item.personalizacaoEmTexto());
        assertEquals(new BigDecimal("199.00"), pedido.total());
        assertEquals(pedido.itens(), remoto.buscar(pedido.id()).itens());
    }

    @Test
    void personalizacaoRecusaAdicionalForaDoCardapioIngredienteForaDaFichaEOMesmoIngredienteDuasVezes()
            throws Exception {
        Adicional maisLimao = new Adicional(limao, new BigDecimal("30.000"), new BigDecimal("2.00"));
        cardapio.salvar(maisLimao);

        assertEquals("O adicional #99 não está mais no cardápio de adicionais. Atualize a tela e escolha de novo.",
                assertThrows(RegraDeNegocioException.class, () -> registrarTorta(List.of(99), List.of())).getMessage());
        assertEquals("O insumo #3 não está na ficha técnica de Torta de limão: só dá para tirar um ingrediente da ficha.",
                assertThrows(RegraDeNegocioException.class, () -> registrarTorta(List.of(), List.of(3))).getMessage());
        assertEquals("O ingrediente Limão já foi adicionado ou tirado deste item.",
                assertThrows(RegraDeNegocioException.class, () -> registrarTorta(List.of(maisLimao.getIdAdicional()),
                        List.of(limao.getIdInsumo()))).getMessage());
        assertTrue(remoto.listarPedidos().isEmpty());
    }

    private PedidoDTO registrarTorta(List<Integer> adicionais, List<Integer> removidos) throws Exception {
        return remoto.registrar(new NovoPedidoDTO(beatriz.getIdCliente(), TipoPedido.BALCAO, FormaEntrega.RETIRADA, 0,
                null, null, List.of(new NovoItemDTO(torta.getIdProduto(), 1, null, adicionais, removidos))));
    }

    private Insumo insumo(int id, String nome, String unidade) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal("0.02"));
        insumo.setIdInsumo(id);
        insumos.put(id, insumo);
        return insumo;
    }

    private PedidoDTO encomendaDaMariana() throws Exception {
        return remoto.registrar(new NovoPedidoDTO(mariana.getIdCliente(), TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA,
                mariana.getEnderecos().get(0).getIdEndereco(), ENTREGA_COMBINADA, "Festa às 14h",
                List.of(new NovoItemDTO(bolo.getIdProduto(), 1, null), new NovoItemDTO(torta.getIdProduto(), 1, null))));
    }

    private BigDecimal totalPago(int idPedido) {
        return pagos.getOrDefault(idPedido, BigDecimal.ZERO);
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private final class ProducaoFalsa implements ProducaoDoPedido {

        static final BigDecimal PERDA = new BigDecimal("42.00");

        @Override
        public List<FaltaInsumo> verificarFaltas(Pedido pedido) {
            return List.copyOf(faltas);
        }

        @Override
        public void baixarEstoque(Pedido pedido) {
        }

        @Override
        public BigDecimal registrarPerda(int idPedido) {
            return PERDA;
        }
    }
}

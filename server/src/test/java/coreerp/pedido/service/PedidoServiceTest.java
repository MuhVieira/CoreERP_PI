package coreerp.pedido.service;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PedidoServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 25, 14, 30);
    private static final int ID_BOLO = 1;

    private PedidoEmMemoriaDAO dao;
    private PagamentosFalsos pagamentos;
    private ProducaoFalsa producao;
    private CenarioDeUsuarios usuarios;
    private Funcionario gerente;
    private Funcionario atendente;
    private PedidoService service;

    @BeforeEach
    void prepararDados() {
        dao = new PedidoEmMemoriaDAO();
        pagamentos = new PagamentosFalsos();
        producao = new ProducaoFalsa();
        usuarios = new CenarioDeUsuarios();
        gerente = usuarios.gravar("José Almeida", "jose", "senha-do-jose", Papel.ADMINISTRATIVO);
        atendente = usuarios.gravar("Leonor Martins", "leonor", "senha-da-leonor", Papel.OPERACIONAL);
        ParametrosDoPedido parametros = new ParametrosDoPedido(new BigDecimal("50"), new BigDecimal("500.00"));
        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        service = new PedidoService(dao, pagamentos, producao, parametros, usuarios.dao, relogio);
    }

    private static Cliente clienteComEndereco(String nome, String cpf) {
        Cliente cliente = new Cliente(nome, cpf, LocalDate.of(1990, 4, 12));
        cliente.adicionarEndereco(new Endereco("13330010", "Rua Pedro Gonçalves", "120", null,
                "Centro", "Indaiatuba", "SP"));
        return cliente;
    }

    @Test
    void encomendaPrecisaDaDataDaEntregaAPartirDeAgora() {
        Pedido semData = pedido(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "89.90");
        semData.setDataHoraEntrega(null);
        assertEquals("Informe a data e a hora da entrega.",
                assertThrows(RegraDeNegocioException.class, () -> service.registrar(semData)).getMessage());

        Pedido passada = pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90");
        passada.setDataHoraEntrega(AGORA.minusHours(1));
        assertEquals("A data da retirada já passou. Confira o dia e a hora.",
                assertThrows(RegraDeNegocioException.class, () -> service.registrar(passada)).getMessage());

        Pedido combinada = pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90");
        combinada.setDataHoraEntrega(AGORA.plusDays(3).withHour(10).withMinute(0));
        assertEquals(AGORA.plusDays(3).withHour(10).withMinute(0), service.registrar(combinada).getDataHoraEntrega());
    }

    @Test
    void diaSemCapacidadeRecusaAEncomendaSemGravar() {
        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        PedidoService comLimite = new PedidoService(dao, pagamentos, producao,
                () -> new ParametrosDoPedido(new BigDecimal("50"), new BigDecimal("500.00")), () -> 2,
                usuarios.dao, relogio);
        comLimite.registrar(pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90"));
        Pedido cancelada = comLimite.registrar(pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90"));
        comLimite.cancelar(cancelada.getIdPedido(), gerente.getIdFuncionario());
        comLimite.registrar(pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90"));
        comLimite.registrar(pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "12.00"));
        int gravados = dao.listarPedidos().size();

        RegraDeNegocioException recusa = assertThrows(RegraDeNegocioException.class,
                () -> comLimite.registrar(pedido(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "89.90")));

        assertEquals("O dia 27/11/2026 está sem capacidade: a cozinha já tem 2 encomendas para esse dia e o limite "
                + "é 2 (Configurações › Loja). Escolha outra data.", recusa.getMessage());
        assertEquals(gravados, dao.listarPedidos().size());
        Pedido outroDia = pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90");
        outroDia.setDataHoraEntrega(AGORA.plusDays(3));
        assertNotEquals(0, comLimite.registrar(outroDia).getIdPedido());
    }

    @Test
    void balcaoSemDataCombinadaFicaComAHoraDoRegistro() {
        Pedido balcao = service.registrar(pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "12.00"));

        assertEquals(AGORA, balcao.getDataHoraEntrega());
    }

    private static Pedido pedido(TipoPedido tipo, FormaEntrega forma, String precoDoBolo) {
        Cliente ana = clienteComEndereco("Ana Paula Ribeiro", "32165498791");
        Pedido pedido = new Pedido();
        pedido.setCliente(ana);
        pedido.setTipoPedido(tipo);
        pedido.setFormaEntrega(forma);
        if (tipo == TipoPedido.ENCOMENDA) {
            pedido.setDataHoraEntrega(AGORA.plusDays(2).withHour(15).withMinute(0));
        }
        if (forma == FormaEntrega.ENTREGA) {
            pedido.setEndereco(ana.getEnderecos().get(0));
        }
        pedido.adicionarItem(new ItemPedido(ID_BOLO, 1, new BigDecimal(precoDoBolo)));
        return pedido;
    }

    private Pedido registrado(TipoPedido tipo, FormaEntrega forma, String precoDoBolo) {
        return service.registrar(pedido(tipo, forma, precoDoBolo));
    }

    private Pedido registradoEmProducao(FormaEntrega forma) {
        Pedido pedido = registrado(TipoPedido.BALCAO, forma, "80.00");
        service.liberarParaProducao(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario(), false);
        return pedido;
    }

    private Pedido registradoPronto(FormaEntrega forma) {
        Pedido pedido = registradoEmProducao(forma);
        service.marcarComoPronto(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());
        return pedido;
    }

    @Test
    void registrarGravaPedidoComDataHoraDoRelogio() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");

        assertEquals(1, pedido.getIdPedido());
        assertEquals(AGORA, pedido.getDataHoraPedido());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
        assertSame(pedido, service.buscar(1));
    }

    @Test
    void registrarRecusaPedidoSemItens() {
        Pedido pedido = new Pedido();
        pedido.setCliente(clienteComEndereco("Ana Paula Ribeiro", "32165498791"));
        pedido.setTipoPedido(TipoPedido.BALCAO);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);

        assertThrows(RegraDeNegocioException.class, () -> service.registrar(pedido));
        assertTrue(dao.listarPedidos().isEmpty());
    }

    @Test
    void registrarRecusaPedidoSemCliente() {
        Pedido pedido = pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        pedido.setCliente(null);

        assertThrows(RegraDeNegocioException.class, () -> service.registrar(pedido));
    }

    @Test
    void registrarRecusaPedidoSemTipoOuFormaDeEntrega() {
        Pedido semTipo = pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        semTipo.setTipoPedido(null);
        Pedido semForma = pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        semForma.setFormaEntrega(null);

        assertThrows(RegraDeNegocioException.class, () -> service.registrar(semTipo));
        assertThrows(RegraDeNegocioException.class, () -> service.registrar(semForma));
    }

    @Test
    void registrarRecusaEntregaSemEndereco() {
        Pedido pedido = pedido(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "80.00");
        pedido.setEndereco(null);

        assertThrows(RegraDeNegocioException.class, () -> service.registrar(pedido));
    }

    @Test
    void registrarRecusaEntregaNoEnderecoDeOutroCliente() {
        Pedido pedido = pedido(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "80.00");
        Cliente outro = clienteComEndereco("José Carlos Lima", "98765432100");
        pedido.setEndereco(outro.getEnderecos().get(0));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.registrar(pedido));

        assertEquals("O endereço de entrega não é um dos endereços do cliente.", erro.getMessage());
        assertTrue(dao.listarPedidos().isEmpty());
    }

    @Test
    void registrarAceitaEntregaNoEnderecoDoClienteJaGravado() {
        Pedido pedido = pedido(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "80.00");
        pedido.getCliente().getEnderecos().get(0).setIdEndereco(5);
        Endereco mesmoEnderecoLidoDeNovo = new Endereco("13330010", "Rua Pedro Gonçalves", "120", null,
                "Centro", "Indaiatuba", "SP");
        mesmoEnderecoLidoDeNovo.setIdEndereco(5);
        pedido.setEndereco(mesmoEnderecoLidoDeNovo);

        assertEquals(1, service.registrar(pedido).getIdPedido());
    }

    @Test
    void registrarRecusaPedidoQueJaFoiGravado() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");

        assertThrows(RegraDeNegocioException.class, () -> service.registrar(pedido));
        assertEquals(1, dao.listarPedidos().size());
    }

    @Test
    void grandeEncomendaTemSinalMinimoDaMetadeDoTotal() {
        Pedido casamento = pedido(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "1200.00");

        assertEquals(new BigDecimal("600.00"), service.calcularSinalMinimo(casamento));
    }

    @Test
    void pedidoComumNaoTemSinalMinimo() {
        Pedido encomendaPequena = pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "80.00");
        Pedido balcaoGrande = pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "1200.00");

        assertEquals(new BigDecimal("0.00"), service.calcularSinalMinimo(encomendaPequena));
        assertEquals(new BigDecimal("0.00"), service.calcularSinalMinimo(balcaoGrande));
    }

    @Test
    void saldoDevedorEhOTotalMenosOsPagamentos() {
        Pedido pedido = registrado(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "300.00");
        pagamentos.pagar(pedido.getIdPedido(), "100.00");
        pagamentos.pagar(pedido.getIdPedido(), "50.00");

        assertEquals(new BigDecimal("150.00"), service.calcularSaldoDevedor(pedido.getIdPedido()));
    }

    @Test
    void saldoDevedorNaoFicaNegativo() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        pagamentos.pagar(pedido.getIdPedido(), "100.00");

        assertEquals(new BigDecimal("0.00"), service.calcularSaldoDevedor(pedido.getIdPedido()));
    }

    @Test
    void grandeEncomendaSemOSinalNaoVaiParaProducao() {
        Pedido casamento = registrado(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "1200.00");
        pagamentos.pagar(casamento.getIdPedido(), "300.00");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.liberarParaProducao(casamento.getIdPedido(), usuarios.lucas.getIdFuncionario(), true));

        assertTrue(erro.getMessage().contains("Falta o sinal"));
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, casamento.getStatusPedido());
        assertTrue(producao.baixados.isEmpty());
    }

    @Test
    void grandeEncomendaComOSinalVaiParaProducao() {
        Pedido casamento = registrado(TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA, "1200.00");
        pagamentos.pagar(casamento.getIdPedido(), "600.00");

        service.liberarParaProducao(casamento.getIdPedido(), usuarios.lucas.getIdFuncionario(), false);

        assertEquals(StatusPedido.EM_PRODUCAO, casamento.getStatusPedido());
    }

    @Test
    void liberarComEstoqueSuficienteBaixaOEstoqueEVaiParaProducao() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");

        service.liberarParaProducao(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario(), false);

        assertEquals(List.of(pedido.getIdPedido()), producao.baixados);
        assertEquals(StatusPedido.EM_PRODUCAO, service.buscar(pedido.getIdPedido()).getStatusPedido());
    }

    @Test
    void verificarFaltasMostraOQueFaltaSemMexerNoEstoque() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        producao.faltarFarinha();

        assertEquals("Farinha de trigo", service.verificarFaltas(pedido.getIdPedido()).get(0).nomeInsumo());
        assertTrue(producao.baixados.isEmpty());
    }

    @Test
    void estoqueInsuficienteSemConfirmacaoNaoMudaNada() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        producao.faltarFarinha();

        assertThrows(RegraDeNegocioException.class,
                () -> service.liberarParaProducao(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario(), false));

        assertTrue(producao.baixados.isEmpty());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
    }

    @Test
    void estoqueInsuficienteComConfirmacaoLiberaAProducao() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        producao.faltarFarinha();

        service.liberarParaProducao(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario(), true);

        assertEquals(List.of(pedido.getIdPedido()), producao.baixados);
        assertEquals(StatusPedido.EM_PRODUCAO, pedido.getStatusPedido());
    }

    @Test
    void liberarDuasVezesNaoBaixaOEstoqueDeNovo() {
        Pedido pedido = registradoEmProducao(FormaEntrega.RETIRADA);

        assertThrows(RegraDeNegocioException.class,
                () -> service.liberarParaProducao(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario(), false));

        assertEquals(1, producao.baixados.size());
    }

    @Test
    void buscarPedidoQueNaoExisteFalha() {
        assertThrows(RegraDeNegocioException.class, () -> service.buscar(99));
    }

    @Test
    void pedidoDeEntregaPassaPorEmRotaAteConcluir() {
        Pedido pedido = registradoPronto(FormaEntrega.ENTREGA);
        pagamentos.pagar(pedido.getIdPedido(), "80.00");

        service.sairParaEntrega(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());
        assertEquals(StatusPedido.EM_ROTA, pedido.getStatusPedido());

        service.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void taxaDeEntregaEntraNoSaldoEPrecisaSerPagaParaConcluir() {
        Map<Integer, BigDecimal> taxas = new HashMap<>();
        PedidoService comEntregas = new PedidoService(dao, pagamentos, producao,
                () -> new ParametrosDoPedido(new BigDecimal("50"), new BigDecimal("500.00")), () -> 0,
                id -> taxas.getOrDefault(id, BigDecimal.ZERO), usuarios.dao,
                Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO));
        Pedido pedido = registradoPronto(FormaEntrega.ENTREGA);
        pagamentos.pagar(pedido.getIdPedido(), "80.00");
        assertEquals(new BigDecimal("0.00"), comEntregas.calcularSaldoDevedor(pedido.getIdPedido()));

        comEntregas.sairParaEntrega(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());
        taxas.put(pedido.getIdPedido(), new BigDecimal("12.5"));

        assertEquals(new BigDecimal("12.50"), comEntregas.calcularTaxaDeEntrega(pedido));
        assertEquals(new BigDecimal("12.50"), comEntregas.calcularSaldoDevedor(pedido.getIdPedido()));
        assertThrows(RegraDeNegocioException.class,
                () -> comEntregas.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario()));
        assertEquals(StatusPedido.EM_ROTA, pedido.getStatusPedido());

        pagamentos.pagar(pedido.getIdPedido(), "12.50");
        comEntregas.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void pedidoDeRetiradaNaoSaiParaEntrega() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);

        assertThrows(RegraDeNegocioException.class, () -> service.sairParaEntrega(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario()));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoDeEntregaNaoConcluiSemPassarPorEmRota() {
        Pedido pedido = registradoPronto(FormaEntrega.ENTREGA);
        pagamentos.pagar(pedido.getIdPedido(), "80.00");

        assertThrows(RegraDeNegocioException.class, () -> service.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario()));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoQuitadoEhConcluido() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        pagamentos.pagar(pedido.getIdPedido(), "80.00");

        service.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void pedidoComSaldoNaoEhConcluido() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        pagamentos.pagar(pedido.getIdPedido(), "30.00");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario()));

        assertTrue(erro.getMessage().contains("50,00") || erro.getMessage().contains("50.00"));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void administrativoConcluiComExcecaoDeSaldo() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        pagamentos.pagar(pedido.getIdPedido(), "30.00");

        ExcecaoDeSaldo excecao = service.concluirComExcecao(pedido.getIdPedido(), gerente.getIdFuncionario(),
                "  Cliente fiel, paga na próxima compra  ");

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
        assertEquals(pedido.getIdPedido(), excecao.idPedido());
        assertEquals(new BigDecimal("50.00"), excecao.saldoDevedor());
        assertEquals("jose", excecao.usuario());
        assertEquals(Papel.ADMINISTRATIVO, excecao.papel());
        assertEquals("Cliente fiel, paga na próxima compra", excecao.justificativa());
        assertEquals(AGORA, excecao.dataHora());
    }

    @Test
    void excecaoDeSaldoEhGravadaNoLogComOUsuarioADataEAHora() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        pagamentos.pagar(pedido.getIdPedido(), "30.00");

        service.concluirComExcecao(pedido.getIdPedido(), gerente.getIdFuncionario(), "Cliente fiel");

        assertEquals(3, dao.registros().size());
        LogAuditoria registro = dao.registros().get(2);
        assertSame(gerente, registro.getFuncionario());
        assertEquals("pedido", registro.getTabelaAfetada());
        assertEquals(AGORA, registro.getDataHora());
        assertEquals("Concluiu o pedido #" + pedido.getIdPedido() + " com saldo devedor de R$ 50,00. "
                + "Justificativa: Cliente fiel", registro.getAcaoRealizada());
    }

    @Test
    void justificativaLongaCabeNaColunaDoLog() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);

        service.concluirComExcecao(pedido.getIdPedido(), gerente.getIdFuncionario(), "x".repeat(300));

        assertEquals(LogAuditoria.TAMANHO_MAXIMO_ACAO, dao.registros().getLast().getAcaoRealizada().length());
    }

    @Test
    void operacionalNaoRegistraExcecaoDeSaldo() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);

        assertThrows(RegraDeNegocioException.class, () -> service.concluirComExcecao(pedido.getIdPedido(),
                atendente.getIdFuncionario(), "Cliente pediu"));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
        assertEquals(2, dao.registros().size());
    }

    @Test
    void cadaMudancaDeStatusVaiParaOLogComQuemFez() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.ENTREGA, "80.00");
        int id = pedido.getIdPedido();
        int jose = gerente.getIdFuncionario();
        pagamentos.pagar(id, "80.00");

        service.liberarParaProducao(id, jose, false);
        service.marcarComoPronto(id, atendente.getIdFuncionario());
        service.sairParaEntrega(id, jose);
        service.concluir(id, jose);

        assertEquals(List.of("Alteração de status do pedido #" + id + ": AGUARDANDO_PAGAMENTO para EM_PRODUCAO",
                        "Alteração de status do pedido #" + id + ": EM_PRODUCAO para PRONTO",
                        "Alteração de status do pedido #" + id + ": PRONTO para EM_ROTA",
                        "Alteração de status do pedido #" + id + ": EM_ROTA para CONCLUIDO"),
                dao.registros().stream().map(LogAuditoria::getAcaoRealizada).toList());
        assertSame(atendente, dao.registros().get(1).getFuncionario());
        assertEquals("pedido", dao.registros().get(3).getTabelaAfetada());
        assertEquals(AGORA, dao.registros().get(3).getDataHora());
    }

    @Test
    void cancelamentoVaiParaOLogComOStatusAnteriorEAPerda() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);

        service.cancelar(pedido.getIdPedido(), gerente.getIdFuncionario());

        LogAuditoria registro = dao.registros().getLast();
        assertSame(gerente, registro.getFuncionario());
        assertTrue(registro.getAcaoRealizada().startsWith("Cancelou o pedido #" + pedido.getIdPedido()
                + " (estava PRONTO); perda de insumos de R$ "), registro.getAcaoRealizada());
    }

    @Test
    void mudancaDeStatusSemUsuarioCadastradoNaoMexeNoPedido() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.cancelar(pedido.getIdPedido(), 999));

        assertEquals("O usuário que fez a mudança no pedido não está cadastrado. Entre de novo no sistema.",
                erro.getMessage());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
        assertTrue(dao.registros().isEmpty());
    }

    @Test
    void superAdminConcluiComExcecaoDeSaldo() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);

        ExcecaoDeSaldo excecao = service.concluirComExcecao(pedido.getIdPedido(),
                usuarios.lucas.getIdFuncionario(), "Cortesia da casa");

        assertEquals("lucas", excecao.usuario());
        assertEquals(Papel.SUPER_ADMIN, excecao.papel());
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void oPapelDaExcecaoVemDoBancoNaHoraDeAutorizar() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        usuarios.service.atribuirPapel(usuarios.lucas.getIdFuncionario(), gerente.getIdFuncionario(),
                Papel.OPERACIONAL);

        assertThrows(RegraDeNegocioException.class, () -> service.concluirComExcecao(pedido.getIdPedido(),
                gerente.getIdFuncionario(), "Cliente fiel"));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void excecaoDeSaldoExigeJustificativaEUsuarioCadastrado() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        int id = pedido.getIdPedido();

        assertThrows(RegraDeNegocioException.class,
                () -> service.concluirComExcecao(id, gerente.getIdFuncionario(), "  "));
        assertThrows(RegraDeNegocioException.class,
                () -> service.concluirComExcecao(id, 999, "Cliente fiel"));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void cancelarAntesDaProducaoNaoMexeNoEstoque() {
        Pedido pedido = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");

        BigDecimal perda = service.cancelar(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());

        assertEquals(new BigDecimal("0.00"), perda);
        assertTrue(producao.perdas.isEmpty());
        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }

    @Test
    void cancelarDepoisDeEntrarEmProducaoRegistraAPerda() {
        Pedido emProducao = registradoEmProducao(FormaEntrega.RETIRADA);
        Pedido pronto = registradoPronto(FormaEntrega.ENTREGA);

        assertEquals(ProducaoFalsa.VALOR_DA_PERDA, service.cancelar(emProducao.getIdPedido(), usuarios.lucas.getIdFuncionario()));
        assertEquals(ProducaoFalsa.VALOR_DA_PERDA, service.cancelar(pronto.getIdPedido(), usuarios.lucas.getIdFuncionario()));

        assertEquals(List.of(emProducao.getIdPedido(), pronto.getIdPedido()), producao.perdas);
        assertEquals(StatusPedido.CANCELADO, emProducao.getStatusPedido());
    }

    @Test
    void pedidoCanceladoNaoTemSaldoDevedorNemSinalMinimo() {
        Pedido casamento = registrado(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "1200.00");
        pagamentos.pagar(casamento.getIdPedido(), "100.00");

        service.cancelar(casamento.getIdPedido(), usuarios.lucas.getIdFuncionario());

        assertEquals(new BigDecimal("0.00"), service.calcularSaldoDevedor(casamento.getIdPedido()));
        assertEquals(new BigDecimal("0.00"), service.calcularSaldoDevedor(casamento));
        assertEquals(new BigDecimal("0.00"), service.calcularSinalMinimo(casamento));
    }

    @Test
    void pedidoConcluidoNaoPodeSerCancelado() {
        Pedido pedido = registradoPronto(FormaEntrega.RETIRADA);
        pagamentos.pagar(pedido.getIdPedido(), "80.00");
        service.concluir(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario());

        assertThrows(RegraDeNegocioException.class, () -> service.cancelar(pedido.getIdPedido(), usuarios.lucas.getIdFuncionario()));
        assertTrue(producao.perdas.isEmpty());
    }

    @Test
    void listarPorStatusMostraOsPedidosDaCozinha() {
        Pedido aguardando = registrado(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "80.00");
        Pedido emProducao = registradoEmProducao(FormaEntrega.RETIRADA);

        assertEquals(List.of(emProducao), service.listarPorStatus(StatusPedido.EM_PRODUCAO));
        assertEquals(List.of(aguardando), service.listarPorStatus(StatusPedido.AGUARDANDO_PAGAMENTO));
    }

    @Test
    void padraoCobraOSinalDeTodaEncomenda() {
        PedidoService comPadrao = new PedidoService(dao, pagamentos, producao, ParametrosDoPedido.padrao(),
                usuarios.dao, Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO));

        Pedido pequena = comPadrao.registrar(pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "89.90"));
        Pedido casamento = comPadrao.registrar(pedido(TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA, "1200.00"));
        Pedido balcao = comPadrao.registrar(pedido(TipoPedido.BALCAO, FormaEntrega.RETIRADA, "1200.00"));

        assertEquals(new BigDecimal("44.95"), comPadrao.calcularSinalMinimo(pequena));
        assertEquals(new BigDecimal("600.00"), comPadrao.calcularSinalMinimo(casamento));
        assertEquals(new BigDecimal("0.00"), comPadrao.calcularSinalMinimo(balcao));
        assertThrows(RegraDeNegocioException.class, () -> comPadrao.liberarParaProducao(pequena.getIdPedido(), usuarios.lucas.getIdFuncionario(), false));
    }

    @Test
    void parametrosRecusamPercentualForaDeZeroACem() {
        assertThrows(RegraDeNegocioException.class,
                () -> new ParametrosDoPedido(new BigDecimal("120"), new BigDecimal("500.00")));
        assertThrows(RegraDeNegocioException.class,
                () -> new ParametrosDoPedido(new BigDecimal("-1"), new BigDecimal("500.00")));
        assertThrows(RegraDeNegocioException.class,
                () -> new ParametrosDoPedido(new BigDecimal("50"), null));
    }
}

package coreerp.servidor;

import coreerp.dashboard.DashboardRemoto;
import coreerp.dashboard.remoto.DashboardRemotoImpl;
import coreerp.dashboard.service.ResultadoService;
import coreerp.entrega.EntregaRemoto;
import coreerp.entrega.dao.EntregaHibernateDAO;
import coreerp.entrega.model.Entrega;
import coreerp.entrega.remoto.EntregaRemotoImpl;
import coreerp.entrega.service.EntregaService;
import coreerp.cliente.ClienteRemoto;
import coreerp.cliente.dao.ClienteHibernateDAO;
import coreerp.cliente.remoto.ClienteRemotoImpl;
import coreerp.cliente.service.ClienteService;
import coreerp.comum.NotificacaoRemoto;
import coreerp.comum.Rede;
import coreerp.comum.TipoMudanca;
import coreerp.financeiro.FinanceiroRemoto;
import coreerp.financeiro.dao.ContaPagarDAO;
import coreerp.financeiro.dao.ContaPagarHibernateDAO;
import coreerp.financeiro.dao.ContaReceberDAO;
import coreerp.financeiro.dao.ContaReceberPelosPedidosDAO;
import coreerp.financeiro.remoto.FinanceiroRemotoImpl;
import coreerp.financeiro.service.ContaPagarService;
import coreerp.financeiro.service.ContaReceberService;
import coreerp.financeiro.service.FluxoDeCaixaService;
import coreerp.fornecedor.FornecedorRemoto;
import coreerp.fornecedor.dao.FornecedorHibernateDAO;
import coreerp.fornecedor.remoto.FornecedorRemotoImpl;
import coreerp.fornecedor.service.FornecedorService;
import coreerp.backup.BackupRemoto;
import coreerp.backup.remoto.BackupRemotoImpl;
import coreerp.backup.service.AgendadorDeCopias;
import coreerp.backup.service.BackupService;
import coreerp.backup.service.ExecutorDoSistema;
import coreerp.backup.service.PastaNoDisco;
import coreerp.compras.ComprasRemoto;
import coreerp.compras.remoto.ComprasRemotoImpl;
import coreerp.compras.service.ListaDeComprasService;
import coreerp.fiscal.FiscalRemoto;
import coreerp.fiscal.remoto.FiscalRemotoImpl;
import coreerp.fiscal.service.EmissorFiscal;
import coreerp.fiscal.service.FiscalService;
import coreerp.importacao.ImportacaoRemoto;
import coreerp.importacao.remoto.ImportacaoRemotoImpl;
import coreerp.importacao.service.LeitorDeCsvDeInsumos;
import coreerp.insumo.InsumoRemoto;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.remoto.InsumoRemotoImpl;
import coreerp.lgpd.LgpdRemoto;
import coreerp.lgpd.remoto.LgpdRemotoImpl;
import coreerp.insumo.service.EstoqueInsumoServiceImpl;
import coreerp.pagamento.PagamentoRemoto;
import coreerp.pagamento.dao.PagamentoHibernateDAO;
import coreerp.pagamento.remoto.PagamentoRemotoImpl;
import coreerp.pagamento.service.PagamentoService;
import coreerp.parametro.ParametroRemoto;
import coreerp.parametro.dao.ParametrosEmArquivoDAO;
import coreerp.parametro.remoto.ParametroRemotoImpl;
import coreerp.parametro.service.ParametroService;
import coreerp.pedido.PedidoRemoto;
import coreerp.pedido.dao.PedidoHibernateDAO;
import coreerp.pedido.remoto.PedidoRemotoImpl;
import coreerp.pedido.service.PedidoService;
import coreerp.pedido.service.ProducaoPelaFichaTecnica;
import coreerp.pedido.service.TaxaDeEntregaDoPedido;
import coreerp.producao.service.BaixaEstoqueService;
import coreerp.produto.ProdutoRemoto;
import coreerp.produto.dao.AdicionalHibernateDAO;
import coreerp.produto.dao.ProdutoHibernateDAO;
import coreerp.produto.remoto.ProdutoRemotoImpl;
import coreerp.relatorio.RelatorioRemoto;
import coreerp.relatorio.remoto.RelatorioRemotoImpl;
import coreerp.relatorio.service.RelatorioService;
import coreerp.produto.service.ProdutoService;
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.dao.FuncionarioHibernateDAO;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.remoto.GestaoDeUsuariosRemotoImpl;
import coreerp.usuario.remoto.UsuarioRemotoImpl;
import coreerp.usuario.service.ConferenciaDePapel;
import coreerp.usuario.service.HashDeSenha;
import coreerp.usuario.service.UsuarioService;
import jakarta.persistence.EntityManagerFactory;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ponto de entrada do servidor: a máquina que guarda o PostgreSQL e atende as 2 estações.
 *
 * <p>Ao iniciar, conecta ao banco ({@link Persistencia}), cria o registro RMI na porta
 * {@link Rede#PORTA_SERVIDOR} e publica os módulos. As estações se conectam com
 * {@code -Dcoreerp.servidor=<IP mostrado no console>}. O processo continua rodando até ser
 * fechado (Ctrl+C ou o botão de parar da IDE).</p>
 *
 * <p>Se o banco não estiver disponível, o servidor abre assim mesmo, avisa no console e publica
 * só os módulos que não usam o banco. O login (M01) usa o banco: sem ele, ninguém consegue entrar
 * nas estações.</p>
 *
 * <p>Opções de linha de comando:</p>
 * <ul>
 *   <li>{@code -Djava.rmi.server.hostname=192.168.0.10}: força o IP anunciado às estações
 *       (sem ela, o IP da rede local é descoberto sozinho)</li>
 *   <li>{@code -Dcoreerp.porta=1099}: troca a porta</li>
 *   <li>{@code -Dcoreerp.banco.url}, {@code -Dcoreerp.banco.usuario} e {@code -Dcoreerp.banco.senha}:
 *       o banco (ver {@link ConfiguracaoBanco})</li>
 *   <li>{@code -Dcoreerp.parametros=C:\CoreERP\parametros.properties}: o arquivo dos parâmetros
 *       do M12, como o percentual do sinal (sem ela, {@code .coreerp/parametros.properties} na pasta
 *       do usuário). O arquivo só é criado quando o gerente muda um parâmetro.</li>
 * </ul>
 */
public class AppServidor {

    /** Saldo mínimo que a loja quer manter no caixa. Depois vem dos parâmetros (M12). */
    private static final BigDecimal RESERVA_MINIMA = new BigDecimal("3000.00");

    /**
     * Dinheiro no caixa antes do primeiro lançamento do banco (01/10/2026), para o fluxo de caixa
     * partir de um saldo real; a loja informa o valor na implantação.
     */
    private static final BigDecimal SALDO_INICIAL_DO_CAIXA = new BigDecimal("8000.00");

    /** Opção de linha de comando com o caminho do arquivo de parâmetros (M12). */
    static final String PROPRIEDADE_PARAMETROS = "coreerp.parametros";

    /** Opção de linha de comando com a pasta das cópias de segurança. */
    static final String PROPRIEDADE_COPIAS = "coreerp.copias";

    /** Opção de linha de comando com a hora da cópia diária (ex.: {@code 02:00}). */
    static final String PROPRIEDADE_HORA_DA_COPIA = "coreerp.copias.hora";

    /** A hora da cópia diária quando nada é configurado. */
    static final LocalTime HORA_PADRAO_DA_COPIA = LocalTime.of(2, 0);

    /** Log do Hibernate: guardado aqui para o nível configurado não se perder. */
    private static final Logger LOG_HIBERNATE = Logger.getLogger("org.hibernate");

    private AppServidor() {
    }

    /**
     * Inicia o servidor.
     *
     * @param args não usados
     * @throws RemoteException se a porta já estiver em uso
     */
    public static void main(String[] args) throws RemoteException {
        LOG_HIBERNATE.setLevel(Level.WARNING);
        String ip = Rede.prepararEnderecoDestaMaquina();
        ConfiguracaoBanco configuracaoBanco = ConfiguracaoBanco.lerDoAmbiente();
        Optional<Persistencia> banco = conectarAoBanco(configuracaoBanco);
        ServidorRmi servidor = ServidorRmi.iniciar(Rede.portaDoServidor());
        CentralDeNotificacoes notificacoes = new CentralDeNotificacoes();

        publicarModulos(servidor, banco, notificacoes);
        Optional<AgendadorDeCopias> copias = banco.map(b -> new AgendadorDeCopias(
                criarBackupService(configuracaoBanco, pastaDasCopias(System::getProperty), Clock.systemDefaultZone()),
                horaDaCopia(System::getProperty), Clock.systemDefaultZone()));
        Optional<Duration> proximaCopia = copias.map(AgendadorDeCopias::iniciar);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            copias.ifPresent(AgendadorDeCopias::close);
            notificacoes.close();
            servidor.close();
            banco.ifPresent(Persistencia::close);
        }));

        System.out.println("Servidor do CoreERP no ar.");
        System.out.println("  IP:     " + ip);
        System.out.println("  Porta:  " + servidor.porta());
        System.out.println("  Banco:  " + banco
                .map(persistencia -> persistencia.descricaoDoBanco() + " em " + configuracaoBanco)
                .orElse("NÃO conectado (veja o aviso acima)"));
        System.out.println("  Parâmetros: " + arquivoDeParametros(System::getProperty).toAbsolutePath());
        proximaCopia.ifPresent(espera -> System.out.println("  Cópias: " + pastaDasCopias(System::getProperty)
                .toAbsolutePath() + ", todo dia às " + horaDaCopia(System::getProperty) + " (a próxima em "
                + espera.toHours() + " h " + espera.toMinutesPart() + " min)"));
        System.out.println("  Módulos: " + String.join(", ", servidor.nomesPublicados()));
        System.out.println("Nas estações: -D" + Rede.PROPRIEDADE_SERVIDOR + "=" + ip);
    }

    /**
     * Conecta ao banco. Se não conseguir, avisa no console e deixa o servidor seguir sem banco.
     *
     * @param configuracao endereço e credenciais do banco
     * @return a persistência, ou vazio se o banco não estiver disponível
     */
    static Optional<Persistencia> conectarAoBanco(ConfiguracaoBanco configuracao) {
        try {
            return Optional.of(Persistencia.conectar(configuracao));
        } catch (IllegalStateException e) {
            System.err.println("AVISO: " + e.getMessage());
            System.err.println("AVISO: o servidor vai abrir sem banco; os módulos que usam o banco não serão publicados.");
            return Optional.empty();
        }
    }

    /**
     * Publica na rede um objeto para cada contrato do {@code shared}.
     * Cada módulo novo entra aqui com uma linha.
     *
     * <p>Os módulos que usam o banco só são publicados quando ele está conectado.</p>
     *
     * @param servidor o registro RMI já iniciado
     * @param banco    a persistência, ou vazio se o servidor abriu sem banco
     * @throws RemoteException se algum objeto não puder ser publicado
     */
    static void publicarModulos(ServidorRmi servidor, Optional<Persistencia> banco) throws RemoteException {
        publicarModulos(servidor, banco, new CentralDeNotificacoes());
    }

    static void publicarModulos(ServidorRmi servidor, Optional<Persistencia> banco,
                                CentralDeNotificacoes notificacoes) throws RemoteException {
        Clock relogio = Clock.systemDefaultZone();
        if (banco.isPresent()) {
            UsuarioService usuarios = criarUsuarios(banco.get(), relogio);
            servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoImpl(usuarios));
            publicarComAviso(servidor, GestaoDeUsuariosRemoto.class, new GestaoDeUsuariosRemotoImpl(usuarios),
                    TipoMudanca.USUARIOS, notificacoes);
            ParametroService parametros = criarParametros(banco.get(), arquivoDeParametros(System::getProperty));
            PagamentoService pagamentos = criarPagamentos(banco.get(), parametros, relogio);
            PedidoService pedidos = criarPedidoService(banco.get(), pagamentos, parametros, relogio);
            publicarComAviso(servidor, PedidoRemoto.class, criarPedidos(banco.get(), pedidos, pagamentos),
                    TipoMudanca.PEDIDOS, notificacoes);
            publicarComAviso(servidor, PagamentoRemoto.class, new PagamentoRemotoImpl(pagamentos),
                    TipoMudanca.PEDIDOS, notificacoes);
            publicarComAviso(servidor, ParametroRemoto.class, new ParametroRemotoImpl(parametros),
                    TipoMudanca.PARAMETROS, notificacoes);
            publicarComAviso(servidor, ProdutoRemoto.class, criarProdutos(banco.get(), relogio),
                    TipoMudanca.PRODUTOS, notificacoes);
            publicarComAviso(servidor, ClienteRemoto.class, criarClientes(banco.get(), relogio),
                    TipoMudanca.CLIENTES, notificacoes);
            publicarComAviso(servidor, FinanceiroRemoto.class, criarFinanceiro(banco.get(), pagamentos, relogio),
                    TipoMudanca.FINANCEIRO, notificacoes);
            publicarComAviso(servidor, EntregaRemoto.class, criarEntregas(banco.get(), pedidos, relogio),
                    TipoMudanca.PEDIDOS, notificacoes);
            servidor.publicar(DashboardRemoto.class, criarDashboard(banco.get(), relogio));
            publicarComAviso(servidor, FornecedorRemoto.class, criarFornecedores(banco.get(), relogio),
                    TipoMudanca.FORNECEDORES, notificacoes);
            publicarComAviso(servidor, InsumoRemoto.class, criarEstoque(banco.get(), relogio),
                    TipoMudanca.ESTOQUE, notificacoes);
            servidor.publicar(ComprasRemoto.class, criarCompras(banco.get(), relogio));
            publicarComAviso(servidor, ImportacaoRemoto.class, criarImportacao(banco.get(), relogio),
                    TipoMudanca.ESTOQUE, notificacoes);
            servidor.publicar(RelatorioRemoto.class, criarRelatorios(banco.get(), relogio));
            servidor.publicar(FiscalRemoto.class, criarFiscal(banco.get(), relogio));
            publicarComAviso(servidor, LgpdRemoto.class, criarLgpd(banco.get(), relogio),
                    TipoMudanca.CLIENTES, notificacoes);
            publicarComAviso(servidor, BackupRemoto.class, criarBackup(banco.get(), criarBackupService(
                    ConfiguracaoBanco.lerDoAmbiente(), pastaDasCopias(System::getProperty), relogio), relogio),
                    TipoMudanca.PARAMETROS, notificacoes);
            servidor.publicar(NotificacaoRemoto.class, notificacoes);
            if (!usuarios.existeSuperAdmin()) {
                System.err.println("AVISO: nenhum Super Admin no banco: ninguém consegue cadastrar usuários. "
                        + "Crie o primeiro pelo README, seção 4 (\"Primeiro Super Admin\").");
            }
        } else {
            System.err.println("AVISO: sem banco, o login, os pedidos, os pagamentos, os parâmetros, os produtos, os clientes, o financeiro, as entregas, o painel, os fornecedores, o estoque, as compras, a importação, os relatórios, o fiscal, a LGPD e as cópias de segurança não foram publicados: "
                    + "ninguém consegue entrar nas estações.");
        }
    }

    private static <T extends java.rmi.Remote> void publicarComAviso(ServidorRmi servidor, Class<T> contrato, T alvo,
                                                                     TipoMudanca tipo,
                                                                     CentralDeNotificacoes notificacoes)
            throws RemoteException {
        servidor.publicar(contrato, NotificadorDeMudancas.envolver(contrato, alvo, tipo, notificacoes::notificar));
    }

    /**
     * Monta o M01 (login e usuários) sobre o banco: DAO, hash de senha e service.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a hora gravada no log de auditoria
     * @return o service pronto para as duas implementações remotas do M01
     */
    static UsuarioService criarUsuarios(Persistencia banco, Clock relogio) {
        return new UsuarioService(new FuncionarioHibernateDAO(banco.fabrica()), new HashDeSenha(), relogio);
    }

    /**
     * Monta os pagamentos (M06) sobre o banco, com a taxa de cada forma de pagamento lida dos
     * parâmetros (M12) a cada pagamento.
     *
     * @param banco      a persistência do servidor
     * @param parametros de onde vêm as taxas que o gerente configurou
     * @param relogio    de onde vem a data e a hora do pagamento registrado sem data
     * @return o service, usado pelos pagamentos e pelos pedidos (sinal e saldo)
     */
    static PagamentoService criarPagamentos(Persistencia banco, ParametroService parametros, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new PagamentoService(new PagamentoHibernateDAO(fabrica), new PedidoHibernateDAO(fabrica),
                parametros::taxasDePagamento, taxaDeEntrega(fabrica), relogio);
    }

    /**
     * A taxa de entrega cobrada de cada pedido, lida da entrega gravada (M07), para o saldo devedor
     * (RN04) e a conta a receber (RF04).
     *
     * @param fabrica a fábrica de {@code EntityManager} do banco
     * @return a consulta da taxa; zero para o pedido sem entrega registrada
     */
    static TaxaDeEntregaDoPedido taxaDeEntrega(EntityManagerFactory fabrica) {
        EntregaHibernateDAO entregas = new EntregaHibernateDAO(fabrica);
        return idPedido -> {
            Entrega entrega = entregas.buscarPorPedido(idPedido);
            return entrega == null ? BigDecimal.ZERO : entrega.getTaxaCobradaCliente();
        };
    }

    /**
     * Monta os parâmetros (M12): o arquivo com o sinal, a grande encomenda e as taxas, e o banco, para conferir o papel
     * de quem muda.
     *
     * @param banco               a persistência do servidor
     * @param arquivoDeParametros onde ficam os parâmetros que o gerente configurou
     * @return o service, usado pela tela de parâmetros e pelos pedidos a cada regra do sinal
     */
    static ParametroService criarParametros(Persistencia banco, Path arquivoDeParametros) {
        return new ParametroService(new ParametrosEmArquivoDAO(arquivoDeParametros),
                new FuncionarioHibernateDAO(banco.fabrica()));
    }

    /**
     * Monta os pedidos (M05) sobre o banco, com o que eles usam dos outros módulos: os pagamentos
     * (M06), os parâmetros do sinal (M12), a ficha técnica e a baixa de estoque (M03) e os
     * clientes (M04).
     *
     * @param banco      a persistência do servidor
     * @param pagamentos o total pago de cada pedido
     * @param parametros o percentual do sinal e a capacidade diária da cozinha atuais
     * @param relogio    de onde vem a data e a hora do pedido e da exceção de saldo
     * @return as regras dos pedidos, usadas pela implementação remota e pelas entregas
     */
    static PedidoService criarPedidoService(Persistencia banco, PagamentoService pagamentos, ParametroService parametros,
                                            Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        ProducaoPelaFichaTecnica producao = new ProducaoPelaFichaTecnica(new ProdutoHibernateDAO(fabrica),
                new BaixaEstoqueService(new EstoqueInsumoServiceImpl(fabrica)));
        return new PedidoService(new PedidoHibernateDAO(fabrica), pagamentos, producao,
                parametros::parametrosDoPedido, parametros::capacidadeDiaria, taxaDeEntrega(fabrica),
                new FuncionarioHibernateDAO(fabrica), relogio);
    }

    /**
     * Monta a implementação remota dos pedidos (M05) com os clientes (M04) e os produtos (M03) do banco.
     *
     * @param banco      a persistência do servidor
     * @param pedidos    as regras dos pedidos
     * @param pagamentos o total pago de cada pedido
     * @return a implementação pronta para publicar
     */
    static PedidoRemotoImpl criarPedidos(Persistencia banco, PedidoService pedidos, PagamentoService pagamentos) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new PedidoRemotoImpl(pedidos, pagamentos, new ClienteHibernateDAO(fabrica), new ProdutoHibernateDAO(fabrica),
                new AdicionalHibernateDAO(fabrica), new EstoqueInsumoServiceImpl(fabrica)::buscarInsumo);
    }

    /**
     * Monta as entregas (RF08) sobre o banco: a saída passa o pedido para "Em rota" pelo
     * {@link PedidoService}, que grava quem fez no log de auditoria.
     *
     * @param banco   a persistência do servidor
     * @param pedidos as regras dos pedidos
     * @param relogio de onde vem a hora da saída
     * @return a implementação pronta para publicar
     */
    static EntregaRemotoImpl criarEntregas(Persistencia banco, PedidoService pedidos, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new EntregaRemotoImpl(new EntregaService(new EntregaHibernateDAO(fabrica),
                new PedidoHibernateDAO(fabrica)::buscarPorId, relogio), pedidos::sairParaEntrega);
    }

    /**
     * Monta o painel (RF16) sobre o banco: os pedidos, os pagamentos, as entregas, a ficha técnica dos
     * produtos e as despesas pagas no período (gastos gerais do Financeiro).
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a data de hoje dos períodos do painel
     * @return a implementação pronta para publicar
     */
    static DashboardRemotoImpl criarDashboard(Persistencia banco, Clock relogio) {
        return new DashboardRemotoImpl(criarResultados(banco, relogio), relogio);
    }

    /**
     * Monta as contas de resultado (RN05) usadas pelo painel, pelos relatórios e pelo resumo fiscal.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a data de hoje
     * @return o serviço de resultado sobre o banco
     */
    static ResultadoService criarResultados(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new ResultadoService(new PedidoHibernateDAO(fabrica)::listarPedidos,
                new PagamentoHibernateDAO(fabrica)::listarPorPedido, new EntregaHibernateDAO(fabrica)::listarTodas,
                new ProdutoHibernateDAO(fabrica)::listarTodos, criarDespesas(banco, relogio)::pagoNoPeriodo,
                new EstoqueInsumoServiceImpl(fabrica)::listarInsumos);
    }

    private static ContaPagarService criarDespesas(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new ContaPagarService(new ContaPagarHibernateDAO(fabrica), new FuncionarioHibernateDAO(fabrica), relogio);
    }

    /**
     * Monta os relatórios por período (RF15) sobre o banco, com as mesmas contas do painel.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a data de hoje
     * @return a implementação pronta para publicar
     */
    static RelatorioRemotoImpl criarRelatorios(Persistencia banco, Clock relogio) {
        return new RelatorioRemotoImpl(new RelatorioService(criarResultados(banco, relogio)));
    }

    /**
     * Monta a parte fiscal (RF09, RF21) sobre o banco: o resumo com o imposto estimado. A emissão de
     * nota fica sem emissor, porque depende do certificado digital e do credenciamento na SEFAZ.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a data de hoje
     * @return a implementação pronta para publicar
     */
    static FiscalRemotoImpl criarFiscal(Persistencia banco, Clock relogio) {
        return new FiscalRemotoImpl(new FiscalService(criarResultados(banco, relogio),
                criarDespesas(banco, relogio)::pagoNoPeriodo, new PedidoHibernateDAO(banco.fabrica())::buscarPorId,
                EmissorFiscal.NENHUM));
    }

    /**
     * Monta os fornecedores sobre o banco: o cadastro e as compras de cada um pelas entradas do estoque;
     * a alteração e a exclusão vão para o log de auditoria.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem o mês corrente das compras e a hora gravada na auditoria
     * @return a implementação pronta para publicar
     */
    static FornecedorRemotoImpl criarFornecedores(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new FornecedorRemotoImpl(new FornecedorService(new FornecedorHibernateDAO(fabrica)),
                new EstoqueInsumoServiceImpl(fabrica)::listarMovimentacoesDesde,
                new ConferenciaDePapel(new FuncionarioHibernateDAO(fabrica)), relogio,
                auditoria(banco, "fornecedor", relogio));
    }

    /**
     * Monta o estoque de insumos (M03) sobre o banco: os saldos, o consumo previsto pelos pedidos e as
     * movimentações manuais com o log de auditoria (RF18).
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a data de hoje e a hora gravada no log
     * @return a implementação pronta para publicar
     */
    static InsumoRemotoImpl criarEstoque(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        FuncionarioHibernateDAO funcionarios = new FuncionarioHibernateDAO(fabrica);
        return new InsumoRemotoImpl(new EstoqueInsumoServiceImpl(fabrica, relogio),
                new PedidoHibernateDAO(fabrica)::listarPedidos, new ProdutoHibernateDAO(fabrica)::listarTodos,
                new FornecedorHibernateDAO(fabrica)::listarTodos, funcionarios::listarTodos,
                new ConferenciaDePapel(funcionarios), relogio, new AdicionalHibernateDAO(fabrica)::listarTodos);
    }

    /**
     * Monta a lista de compras (RF13) sobre o banco: os pedidos em aberto, as fichas técnicas e o estoque.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a hora do cálculo
     * @return a implementação pronta para publicar
     */
    static ComprasRemotoImpl criarCompras(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new ComprasRemotoImpl(new ListaDeComprasService(new PedidoHibernateDAO(fabrica)::listarPedidos,
                new ProdutoHibernateDAO(fabrica)::listarTodos, new EstoqueInsumoServiceImpl(fabrica)::listarInsumos,
                relogio));
    }

    /**
     * Monta a importação de insumos por CSV (RF19) sobre o banco: tudo ou nada, com o log de auditoria.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a hora gravada no log
     * @return a implementação pronta para publicar
     */
    static ImportacaoRemotoImpl criarImportacao(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        EstoqueInsumoServiceImpl estoque = new EstoqueInsumoServiceImpl(fabrica, relogio);
        return new ImportacaoRemotoImpl(new LeitorDeCsvDeInsumos(),
                nome -> estoque.buscarInsumosPorNome(nome).stream().anyMatch(i -> i.getNome().equalsIgnoreCase(nome.trim())),
                (idFuncionario, linhas) -> estoque.cadastrarInsumos(linhas.stream().map(l -> {
                    Insumo insumo = new Insumo(l.nome(), l.unidade(), l.estoqueMinimo(), l.custoUnitario());
                    insumo.setDataValidade(l.validade());
                    return insumo;
                }).toList(), idFuncionario),
                new ConferenciaDePapel(new FuncionarioHibernateDAO(fabrica)));
    }

    /**
     * Monta os produtos (M03) sobre o banco, para as telas de produtos e de novo pedido: a leitura, e o
     * cadastro, a alteração com a ficha técnica e a exclusão do produto sem pedidos, só para a gestão e
     * com o log de auditoria.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a hora gravada na auditoria
     * @return a implementação pronta para publicar
     */
    static ProdutoRemotoImpl criarProdutos(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new ProdutoRemotoImpl(new ProdutoService(new ProdutoHibernateDAO(fabrica)),
                new EstoqueInsumoServiceImpl(fabrica)::buscarInsumo,
                new ConferenciaDePapel(new FuncionarioHibernateDAO(fabrica)), auditoria(banco, "produto", relogio),
                new PedidoHibernateDAO(fabrica)::listarPedidos, new AdicionalHibernateDAO(fabrica));
    }

    /**
     * Grava uma linha no log de auditoria numa transação própria (RF18).
     *
     * @param banco   a persistência do servidor
     * @param tabela  a tabela afetada
     * @param relogio de onde vem a hora gravada
     * @return recebe o identificador de quem fez e o que fez
     */
    static BiConsumer<Integer, String> auditoria(Persistencia banco, String tabela, Clock relogio) {
        return (idFuncionario, acao) -> banco.executarEmTransacao(em -> em.persist(new LogAuditoria(
                em.find(Funcionario.class, idFuncionario), acao, tabela, LocalDateTime.now(relogio))));
    }

    /**
     * Monta os clientes (M04) sobre o banco, para a tela de clientes e o novo pedido. O resumo de
     * cada cliente vem dos pedidos gravados (M05); a alteração e a exclusão vão para o log de auditoria.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a data de hoje e a hora gravada na auditoria
     * @return a implementação pronta para publicar
     */
    static ClienteRemotoImpl criarClientes(Persistencia banco, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        return new ClienteRemotoImpl(new ClienteService(new ClienteHibernateDAO(fabrica)),
                new PedidoHibernateDAO(fabrica)::listarPedidos, relogio,
                new ConferenciaDePapel(new FuncionarioHibernateDAO(fabrica)), auditoria(banco, "cliente", relogio));
    }

    /**
     * Monta a anonimização de clientes (RNF03) sobre o banco: troca e auditoria na mesma transação.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a hora gravada na auditoria
     * @return a implementação pronta para publicar
     */
    static LgpdRemotoImpl criarLgpd(Persistencia banco, Clock relogio) {
        return new LgpdRemotoImpl(banco.fabrica(), new ConferenciaDePapel(new FuncionarioHibernateDAO(banco.fabrica())),
                relogio);
    }

    /**
     * Monta a cópia de segurança (RNF05) com o {@code pg_dump} do PostgreSQL do servidor. A senha,
     * quando veio da configuração, vai para o {@code pg_dump} pela variável {@code PGPASSWORD}; sem
     * ela, o {@code pg_dump} usa o {@code ~/.pgpass}, como o servidor.
     *
     * @param configuracao o banco do servidor
     * @param pasta        onde guardar as cópias
     * @param relogio      de onde vem a hora do nome do arquivo
     * @return o serviço de cópia
     */
    static BackupService criarBackupService(ConfiguracaoBanco configuracao, Path pasta, Clock relogio) {
        Map<String, String> ambiente = configuracao.senha() == null ? Map.of() : Map.of("PGPASSWORD", configuracao.senha());
        return new BackupService(configuracao.host(), configuracao.porta(), configuracao.nomeDoBanco(),
                configuracao.usuario(), new PastaNoDisco(pasta), new ExecutorDoSistema(ambiente), relogio);
    }

    /**
     * Monta a cópia de segurança pela rede, só para o Super Admin, com a auditoria no banco.
     *
     * @param banco   a persistência do servidor
     * @param backup  o serviço de cópia
     * @param relogio de onde vem a hora gravada na auditoria
     * @return a implementação pronta para publicar
     */
    static BackupRemotoImpl criarBackup(Persistencia banco, BackupService backup, Clock relogio) {
        return new BackupRemotoImpl(backup, new ConferenciaDePapel(new FuncionarioHibernateDAO(banco.fabrica())),
                auditoria(banco, "banco", relogio));
    }

    /**
     * Descobre a pasta das cópias de segurança: o caminho de {@code -Dcoreerp.copias} ou, sem ela,
     * {@code CoreERP/copias} na pasta do usuário que roda o servidor.
     *
     * @param propriedades de onde ler as opções (no servidor, {@code System::getProperty})
     * @return a pasta, que pode ainda não existir
     */
    static Path pastaDasCopias(UnaryOperator<String> propriedades) {
        String valor = propriedades.apply(PROPRIEDADE_COPIAS);
        if (valor != null && !valor.isBlank()) {
            return Path.of(valor.trim());
        }
        return Path.of(propriedades.apply("user.home"), "CoreERP", "copias");
    }

    /**
     * Descobre a hora da cópia diária: {@code -Dcoreerp.copias.hora} (ex.: {@code 23:30}) ou 02:00.
     *
     * @param propriedades de onde ler as opções (no servidor, {@code System::getProperty})
     * @return a hora do dia
     */
    static LocalTime horaDaCopia(UnaryOperator<String> propriedades) {
        String valor = propriedades.apply(PROPRIEDADE_HORA_DA_COPIA);
        if (valor == null || valor.isBlank()) {
            return HORA_PADRAO_DA_COPIA;
        }
        try {
            return LocalTime.parse(valor.trim());
        } catch (DateTimeParseException e) {
            System.err.println("AVISO: -D" + PROPRIEDADE_HORA_DA_COPIA + "=" + valor + " não é uma hora (use 02:00); "
                    + "a cópia diária fica às " + HORA_PADRAO_DA_COPIA + ".");
            return HORA_PADRAO_DA_COPIA;
        }
    }

    /**
     * Descobre o arquivo de parâmetros (M12): o caminho de {@code -Dcoreerp.parametros} ou, sem ela,
     * {@code .coreerp/parametros.properties} na pasta do usuário que roda o servidor.
     *
     * @param propriedades de onde ler as opções (no servidor, {@code System::getProperty})
     * @return o caminho do arquivo, que pode ainda não existir
     */
    static Path arquivoDeParametros(UnaryOperator<String> propriedades) {
        String valor = propriedades.apply(PROPRIEDADE_PARAMETROS);
        if (valor != null && !valor.isBlank()) {
            return Path.of(valor.trim());
        }
        return Path.of(propriedades.apply("user.home"), ".coreerp", "parametros.properties");
    }

    /**
     * Monta o Financeiro (M08) sobre o banco: as despesas na tabela {@code despesa} (RF03), as contas a
     * receber pelos pedidos e pagamentos gravados (RF04) e o fluxo de caixa com os dois (RF05).
     *
     * @param banco      a persistência do servidor
     * @param pagamentos as regras dos pagamentos, para o valor recebido pelo Financeiro virar pagamento do pedido
     * @param relogio    de onde vem a data de hoje
     * @return a implementação remota do Financeiro
     */
    static FinanceiroRemotoImpl criarFinanceiro(Persistencia banco, PagamentoService pagamentos, Clock relogio) {
        EntityManagerFactory fabrica = banco.fabrica();
        ContaPagarDAO contasPagar = new ContaPagarHibernateDAO(fabrica);
        ContaReceberDAO contasReceber = new ContaReceberPelosPedidosDAO(new PedidoHibernateDAO(fabrica)::listarPedidos,
                new PagamentoHibernateDAO(fabrica)::listarTodos,
                (idPedido, valor, forma, tipo) -> pagamentos.registrar(idPedido, valor, forma, tipo, null),
                taxaDeEntrega(fabrica));
        return new FinanceiroRemotoImpl(
                new ContaPagarService(contasPagar, new FuncionarioHibernateDAO(fabrica), relogio),
                new ContaReceberService(contasReceber, relogio),
                new FluxoDeCaixaService(contasPagar, contasReceber, relogio, SALDO_INICIAL_DO_CAIXA, RESERVA_MINIMA));
    }
}

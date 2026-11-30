package coreerp.cliente.remoto;

import coreerp.cliente.AlteracaoDoClienteDTO;
import coreerp.cliente.ClienteDTO;
import coreerp.cliente.EnderecoDTO;
import coreerp.cliente.NovoClienteDTO;
import coreerp.cliente.NovoEnderecoDTO;
import coreerp.cliente.dao.ClienteHibernateDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.cliente.service.ClienteService;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.model.Pedido;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.usuario.service.ConferenciaDePapel;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O {@link ClienteRemotoImpl} sobre o {@link ClienteHibernateDAO} com banco H2 em memória: o
 * cliente lido fica fora do {@code EntityManager}, então o endereço novo é gravado pelo
 * {@code merge} da atualização.
 */
class ClienteRemotoComBancoTest {

    private SessionFactory sessionFactory;
    private ClienteRemotoImpl remoto;
    private final List<Pedido> pedidos = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private Funcionario gerente;
    private Funcionario atendente;

    @BeforeEach
    void prepararBanco() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Cliente.class);
        configuracao.addAnnotatedClass(Endereco.class);
        configuracao.addAnnotatedClass(TelefoneCliente.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:cliente_remoto_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();
        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        gerente = usuarios.gravar("José Almeida", "jose", "senha-do-jose", Papel.ADMINISTRATIVO);
        atendente = usuarios.gravar("Leonor Martins", "leonor", "senha-da-leonor", Papel.OPERACIONAL);
        remoto = new ClienteRemotoImpl(new ClienteService(new ClienteHibernateDAO(sessionFactory)), () -> pedidos,
                Clock.systemDefaultZone(), new ConferenciaDePapel(usuarios.dao), (id, acao) -> log.add(id + ": " + acao));
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    @Test
    void clienteCadastradoRecebeOsEnderecosDaEntregaNoBanco() {
        ClienteDTO beatriz = remoto.cadastrar(new NovoClienteDTO("Beatriz Santos", "45612378955", "(19) 99876-5432"));

        EnderecoDTO primeiro = remoto.adicionarEndereco(beatriz.id(), new NovoEnderecoDTO("13330-010",
                "Rua Pedro Gonçalves", "120", null, "Centro", "Indaiatuba", "SP"));
        EnderecoDTO segundo = remoto.adicionarEndereco(beatriz.id(), new NovoEnderecoDTO("13334170",
                "Av. Presidente Vargas", "850", "Apto 42", "Cidade Nova", "Indaiatuba", "SP"));

        assertTrue(primeiro.id() > 0);
        assertTrue(segundo.id() > primeiro.id());
        assertEquals("Apto 42", segundo.complemento());
        ClienteDTO lida = remoto.listarClientes().get(0);
        assertEquals(List.of(primeiro, segundo), lida.enderecos());
        assertEquals(List.of("19998765432"), lida.telefones());
    }

    @Test
    void enderecoRecusadoNaoFicaGravado() {
        ClienteDTO beatriz = remoto.cadastrar(new NovoClienteDTO("Beatriz Santos", "45612378955", "19998765432"));

        assertThrows(RegraDeNegocioException.class, () -> remoto.adicionarEndereco(beatriz.id(),
                new NovoEnderecoDTO("13330010", "Rua A", "1", null, "Centro", "Indaiatuba", "S")));

        assertEquals(List.of(), remoto.listarClientes().get(0).enderecos());
    }

    private ClienteDTO beatrizComEndereco() {
        ClienteDTO beatriz = remoto.cadastrar(new NovoClienteDTO("Beatriz Santos", "45612378955", "(19) 99876-5432"));
        remoto.adicionarEndereco(beatriz.id(), new NovoEnderecoDTO("13330010", "Rua Pedro Gonçalves", "120", null,
                "Centro", "Indaiatuba", "SP"));
        return remoto.listarClientes().get(0);
    }

    private void pedidoDa(ClienteDTO cliente, Integer idEndereco) {
        Cliente dono = new Cliente(cliente.nome(), cliente.cpfCnpj(), null);
        dono.setIdCliente(cliente.id());
        Pedido pedido = new Pedido();
        pedido.setCliente(dono);
        pedido.setDataHoraPedido(LocalDateTime.of(2026, 11, 20, 10, 0));
        if (idEndereco != null) {
            Endereco endereco = new Endereco("13330010", "Rua Pedro Gonçalves", "120", null, "Centro", "Indaiatuba", "SP");
            endereco.setIdEndereco(idEndereco);
            pedido.setEndereco(endereco);
        }
        pedidos.add(pedido);
    }

    @Test
    void atendenteAlteraNomeDocumentoTelefonesETiraEnderecoSemPedido() {
        ClienteDTO beatriz = beatrizComEndereco();

        ClienteDTO alterada = remoto.alterarCliente(atendente.getIdFuncionario(), beatriz.id(),
                new AlteracaoDoClienteDTO("Beatriz Santos Lima", "456.123.789-55", List.of("(19) 3875-1234",
                        "(19) 98111-0003"), List.of(beatriz.enderecos().get(0).id())));

        assertEquals("Beatriz Santos Lima", alterada.nome());
        assertEquals(List.of("1938751234", "19981110003"), alterada.telefones().stream().sorted().toList());
        assertEquals(List.of(), alterada.enderecos());
        assertEquals(alterada, remoto.listarClientes().get(0));
        assertEquals(List.of(atendente.getIdFuncionario() + ": Alterou o cadastro do cliente Beatriz Santos (agora "
                + "Beatriz Santos Lima): 2 telefones, 1 endereço removido"), log);
    }

    @Test
    void alteracaoSemTelefoneOuTirandoEnderecoDePedidoNaoGrava() {
        ClienteDTO beatriz = beatrizComEndereco();
        int idEndereco = beatriz.enderecos().get(0).id();
        pedidoDa(beatriz, idEndereco);

        assertEquals("Informe pelo menos um telefone: é por ele que o cliente é identificado (RN09).",
                assertThrows(RegraDeNegocioException.class, () -> remoto.alterarCliente(atendente.getIdFuncionario(),
                        beatriz.id(), new AlteracaoDoClienteDTO("Beatriz", "45612378955", List.of(" "), List.of())))
                        .getMessage());
        assertEquals("O endereço Rua Pedro Gonçalves, 120 - Centro, Indaiatuba/SP já foi usado em um pedido e não "
                + "pode sair do cadastro.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.alterarCliente(atendente.getIdFuncionario(), beatriz.id(), new AlteracaoDoClienteDTO(
                        "Beatriz", "45612378955", List.of("19998765432"), List.of(idEndereco)))).getMessage());
        ClienteDTO depois = remoto.listarClientes().get(0);
        assertEquals(beatriz.nome(), depois.nome());
        assertEquals(beatriz.telefones(), depois.telefones());
        assertEquals(beatriz.enderecos(), depois.enderecos());
        assertTrue(log.isEmpty());
    }

    @Test
    void soAGestaoExcluiESoClienteSemPedido() {
        ClienteDTO beatriz = beatrizComEndereco();
        ClienteDTO bruno = remoto.cadastrar(new NovoClienteDTO("Bruno Dias", "52998224725", "19981110003"));
        pedidoDa(beatriz, null);

        assertEquals("Só um usuário Administrativo pode excluir clientes.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirCliente(atendente.getIdFuncionario(), bruno.id())).getMessage());
        assertEquals("Beatriz Santos tem 1 pedido registrado e não pode ser excluído. Para apagar os dados pessoais, "
                + "use Anonimizar (LGPD).", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirCliente(gerente.getIdFuncionario(), beatriz.id())).getMessage());

        remoto.excluirCliente(gerente.getIdFuncionario(), bruno.id());

        assertEquals(List.of("Beatriz Santos"), remoto.listarClientes().stream().map(ClienteDTO::nome).toList());
        assertEquals(List.of(gerente.getIdFuncionario() + ": Excluiu o cliente Bruno Dias (sem pedidos)"), log);
    }
}

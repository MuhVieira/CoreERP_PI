package coreerp.servidor;

import coreerp.comum.RegraDeNegocioException;
import coreerp.comum.Rede;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.TelefoneFuncionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;
import coreerp.usuario.remoto.UsuarioRemotoImpl;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServidorRmiTest {

    private ServidorRmi servidor;
    private int porta;

    @BeforeEach
    void subirServidor() throws IOException {
        porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void estacaoEntraPelaRedeComUsuarioCerto() throws Exception {
        servidor.publicar(UsuarioRemoto.class, loginComALeonor());

        UsuarioDTO usuario = buscarNaRede().entrar("leonor", "senha-da-leonor".toCharArray());

        assertEquals("leonor", usuario.login());
        assertEquals(Papel.OPERACIONAL, usuario.papel());
    }

    @Test
    void regraDeNegocioAtravessaARedeComAMensagem() throws Exception {
        servidor.publicar(UsuarioRemoto.class, loginComALeonor());
        UsuarioRemoto remoto = buscarNaRede();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.entrar("leonor", "errada".toCharArray()));

        assertEquals("Usuário ou senha inválidos. Confira e tente de novo.", erro.getMessage());
    }

    @Test
    void comBancoPublicaOLoginAGestaoDeUsuariosOsPedidosOsPagamentosOsParametrosOsProdutosEOsClientes() throws Exception {
        try (Persistencia banco = new Persistencia(bancoH2())) {
            AppServidor.publicarModulos(servidor, Optional.of(banco));

            assertEquals(List.of("UsuarioRemoto", "GestaoDeUsuariosRemoto", "PedidoRemoto", "PagamentoRemoto",
                    "ParametroRemoto", "ProdutoRemoto", "ClienteRemoto", "FinanceiroRemoto", "EntregaRemoto", "DashboardRemoto",
                    "FornecedorRemoto", "InsumoRemoto", "ComprasRemoto", "ImportacaoRemoto", "RelatorioRemoto", "FiscalRemoto", "LgpdRemoto", "BackupRemoto", "NotificacaoRemoto"),
                    servidor.nomesPublicados());
            assertEquals(List.of("BackupRemoto", "ClienteRemoto", "ComprasRemoto", "DashboardRemoto", "EntregaRemoto", "FinanceiroRemoto", "FiscalRemoto", "FornecedorRemoto",
                    "GestaoDeUsuariosRemoto", "ImportacaoRemoto", "InsumoRemoto", "LgpdRemoto", "NotificacaoRemoto", "PagamentoRemoto", "ParametroRemoto", "PedidoRemoto", "ProdutoRemoto", "RelatorioRemoto",
                    "UsuarioRemoto"),
                    Arrays.stream(LocateRegistry.getRegistry("localhost", porta).list()).sorted().toList());
        }
    }

    @Test
    void semBancoNaoPublicaNenhumModulo() throws Exception {
        AppServidor.publicarModulos(servidor, Optional.empty());

        assertEquals(List.of(), servidor.nomesPublicados());
    }

    @Test
    void publicarDeNovoTrocaAImplementacao() throws Exception {
        servidor.publicar(UsuarioRemoto.class, loginComALeonor());
        servidor.publicar(UsuarioRemoto.class, (login, senha) -> new UsuarioDTO(9, login, "Outro", Papel.SUPER_ADMIN));

        assertEquals("Outro", buscarNaRede().entrar("x", new char[]{'1'}).nome());
        assertEquals(List.of("UsuarioRemoto"), servidor.nomesPublicados());
    }

    @Test
    void depoisDeFecharAPortaFicaLivre() throws Exception {
        servidor.publicar(UsuarioRemoto.class, loginComALeonor());
        servidor.close();

        servidor = assertDoesNotThrow(() -> ServidorRmi.iniciar(porta));
    }

    @Test
    void segundoServidorNaMesmaPortaFalha() {
        assertThrows(RemoteException.class, () -> ServidorRmi.iniciar(porta));
    }

    private static UsuarioRemoto loginComALeonor() {
        CenarioDeUsuarios cenario = new CenarioDeUsuarios();
        cenario.gravar("Leonor", "leonor", "senha-da-leonor", Papel.OPERACIONAL);
        return new UsuarioRemotoImpl(cenario.service);
    }

    private static SessionFactory bancoH2() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Setor.class);
        configuracao.addAnnotatedClass(Cargo.class);
        configuracao.addAnnotatedClass(Funcionario.class);
        configuracao.addAnnotatedClass(TelefoneFuncionario.class);
        configuracao.addAnnotatedClass(LogAuditoria.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:servidor_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        return configuracao.buildSessionFactory();
    }

    private UsuarioRemoto buscarNaRede() throws RemoteException, NotBoundException {
        Registry registro = LocateRegistry.getRegistry("localhost", porta);
        return (UsuarioRemoto) registro.lookup(Rede.nomeNoRegistro(UsuarioRemoto.class));
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

package coreerp.servidor;

import coreerp.comum.RegraDeNegocioException;
import coreerp.comum.Rede;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.remoto.UsuarioRemotoProvisorio;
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
        servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());

        UsuarioDTO usuario = buscarNaRede().entrar("leonor", "1234".toCharArray());

        assertEquals("leonor", usuario.login());
        assertEquals(Papel.OPERACIONAL, usuario.papel());
    }

    @Test
    void regraDeNegocioAtravessaARedeComAMensagem() throws Exception {
        servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());
        UsuarioRemoto remoto = buscarNaRede();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> remoto.entrar("leonor", "errada".toCharArray()));

        assertEquals("Usuário ou senha inválidos. Confira e tente de novo.", erro.getMessage());
    }

    @Test
    void publicaComONomeDoContrato() throws Exception {
        AppServidor.publicarModulos(servidor);

        assertEquals(List.of("UsuarioRemoto", "FinanceiroRemoto"), servidor.nomesPublicados());
        assertEquals(List.of("FinanceiroRemoto", "UsuarioRemoto"),
                Arrays.stream(LocateRegistry.getRegistry("localhost", porta).list()).sorted().toList());
    }

    @Test
    void publicarDeNovoTrocaAImplementacao() throws Exception {
        servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());
        servidor.publicar(UsuarioRemoto.class, (login, senha) -> new UsuarioDTO(9, login, "Outro", Papel.SUPER_ADMIN));

        assertEquals("Outro", buscarNaRede().entrar("x", new char[]{'1'}).nome());
        assertEquals(List.of("UsuarioRemoto"), servidor.nomesPublicados());
    }

    @Test
    void depoisDeFecharAPortaFicaLivre() throws Exception {
        servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());
        servidor.close();

        servidor = assertDoesNotThrow(() -> ServidorRmi.iniciar(porta));
    }

    @Test
    void segundoServidorNaMesmaPortaFalha() {
        assertThrows(RemoteException.class, () -> ServidorRmi.iniciar(porta));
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

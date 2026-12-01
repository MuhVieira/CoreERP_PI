package coreerp.principal;

import coreerp.comum.RegraDeNegocioException;
import coreerp.comum.Rede;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.UsuarioRemoto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.rmi.NoSuchObjectException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RemotoSobDemandaTest {

    private int porta;
    private Registry registro;
    private final List<Remote> exportados = new ArrayList<>();

    @BeforeEach
    void escolherPorta() throws IOException {
        porta = portaLivre();
    }

    @AfterEach
    void derrubarServidor() {
        derrubar();
    }

    @Test
    void servidorDesligadoViraRemoteException() {
        UsuarioRemoto usuarios = RemotoSobDemanda.criar(UsuarioRemoto.class, "localhost", porta);

        assertThrows(RemoteException.class, () -> usuarios.entrar("lucas", new char[]{'1'}));
    }

    @Test
    void servidorSemOModuloViraRemoteException() throws Exception {
        registro = LocateRegistry.createRegistry(porta);
        UsuarioRemoto usuarios = RemotoSobDemanda.criar(UsuarioRemoto.class, "localhost", porta);

        assertThrows(RemoteException.class, () -> usuarios.entrar("lucas", new char[]{'1'}));
    }

    @Test
    void estacaoAbertaAntesDoServidorFuncionaQuandoEleSobe() throws Exception {
        UsuarioRemoto usuarios = RemotoSobDemanda.criar(UsuarioRemoto.class, "localhost", porta);
        assertThrows(RemoteException.class, () -> usuarios.entrar("lucas", new char[]{'1'}));

        subir(new UsuarioFalso("Primeiro", new AtomicInteger()));

        assertEquals("Primeiro", usuarios.entrar("lucas", new char[]{'1'}).nome());
    }

    @Test
    void servidorReiniciadoReconectaSemRepetirAChamada() throws Exception {
        AtomicInteger chamadasNoNovo = new AtomicInteger();
        subir(new UsuarioFalso("Antigo", new AtomicInteger()));
        UsuarioRemoto usuarios = RemotoSobDemanda.criar(UsuarioRemoto.class, "localhost", porta);
        assertEquals("Antigo", usuarios.entrar("lucas", new char[]{'1'}).nome());

        derrubar();
        subir(new UsuarioFalso("Novo", chamadasNoNovo));

        assertEquals("Novo", usuarios.entrar("lucas", new char[]{'1'}).nome());
        assertEquals(1, chamadasNoNovo.get());
    }

    @Test
    void regraDeNegocioChegaNaTelaDoMesmoJeito() throws Exception {
        subir((login, senha) -> {
            throw new RegraDeNegocioException("Usuário ou senha inválidos.");
        });
        UsuarioRemoto usuarios = RemotoSobDemanda.criar(UsuarioRemoto.class, "localhost", porta);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> usuarios.entrar("lucas", new char[]{'x'}));

        assertEquals("Usuário ou senha inválidos.", erro.getMessage());
    }

    private void subir(UsuarioRemoto implementacao) throws RemoteException {
        registro = LocateRegistry.createRegistry(porta);
        Remote stub = UnicastRemoteObject.exportObject(implementacao, porta);
        exportados.add(implementacao);
        registro.rebind(Rede.nomeNoRegistro(UsuarioRemoto.class), stub);
    }

    private void derrubar() {
        for (Remote objeto : exportados) {
            desexportar(objeto);
        }
        exportados.clear();
        if (registro != null) {
            desexportar(registro);
            registro = null;
            aguardarPortaLivre(porta);
        }
    }

    private static void aguardarPortaLivre(int porta) {
        long limite = System.currentTimeMillis() + 2000;
        while (System.currentTimeMillis() < limite) {
            try (ServerSocket socket = new ServerSocket(porta)) {
                return;
            } catch (IOException ocupado) {
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private static void desexportar(Remote objeto) {
        try {
            UnicastRemoteObject.unexportObject(objeto, true);
        } catch (NoSuchObjectException _) {
        }
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private record UsuarioFalso(String nome, AtomicInteger chamadas) implements UsuarioRemoto {
        @Override
        public UsuarioDTO entrar(String login, char[] senha) {
            chamadas.incrementAndGet();
            return new UsuarioDTO(1, login, nome, Papel.ADMINISTRATIVO);
        }
    }
}

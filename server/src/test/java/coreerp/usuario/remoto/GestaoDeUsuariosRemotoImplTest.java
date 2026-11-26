package coreerp.usuario.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.NovoUsuarioDTO;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioCadastradoDTO;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GestaoDeUsuariosRemotoImplTest {

    private final CenarioDeUsuarios cenario = new CenarioDeUsuarios();
    private final GestaoDeUsuariosRemotoImpl gestao = new GestaoDeUsuariosRemotoImpl(cenario.service);
    private final long idLucas = cenario.lucas.getIdFuncionario();

    private NovoUsuarioDTO leonor(char[] senha) {
        return new NovoUsuarioDTO("Leonor Martins", "123.456.789-09", "leonor@saboremagia.com.br",
                LocalDate.of(1998, 8, 15), LocalDate.of(2023, 3, 1), "leonor", senha, Papel.OPERACIONAL,
                cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo());
    }

    @Test
    void cadastraEDevolveComoALinhaDaLista() {
        UsuarioCadastradoDTO leonor = gestao.cadastrarUsuario(idLucas, leonor("senha-da-leonor".toCharArray()));

        assertEquals(new UsuarioCadastradoDTO(leonor.id(), "Leonor Martins", "leonor", "leonor@saboremagia.com.br",
                "Atendimento", "Atendente", Papel.OPERACIONAL), leonor);
        assertEquals(List.of("Leonor Martins", "Lucas"),
                gestao.listarUsuarios(idLucas).stream().map(UsuarioCadastradoDTO::nome).toList());
    }

    @Test
    void apagaACopiaDaSenhaDepoisDeCadastrarOuRecusar() {
        char[] senha = "senha-da-leonor".toCharArray();
        char[] curta = "curta".toCharArray();

        gestao.cadastrarUsuario(idLucas, leonor(senha));
        assertThrows(RegraDeNegocioException.class, () -> gestao.cadastrarUsuario(idLucas, leonor(curta)));

        assertArrayEquals(new char[senha.length], senha);
        assertArrayEquals(new char[curta.length], curta);
    }

    @Test
    void usuarioComPapelAntigoApareceSemPapel() {
        cenario.gravar("Marina", "marina.costa", "senha-da-marina", null);

        UsuarioCadastradoDTO marina = gestao.listarUsuarios(idLucas).getLast();

        assertEquals("marina.costa", marina.login());
        assertNull(marina.papel());
    }

    @Test
    void atribuiPapelERedefineSenhaPelaRede() {
        long idLeonor = gestao.cadastrarUsuario(idLucas, leonor("senha-da-leonor".toCharArray())).id();
        char[] novaSenha = "senha-nova-123".toCharArray();

        gestao.atribuirPapel(idLucas, idLeonor, Papel.ADMINISTRATIVO);
        gestao.redefinirSenha(idLucas, idLeonor, novaSenha);

        assertEquals(Papel.ADMINISTRATIVO, cenario.service.autenticar("leonor", "senha-nova-123".toCharArray()).getPapel());
        assertArrayEquals(new char[novaSenha.length], novaSenha);
    }

    @Test
    void identificadorForaDoIntViraUsuarioQueNaoExiste() {
        assertEquals("Só o Super Admin gerencia os usuários (RN01).",
                assertThrows(RegraDeNegocioException.class, () -> gestao.listarUsuarios(-1)).getMessage());
        assertEquals("Usuário não encontrado. Atualize a lista e tente de novo.",
                assertThrows(RegraDeNegocioException.class,
                        () -> gestao.atribuirPapel(idLucas, Long.MAX_VALUE, Papel.OPERACIONAL)).getMessage());
        assertThrows(RegraDeNegocioException.class, () -> gestao.cadastrarUsuario(idLucas, null));
    }

    @Test
    void listaSetoresECargosComoOpcoes() {
        assertEquals(List.of(new OpcaoDTO(cenario.administrativo.getIdSetor(), "Administrativo"),
                new OpcaoDTO(cenario.atendimento.getIdSetor(), "Atendimento")), gestao.listarSetores());
        assertEquals("Atendente", gestao.listarCargos().getFirst().toString());
    }
}

package coreerp.usuario.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.DadosDoFuncionarioDTO;
import coreerp.usuario.FuncionarioDTO;
import coreerp.usuario.NovoFuncionarioDTO;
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

    private DadosDoFuncionarioDTO dadosDaLeonor() {
        return new DadosDoFuncionarioDTO("Leonor Martins", "123.456.789-09", "leonor@saboremagia.com.br",
                LocalDate.of(1998, 8, 15), LocalDate.of(2023, 3, 1), 1, List.of("(19) 98111-0003"),
                cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo());
    }

    private NovoFuncionarioDTO leonor(char[] senha) {
        return new NovoFuncionarioDTO(dadosDaLeonor(), "leonor", senha, Papel.OPERACIONAL);
    }

    @Test
    void cadastraComDependentesETelefonesEApareceNasDuasListas() {
        FuncionarioDTO leonor = gestao.cadastrarFuncionario(idLucas, leonor("senha-da-leonor".toCharArray()));

        assertEquals(new FuncionarioDTO(leonor.id(), "Leonor Martins", "12345678909", "leonor@saboremagia.com.br",
                LocalDate.of(1998, 8, 15), LocalDate.of(2023, 3, 1), 1, List.of("19981110003"),
                cenario.atendimento.getIdSetor(), "Atendimento", cenario.atendente.getIdCargo(), "Atendente",
                "leonor", Papel.OPERACIONAL), leonor);
        assertEquals(List.of("Leonor Martins", "Lucas"),
                gestao.listarUsuarios(idLucas).stream().map(UsuarioCadastradoDTO::nome).toList());
        assertEquals(leonor, gestao.listarFuncionarios(idLucas).getFirst());
    }

    @Test
    void apagaACopiaDaSenhaDepoisDeCadastrarOuRecusar() {
        char[] senha = "senha-da-leonor".toCharArray();
        char[] curta = "curta".toCharArray();

        gestao.cadastrarFuncionario(idLucas, leonor(senha));
        assertThrows(RegraDeNegocioException.class, () -> gestao.cadastrarFuncionario(idLucas, leonor(curta)));

        assertArrayEquals(new char[senha.length], senha);
        assertArrayEquals(new char[curta.length], curta);
    }

    @Test
    void atualizaOsDadosPelaRedeSemMexerNoLoginNemNoPapel() {
        FuncionarioDTO leonor = gestao.cadastrarFuncionario(idLucas, leonor("senha-da-leonor".toCharArray()));
        DadosDoFuncionarioDTO novos = new DadosDoFuncionarioDTO("Leonor Martins Souza", leonor.cpf(), leonor.email(),
                leonor.dataNascimento(), leonor.dataAdmissao(), 2, List.of("19981110003", "1938870001"),
                cenario.administrativo.getIdSetor(), cenario.gerente.getIdCargo());

        FuncionarioDTO atualizada = gestao.atualizarFuncionario(idLucas, leonor.id(), novos);

        assertEquals("Leonor Martins Souza", atualizada.nome());
        assertEquals(2, atualizada.dependentes());
        assertEquals(List.of("19981110003", "1938870001"), atualizada.telefones());
        assertEquals("Administrativo", atualizada.setor());
        assertEquals("Gerente Administrativo", atualizada.cargo());
        assertEquals("leonor", atualizada.login());
        assertEquals(Papel.OPERACIONAL, atualizada.papel());
        assertEquals(novos, atualizada.dados());
    }

    @Test
    void soOSuperAdminVeECadastraFuncionarios() {
        long idOperacional = cenario.gravar("José", "jose", "senha-do-jose", Papel.OPERACIONAL).getIdFuncionario();

        assertEquals("Só o Super Admin gerencia os usuários (RN01).", assertThrows(RegraDeNegocioException.class,
                () -> gestao.listarFuncionarios(idOperacional)).getMessage());
        assertThrows(RegraDeNegocioException.class,
                () -> gestao.cadastrarFuncionario(idOperacional, leonor("senha-da-leonor".toCharArray())));
        assertThrows(RegraDeNegocioException.class,
                () -> gestao.atualizarFuncionario(idOperacional, idLucas, dadosDaLeonor()));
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
        long idLeonor = gestao.cadastrarFuncionario(idLucas, leonor("senha-da-leonor".toCharArray())).id();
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
        assertThrows(RegraDeNegocioException.class, () -> gestao.cadastrarFuncionario(idLucas, null));
        assertThrows(RegraDeNegocioException.class, () -> gestao.atualizarFuncionario(idLucas, idLucas, null));
    }

    @Test
    void listaSetoresECargosComoOpcoes() {
        assertEquals(List.of(new OpcaoDTO(cenario.administrativo.getIdSetor(), "Administrativo"),
                new OpcaoDTO(cenario.atendimento.getIdSetor(), "Atendimento")), gestao.listarSetores());
        assertEquals("Atendente", gestao.listarCargos().getFirst().toString());
    }
}

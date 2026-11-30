package coreerp.rh;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.DadosDoFuncionarioDTO;
import coreerp.usuario.FuncionarioDTO;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.Papel;
import org.junit.jupiter.api.Test;

import javax.swing.JTextField;
import java.lang.reflect.Field;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormularioDeFuncionarioTest {

    private static final List<OpcaoDTO> SETORES = List.of(new OpcaoDTO(1, "Produção"), new OpcaoDTO(2, "Atendimento"));
    private static final List<OpcaoDTO> CARGOS = List.of(new OpcaoDTO(1, "Confeiteiro Chefe"), new OpcaoDTO(3, "Atendente"));

    private static FuncionarioDTO leonor() {
        return new FuncionarioDTO(2, "Leonor", "34567891228", "leonor@saboremagia.com.br", LocalDate.of(1999, 11, 5),
                LocalDate.of(2024, 1, 8), 1, List.of("19981110003", "1938870001"), 2, "Atendimento", 3, "Atendente",
                "leonor", Papel.OPERACIONAL);
    }

    @Test
    void leADataNoFormatoDaLoja() {
        assertEquals(LocalDate.of(1998, 8, 15), FormularioDeFuncionario.lerData(" 15/08/1998 "));
        assertNull(FormularioDeFuncionario.lerData("1998-08-15"));
        assertNull(FormularioDeFuncionario.lerData("31/02/2026"));
        assertNull(FormularioDeFuncionario.lerData(null));
    }

    @Test
    void dependentesVazioQuerDizerNaoInformado() {
        assertEquals(2, FormularioDeFuncionario.lerDependentes(" 2 "));
        assertEquals(0, FormularioDeFuncionario.lerDependentes("0"));
        assertNull(FormularioDeFuncionario.lerDependentes(""));
        assertNull(FormularioDeFuncionario.lerDependentes("dois"));
        assertNull(FormularioDeFuncionario.lerDependentes("-1"));
    }

    @Test
    void separaOsTelefonesPorVirgulaOuPontoEVirgula() {
        assertEquals(List.of("(19) 98111-0003", "(19) 3887-0001"),
                FormularioDeFuncionario.separarTelefones(" (19) 98111-0003 , (19) 3887-0001; "));
        assertEquals(List.of(), FormularioDeFuncionario.separarTelefones("  "));
        assertEquals(List.of(), FormularioDeFuncionario.separarTelefones(null));
    }

    @Test
    void formataOTelefoneGuardadoSoComDigitos() {
        assertEquals("(19) 98111-0003", FormularioDeFuncionario.telefoneFormatado("19981110003"));
        assertEquals("(19) 3887-0001", FormularioDeFuncionario.telefoneFormatado("1938870001"));
        assertEquals("123", FormularioDeFuncionario.telefoneFormatado("123"));
    }

    @Test
    void edicaoVemPreenchidaEDevolveOsMesmosDados() {
        FormularioDeFuncionario formulario = new FormularioDeFuncionario(leonor());
        formulario.atualizarOpcoes(SETORES, CARGOS);

        assertFalse(formulario.ehCadastro());
        assertEquals(2, formulario.idEmEdicao());
        assertNull(formulario.conferir());
        assertEquals(new DadosDoFuncionarioDTO("Leonor", "34567891228", "leonor@saboremagia.com.br",
                LocalDate.of(1999, 11, 5), LocalDate.of(2024, 1, 8), 1,
                List.of("(19) 98111-0003", "(19) 3887-0001"), 2, 3), formulario.montarDados());
    }

    @Test
    void cadastroComecaVazioComAAdmissaoDeHoje() {
        FormularioDeFuncionario formulario = new FormularioDeFuncionario(null);
        formulario.atualizarOpcoes(SETORES, CARGOS);

        assertTrue(formulario.ehCadastro());
        assertEquals(0, formulario.idEmEdicao());
        assertTrue(formulario.conferir().startsWith("Preencha o nome completo"));
        assertEquals(LocalDate.now(), formulario.montarDados().dataAdmissao());
        assertNull(formulario.montarDados().dependentes());
        assertEquals(Papel.OPERACIONAL, formulario.montarNovo().papel());
    }

    @Test
    void recusaCpfNovoComDigitoErradoMasAceitaOJaGravado() throws Exception {
        FormularioDeFuncionario formulario = new FormularioDeFuncionario(leonor());
        formulario.atualizarOpcoes(SETORES, CARGOS);
        JTextField cpf = campo(formulario, "cpf");

        cpf.setText("12345678910");
        assertEquals("O CPF 123.456.789-10 não é válido: confira os dígitos.", formulario.conferir());
        cpf.setText("12345678909");
        assertNull(formulario.conferir());
        cpf.setText("34567891228");
        assertNull(formulario.conferir());
    }

    @Test
    void recusaCelularIncompletoComAMensagemDoTamanho() throws Exception {
        FormularioDeFuncionario formulario = new FormularioDeFuncionario(leonor());
        formulario.atualizarOpcoes(SETORES, CARGOS);
        JTextField telefones = campo(formulario, "telefones");

        telefones.setText("(19) 9811-1000");
        assertEquals("O celular (19) 9811-1000 precisa ter 11 dígitos com o DDD, por exemplo (19) 98111-0003.",
                formulario.conferir());
        telefones.setText("(19) 98111-0003, (19) 3887-0001");
        assertNull(formulario.conferir());
    }

    private static JTextField campo(FormularioDeFuncionario formulario, String nome) throws Exception {
        Field f = FormularioDeFuncionario.class.getDeclaredField(nome);
        f.setAccessible(true);
        return (JTextField) f.get(formulario);
    }

    @Test
    void mensagemDeFalhaMostraARegraOuOAvisoDeRede() {
        assertEquals("Já existe um funcionário com esse CPF.",
                CadastroDeFuncionario.mensagemDaFalha(new RegraDeNegocioException("Já existe um funcionário com esse CPF.")));
        assertTrue(CadastroDeFuncionario.mensagemDaFalha(new RemoteException("caiu")).startsWith("Não foi possível falar"));
    }
}

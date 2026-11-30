package coreerp.usuario.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static coreerp.usuario.service.CenarioDeUsuarios.SENHA_DO_LUCAS;
import static coreerp.usuario.service.CenarioDeUsuarios.leonor;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioServiceTest {

    private static final String SENHA = "senha-da-leonor";

    private final CenarioDeUsuarios cenario = new CenarioDeUsuarios();
    private final UsuarioService service = cenario.service;
    private final int idLucas = cenario.lucas.getIdFuncionario();

    private Funcionario cadastrarLeonor() {
        return service.cadastrar(idLucas, leonor(), cenario.atendimento.getIdSetor(),
                cenario.atendente.getIdCargo(), SENHA.toCharArray());
    }

    private String recusa(Executable acao) {
        int funcionarios = cenario.dao.listarTodos().size();
        int registros = cenario.dao.registros().size();

        String mensagem = assertThrows(RegraDeNegocioException.class, acao).getMessage();

        assertEquals(funcionarios, cenario.dao.listarTodos().size(), "a regra que falha não grava funcionário");
        assertEquals(registros, cenario.dao.registros().size(), "a regra que falha não grava log");
        return mensagem;
    }

    private LogAuditoria ultimoRegistro() {
        List<LogAuditoria> registros = cenario.dao.registros();
        return registros.get(registros.size() - 1);
    }

    @Test
    void entraComLoginESenhaCertos() {
        Funcionario quemEntrou = service.autenticar("lucas", SENHA_DO_LUCAS.toCharArray());

        assertSame(cenario.lucas, quemEntrou);
    }

    @Test
    void loginNaoDiferenciaMaiusculasNemEspacos() {
        assertEquals("lucas", service.autenticar("  LUCAS ", SENHA_DO_LUCAS.toCharArray()).getLogin());
    }

    @Test
    void senhaErradaELoginInexistenteDaoAMesmaMensagem() {
        String senhaErrada = recusa(() -> service.autenticar("lucas", "errada".toCharArray()));
        String loginInexistente = recusa(() -> service.autenticar("ninguem", SENHA_DO_LUCAS.toCharArray()));

        assertEquals("Usuário ou senha inválidos. Confira e tente de novo.", senhaErrada);
        assertEquals(senhaErrada, loginInexistente);
        assertEquals(senhaErrada, recusa(() -> service.autenticar("", new char[0])));
        assertEquals(senhaErrada, recusa(() -> service.autenticar(null, null)));
    }

    @Test
    void funcionarioComPapelAntigoDoBancoNaoEntra() {
        cenario.gravar("Marina", "marina.costa", "senha-da-marina", null);

        String mensagem = recusa(() -> service.autenticar("marina.costa", "senha-da-marina".toCharArray()));

        assertTrue(mensagem.contains("papel de acesso válido"));
    }

    @Test
    void entraComOHashSha256DoBancoEntregue() {
        Funcionario bruno = cenario.gravar("Bruno", "bruno.gomes", "qualquer", Papel.OPERACIONAL);
        bruno.setSenhaHash("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");

        assertSame(bruno, service.autenticar("bruno.gomes", "abc".toCharArray()));
    }

    @Test
    void superAdminListaOsUsuariosEmOrdemDeNome() {
        cenario.gravar("Ana", "ana", "senha-da-ana", Papel.OPERACIONAL);

        assertEquals(List.of("Ana", "Lucas"), service.listar(idLucas).stream().map(Funcionario::getNome).toList());
    }

    @Test
    void soOSuperAdminGerenciaUsuarios() {
        int idJose = cenario.gravar("José", "jose", "senha-do-jose", Papel.OPERACIONAL).getIdFuncionario();
        int idGerente = cenario.gravar("Patrícia", "patricia", "senha-da-patricia", Papel.ADMINISTRATIVO)
                .getIdFuncionario();

        for (int quemPede : new int[]{idJose, idGerente, 999}) {
            assertEquals("Só o Super Admin gerencia os usuários (RN01).", recusa(() -> service.listar(quemPede)));
            recusa(() -> service.cadastrar(quemPede, leonor(), cenario.atendimento.getIdSetor(),
                    cenario.atendente.getIdCargo(), SENHA.toCharArray()));
            recusa(() -> service.atribuirPapel(quemPede, idJose, Papel.SUPER_ADMIN));
            recusa(() -> service.redefinirSenha(quemPede, idJose, "senha-nova-123".toCharArray()));
            recusa(() -> service.atualizarDados(quemPede, idJose, leonor(), cenario.atendimento.getIdSetor(),
                    cenario.atendente.getIdCargo()));
        }
    }

    @Test
    void cadastraNoFormatoDoBancoComHashELog() {
        Funcionario leonor = cadastrarLeonor();

        assertTrue(leonor.getIdFuncionario() > 0);
        assertEquals("Leonor Martins", leonor.getNome());
        assertEquals("12345678909", leonor.getCpf());
        assertEquals("leonor@saboremagia.com.br", leonor.getEmail());
        assertEquals("leonor", leonor.getLogin());
        assertEquals("Atendimento", leonor.getSetor().getNome());
        assertEquals("Atendente", leonor.getCargo().getNome());
        assertTrue(leonor.getSenhaHash().startsWith("pbkdf2_sha256$"));
        assertFalse(leonor.getSenhaHash().contains(SENHA));

        LogAuditoria registro = ultimoRegistro();
        assertSame(cenario.lucas, registro.getFuncionario());
        assertEquals("funcionario", registro.getTabelaAfetada());
        assertEquals(LocalDateTime.of(2026, 11, 25, 14, 30), registro.getDataHora());
        assertEquals("Cadastrou o usuário leonor (Leonor Martins) com o papel Operacional", registro.getAcaoRealizada());

        assertSame(leonor, service.autenticar("leonor", SENHA.toCharArray()));
    }

    @Test
    void cadastroNaoMexeNoArrayDaSenha() {
        char[] senha = SENHA.toCharArray();

        service.cadastrar(idLucas, leonor(), cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo(), senha);

        assertArrayEquals(SENHA.toCharArray(), senha);
    }

    @Test
    void recusaCamposObrigatoriosVaziosOuLongosDemais() {
        Funcionario semNome = leonor();
        semNome.setNome("   ");
        Funcionario nomeLongo = leonor();
        nomeLongo.setNome("a".repeat(121));
        Funcionario semLogin = leonor();
        semLogin.setLogin(null);

        assertEquals("Preencha o campo nome.", recusa(() -> cadastrar(semNome)));
        assertEquals("O campo nome aceita até 120 caracteres.", recusa(() -> cadastrar(nomeLongo)));
        assertEquals("Preencha o campo login.", recusa(() -> cadastrar(semLogin)));
        recusa(() -> service.cadastrar(idLucas, null, 1, 1, SENHA.toCharArray()));
    }

    @Test
    void recusaCpfComDigitoVerificadorErrado() {
        Funcionario digitoErrado = leonor();
        digitoErrado.setCpf("123.456.789-10");
        Funcionario todosIguais = leonor();
        todosIguais.setCpf("111.111.111-11");

        assertEquals("O CPF 123.456.789-10 não é válido: confira os dígitos.", recusa(() -> cadastrar(digitoErrado)));
        assertEquals("O CPF 111.111.111-11 não é válido: confira os dígitos.", recusa(() -> cadastrar(todosIguais)));
    }

    @Test
    void recusaCelularIncompletoFixoLongoENumeroQueNaoExiste() {
        Funcionario celularCurto = leonor();
        celularCurto.trocarTelefones(List.of("(19) 9811-1000"));
        Funcionario fixoLongo = leonor();
        fixoLongo.trocarTelefones(List.of("(19) 38870-0011"));
        Funcionario dddComZero = leonor();
        dddComZero.trocarTelefones(List.of("(01) 98111-0003"));
        Funcionario naoExiste = leonor();
        naoExiste.trocarTelefones(List.of("(19) 78111-0003"));

        assertTrue(recusa(() -> cadastrar(celularCurto)).startsWith("O celular (19) 9811-1000 precisa ter 11 dígitos"));
        assertTrue(recusa(() -> cadastrar(fixoLongo)).startsWith("O telefone fixo (19) 38870-0011 precisa ter 10"));
        assertTrue(recusa(() -> cadastrar(dddComZero)).contains("DDD errado"));
        assertTrue(recusa(() -> cadastrar(naoExiste)).contains("não existe"));
    }

    @Test
    void recusaCpfQueNaoTemOnzeDigitosOuQueJaExiste() {
        Funcionario cpfCurto = leonor();
        cpfCurto.setCpf("123.456.789");
        Funcionario cpfDoLucas = leonor();
        cpfDoLucas.setCpf(cenario.lucas.getCpf());

        assertEquals("O CPF precisa ter 11 dígitos.", recusa(() -> cadastrar(cpfCurto)));
        assertEquals("Já existe um funcionário com esse CPF.", recusa(() -> cadastrar(cpfDoLucas)));
    }

    @Test
    void recusaEmailSemArrobaOuQueJaExiste() {
        Funcionario semArroba = leonor();
        semArroba.setEmail("leonor.saboremagia.com.br");
        Funcionario comecaComArroba = leonor();
        comecaComArroba.setEmail("@saboremagia.com.br");
        Funcionario emailDoLucas = leonor();
        emailDoLucas.setEmail("LUCAS@saboremagia.com.br");

        assertTrue(recusa(() -> cadastrar(semArroba)).startsWith("Digite um e-mail válido"));
        recusa(() -> cadastrar(comecaComArroba));
        assertEquals("Já existe um funcionário com esse e-mail.", recusa(() -> cadastrar(emailDoLucas)));
    }

    @Test
    void recusaLoginRepetidoOuComEspaco() {
        Funcionario loginDoLucas = leonor();
        loginDoLucas.setLogin("Lucas");
        Funcionario comEspaco = leonor();
        comEspaco.setLogin("leonor martins");

        assertEquals("O login \"lucas\" já é de outro usuário. Escolha outro.", recusa(() -> cadastrar(loginDoLucas)));
        assertTrue(recusa(() -> cadastrar(comEspaco)).startsWith("O login só pode ter"));
    }

    @Test
    void recusaDatasImpossiveis() {
        Funcionario nascimentoNoFuturo = new Funcionario("Leonor", "12345678909", "leonor@x.com",
                LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 26), "leonor", Papel.OPERACIONAL);
        Funcionario admissaoAntes = new Funcionario("Leonor", "12345678909", "leonor@x.com",
                LocalDate.of(1998, 8, 15), LocalDate.of(1998, 8, 14), "leonor", Papel.OPERACIONAL);
        Funcionario semNascimento = new Funcionario("Leonor", "12345678909", "leonor@x.com",
                null, LocalDate.of(2023, 3, 1), "leonor", Papel.OPERACIONAL);
        Funcionario semAdmissao = new Funcionario("Leonor", "12345678909", "leonor@x.com",
                LocalDate.of(1998, 8, 15), null, "leonor", Papel.OPERACIONAL);

        assertEquals("A data de nascimento não pode ser no futuro.", recusa(() -> cadastrar(nascimentoNoFuturo)));
        assertEquals("A data de admissão não pode ser antes do nascimento.", recusa(() -> cadastrar(admissaoAntes)));
        assertEquals("Preencha a data de nascimento.", recusa(() -> cadastrar(semNascimento)));
        assertEquals("Preencha a data de admissão.", recusa(() -> cadastrar(semAdmissao)));
    }

    @Test
    void recusaSemPapelSetorCargoOuComSenhaCurta() {
        Funcionario semPapel = leonor();
        semPapel.setPapel(null);

        assertEquals("Escolha o papel de acesso do usuário (RN01).", recusa(() -> cadastrar(semPapel)));
        assertEquals("Escolha o setor do usuário.", recusa(() -> service.cadastrar(idLucas, leonor(), 99,
                cenario.atendente.getIdCargo(), SENHA.toCharArray())));
        assertEquals("Escolha o cargo do usuário.", recusa(() -> service.cadastrar(idLucas, leonor(),
                cenario.atendimento.getIdSetor(), 99, SENHA.toCharArray())));
        assertEquals("A senha precisa ter pelo menos 8 caracteres.", recusa(() -> service.cadastrar(idLucas,
                leonor(), cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo(), "1234567".toCharArray())));
        recusa(() -> service.cadastrar(idLucas, leonor(), cenario.atendimento.getIdSetor(),
                cenario.atendente.getIdCargo(), null));
    }

    @Test
    void atribuiPapelEGravaOLog() {
        Funcionario leonor = cadastrarLeonor();

        service.atribuirPapel(idLucas, leonor.getIdFuncionario(), Papel.ADMINISTRATIVO);

        assertEquals(Papel.ADMINISTRATIVO, cenario.dao.buscarPorId(leonor.getIdFuncionario()).getPapel());
        assertEquals("Trocou o papel do usuário leonor de Operacional para Administrativo",
                ultimoRegistro().getAcaoRealizada());
    }

    @Test
    void corrigeOPapelAntigoDoBanco() {
        Funcionario marina = cenario.gravar("Marina", "marina.costa", "senha-da-marina", null);

        service.atribuirPapel(idLucas, marina.getIdFuncionario(), Papel.OPERACIONAL);

        assertEquals("Trocou o papel do usuário marina.costa de sem papel válido para Operacional",
                ultimoRegistro().getAcaoRealizada());
        assertEquals("marina.costa", service.autenticar("marina.costa", "senha-da-marina".toCharArray()).getLogin());
    }

    @Test
    void naoTiraOPapelDoUltimoSuperAdmin() {
        String mensagem = recusa(() -> service.atribuirPapel(idLucas, idLucas, Papel.ADMINISTRATIVO));

        assertTrue(mensagem.startsWith("O sistema precisa ter pelo menos um Super Admin."));
        assertEquals(Papel.SUPER_ADMIN, cenario.lucas.getPapel());
    }

    @Test
    void comOutroSuperAdminPodeTirarOPapel() {
        Funcionario suporte = cenario.gravar("Suporte", "suporte", "senha-do-suporte", Papel.SUPER_ADMIN);

        service.atribuirPapel(idLucas, suporte.getIdFuncionario(), Papel.ADMINISTRATIVO);

        assertEquals(Papel.ADMINISTRATIVO, suporte.getPapel());
    }

    @Test
    void mesmoPapelNaoGravaNada() {
        Funcionario leonor = cadastrarLeonor();
        int registros = cenario.dao.registros().size();

        service.atribuirPapel(idLucas, leonor.getIdFuncionario(), Papel.OPERACIONAL);

        assertEquals(registros, cenario.dao.registros().size());
    }

    @Test
    void atribuirPapelRecusaUsuarioInexistenteOuPapelVazio() {
        assertEquals("Usuário não encontrado. Atualize a lista e tente de novo.",
                recusa(() -> service.atribuirPapel(idLucas, 999, Papel.OPERACIONAL)));
        assertEquals("Escolha o papel de acesso do usuário (RN01).",
                recusa(() -> service.atribuirPapel(idLucas, idLucas, null)));
    }

    @Test
    void redefineASenhaSemGuardarANoLog() {
        Funcionario leonor = cadastrarLeonor();
        String hashAntigo = leonor.getSenhaHash();

        service.redefinirSenha(idLucas, leonor.getIdFuncionario(), "nova-senha-123".toCharArray());

        assertFalse(hashAntigo.equals(leonor.getSenhaHash()));
        assertEquals("Redefiniu a senha do usuário leonor", ultimoRegistro().getAcaoRealizada());
        assertSame(leonor, service.autenticar("leonor", "nova-senha-123".toCharArray()));
        recusa(() -> service.autenticar("leonor", SENHA.toCharArray()));
    }

    @Test
    void redefinirSenhaExigePapelValidoESenhaLonga() {
        Funcionario marina = cenario.gravar("Marina", "marina.costa", "senha-da-marina", null);
        Funcionario leonor = cadastrarLeonor();

        assertEquals("Atribua um papel a Marina antes de redefinir a senha.",
                recusa(() -> service.redefinirSenha(idLucas, marina.getIdFuncionario(), "nova-senha-123".toCharArray())));
        assertEquals("A senha precisa ter pelo menos 8 caracteres.",
                recusa(() -> service.redefinirSenha(idLucas, leonor.getIdFuncionario(), "curta".toCharArray())));
        assertEquals("Usuário não encontrado. Atualize a lista e tente de novo.",
                recusa(() -> service.redefinirSenha(idLucas, 999, "nova-senha-123".toCharArray())));
    }

    @Test
    void sabeSeExisteSuperAdmin() {
        assertTrue(service.existeSuperAdmin());

        CenarioDeUsuarios vazio = new CenarioDeUsuarios();
        vazio.lucas.setPapel(Papel.ADMINISTRATIVO);

        assertFalse(vazio.service.existeSuperAdmin());
    }

    @Test
    void listaSetoresECargosParaOFormulario() {
        assertEquals(List.of("Administrativo", "Atendimento"),
                service.listarSetores().stream().map(s -> s.getNome()).toList());
        assertEquals(List.of("Atendente", "Gerente Administrativo"),
                service.listarCargos().stream().map(c -> c.getNome()).toList());
        assertNull(cenario.dao.buscarSetor(99));
    }

    @Test
    void cadastraDependentesETelefonesSoComOsDigitos() {
        Funcionario novo = leonor();
        novo.setDependentes(2);
        novo.trocarTelefones(List.of("(19) 98111-0003", " 19 3887-0001 ", "19981110003", "  "));

        cadastrar(novo);

        assertEquals(2, novo.getDependentes());
        assertEquals(List.of("19981110003", "1938870001"), novo.getTelefones());
    }

    @Test
    void dependentesETelefonesSaoOpcionais() {
        Funcionario leonor = cadastrarLeonor();

        assertNull(leonor.getDependentes());
        assertEquals(List.of(), leonor.getTelefones());
    }

    @Test
    void recusaTelefoneSemDddEDependentesForaDaFaixa() {
        Funcionario semDdd = leonor();
        semDdd.trocarTelefones(List.of("98111-0003"));
        Funcionario longo = leonor();
        longo.trocarTelefones(List.of("0019981110003"));
        Funcionario negativo = leonor();
        negativo.setDependentes(-1);
        Funcionario demais = leonor();
        demais.setDependentes(100);

        assertTrue(recusa(() -> cadastrar(semDdd)).startsWith("O telefone 98111-0003 está sem o DDD"));
        recusa(() -> cadastrar(longo));
        assertEquals("O número de dependentes vai de 0 a 99.", recusa(() -> cadastrar(negativo)));
        recusa(() -> cadastrar(demais));
    }

    @Test
    void atualizaOsDadosEGravaOLog() {
        Funcionario leonor = cadastrarLeonor();
        Funcionario dados = new Funcionario(" Leonor Martins Souza ", "123.456.789-09", "Leonor.Souza@SaboreMagia.com.br",
                LocalDate.of(1998, 8, 16), LocalDate.of(2023, 4, 1), "ignorado", Papel.SUPER_ADMIN);
        dados.setDependentes(1);
        dados.trocarTelefones(List.of("(19) 98111-0003"));

        Funcionario atualizada = service.atualizarDados(idLucas, leonor.getIdFuncionario(), dados,
                cenario.administrativo.getIdSetor(), cenario.gerente.getIdCargo());

        assertSame(leonor, atualizada);
        assertEquals("Leonor Martins Souza", leonor.getNome());
        assertEquals("12345678909", leonor.getCpf());
        assertEquals("leonor.souza@saboremagia.com.br", leonor.getEmail());
        assertEquals(LocalDate.of(1998, 8, 16), leonor.getDataNascimento());
        assertEquals(LocalDate.of(2023, 4, 1), leonor.getDataAdmissao());
        assertEquals(1, leonor.getDependentes());
        assertEquals(List.of("19981110003"), leonor.getTelefones());
        assertEquals("Administrativo", leonor.getSetor().getNome());
        assertEquals("Gerente Administrativo", leonor.getCargo().getNome());
        assertEquals("leonor", leonor.getLogin());
        assertEquals(Papel.OPERACIONAL, leonor.getPapel());
        assertEquals("Atualizou os dados do funcionário leonor (Leonor Martins Souza)",
                ultimoRegistro().getAcaoRealizada());
        assertSame(cenario.lucas, ultimoRegistro().getFuncionario());
    }

    @Test
    void atualizarRecusaCpfOuEmailDeOutroFuncionario() {
        Funcionario leonor = cadastrarLeonor();
        Funcionario cpfDoLucas = leonor();
        cpfDoLucas.setCpf(cenario.lucas.getCpf());
        Funcionario emailDoLucas = leonor();
        emailDoLucas.setEmail(cenario.lucas.getEmail());

        assertEquals("Já existe um funcionário com esse CPF.", recusa(() -> service.atualizarDados(idLucas,
                leonor.getIdFuncionario(), cpfDoLucas, cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo())));
        assertEquals("Já existe um funcionário com esse e-mail.", recusa(() -> service.atualizarDados(idLucas,
                leonor.getIdFuncionario(), emailDoLucas, cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo())));
        assertEquals("Leonor Martins", leonor.getNome());
    }

    @Test
    void atualizarAceitaOCpfJaGravadoMesmoComDigitoErradoMasRecusaUmNovo() {
        Funcionario antigo = cenario.gravar("Ana Antiga", "ana", SENHA, Papel.OPERACIONAL);
        antigo.setCpf("12345678900");
        Funcionario mesmoCpf = leonor();
        mesmoCpf.setCpf("123.456.789-00");
        Funcionario cpfNovoErrado = leonor();
        cpfNovoErrado.setCpf("123.456.789-10");

        service.atualizarDados(idLucas, antigo.getIdFuncionario(), mesmoCpf,
                cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo());
        assertEquals("Leonor Martins", antigo.getNome());
        assertEquals("O CPF 123.456.789-10 não é válido: confira os dígitos.", recusa(() -> service.atualizarDados(
                idLucas, antigo.getIdFuncionario(), cpfNovoErrado, cenario.atendimento.getIdSetor(),
                cenario.atendente.getIdCargo())));
    }

    @Test
    void atualizarRecusaFuncionarioInexistenteDadosVaziosOuSetorErrado() {
        Funcionario leonor = cadastrarLeonor();

        assertEquals("Usuário não encontrado. Atualize a lista e tente de novo.", recusa(() -> service.atualizarDados(
                idLucas, 999, leonor(), cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo())));
        recusa(() -> service.atualizarDados(idLucas, leonor.getIdFuncionario(), null, 1, 1));
        assertEquals("Escolha o setor do usuário.", recusa(() -> service.atualizarDados(idLucas,
                leonor.getIdFuncionario(), leonor(), 99, cenario.atendente.getIdCargo())));
        assertEquals("Atendimento", leonor.getSetor().getNome());
    }

    private void cadastrar(Funcionario novo) {
        service.cadastrar(idLucas, novo, cenario.atendimento.getIdSetor(), cenario.atendente.getIdCargo(),
                SENHA.toCharArray());
    }
}

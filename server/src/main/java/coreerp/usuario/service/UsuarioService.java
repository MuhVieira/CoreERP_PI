package coreerp.usuario.service;

import coreerp.comum.Documentos;
import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioDAO;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Regras do M01 (acesso e papéis): entrar no sistema e gerenciar os usuários.
 *
 * <p>Cobre os casos de uso que o RF17 liga na matriz de rastreabilidade da ES2:</p>
 * <ul>
 *   <li><b>UC01 Autenticar usuário</b>: {@link #autenticar}, para qualquer papel;</li>
 *   <li><b>UC03 Gerenciar usuários</b>: {@link #listar}, {@link #cadastrar} e {@link #redefinirSenha};</li>
 *   <li><b>UC04 Atribuir papel ao usuário</b>: {@link #atribuirPapel};</li>
 *   <li><b>RF20 Cadastro de colaboradores</b>: os dependentes e os telefones no {@link #cadastrar} e a
 *       edição dos dados em {@link #atualizarDados}.</li>
 * </ul>
 *
 * <p>O UC03 e o UC04 são só do Super Admin (RN01: "o Super Admin tem acesso total à
 * infraestrutura (usuários, papéis e backup)"). Como o servidor atende chamadas pela rede, ele não
 * confia no papel que a estação diz ter: recebe o identificador de quem está pedindo e confere o
 * papel dessa pessoa no banco. Toda mudança grava uma linha no log de auditoria (UC05).</p>
 *
 * <p>Os limites de tamanho e os formatos seguem as colunas e os {@code CHECK} da tabela
 * {@code funcionario} no {@code 01_schema.sql}, para o erro aparecer aqui, com uma mensagem
 * clara, e não como erro do banco.</p>
 */
public class UsuarioService {

    /** Tamanho mínimo da senha. O escopo não define um; escolhemos 8, o mínimo mais usado hoje. */
    public static final int TAMANHO_MINIMO_SENHA = 8;

    private static final int TAMANHO_MAXIMO_NOME = 120;
    private static final int TAMANHO_MAXIMO_EMAIL = 150;
    private static final int TAMANHO_MAXIMO_LOGIN = 50;
    private static final int MAXIMO_DEPENDENTES = 99;
    private static final String TABELA = "funcionario";
    private static final String LOGIN_INVALIDO = "Usuário ou senha inválidos. Confira e tente de novo.";

    private final FuncionarioDAO dao;
    private final HashDeSenha hash;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param dao     onde os funcionários são lidos e gravados
     * @param hash    quem gera e confere o hash das senhas
     * @param relogio de onde vem a data de hoje e a hora gravada no log
     */
    public UsuarioService(FuncionarioDAO dao, HashDeSenha hash, Clock relogio) {
        this.dao = dao;
        this.hash = hash;
        this.relogio = relogio;
    }

    /**
     * Confere o login e a senha (UC01, RF17).
     *
     * <p>Login inexistente e senha errada dão a mesma mensagem, de propósito: assim ninguém
     * descobre quais logins existem tentando na tela de entrada.</p>
     *
     * @param login o login digitado, sem diferenciar maiúsculas de minúsculas
     * @param senha a senha digitada; o array não é alterado
     * @return o funcionário que entrou
     * @throws RegraDeNegocioException se o login ou a senha estiverem errados, ou se o usuário
     *                                 estiver sem um papel da RN01
     */
    public Funcionario autenticar(String login, char[] senha) {
        if (login == null || login.isBlank() || senha == null || senha.length == 0) {
            throw new RegraDeNegocioException(LOGIN_INVALIDO);
        }
        Funcionario funcionario = dao.buscarPorLogin(login);
        if (funcionario == null || !hash.confere(senha, funcionario.getSenhaHash())) {
            throw new RegraDeNegocioException(LOGIN_INVALIDO);
        }
        if (!funcionario.temPapelValido()) {
            throw new RegraDeNegocioException("Seu usuário está sem um papel de acesso válido. "
                    + "Peça ao Super Admin para atribuir um papel a você.");
        }
        return funcionario;
    }

    /**
     * Lista todos os usuários, para a aba "Usuários e papéis" (UC03).
     *
     * @param idQuemPede o identificador de quem está logado
     * @return os funcionários, em ordem de nome
     * @throws RegraDeNegocioException se quem pede não for Super Admin
     */
    public List<Funcionario> listar(int idQuemPede) {
        exigirSuperAdmin(idQuemPede);
        return dao.listarTodos();
    }

    /**
     * Cadastra um usuário novo (UC03), com o papel dele (UC04).
     *
     * <p>Confere cada campo que o banco exige (o CPF pelos dígitos verificadores e os telefones
     * pelas regras do {@link Documentos}), deixa o CPF e os telefones só com os dígitos e o
     * login e o e-mail em minúsculas, guarda só o hash da senha e grava o funcionário junto com a
     * linha do log. Os dependentes e os telefones (RF20) são opcionais.</p>
     *
     * @param idQuemPede o identificador de quem está logado
     * @param novo       os dados do funcionário (nome, CPF, e-mail, datas, dependentes, telefones,
     *                   login e papel)
     * @param idSetor    o setor escolhido
     * @param idCargo    o cargo escolhido
     * @param senha      a senha inicial; o array não é alterado
     * @return o funcionário gravado, já com o identificador
     * @throws RegraDeNegocioException se quem pede não for Super Admin ou na primeira regra que
     *                                 não for cumprida
     */
    public Funcionario cadastrar(int idQuemPede, Funcionario novo, int idSetor, int idCargo, char[] senha) {
        Funcionario autor = exigirSuperAdmin(idQuemPede);
        if (novo == null) {
            throw new RegraDeNegocioException("Os dados do usuário não foram informados.");
        }
        novo.setNome(obrigatorio(novo.getNome(), "nome", TAMANHO_MAXIMO_NOME));
        novo.setCpf(validarCpf(novo.getCpf(), null));
        novo.setEmail(validarEmail(novo.getEmail(), null));
        validarDatas(novo.getDataNascimento(), novo.getDataAdmissao());
        validarDependentes(novo.getDependentes());
        novo.trocarTelefones(validarTelefones(novo.getTelefones()));
        novo.setLogin(validarLogin(novo.getLogin()));
        if (novo.getPapel() == null) {
            throw new RegraDeNegocioException("Escolha o papel de acesso do usuário (RN01).");
        }
        novo.setSetor(setorExistente(idSetor));
        novo.setCargo(cargoExistente(idCargo));
        validarSenha(senha);
        novo.setSenhaHash(hash.gerar(senha));

        dao.cadastrar(novo, registro(autor, "Cadastrou o usuário " + novo.getLogin() + " (" + novo.getNome()
                + ") com o papel " + novo.getPapel().getNomeExibicao()));
        return novo;
    }

    /**
     * Atualiza os dados pessoais e trabalhistas de um funcionário (RF20): nome, CPF, e-mail,
     * datas, dependentes, telefones, setor e cargo.
     *
     * <p>O login, o papel e a senha não mudam aqui: o papel tem regra própria (UC04, não deixa
     * ficar sem Super Admin) e a senha só muda por {@link #redefinirSenha}. O CPF e o e-mail só são
     * conferidos contra os outros funcionários quando mudam, e o dígito verificador do CPF também
     * (um CPF antigo que já está gravado não trava a edição do resto).</p>
     *
     * @param idQuemPede    o identificador de quem está logado
     * @param idFuncionario o funcionário que vai ser alterado
     * @param dados         os dados novos (o login e o papel desse objeto são ignorados)
     * @param idSetor       o setor escolhido
     * @param idCargo       o cargo escolhido
     * @return o funcionário com os dados novos
     * @throws RegraDeNegocioException se quem pede não for Super Admin, se o funcionário não existir
     *                                 ou na primeira regra que não for cumprida
     */
    public Funcionario atualizarDados(int idQuemPede, int idFuncionario, Funcionario dados, int idSetor, int idCargo) {
        Funcionario autor = exigirSuperAdmin(idQuemPede);
        if (dados == null) {
            throw new RegraDeNegocioException("Os dados do funcionário não foram informados.");
        }
        Funcionario funcionario = existente(idFuncionario);
        String nome = obrigatorio(dados.getNome(), "nome", TAMANHO_MAXIMO_NOME);
        String cpf = validarCpf(dados.getCpf(), funcionario.getCpf());
        String email = validarEmail(dados.getEmail(), funcionario.getEmail());
        validarDatas(dados.getDataNascimento(), dados.getDataAdmissao());
        validarDependentes(dados.getDependentes());
        List<String> telefones = validarTelefones(dados.getTelefones());
        Setor setor = setorExistente(idSetor);
        Cargo cargo = cargoExistente(idCargo);

        funcionario.setNome(nome);
        funcionario.setCpf(cpf);
        funcionario.setEmail(email);
        funcionario.setDataNascimento(dados.getDataNascimento());
        funcionario.setDataAdmissao(dados.getDataAdmissao());
        funcionario.setDependentes(dados.getDependentes());
        funcionario.trocarTelefones(telefones);
        funcionario.setSetor(setor);
        funcionario.setCargo(cargo);
        dao.atualizar(funcionario, registro(autor, "Atualizou os dados do funcionário " + funcionario.getLogin()
                + " (" + funcionario.getNome() + ")"));
        return funcionario;
    }

    /**
     * Troca o papel de acesso de um usuário (UC04).
     *
     * <p>Não deixa tirar o papel do último Super Admin: sem nenhum, ninguém mais conseguiria
     * gerenciar os usuários.</p>
     *
     * @param idQuemPede    o identificador de quem está logado
     * @param idFuncionario o usuário que vai mudar de papel
     * @param novoPapel     o papel novo
     * @throws RegraDeNegocioException se quem pede não for Super Admin, se o usuário não existir,
     *                                 se o papel não for informado ou se ele for o último Super Admin
     */
    public void atribuirPapel(int idQuemPede, int idFuncionario, Papel novoPapel) {
        Funcionario autor = exigirSuperAdmin(idQuemPede);
        if (novoPapel == null) {
            throw new RegraDeNegocioException("Escolha o papel de acesso do usuário (RN01).");
        }
        Funcionario funcionario = existente(idFuncionario);
        Papel antigo = funcionario.getPapel();
        if (antigo == novoPapel) {
            return;
        }
        if (antigo == Papel.SUPER_ADMIN && dao.contarPorPapel(Papel.SUPER_ADMIN) <= 1) {
            throw new RegraDeNegocioException("O sistema precisa ter pelo menos um Super Admin. "
                    + "Dê esse papel a outra pessoa antes de tirar de " + funcionario.getNome() + ".");
        }
        funcionario.setPapel(novoPapel);
        dao.atualizar(funcionario, registro(autor, "Trocou o papel do usuário " + funcionario.getLogin()
                + " de " + (antigo == null ? "sem papel válido" : antigo.getNomeExibicao())
                + " para " + novoPapel.getNomeExibicao()));
    }

    /**
     * Troca a senha de um usuário, por exemplo quando ele esqueceu a dele (UC03).
     * O log registra que a senha foi trocada, mas nunca a senha.
     *
     * @param idQuemPede    o identificador de quem está logado
     * @param idFuncionario o usuário que vai ter a senha trocada
     * @param novaSenha     a senha nova; o array não é alterado
     * @throws RegraDeNegocioException se quem pede não for Super Admin, se o usuário não existir,
     *                                 se ele estiver sem papel válido ou se a senha for curta demais
     */
    public void redefinirSenha(int idQuemPede, int idFuncionario, char[] novaSenha) {
        Funcionario autor = exigirSuperAdmin(idQuemPede);
        Funcionario funcionario = existente(idFuncionario);
        if (!funcionario.temPapelValido()) {
            throw new RegraDeNegocioException("Atribua um papel a " + funcionario.getNome()
                    + " antes de redefinir a senha.");
        }
        validarSenha(novaSenha);
        funcionario.setSenhaHash(hash.gerar(novaSenha));
        dao.atualizar(funcionario, registro(autor, "Redefiniu a senha do usuário " + funcionario.getLogin()));
    }

    /**
     * Lista os setores para o formulário de cadastro.
     *
     * @return os setores, em ordem de nome
     */
    public List<Setor> listarSetores() {
        return dao.listarSetores();
    }

    /**
     * Lista os cargos para o formulário de cadastro.
     *
     * @return os cargos, em ordem de nome
     */
    public List<Cargo> listarCargos() {
        return dao.listarCargos();
    }

    /**
     * Diz se já existe algum Super Admin. O servidor usa ao iniciar, para avisar no console
     * quando ninguém consegue gerenciar os usuários.
     *
     * @return {@code true} se houver pelo menos um Super Admin
     */
    public boolean existeSuperAdmin() {
        return dao.contarPorPapel(Papel.SUPER_ADMIN) > 0;
    }

    private Funcionario exigirSuperAdmin(int idQuemPede) {
        Funcionario quemPede = dao.buscarPorId(idQuemPede);
        if (quemPede == null || quemPede.getPapel() != Papel.SUPER_ADMIN) {
            throw new RegraDeNegocioException("Só o Super Admin gerencia os usuários (RN01).");
        }
        return quemPede;
    }

    private Funcionario existente(int idFuncionario) {
        Funcionario funcionario = dao.buscarPorId(idFuncionario);
        if (funcionario == null) {
            throw new RegraDeNegocioException("Usuário não encontrado. Atualize a lista e tente de novo.");
        }
        return funcionario;
    }

    private Setor setorExistente(int idSetor) {
        Setor setor = dao.buscarSetor(idSetor);
        if (setor == null) {
            throw new RegraDeNegocioException("Escolha o setor do usuário.");
        }
        return setor;
    }

    private Cargo cargoExistente(int idCargo) {
        Cargo cargo = dao.buscarCargo(idCargo);
        if (cargo == null) {
            throw new RegraDeNegocioException("Escolha o cargo do usuário.");
        }
        return cargo;
    }

    private LogAuditoria registro(Funcionario autor, String acao) {
        return new LogAuditoria(autor, acao, TABELA, LocalDateTime.now(relogio));
    }

    private static String obrigatorio(String texto, String campo, int tamanhoMaximo) {
        String limpo = texto == null ? "" : texto.trim();
        if (limpo.isEmpty()) {
            throw new RegraDeNegocioException("Preencha o campo " + campo + ".");
        }
        if (limpo.length() > tamanhoMaximo) {
            throw new RegraDeNegocioException("O campo " + campo + " aceita até "
                    + tamanhoMaximo + " caracteres.");
        }
        return limpo;
    }

    private String validarCpf(String cpf, String cpfAtual) {
        String digitos = Documentos.digitos(cpf);
        if (digitos.length() != Documentos.DIGITOS_DO_CPF) {
            throw new RegraDeNegocioException("O CPF precisa ter 11 dígitos.");
        }
        if (digitos.equals(cpfAtual)) {
            return digitos;
        }
        if (!Documentos.cpfValido(digitos)) {
            throw new RegraDeNegocioException("O CPF " + cpf.trim() + " não é válido: confira os dígitos.");
        }
        if (dao.cpfEmUso(digitos)) {
            throw new RegraDeNegocioException("Já existe um funcionário com esse CPF.");
        }
        return digitos;
    }

    private String validarEmail(String email, String emailAtual) {
        String limpo = obrigatorio(email, "e-mail", TAMANHO_MAXIMO_EMAIL).toLowerCase(Locale.ROOT);
        if (limpo.indexOf('@') < 1) {
            throw new RegraDeNegocioException("Digite um e-mail válido, por exemplo leonor@saboremagia.com.br.");
        }
        if (!limpo.equalsIgnoreCase(emailAtual) && dao.emailEmUso(limpo)) {
            throw new RegraDeNegocioException("Já existe um funcionário com esse e-mail.");
        }
        return limpo;
    }

    private void validarDatas(LocalDate nascimento, LocalDate admissao) {
        if (nascimento == null) {
            throw new RegraDeNegocioException("Preencha a data de nascimento.");
        }
        if (nascimento.isAfter(LocalDate.now(relogio))) {
            throw new RegraDeNegocioException("A data de nascimento não pode ser no futuro.");
        }
        if (admissao == null) {
            throw new RegraDeNegocioException("Preencha a data de admissão.");
        }
        if (admissao.isBefore(nascimento)) {
            throw new RegraDeNegocioException("A data de admissão não pode ser antes do nascimento.");
        }
    }

    private static void validarDependentes(Integer dependentes) {
        if (dependentes != null && (dependentes < 0 || dependentes > MAXIMO_DEPENDENTES)) {
            throw new RegraDeNegocioException("O número de dependentes vai de 0 a " + MAXIMO_DEPENDENTES + ".");
        }
    }

    /**
     * Deixa cada telefone só com os dígitos e confere cada um pelas regras do
     * {@link Documentos#problemaNoTelefone}: DDD sem zero, celular com 11 dígitos começando com 9
     * e fixo com 10 começando com 2 a 5. Números repetidos entram uma vez só.
     */
    private static List<String> validarTelefones(List<String> telefones) {
        List<String> limpos = new ArrayList<>();
        for (String telefone : telefones == null ? List.<String>of() : telefones) {
            String digitos = Documentos.digitos(telefone);
            if (digitos.isEmpty()) {
                continue;
            }
            String problema = Documentos.problemaNoTelefone(telefone);
            if (problema != null) {
                throw new RegraDeNegocioException(problema);
            }
            if (!limpos.contains(digitos)) {
                limpos.add(digitos);
            }
        }
        return limpos;
    }

    private String validarLogin(String login) {
        String limpo = obrigatorio(login, "login", TAMANHO_MAXIMO_LOGIN).toLowerCase(Locale.ROOT);
        if (!limpo.matches("[a-z0-9._-]+")) {
            throw new RegraDeNegocioException("O login só pode ter letras sem acento, números, ponto, "
                    + "hífen ou sublinhado, sem espaços (ex.: leonor ou marina.costa).");
        }
        if (dao.buscarPorLogin(limpo) != null) {
            throw new RegraDeNegocioException("O login \"" + limpo + "\" já é de outro usuário. Escolha outro.");
        }
        return limpo;
    }

    private static void validarSenha(char[] senha) {
        if (senha == null || senha.length < TAMANHO_MINIMO_SENHA) {
            throw new RegraDeNegocioException("A senha precisa ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
    }
}

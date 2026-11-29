package coreerp.usuario.model;

import coreerp.usuario.Papel;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Um funcionário da loja, que também é o usuário do sistema (tabela {@code funcionario}).
 *
 * <p>O banco não tem uma tabela separada de usuários: o login, o hash da senha e o papel de acesso
 * ficam no próprio funcionário. Por isso, criar um usuário (UC03) é cadastrar um funcionário com
 * todos os campos que o banco exige: setor, cargo, nome, CPF, e-mail, nascimento e admissão.</p>
 *
 * <p>A senha nunca fica aqui, só o hash dela (RNF09). Quem gera e confere o hash é o
 * {@code HashDeSenha}, no service. O número de dependentes e os telefones (tabela
 * {@code telefone_funcionario}) são do cadastro do RH (RF20): os dois são opcionais no banco, e os
 * telefones são gravados e apagados junto com o funcionário.</p>
 */
@Entity
@Table(name = "funcionario")
public class Funcionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_funcionario")
    private int idFuncionario;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_setor", nullable = false)
    private Setor setor;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cargo", nullable = false)
    private Cargo cargo;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "cpf", nullable = false, length = 11, unique = true)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String cpf;

    @Column(name = "email", nullable = false, length = 150, unique = true)
    private String email;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(name = "data_admissao", nullable = false)
    private LocalDate dataAdmissao;

    @Column(name = "n_dependentes")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer dependentes;

    @OneToMany(mappedBy = "funcionario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("id")
    private List<TelefoneFuncionario> telefones = new ArrayList<>();

    @Column(name = "login", nullable = false, length = 50, unique = true)
    private String login;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Column(name = "papel_acesso", nullable = false, length = 30)
    @Convert(converter = PapelDoBanco.class)
    private Papel papel;

    /**
     * Construtor vazio, exigido pelo Hibernate para montar o objeto a partir do banco.
     */
    public Funcionario() {
    }

    /**
     * Cria um funcionário novo, ainda sem identificador, setor, cargo e hash de senha.
     * O {@code UsuarioService} confere os dados e completa o resto antes de gravar.
     *
     * @param nome           o nome completo
     * @param cpf            o CPF, que no banco fica só com os 11 dígitos
     * @param email          o e-mail, que não pode se repetir
     * @param dataNascimento a data de nascimento
     * @param dataAdmissao   a data em que a pessoa entrou na loja
     * @param login          o nome usado para entrar no sistema
     * @param papel          o papel de acesso da RN01
     */
    public Funcionario(String nome, String cpf, String email, LocalDate dataNascimento,
                       LocalDate dataAdmissao, String login, Papel papel) {
        this.nome = nome;
        this.cpf = cpf;
        this.email = email;
        this.dataNascimento = dataNascimento;
        this.dataAdmissao = dataAdmissao;
        this.login = login;
        this.papel = papel;
    }

    /**
     * Diz se o funcionário tem um papel da RN01. Quem está com um papel antigo do banco
     * (ex.: PRODUCAO) fica sem papel e não consegue entrar até o Super Admin atribuir um.
     *
     * @return {@code true} se o papel é Operacional, Administrativo ou Super Admin
     */
    public boolean temPapelValido() {
        return papel != null;
    }

    /**
     * Devolve o identificador do funcionário no banco.
     *
     * @return o {@code id_funcionario}, ou 0 se ainda não foi gravado
     */
    public int getIdFuncionario() {
        return idFuncionario;
    }

    /**
     * Troca o identificador. Só os DAOs usam, quando gravam o funcionário.
     *
     * @param idFuncionario o identificador gerado
     */
    public void setIdFuncionario(int idFuncionario) {
        this.idFuncionario = idFuncionario;
    }

    /**
     * Devolve o setor do funcionário.
     *
     * @return o setor, ex.: Atendimento
     */
    public Setor getSetor() {
        return setor;
    }

    /**
     * Troca o setor do funcionário.
     *
     * @param setor um setor que já existe no banco
     */
    public void setSetor(Setor setor) {
        this.setor = setor;
    }

    /**
     * Devolve o cargo do funcionário.
     *
     * @return o cargo, ex.: Atendente
     */
    public Cargo getCargo() {
        return cargo;
    }

    /**
     * Troca o cargo do funcionário.
     *
     * @param cargo um cargo que já existe no banco
     */
    public void setCargo(Cargo cargo) {
        this.cargo = cargo;
    }

    /**
     * Devolve o nome completo.
     *
     * @return o nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Troca o nome (o service usa para tirar os espaços das pontas).
     *
     * @param nome o nome completo
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve o CPF.
     *
     * @return o CPF com os 11 dígitos, sem pontos nem traço
     */
    public String getCpf() {
        return cpf;
    }

    /**
     * Troca o CPF (o service usa para deixar só os dígitos).
     *
     * @param cpf o CPF
     */
    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    /**
     * Devolve o e-mail.
     *
     * @return o e-mail, em letras minúsculas
     */
    public String getEmail() {
        return email;
    }

    /**
     * Troca o e-mail (o service usa para deixar em minúsculas).
     *
     * @param email o e-mail
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Devolve a data de nascimento.
     *
     * @return a data de nascimento
     */
    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    /**
     * Troca a data de nascimento (edição dos dados pelo RH).
     *
     * @param dataNascimento a data de nascimento
     */
    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    /**
     * Devolve a data de admissão.
     *
     * @return a data em que a pessoa entrou na loja
     */
    public LocalDate getDataAdmissao() {
        return dataAdmissao;
    }

    /**
     * Troca a data de admissão (edição dos dados pelo RH).
     *
     * @param dataAdmissao a data em que a pessoa entrou na loja
     */
    public void setDataAdmissao(LocalDate dataAdmissao) {
        this.dataAdmissao = dataAdmissao;
    }

    /**
     * Devolve o número de dependentes (RF20).
     *
     * @return quantos dependentes a pessoa tem, ou {@code null} se não foi informado
     */
    public Integer getDependentes() {
        return dependentes;
    }

    /**
     * Troca o número de dependentes (RF20).
     *
     * @param dependentes quantos dependentes, ou {@code null} para não informar
     */
    public void setDependentes(Integer dependentes) {
        this.dependentes = dependentes;
    }

    /**
     * Devolve os números de telefone, sem permitir alteração por fora.
     * Para mudar, use {@link #trocarTelefones}.
     *
     * @return os números só com os dígitos, na ordem em que foram cadastrados
     */
    public List<String> getTelefones() {
        return telefones.stream().map(TelefoneFuncionario::getTelefone).toList();
    }

    /**
     * Troca os telefones pelos da lista. Os números que continuam ficam com a mesma linha no
     * banco, os que saíram são apagados e os novos são acrescentados no fim.
     *
     * <p>Manter a linha de quem continua evita gravar o mesmo número duas vezes no meio da troca,
     * o que o banco recusa ({@code UNIQUE (id_funcionario, telefone)}).</p>
     *
     * @param numeros os números novos, já limpos e sem repetição
     */
    public void trocarTelefones(List<String> numeros) {
        List<TelefoneFuncionario> saindo = new ArrayList<>();
        for (TelefoneFuncionario t : telefones) {
            if (!numeros.contains(t.getTelefone())) {
                saindo.add(t);
            }
        }
        for (TelefoneFuncionario t : saindo) {
            telefones.remove(t);
            t.setFuncionario(null);
        }
        List<String> atuais = getTelefones();
        for (String numero : numeros) {
            if (!atuais.contains(numero)) {
                TelefoneFuncionario novo = new TelefoneFuncionario(numero);
                novo.setFuncionario(this);
                telefones.add(novo);
            }
        }
    }

    /**
     * Devolve o login.
     *
     * @return o nome usado para entrar, em minúsculas, ex.: "leonor"
     */
    public String getLogin() {
        return login;
    }

    /**
     * Troca o login (o service usa para deixar em minúsculas).
     *
     * @param login o nome usado para entrar
     */
    public void setLogin(String login) {
        this.login = login;
    }

    /**
     * Devolve o hash da senha, nunca a senha (RNF09).
     *
     * @return o texto gerado pelo {@code HashDeSenha}
     */
    public String getSenhaHash() {
        return senhaHash;
    }

    /**
     * Troca o hash da senha, ao cadastrar ou ao redefinir a senha.
     *
     * @param senhaHash o hash já calculado
     */
    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    /**
     * Devolve o papel de acesso.
     *
     * @return o papel da RN01, ou {@code null} se o banco tiver um papel antigo
     */
    public Papel getPapel() {
        return papel;
    }

    /**
     * Troca o papel de acesso (UC04).
     *
     * @param papel o novo papel
     */
    public void setPapel(Papel papel) {
        this.papel = papel;
    }
}

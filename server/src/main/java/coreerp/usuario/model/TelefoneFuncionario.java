package coreerp.usuario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Um telefone de um funcionário (tabela {@code telefone_funcionario}, RF20).
 *
 * <p>O número fica só com os dígitos, com o DDD: 10 dígitos para fixo e 11 para celular, como
 * pede o {@code CHECK} do banco. Quem limpa e confere o número é o {@code UsuarioService}. O
 * telefone é gravado e apagado junto com o funcionário.</p>
 */
@Entity
@Table(name = "telefone_funcionario")
public class TelefoneFuncionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_telefone")
    private Integer id;

    @Column(name = "telefone", nullable = false, length = 11)
    private String telefone;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_funcionario", nullable = false)
    private Funcionario funcionario;

    /**
     * Construtor vazio, exigido pelo Hibernate para montar o objeto a partir do banco.
     */
    public TelefoneFuncionario() {
    }

    /**
     * Cria um telefone novo, ainda sem identificador e sem funcionário.
     * Use {@link Funcionario#trocarTelefones} para ligar ao funcionário.
     *
     * @param telefone o número, só com os dígitos
     */
    public TelefoneFuncionario(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Devolve o identificador do telefone no banco.
     *
     * @return o {@code id_telefone}, ou {@code null} se ainda não foi gravado
     */
    public Integer getId() {
        return id;
    }

    /**
     * Devolve o número.
     *
     * @return o número só com os dígitos, ex.: "19981110003"
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Devolve o dono do telefone.
     *
     * @return o funcionário, ou {@code null} se ainda não foi ligado a um
     */
    public Funcionario getFuncionario() {
        return funcionario;
    }

    void setFuncionario(Funcionario funcionario) {
        this.funcionario = funcionario;
    }
}

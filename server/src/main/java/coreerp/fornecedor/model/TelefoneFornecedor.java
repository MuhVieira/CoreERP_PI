package coreerp.fornecedor.model;

import jakarta.persistence.*;

/**
 * Um telefone de um fornecedor (tabela {@code telefone_fornecedor}).
 *
 * O número fica como texto só com os dígitos (10 ou 11, com o DDD), porque um
 * celular com DDD não cabe num número inteiro e o zero à esquerda se perderia.
 */
@Entity
@Table(name = "telefone_fornecedor")
public class TelefoneFornecedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_telefone")
    private Integer id;

    @Column(name = "telefone", nullable = false, length = 11)
    private String telefone;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_fornecedor", nullable = false)
    private Fornecedor fornecedor;

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public TelefoneFornecedor() {
    }

    /**
     * Cria um telefone novo. Ele passa a ser do fornecedor em
     * {@link Fornecedor#adicionarTelefone(TelefoneFornecedor)}.
     *
     * @param telefone o número, com o DDD
     */
    public TelefoneFornecedor(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Retorna o identificador do telefone.
     *
     * @return o identificador, ou {@code null} se ainda não foi gravado
     */
    public Integer getId() {
        return id;
    }

    /**
     * Retorna o número do telefone.
     *
     * @return o número, só com os dígitos depois de passar pelo service
     */
    public String getTelefone() {
        return telefone;
    }

    /**
     * Altera o número do telefone.
     *
     * @param telefone o novo número, com o DDD
     */
    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    /**
     * Retorna o fornecedor dono do telefone.
     *
     * @return o fornecedor
     */
    public Fornecedor getFornecedor() {
        return fornecedor;
    }

    /**
     * Liga o telefone a um fornecedor. Chamado por {@link Fornecedor#adicionarTelefone}.
     *
     * @param fornecedor o fornecedor dono do telefone
     */
    void setFornecedor(Fornecedor fornecedor) {
        this.fornecedor = fornecedor;
    }
}

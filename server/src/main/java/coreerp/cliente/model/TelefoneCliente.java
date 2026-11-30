package coreerp.cliente.model;

import jakarta.persistence.*;

/**
 * Um telefone de um cliente (tabela {@code telefone_cliente}).
 *
 * O número fica como texto só com os dígitos (10 ou 11, com o DDD), porque um
 * celular com DDD não cabe num número inteiro e o zero à esquerda se perderia.
 */
@Entity
@Table(name = "telefone_cliente")
public class TelefoneCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_telefone")
    private Integer id;

    @Column(name = "telefone", nullable = false, length = 11)
    private String telefone;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public TelefoneCliente() {
    }

    /**
     * Cria um telefone novo. Ele passa a ser do cliente em
     * {@link Cliente#adicionarTelefone(TelefoneCliente)}.
     *
     * @param telefone o número, com o DDD
     */
    public TelefoneCliente(String telefone) {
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
     * Retorna o cliente dono do telefone.
     *
     * @return o cliente
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Liga o telefone a um cliente. Chamado por {@link Cliente#adicionarTelefone}.
     *
     * @param cliente o cliente dono do telefone
     */
    void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }
}

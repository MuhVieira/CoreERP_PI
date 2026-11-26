package coreerp.fornecedor.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Um fornecedor da loja: quem vende os insumos e as embalagens (tabela {@code fornecedor}).
 *
 * O CPF ou CNPJ é guardado só com os dígitos (11 ou 14) e não pode se repetir.
 * Os telefones ficam na tabela {@code telefone_fornecedor} e são gravados e
 * apagados junto com o fornecedor.
 */
@Entity
@Table(name = "fornecedor")
public class Fornecedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_fornecedor")
    private int idFornecedor;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "cpf_cnpj", nullable = false, length = 14, unique = true)
    private String cpfCnpj;

    @Column(name = "email", length = 150)
    private String email;

    @OneToMany(mappedBy = "fornecedor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<TelefoneFornecedor> telefones = new ArrayList<>();

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public Fornecedor() {
    }

    /**
     * Cria um fornecedor novo, ainda sem identificador e sem telefones.
     *
     * @param nome    o nome do fornecedor
     * @param cpfCnpj o CPF ou CNPJ do fornecedor
     * @param email   o e-mail do fornecedor, ou {@code null}
     */
    public Fornecedor(String nome, String cpfCnpj, String email) {
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.email = email;
    }

    /**
     * Adiciona um telefone ao fornecedor e liga o telefone a ele.
     *
     * @param telefone o telefone a adicionar
     */
    public void adicionarTelefone(TelefoneFornecedor telefone) {
        telefone.setFornecedor(this);
        telefones.add(telefone);
    }

    /**
     * Remove um telefone do fornecedor. Ao gravar, ele é apagado do banco.
     *
     * @param telefone o telefone a remover
     */
    public void removerTelefone(TelefoneFornecedor telefone) {
        if (telefones.remove(telefone)) {
            telefone.setFornecedor(null);
        }
    }

    /**
     * Retorna o identificador do fornecedor.
     *
     * @return o identificador, ou 0 se ainda não foi gravado
     */
    public int getIdFornecedor() {
        return idFornecedor;
    }

    /**
     * Altera o identificador do fornecedor. Usado pelo DAO em memória;
     * no banco, o identificador é gerado ao gravar.
     *
     * @param idFornecedor o novo identificador
     */
    public void setIdFornecedor(int idFornecedor) {
        this.idFornecedor = idFornecedor;
    }

    /**
     * Retorna o nome do fornecedor.
     *
     * @return o nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Altera o nome do fornecedor.
     *
     * @param nome o novo nome
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o CPF ou CNPJ do fornecedor.
     *
     * @return o documento, só com os dígitos depois de passar pelo service
     */
    public String getCpfCnpj() {
        return cpfCnpj;
    }

    /**
     * Altera o CPF ou CNPJ do fornecedor.
     *
     * @param cpfCnpj o novo documento
     */
    public void setCpfCnpj(String cpfCnpj) {
        this.cpfCnpj = cpfCnpj;
    }

    /**
     * Retorna o e-mail do fornecedor.
     *
     * @return o e-mail, ou {@code null} se não tiver
     */
    public String getEmail() {
        return email;
    }

    /**
     * Altera o e-mail do fornecedor.
     *
     * @param email o novo e-mail, ou {@code null}
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Retorna os telefones do fornecedor, sem permitir alteração por fora.
     * Para mudar, use {@link #adicionarTelefone} e {@link #removerTelefone}.
     *
     * @return os telefones
     */
    public List<TelefoneFornecedor> getTelefones() {
        return Collections.unmodifiableList(telefones);
    }
}

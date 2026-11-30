package coreerp.cliente.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Um cliente da loja, pessoa física ou jurídica (tabela {@code cliente}).
 *
 * O CPF ou CNPJ é guardado só com os dígitos (11 ou 14) e não pode se repetir.
 * Um cliente pode ter vários endereços (tabela {@code endereco}) e vários
 * telefones (tabela {@code telefone_cliente}); quem guarda a ligação é o
 * endereço e o telefone, pela coluna {@code id_cliente}. Os dois são gravados e
 * apagados junto com o cliente, e já vêm carregados ao ler o cliente, porque a
 * leitura acontece com o {@code EntityManager} já fechado. O pedido de entrega
 * escolhe um desses endereços.
 *
 * As listas só mudam por {@link #adicionarEndereco}, {@link #removerEndereco},
 * {@link #adicionarTelefone} e {@link #removerTelefone}, que ligam e desligam
 * os dois lados da relação.
 */
@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cliente")
    private int idCliente;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "cpf_cnpj", nullable = false, length = 14, unique = true)
    private String cpfCnpj;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("idEndereco")
    private List<Endereco> enderecos = new ArrayList<>();

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("id")
    private List<TelefoneCliente> telefones = new ArrayList<>();

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public Cliente() {
    }

    /**
     * Cria um cliente novo, ainda sem identificador, sem endereços e sem
     * telefones. O identificador é gerado pelo banco ao gravar; os endereços e
     * os telefones entram por {@link #adicionarEndereco} e
     * {@link #adicionarTelefone}.
     *
     * @param nome           o nome do cliente (ou a razão social, se for empresa)
     * @param cpfCnpj        o CPF ou CNPJ do cliente
     * @param dataNascimento a data de nascimento, ou {@code null} (empresa)
     */
    public Cliente(String nome, String cpfCnpj, LocalDate dataNascimento) {
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.dataNascimento = dataNascimento;
    }

    /**
     * Adiciona um endereço ao cliente e liga o endereço a ele.
     *
     * @param endereco o endereço a adicionar
     */
    public void adicionarEndereco(Endereco endereco) {
        endereco.setCliente(this);
        enderecos.add(endereco);
    }

    /**
     * Remove um endereço do cliente. Ao gravar, ele é apagado do banco; se já
     * foi usado em um pedido, o banco recusa a gravação.
     *
     * @param endereco o endereço a remover
     */
    public void removerEndereco(Endereco endereco) {
        if (enderecos.remove(endereco)) {
            endereco.setCliente(null);
        }
    }

    /**
     * Adiciona um telefone ao cliente e liga o telefone a ele.
     *
     * @param telefone o telefone a adicionar
     */
    public void adicionarTelefone(TelefoneCliente telefone) {
        telefone.setCliente(this);
        telefones.add(telefone);
    }

    /**
     * Remove um telefone do cliente. Ao gravar, ele é apagado do banco.
     *
     * @param telefone o telefone a remover
     */
    public void removerTelefone(TelefoneCliente telefone) {
        if (telefones.remove(telefone)) {
            telefone.setCliente(null);
        }
    }

    /**
     * Retorna o identificador do cliente.
     *
     * @return o identificador, ou 0 se ainda não foi gravado
     */
    public int getIdCliente() {
        return idCliente;
    }

    /**
     * Altera o identificador do cliente. Usado pelo DAO em memória; no banco,
     * o identificador é gerado ao gravar.
     *
     * @param idCliente o novo identificador
     */
    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    /**
     * Retorna o nome do cliente.
     *
     * @return o nome
     */
    public String getNome() {
        return nome;
    }

    /**
     * Altera o nome do cliente.
     *
     * @param nome o novo nome, com até 120 caracteres
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o CPF ou CNPJ do cliente.
     *
     * @return o documento, só com os dígitos depois de passar pelo service
     */
    public String getCpfCnpj() {
        return cpfCnpj;
    }

    /**
     * Altera o CPF ou CNPJ do cliente.
     *
     * @param cpfCnpj o novo documento, com ou sem pontuação
     */
    public void setCpfCnpj(String cpfCnpj) {
        this.cpfCnpj = cpfCnpj;
    }

    /**
     * Retorna a data de nascimento do cliente.
     *
     * @return a data, ou {@code null} se não foi informada
     */
    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    /**
     * Altera a data de nascimento do cliente.
     *
     * @param dataNascimento a nova data, ou {@code null}
     */
    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    /**
     * Retorna os endereços do cliente, na ordem em que foram cadastrados. A
     * lista é somente leitura: para mudar, use {@link #adicionarEndereco} e
     * {@link #removerEndereco}.
     *
     * @return os endereços
     */
    public List<Endereco> getEnderecos() {
        return Collections.unmodifiableList(enderecos);
    }

    /**
     * Retorna os telefones do cliente, na ordem em que foram cadastrados. A
     * lista é somente leitura: para mudar, use {@link #adicionarTelefone} e
     * {@link #removerTelefone}.
     *
     * @return os telefones
     */
    public List<TelefoneCliente> getTelefones() {
        return Collections.unmodifiableList(telefones);
    }

    @Override
    public String toString() {
        return "Cliente{idCliente=" + idCliente + ", nome=" + nome + ", cpfCnpj=" + cpfCnpj
                + ", dataNascimento=" + dataNascimento + ", enderecos=" + enderecos.size()
                + ", telefones=" + telefones.size() + '}';
    }
}

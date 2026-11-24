package coreerp.cliente.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Um endereço de um cliente (tabela {@code endereco}).
 *
 * O CEP e o número ficam como texto: o CEP pode começar com zero, e o número
 * pode ter letras ("123A", "S/N"). O CEP e a UF têm tamanho fixo no banco
 * ({@code CHAR(8)} e {@code CHAR(2)}). O pedido de entrega aponta para um destes
 * endereços.
 */
@Entity
@Table(name = "endereco")
public class Endereco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_endereco")
    private int idEndereco;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @Column(name = "cep", nullable = false, length = 8)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String cep;

    @Column(name = "rua", nullable = false, length = 120)
    private String rua;

    @Column(name = "numero", nullable = false, length = 10)
    private String numero;

    @Column(name = "complemento", length = 80)
    private String complemento;

    @Column(name = "bairro", nullable = false, length = 80)
    private String bairro;

    @Column(name = "cidade", nullable = false, length = 80)
    private String cidade;

    @Column(name = "uf", nullable = false, length = 2)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String uf;

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public Endereco() {
    }

    /**
     * Cria um endereço novo. Ele passa a ser do cliente em
     * {@link Cliente#adicionarEndereco(Endereco)}.
     *
     * @param cep         o CEP, com ou sem traço
     * @param rua         a rua
     * @param numero      o número ("S/N" quando não tiver)
     * @param complemento o complemento, ou {@code null}
     * @param bairro      o bairro
     * @param cidade      a cidade
     * @param uf          a sigla do estado
     */
    public Endereco(String cep, String rua, String numero, String complemento,
                    String bairro, String cidade, String uf) {
        this.cep = cep;
        this.rua = rua;
        this.numero = numero;
        this.complemento = complemento;
        this.bairro = bairro;
        this.cidade = cidade;
        this.uf = uf;
    }

    /**
     * Retorna o identificador do endereço.
     *
     * @return o identificador, ou 0 se ainda não foi gravado
     */
    public int getIdEndereco() {
        return idEndereco;
    }

    /**
     * Altera o identificador do endereço. Usado pelo DAO em memória;
     * no banco, o identificador é gerado ao gravar.
     *
     * @param idEndereco o novo identificador
     */
    public void setIdEndereco(int idEndereco) {
        this.idEndereco = idEndereco;
    }

    /**
     * Retorna o cliente dono do endereço.
     *
     * @return o cliente
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Liga o endereço a um cliente. Chamado por {@link Cliente#adicionarEndereco}.
     *
     * @param cliente o cliente dono do endereço
     */
    void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    /**
     * Retorna o CEP.
     *
     * @return o CEP, só com os 8 dígitos depois de passar pelo service
     */
    public String getCep() {
        return cep;
    }

    /**
     * Altera o CEP.
     *
     * @param cep o novo CEP, com ou sem traço
     */
    public void setCep(String cep) {
        this.cep = cep;
    }

    /**
     * Retorna a rua.
     *
     * @return a rua
     */
    public String getRua() {
        return rua;
    }

    /**
     * Altera a rua.
     *
     * @param rua a nova rua
     */
    public void setRua(String rua) {
        this.rua = rua;
    }

    /**
     * Retorna o número.
     *
     * @return o número, que pode ter letras
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Altera o número.
     *
     * @param numero o novo número ("S/N" quando não tiver)
     */
    public void setNumero(String numero) {
        this.numero = numero;
    }

    /**
     * Retorna o complemento.
     *
     * @return o complemento, ou {@code null} se não tiver
     */
    public String getComplemento() {
        return complemento;
    }

    /**
     * Altera o complemento.
     *
     * @param complemento o novo complemento, ou {@code null}
     */
    public void setComplemento(String complemento) {
        this.complemento = complemento;
    }

    /**
     * Retorna o bairro.
     *
     * @return o bairro
     */
    public String getBairro() {
        return bairro;
    }

    /**
     * Altera o bairro.
     *
     * @param bairro o novo bairro
     */
    public void setBairro(String bairro) {
        this.bairro = bairro;
    }

    /**
     * Retorna a cidade.
     *
     * @return a cidade
     */
    public String getCidade() {
        return cidade;
    }

    /**
     * Altera a cidade.
     *
     * @param cidade a nova cidade
     */
    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    /**
     * Retorna a sigla do estado.
     *
     * @return a UF, em letras maiúsculas depois de passar pelo service
     */
    public String getUf() {
        return uf;
    }

    /**
     * Altera a sigla do estado.
     *
     * @param uf a nova UF
     */
    public void setUf(String uf) {
        this.uf = uf;
    }

    @Override
    public String toString() {
        return "Endereco{idEndereco=" + idEndereco + ", cep=" + cep + ", rua=" + rua + ", numero=" + numero
                + ", complemento=" + complemento + ", bairro=" + bairro + ", cidade=" + cidade + ", uf=" + uf + '}';
    }
}

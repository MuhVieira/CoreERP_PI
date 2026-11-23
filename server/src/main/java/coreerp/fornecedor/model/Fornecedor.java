package coreerp.fornecedor.model;
import jakarta.persistence.*;
import java.util.List;


@Entity
@Table(name="fornecedor")
public class Fornecedor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="id_fornecedor")
    private int idFornecedor;

    @Column(name="nome", nullable = false)
    private String nome;

    @Column(name="cpf_cnpj", nullable = false)
    private String cpfCnpj;

    @Column(name="email")
    private String email;

    @OneToMany(mappedBy = "fornecedor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TelefoneFornecedor> telefones;

    public Fornecedor() {}

    public Fornecedor(int idFornecedor, String nome, String cpfCnpj, String email, List<TelefoneFornecedor> telefones) {
        this.idFornecedor = idFornecedor;
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.email = email;
        this.telefones = telefones;
    }

    public int getIdFornecedor() {
        return idFornecedor;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpfCnpj() {
        return cpfCnpj;
    }

    public void setCpfCnpj(String cpfCnpj) {
        this.cpfCnpj = cpfCnpj;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<TelefoneFornecedor> getTelefones() {return telefones;}

    public void setTelefones(List<TelefoneFornecedor> telefones) {this.telefones = telefones;}
}
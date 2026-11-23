package coreerp.fornecedor.model;
import coreerp.cliente.model.Cliente;
import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name="telefone_fornecedor")
public class TelefoneFornecedor {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "telefone_fornecedor_pk")
    private Integer id;

    @Column(name = "telefone_fornecedor")
    private Integer telefoneFornecedor;

    @ManyToOne
    @JoinColumn(name = "fk_id_fornecedor_id_fornecedor")
    private Fornecedor fornecedor;

    public TelefoneFornecedor() {}

    public Integer getId() {
        return id;
    }

    public Integer getTelefoneFornecedor() {
        return telefoneFornecedor;
    }

    public void setTelefoneFornecedor(Integer telefoneFornecedor) {
        this.telefoneFornecedor = telefoneFornecedor;
    }

    public Fornecedor getFornecedor() {
        return fornecedor;
    }

    public void setFornecedor(Fornecedor fornecedor) {
        this.fornecedor = fornecedor;
    }}
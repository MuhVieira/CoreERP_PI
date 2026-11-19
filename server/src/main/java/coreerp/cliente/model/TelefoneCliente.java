package coreerp.cliente.model;
import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "telefone_cliente")
public class TelefoneCliente implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "telefone_cliente_pk")
    private Integer id;

    @Column(name = "telefone")
    private Integer telefone;

    @ManyToOne
    @JoinColumn(name = "fk_cliente_id_cliente")
    private Cliente cliente;

    public TelefoneCliente() {
    }

    public Integer getId() {
        return id;
    }
    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getTelefone() {
        return telefone;
    }

    public void setTelefone(Integer telefone) {
        this.telefone = telefone;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }
}
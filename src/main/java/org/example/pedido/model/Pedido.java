package org.example.pedido.model;
import jakarta.persistence.*;
import org.example.enums.TipoPedido;
import org.example.enums.StatusPedido;
import org.example.produtos.model.ItemPedido;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

//
@Entity
@Table(name = "pedidos")

public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private int idPedido;

    @Column(name = "data_hora_pedido", nullable = false)
    private LocalDateTime dataHoraPedido;

    @Enumerated (EnumType.STRING)
    @Column(name = "tipo_pedido", nullable = false)
    private TipoPedido tipoPedido;

    @Column(name = "endereco", nullable = false)
    private String endereco;

    @Enumerated (EnumType.STRING)
    @Column(name = "status_pedido", nullable = false)
    private StatusPedido statusPedido;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ItemPedido> itens=new ArrayList<>();

    @Column(name = "observacoes", nullable = false)
    private String observacoes;

//---------------------------------------------------------------------------------------------------------------------------------------------------
//Constructor vazio --  Estanciar um objeto <e.g. pedido = new Pedido()>

    public Pedido() {}

//---------------------------------------------------------------------------------------------------------------------------------------------------

    public void addItem(ItemPedido item){
        itens.add (item);
//      itens.set ;
    }

    public void removeItem(ItemPedido item) {
        itens.remove(item);
//      itens.set ;
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    public LocalDateTime getDataHoraPedido() {
        return dataHoraPedido;
    }

    public void setDataHoraPedido(LocalDateTime dataHoraPedido) {
        this.dataHoraPedido = dataHoraPedido;
    }

    public TipoPedido getTipoPedido() {
        return tipoPedido;
    }

    public void setTipoPedido(TipoPedido tipoPedido) {
        this.tipoPedido = tipoPedido;
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    public StatusPedido getStatusPedido() {
        return statusPedido;
    }

    public void setStatusPedido(StatusPedido statusPedido) {
        this.statusPedido = statusPedido;
    }

    public List<ItemPedido> getItems() {
//      return items;
        return null;
    }

    public void setItems(List<ItemPedido> items) {
//      this.items = items;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}

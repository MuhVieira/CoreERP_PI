package org.example.pedido.model;
import jakarta.persistence.*;
import org.example.comum.RegraDeNegocioException;
import org.example.pedido.enums.FormaEntrega;
import org.example.pedido.enums.StatusPedido;
import org.example.pedido.enums.TipoPedido;

import java.time.LocalDateTime;
//  import java.util.ArrayList;-- Usado quando ItemPedido estiver pronto


//
@Entity
@Table(name = "pedidos")

public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private int idPedido;

    @Column(name = "cliente")
    private int idCliente;

    @Column(name = "data_hora_pedido", nullable = false)
    private LocalDateTime dataHoraPedido;

    @Enumerated (EnumType.STRING)
    @Column(name = "tipo_pedido", nullable = false)
    private TipoPedido tipoPedido;

    @Enumerated (EnumType.STRING)
    @Column(name = "forma_entrega", nullable = false)
    private FormaEntrega formaEntrega;

    @Column(name = "endereco")
    private String endereco;

    @Enumerated (EnumType.STRING)
    @Column(name = "status_pedido", nullable = false)
    private StatusPedido statusPedido = StatusPedido.AGUARDANDO_PAGAMENTO;

//    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
//    private List<ItemPedido> itens=new ArrayList<>();

    @Column(name = "observacoes")
    private String observacoes;

//---------------------------------------------------------------------------------------------------------------------------------------------------
// Construtor vazio: o JPA exige para montar o objeto vindo do banco

    public Pedido() {}

//---------------------------------------------------------------------------------------------------------------------------------------------------

//  public void addItem(ItemPedido item){
//      itens.add (item);
//      itens.set ;
//  }

//  public void removeItem(ItemPedido item) {
//      itens.remove(item);
//      itens.set ;
//  }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    public int getIdCliente() {return idCliente; }

    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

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

    public FormaEntrega getFormaEntrega() {return formaEntrega; }

    public void setFormaEntrega(FormaEntrega formaEntrega) {this.formaEntrega = formaEntrega; }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    public StatusPedido getStatusPedido() {
        return statusPedido;
    }

    public void avancarPara(StatusPedido destino) {
        if (!statusPedido.podeIrPara(destino)) {
            throw new RegraDeNegocioException(
                    "Não é possível mudar o pedido de " + statusPedido + " para " + destino + ".");
        }
        statusPedido = destino;
    }

    public void cancelar() {
        if (statusPedido.isFinal()) {
            throw new RegraDeNegocioException(
                    "Não é possível cancelar um pedido " + statusPedido + ".");
        }
        statusPedido = StatusPedido.CANCELADO;
    }

//  public List<ItemPedido> getItems() {
//      return items;
//  }
//  public void setItems(List<ItemPedido> items) {
//      this.items = items;
//  }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}

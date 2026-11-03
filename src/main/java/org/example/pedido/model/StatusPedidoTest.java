package org.example.pedido.model;
import jakarta.persistence.*;

@Entity
@Table (name="pedidos")

public class StatusPedidoTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int idPedido;

}

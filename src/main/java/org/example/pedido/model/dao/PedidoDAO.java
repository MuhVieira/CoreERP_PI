package org.example.pedido.model.dao;
import org.example.pedido.model.Pedido;
import java.util.List;

public interface PedidoDAO {
    void salvar (Pedido pedido);
    void atualizar (Pedido pedido);
    void deletar (int idPedido);
    Pedido buscarPorId (int idPedido);
    Pedido buscarPorTipo (String tipoPedido);
    List<Pedido> listarPedidos();
}
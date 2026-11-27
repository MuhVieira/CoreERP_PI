package coreerp.pedido.dao;

import coreerp.pedido.enums.StatusPedido;
import coreerp.pedido.model.Pedido;
import coreerp.usuario.model.LogAuditoria;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link PedidoDAO} que guarda os pedidos na memória, sem banco de dados.
 *
 * <p>Serve para testar as regras de pedidos e para rodar o servidor antes do
 * {@link PedidoHibernateDAO} ficar pronto. Os dados somem quando o programa fecha.</p>
 */
public class PedidoEmMemoriaDAO implements PedidoDAO {

    private final Map<Integer, Pedido> pedidos = new LinkedHashMap<>();
    private final List<LogAuditoria> registros = new ArrayList<>();
    private int proximoId = 1;

    /**
     * Cria o DAO vazio.
     */
    public PedidoEmMemoriaDAO() {
    }

    @Override
    public void salvar(Pedido pedido) {
        pedido.setIdPedido(proximoId);
        pedidos.put(proximoId, pedido);
        proximoId++;
    }

    @Override
    public void atualizar(Pedido pedido) {
        if (!pedidos.containsKey(pedido.getIdPedido())) {
            throw new IllegalArgumentException("Pedido com ID " + pedido.getIdPedido() + " não foi encontrado.");
        }
        pedidos.put(pedido.getIdPedido(), pedido);
    }

    @Override
    public void atualizar(Pedido pedido, LogAuditoria registro) {
        atualizar(pedido);
        registros.add(registro);
    }

    /**
     * As linhas de log gravadas até agora, na ordem em que entraram.
     *
     * @return a lista, sem poder ser alterada por fora
     */
    public List<LogAuditoria> registros() {
        return Collections.unmodifiableList(registros);
    }

    @Override
    public void deletar(int idPedido) {
        pedidos.remove(idPedido);
    }

    @Override
    public Pedido buscarPorId(int idPedido) {
        return pedidos.get(idPedido);
    }

    @Override
    public List<Pedido> listarPorStatus(StatusPedido status) {
        List<Pedido> encontrados = new ArrayList<>();
        for (Pedido pedido : pedidos.values()) {
            if (pedido.getStatusPedido() == status) {
                encontrados.add(pedido);
            }
        }
        return encontrados;
    }

    @Override
    public List<Pedido> listarPedidos() {
        return new ArrayList<>(pedidos.values());
    }
}

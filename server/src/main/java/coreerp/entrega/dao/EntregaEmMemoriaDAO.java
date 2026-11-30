package coreerp.entrega.dao;

import coreerp.entrega.model.Entrega;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link EntregaDAO} em memória, para os testes e para rodar o servidor sem banco.
 */
public class EntregaEmMemoriaDAO implements EntregaDAO {

    private final List<Entrega> entregas = new ArrayList<>();
    private int proximoId = 1;

    @Override
    public synchronized void salvar(Entrega entrega) {
        entrega.setIdEntrega(proximoId++);
        entregas.add(entrega);
    }

    @Override
    public synchronized void atualizar(Entrega entrega) {
        if (entregas.stream().noneMatch(e -> e.getIdEntrega() == entrega.getIdEntrega())) {
            throw new IllegalArgumentException("Entrega com ID " + entrega.getIdEntrega() + " não foi encontrada.");
        }
    }

    @Override
    public synchronized void remover(int idEntrega) {
        entregas.removeIf(e -> e.getIdEntrega() == idEntrega);
    }

    @Override
    public synchronized Entrega buscarPorPedido(int idPedido) {
        return entregas.stream().filter(e -> e.getIdPedido() == idPedido).findFirst().orElse(null);
    }

    @Override
    public synchronized List<Entrega> listarTodas() {
        return List.copyOf(entregas);
    }
}

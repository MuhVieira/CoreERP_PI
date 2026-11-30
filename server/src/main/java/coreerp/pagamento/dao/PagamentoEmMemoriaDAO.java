package coreerp.pagamento.dao;

import coreerp.pagamento.model.Pagamento;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implementação de {@link PagamentoDAO} que guarda os pagamentos na memória, sem banco de dados.
 *
 * <p>Serve para testar as regras de pagamentos. Os dados somem quando o programa fecha.</p>
 */
public class PagamentoEmMemoriaDAO implements PagamentoDAO {

    private final List<Pagamento> pagamentos = new ArrayList<>();
    private int proximoId = 1;

    /**
     * Cria o DAO vazio.
     */
    public PagamentoEmMemoriaDAO() {
    }

    @Override
    public void salvar(Pagamento pagamento) {
        pagamento.setIdPagamento(proximoId);
        pagamentos.add(pagamento);
        proximoId++;
    }

    @Override
    public List<Pagamento> listarPorPedido(int idPedido) {
        List<Pagamento> doPedido = new ArrayList<>();
        for (Pagamento pagamento : pagamentos) {
            if (pagamento.getIdPedido() == idPedido) {
                doPedido.add(pagamento);
            }
        }
        doPedido.sort(Comparator.comparing(Pagamento::getDataHoraPagamento)
                .thenComparingInt(Pagamento::getIdPagamento));
        return doPedido;
    }

    @Override
    public List<Pagamento> listarTodos() {
        List<Pagamento> todos = new ArrayList<>(pagamentos);
        todos.sort(Comparator.comparing(Pagamento::getDataHoraPagamento).thenComparingInt(Pagamento::getIdPagamento));
        return todos;
    }
}

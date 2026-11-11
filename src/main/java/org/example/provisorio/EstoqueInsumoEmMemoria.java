package org.example.provisorio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação provisória de {@link EstoqueInsumoService} que guarda os insumos
 * e as movimentações na memória, sem banco de dados.
 */
public class EstoqueInsumoEmMemoria implements EstoqueInsumoService {

    private final Map<Integer, Insumo> insumos = new HashMap<>();
    private final List<MovimentacaoEstoque> movimentacoes = new ArrayList<>();

    /**
     * Cria o estoque vazio.
     */
    public EstoqueInsumoEmMemoria() {
    }

    /**
     * Coloca um insumo no estoque em memória. Existe só para preparar dados de
     * teste: o cadastro de insumos de verdade é da parte de insumos.
     *
     * @param insumo o insumo, já com identificador e quantidade em estoque
     */
    public void adicionarInsumo(Insumo insumo) {
        insumos.put(insumo.getIdInsumo(), insumo);
    }

    @Override
    public Insumo buscarInsumo(int idInsumo) {
        return insumos.get(idInsumo);
    }

    @Override
    public void registrarSaida(int idInsumo, BigDecimal quantidade, MotivoMovimentacao motivo, int idPedido) {
        Insumo insumo = insumos.get(idInsumo);
        if (insumo == null) {
            throw new IllegalArgumentException("Insumo com ID " + idInsumo + " não foi encontrado.");
        }
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new IllegalArgumentException("A quantidade de saída deve ser maior que zero.");
        }
        insumo.setQuantidadeEstoque(insumo.getQuantidadeEstoque().subtract(quantidade));
        movimentacoes.add(new MovimentacaoEstoque(idInsumo, quantidade, motivo, idPedido, LocalDateTime.now()));
    }

    @Override
    public List<MovimentacaoEstoque> listarSaidasDoPedido(int idPedido) {
        List<MovimentacaoEstoque> doPedido = new ArrayList<>();
        for (MovimentacaoEstoque movimentacao : movimentacoes) {
            if (movimentacao.idPedido() == idPedido) {
                doPedido.add(movimentacao);
            }
        }
        return doPedido;
    }

    @Override
    public void reclassificarComoPerda(int idPedido) {
        for (int i = 0; i < movimentacoes.size(); i++) {
            MovimentacaoEstoque m = movimentacoes.get(i);
            if (m.idPedido() == idPedido && m.motivo() == MotivoMovimentacao.PRODUCAO) {
                movimentacoes.set(i, new MovimentacaoEstoque(m.idInsumo(), m.quantidade(),
                        MotivoMovimentacao.PERDA, m.idPedido(), m.dataHora()));
            }
        }
    }
}

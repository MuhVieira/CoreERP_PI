package coreerp.entrega.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.entrega.EntregaDTO;
import coreerp.entrega.EntregaRemoto;
import coreerp.entrega.SaidaParaEntregaDTO;
import coreerp.entrega.model.Entrega;
import coreerp.entrega.service.EntregaService;

import java.time.LocalDate;
import java.util.List;

/**
 * As entregas que as estações usam pela rede (implementa o {@link EntregaRemoto} do
 * {@code shared}).
 *
 * <p>As regras são as do {@link EntregaService}. A passagem do pedido para "Em rota" chega pronta
 * pelo construtor (o servidor liga ao service de pedidos), para este módulo não mexer no status
 * do pedido diretamente.</p>
 */
public class EntregaRemotoImpl implements EntregaRemoto {

    /** Passa o pedido para "Em rota" em nome de quem está logado. */
    @FunctionalInterface
    public interface MarcarEmRota {

        /**
         * Muda o status do pedido.
         *
         * @param idPedido  o pedido
         * @param idQuemFaz quem está logado, que fica no log de auditoria
         * @throws RegraDeNegocioException se o pedido não puder ir para "Em rota"
         */
        void marcar(int idPedido, int idQuemFaz);
    }

    private final EntregaService entregas;
    private final MarcarEmRota marcarEmRota;

    /**
     * Cria a implementação.
     *
     * @param entregas     as regras das entregas
     * @param marcarEmRota quem passa o pedido para "Em rota" (lança {@link RegraDeNegocioException} se
     *                     o pedido não puder ir)
     */
    public EntregaRemotoImpl(EntregaService entregas, MarcarEmRota marcarEmRota) {
        this.entregas = entregas;
        this.marcarEmRota = marcarEmRota;
    }

    @Override
    public EntregaDTO registrarSaida(long idQuemFaz, SaidaParaEntregaDTO saida) {
        if (saida == null) {
            throw new RegraDeNegocioException("A saída para entrega não foi informada.");
        }
        int quem = idQuemFaz < 0 || idQuemFaz > Integer.MAX_VALUE ? 0 : (int) idQuemFaz;
        return paraDTO(entregas.registrarSaida(saida.idPedido(), saida.entregador(), saida.custoEntrega(),
                saida.taxaCobradaCliente(), idPedido -> marcarEmRota.marcar(idPedido, quem)));
    }

    @Override
    public EntregaDTO buscarDoPedido(int idPedido) {
        Entrega entrega = entregas.buscarDoPedido(idPedido);
        return entrega == null ? null : paraDTO(entrega);
    }

    @Override
    public List<EntregaDTO> listarDoPeriodo(LocalDate inicio, LocalDate fim) {
        return entregas.listarDoPeriodo(inicio, fim).stream().map(EntregaRemotoImpl::paraDTO).toList();
    }

    /**
     * Converte a entrega para o formato da rede.
     *
     * @param e a entrega
     * @return a entrega como as estações recebem
     */
    public static EntregaDTO paraDTO(Entrega e) {
        return new EntregaDTO(e.getIdEntrega(), e.getIdPedido(), e.getEntregador(), e.getCustoEntrega(),
                e.getTaxaCobradaCliente(), e.getDataHoraSaida());
    }
}

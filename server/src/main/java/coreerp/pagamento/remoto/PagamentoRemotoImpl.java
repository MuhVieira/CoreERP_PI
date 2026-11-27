package coreerp.pagamento.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.NovoPagamentoDTO;
import coreerp.pagamento.PagamentoDTO;
import coreerp.pagamento.PagamentoRemoto;
import coreerp.pagamento.model.Pagamento;
import coreerp.pagamento.service.PagamentoService;

import java.util.List;

/**
 * Os pagamentos que a tela do pedido chama pela rede (implementa o {@link PagamentoRemoto} do
 * {@code shared}).
 *
 * <p>Não tem regra de negócio: passa a chamada para o {@link PagamentoService}, que confere o
 * pedido, o saldo e o tipo e calcula a taxa, e devolve o pagamento como {@link PagamentoDTO}.</p>
 */
public class PagamentoRemotoImpl implements PagamentoRemoto {

    private final PagamentoService pagamentos;

    /**
     * Cria a implementação com o service do M06.
     *
     * @param pagamentos as regras dos pagamentos
     */
    public PagamentoRemotoImpl(PagamentoService pagamentos) {
        this.pagamentos = pagamentos;
    }

    @Override
    public PagamentoDTO registrar(NovoPagamentoDTO novo) {
        if (novo == null) {
            throw new RegraDeNegocioException("Informe o pagamento.");
        }
        return paraDTO(pagamentos.registrar(novo.idPedido(), novo.valor(), novo.forma(), novo.tipo(),
                novo.dataHora()));
    }

    @Override
    public List<PagamentoDTO> listarDoPedido(int idPedido) {
        return pagamentos.listarDoPedido(idPedido).stream()
                .map(PagamentoRemotoImpl::paraDTO)
                .toList();
    }

    private static PagamentoDTO paraDTO(Pagamento p) {
        return new PagamentoDTO(p.getIdPagamento(), p.getIdPedido(), p.getValorPago(), p.getFormaPagamento(),
                p.getTipoPagamento(), p.getTaxaAplicada(), p.getValorLiquido(), p.getDataHoraPagamento());
    }
}

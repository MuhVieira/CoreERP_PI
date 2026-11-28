package coreerp.parametro.remoto;

import coreerp.parametro.ParametroRemoto;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.parametro.service.ParametroService;
import coreerp.pedido.service.ParametrosDoPedido;

import java.math.BigDecimal;

/**
 * Os parâmetros que a tela de parâmetros chama pela rede (implementa o {@link ParametroRemoto} do
 * {@code shared}).
 *
 * <p>Não tem regra de negócio: passa a chamada para o {@link ParametroService}, que confere o
 * papel de quem pede e o percentual, e devolve os parâmetros como {@link ParametrosDoPedidoDTO}.</p>
 */
public class ParametroRemotoImpl implements ParametroRemoto {

    private final ParametroService parametros;

    /**
     * Cria a implementação com o service do M12.
     *
     * @param parametros as regras dos parâmetros, o mesmo service que os pedidos consultam
     */
    public ParametroRemotoImpl(ParametroService parametros) {
        this.parametros = parametros;
    }

    @Override
    public ParametrosDoPedidoDTO buscarParametrosDoPedido() {
        ParametrosDoPedido atuais = parametros.parametrosDoPedido();
        return new ParametrosDoPedidoDTO(atuais.percentualSinal(), atuais.valorMinimoGrandeEncomenda());
    }

    @Override
    public void alterarPercentualSinal(long idQuemPede, BigDecimal percentual) {
        parametros.alterarPercentualSinal(paraId(idQuemPede), percentual);
    }

    private static int paraId(long id) {
        return id < 0 || id > Integer.MAX_VALUE ? 0 : (int) id;
    }
}

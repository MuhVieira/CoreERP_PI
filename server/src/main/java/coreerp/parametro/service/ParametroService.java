package coreerp.parametro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.parametro.dao.ParametrosDAO;
import coreerp.pedido.service.ParametrosDoPedido;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioDAO;
import coreerp.usuario.model.Funcionario;

import java.math.BigDecimal;

/**
 * Regras dos parâmetros que o usuário Administrativo muda sem alterar o código (M12, RF14).
 *
 * <p>Por enquanto cuida do percentual do sinal da grande encomenda (RN02): o padrão é 50%, e o
 * gerente (papel Administrativo) ou o Super Admin pode mudar. O {@code PedidoService} consulta
 * {@link #parametrosDoPedido()} a cada regra, então o percentual novo vale no próximo pedido
 * liberado, sem reiniciar o servidor.</p>
 */
public class ParametroService {

    private static final BigDecimal CEM = new BigDecimal("100");

    private final ParametrosDAO dao;
    private final FuncionarioDAO funcionarios;

    /**
     * Cria o service de parâmetros.
     *
     * @param dao          onde os parâmetros são gravados
     * @param funcionarios de onde vem o papel de quem pede a mudança
     */
    public ParametroService(ParametrosDAO dao, FuncionarioDAO funcionarios) {
        this.dao = dao;
        this.funcionarios = funcionarios;
    }

    /**
     * Devolve os parâmetros dos pedidos que valem agora: o percentual do sinal gravado, ou 50% se
     * ninguém mudou, e o critério de grande encomenda padrão ({@link ParametrosDoPedido#padrao()}).
     *
     * @return os parâmetros atuais
     * @throws RegraDeNegocioException se o percentual gravado não puder ser lido
     */
    public ParametrosDoPedido parametrosDoPedido() {
        ParametrosDoPedido padrao = ParametrosDoPedido.padrao();
        BigDecimal gravado = dao.buscarPercentualSinal();
        if (gravado == null) {
            return padrao;
        }
        return new ParametrosDoPedido(gravado, padrao.valorMinimoGrandeEncomenda());
    }

    /**
     * Muda o percentual do sinal da grande encomenda (RN02, RF14).
     *
     * @param idQuemPede o identificador do funcionário logado, que precisa ser Administrativo ou
     *                   Super Admin no banco
     * @param percentual o percentual novo, de 0 a 100, com até 2 casas (ex.: {@code 30})
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se o
     *         percentual faltar, estiver fora de 0 a 100 ou tiver mais de 2 casas
     */
    public void alterarPercentualSinal(int idQuemPede, BigDecimal percentual) {
        Funcionario quemPede = funcionarios.buscarPorId(idQuemPede);
        if (quemPede == null
                || (quemPede.getPapel() != Papel.ADMINISTRATIVO && quemPede.getPapel() != Papel.SUPER_ADMIN)) {
            throw new RegraDeNegocioException("Só um usuário Administrativo pode alterar o percentual do sinal.");
        }
        if (percentual == null) {
            throw new RegraDeNegocioException("Informe o percentual do sinal.");
        }
        if (percentual.signum() < 0 || percentual.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("O percentual do sinal deve ficar entre 0 e 100.");
        }
        if (percentual.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("O percentual do sinal deve ter no máximo 2 casas depois da vírgula.");
        }
        dao.salvarPercentualSinal(percentual.stripTrailingZeros());
    }
}

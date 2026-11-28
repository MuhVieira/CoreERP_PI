package coreerp.parametro;

import coreerp.comum.RegraDeNegocioException;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato dos parâmetros que o usuário Administrativo muda sem alterar o código (M12, RF14),
 * usado pela tela de parâmetros e implementado no servidor.
 *
 * <p>Por enquanto só o percentual do sinal da grande encomenda (RN02) é configurável. O valor
 * novo vale no próximo pedido liberado, sem reiniciar o servidor.</p>
 */
public interface ParametroRemoto extends Remote {

    /**
     * Busca os parâmetros dos pedidos que valem agora: o percentual do sinal configurado (50% se
     * ninguém mudou) e o valor a partir do qual a encomenda pede sinal.
     *
     * @return os parâmetros atuais
     * @throws RegraDeNegocioException se o servidor não conseguir ler os parâmetros gravados
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ParametrosDoPedidoDTO buscarParametrosDoPedido() throws RemoteException;

    /**
     * Muda o percentual do sinal da grande encomenda (RN02, RF14).
     *
     * @param idQuemPede o identificador do usuário logado; o papel dele é lido no banco e precisa
     *                   ser Administrativo ou Super Admin
     * @param percentual o percentual novo, de 0 a 100, com até 2 casas (ex.: {@code 30})
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se o
     *                                 percentual faltar, estiver fora de 0 a 100 ou tiver mais de 2
     *                                 casas, ou se o servidor não conseguir gravar (a mensagem diz
     *                                 qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void alterarPercentualSinal(long idQuemPede, BigDecimal percentual) throws RemoteException;
}

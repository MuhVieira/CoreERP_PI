package coreerp.fiscal;

import coreerp.comum.RegraDeNegocioException;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;

/**
 * Contrato da parte fiscal (RF09, RF21) para as estações, implementado no servidor.
 */
public interface FiscalRemoto extends Remote {

    /**
     * O resumo de receitas, despesas e imposto estimado de um período.
     *
     * @param inicio   o primeiro dia, inclusive
     * @param fim      o último dia, inclusive
     * @param aliquota a alíquota, em porcentagem, de 0 a 100
     * @return o resumo
     * @throws RegraDeNegocioException se o período ou a alíquota estiverem errados
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ResumoFiscalDTO resumo(LocalDate inicio, LocalDate fim, BigDecimal aliquota) throws RemoteException;

    /**
     * Emite a nota de um pedido concluído.
     *
     * @param idPedido o pedido
     * @return a nota autorizada
     * @throws RegraDeNegocioException se o pedido não puder ter nota ou não houver emissor ligado
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    NotaFiscalDTO emitirNota(int idPedido) throws RemoteException;
}

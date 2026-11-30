package coreerp.dashboard;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;

/**
 * Contrato do painel principal (M02, RF16) para as estações, implementado no servidor.
 *
 * <p>As contas ficam no servidor, com os pedidos, os pagamentos, as entregas, as fichas técnicas e
 * os gastos gravados; a tela só mostra.</p>
 */
public interface DashboardRemoto extends Remote {

    /**
     * Monta o painel de um dos períodos da tela, contado até hoje (pelo relógio do servidor).
     *
     * @param periodo hoje, últimos 7 dias ou este mês
     * @return o resultado do período e os saldos a receber
     * @throws RegraDeNegocioException se o período não for informado
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    PainelDTO painel(PeriodoDoPainel periodo) throws RemoteException;

    /**
     * Calcula o resultado entre duas datas quaisquer (base dos relatórios, RF15).
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return o resultado do período
     * @throws RegraDeNegocioException se faltar uma das datas, se o início for depois do fim ou se o
     *                                 período passar de 366 dias
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ResultadoDoPeriodoDTO resultadoEntre(LocalDate inicio, LocalDate fim) throws RemoteException;
}

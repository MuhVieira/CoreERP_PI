package coreerp.relatorio;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.ResultadoDoPeriodoDTO;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato dos relatórios por período (RF15) para as estações, implementado no servidor.
 *
 * <p>Vendas, CMV e margem por produto e por pedido usam as mesmas contas do painel (RN05). O fluxo
 * de caixa por período fica no Financeiro.</p>
 */
public interface RelatorioRemoto extends Remote {

    /**
     * O resultado do período com as vendas, o custo e a margem de cada produto e de cada dia.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return o resultado do período
     * @throws RegraDeNegocioException se o período estiver errado (a mensagem diz o quê)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ResultadoDoPeriodoDTO vendas(LocalDate inicio, LocalDate fim) throws RemoteException;

    /**
     * A margem de cada pedido do período.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return as margens, do pedido mais antigo para o mais recente
     * @throws RegraDeNegocioException se o período estiver errado (a mensagem diz o quê)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<MargemDoPedidoDTO> margemPorPedido(LocalDate inicio, LocalDate fim) throws RemoteException;

    /**
     * Um relatório em CSV (ponto e vírgula e vírgula decimal), para abrir no Excel ou no LibreOffice.
     *
     * @param tipo   qual relatório
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return o texto do arquivo, com o cabeçalho na primeira linha
     * @throws RegraDeNegocioException se o tipo faltar ou o período estiver errado
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    String exportarCsv(TipoDeRelatorio tipo, LocalDate inicio, LocalDate fim) throws RemoteException;
}

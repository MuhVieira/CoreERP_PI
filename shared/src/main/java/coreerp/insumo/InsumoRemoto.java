package coreerp.insumo;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato do estoque de insumos pela rede (M03): os saldos com o consumo previsto, o histórico e as
 * movimentações manuais. A baixa pela ficha técnica não passa por aqui: ela acontece quando o
 * pedido entra em produção (RN03).
 */
public interface InsumoRemoto extends Remote {

    /**
     * Lista os insumos em ordem alfabética, com o consumo previsto pelos pedidos dos próximos 7 dias.
     *
     * @return os insumos do banco
     * @throws RemoteException se a rede falhar
     */
    List<InsumoDTO> listarInsumos() throws RemoteException;

    /**
     * Lista as movimentações dos últimos dias, da mais recente para a mais antiga.
     *
     * @param dias quantos dias para trás (de 1 a 365)
     * @return as movimentações do período
     * @throws RemoteException se a rede falhar
     */
    List<MovimentacaoDTO> listarMovimentacoes(int dias) throws RemoteException;

    /**
     * Registra a entrada de uma compra: soma no estoque e guarda o fornecedor e o custo pago.
     *
     * @param idQuemFaz     o usuário logado
     * @param idInsumo      o insumo comprado
     * @param idFornecedor  de quem foi comprado
     * @param quantidade    a quantidade, na unidade do insumo
     * @param custoUnitario o custo pago por unidade
     * @return o insumo com o saldo novo
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException}
     *                         diz o que corrigir
     */
    InsumoDTO registrarEntrada(long idQuemFaz, int idInsumo, int idFornecedor, BigDecimal quantidade,
                               BigDecimal custoUnitario) throws RemoteException;

    /**
     * Registra um ajuste ou uma perda, sempre com o motivo (RF18).
     *
     * @param idQuemFaz  o usuário logado
     * @param idInsumo   o insumo
     * @param tipo       para mais, para menos ou perda
     * @param quantidade a quantidade, na unidade do insumo
     * @param motivo     por que o estoque mudou
     * @return o insumo com o saldo novo
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException}
     *                         diz o que corrigir
     */
    InsumoDTO registrarAjuste(long idQuemFaz, int idInsumo, TipoDeAjuste tipo, BigDecimal quantidade, String motivo)
            throws RemoteException;
}

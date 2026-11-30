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

    /**
     * Cadastra um insumo com o saldo zerado; a primeira quantidade entra pela entrada de compra.
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin (o estoque
     *                  mínimo é definido pelo comerciante, RN13)
     * @param novo      o cadastro do insumo
     * @return o insumo gravado
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se faltar o nome ou a unidade, se o custo ou o mínimo
     *                         forem negativos ou se já existir um insumo com o mesmo nome
     */
    InsumoDTO cadastrarInsumo(long idQuemFaz, NovoInsumoDTO novo) throws RemoteException;

    /**
     * Altera o cadastro de um insumo: nome, unidade, estoque mínimo, custo e validade. O saldo não
     * muda aqui (RN12).
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param idInsumo  o insumo
     * @param dados     o cadastro novo
     * @return o insumo como ficou
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa
     *                         nos mesmos casos do cadastro ou se o insumo não existir
     */
    InsumoDTO atualizarInsumo(long idQuemFaz, int idInsumo, NovoInsumoDTO dados) throws RemoteException;

    /**
     * Exclui o insumo que não está em nenhuma ficha técnica e nunca teve movimentação no estoque
     * (cadastro feito por engano). O insumo com histórico fica, porque as movimentações apontam para ele.
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param idInsumo  o insumo
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se o insumo não existir, se ele estiver numa ficha técnica
     *                         ou se tiver movimentações
     */
    void excluirInsumo(long idQuemFaz, int idInsumo) throws RemoteException;
}

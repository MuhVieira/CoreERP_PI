package coreerp.produto;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos produtos (M03) para as estações, implementado no servidor.
 *
 * <p>A tela de novo pedido escolhe os itens por aqui e a tela de produtos mostra o catálogo com o
 * custo pela ficha técnica, cadastra e altera produtos com a ficha e exclui o produto que nunca foi
 * vendido (só Administrativo e Super Admin). O preço que vale no pedido é o que o servidor lê no registro, não o que a estação
 * mostrou; mudar o preço depois não muda os pedidos já registrados (RN14).</p>
 */
public interface ProdutoRemoto extends Remote {

    /**
     * Lista os produtos cadastrados, em ordem alfabética.
     *
     * @return os produtos, ou uma lista vazia
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<ProdutoDTO> listarProdutos() throws RemoteException;

    /**
     * A ficha técnica de um produto, do insumo que mais pesa no custo para o que menos pesa.
     *
     * @param idProduto o produto
     * @return os insumos da ficha
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException}
     *                         avisa se o produto não existir
     */
    List<ItemDaFichaDTO> fichaTecnica(int idProduto) throws RemoteException;

    /**
     * Cadastra um produto com a ficha técnica (M03, RF02).
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param novo      o nome, o preço e os insumos da ficha
     * @return o produto gravado, com o custo pela ficha
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se o nome faltar ou já existir, se o preço não for
     *                         maior que zero, ou se um insumo da ficha não existir, se repetir ou
     *                         tiver quantidade zero
     */
    ProdutoDTO cadastrarProduto(long idQuemFaz, NovoProdutoDTO novo) throws RemoteException;

    /**
     * Altera o nome, o preço e a ficha técnica de um produto. A ficha nova substitui a anterior; os
     * pedidos já registrados mantêm o preço da época (RN14).
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param idProduto o produto
     * @param dados     o nome, o preço e os insumos da ficha
     * @return o produto como ficou gravado
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa
     *                         nos mesmos casos do cadastro ou se o produto não existir
     */
    ProdutoDTO atualizarProduto(long idQuemFaz, int idProduto, NovoProdutoDTO dados) throws RemoteException;

    /**
     * Exclui o produto que ainda não aparece em nenhum pedido (cadastro feito por engano), junto com a
     * ficha técnica. O produto que já foi vendido fica, porque os pedidos guardam o item vendido.
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param idProduto o produto
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se o produto não existir ou se ele aparecer em pedidos
     */
    void excluirProduto(long idQuemFaz, int idProduto) throws RemoteException;

    /**
     * Lista o cardápio de adicionais (RN07), que o novo pedido oferece em cada item.
     *
     * @return os adicionais em ordem alfabética do insumo
     * @throws RemoteException se a comunicação com o servidor falhar
     */
    List<AdicionalDTO> listarAdicionais() throws RemoteException;

    /**
     * Inclui um insumo no cardápio de adicionais ou altera a porção e o preço dele, se já estiver lá.
     * Só Administrativo e Super Admin (RN01); a mudança vai para o log de auditoria.
     *
     * @param idQuemFaz  o usuário logado
     * @param idInsumo   o insumo acrescentado
     * @param quantidade a porção por unidade do produto, maior que zero, com até 3 casas
     * @param preco      o preço por unidade do produto, zero ou mais, com até 2 casas
     * @return o adicional gravado
     * @throws RemoteException se a comunicação com o servidor falhar
     */
    AdicionalDTO salvarAdicional(long idQuemFaz, int idInsumo, BigDecimal quantidade, BigDecimal preco)
            throws RemoteException;

    /**
     * Tira um adicional do cardápio. Os pedidos já feitos guardam o preço que foi cobrado.
     * Só Administrativo e Super Admin (RN01); a exclusão vai para o log de auditoria.
     *
     * @param idQuemFaz   o usuário logado
     * @param idAdicional o adicional
     * @throws RemoteException se a comunicação com o servidor falhar
     */
    void excluirAdicional(long idQuemFaz, int idAdicional) throws RemoteException;
}

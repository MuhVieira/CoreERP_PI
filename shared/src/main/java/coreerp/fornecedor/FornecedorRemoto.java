package coreerp.fornecedor;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos fornecedores pela rede: a lista com as compras de cada um, o cadastro, a alteração e a
 * exclusão. Cadastrar, alterar e excluir são só da gestão; a alteração e a exclusão vão para o log de
 * auditoria (RF18).
 */
public interface FornecedorRemoto extends Remote {

    /**
     * Lista os fornecedores em ordem alfabética, com o que foi comprado de cada um.
     *
     * @return os fornecedores do banco
     * @throws RemoteException se a rede falhar
     */
    List<FornecedorDTO> listarFornecedores() throws RemoteException;

    /**
     * Cadastra um fornecedor. Só o Administrativo e o Super Admin podem.
     *
     * @param idQuemFaz o usuário logado
     * @param novo      os dados digitados
     * @return o fornecedor gravado
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException}
     *                         diz o que corrigir (CPF/CNPJ inválido ou repetido, telefone...)
     */
    FornecedorDTO cadastrarFornecedor(long idQuemFaz, NovoFornecedorDTO novo) throws RemoteException;

    /**
     * Altera o nome, o documento, o e-mail e os telefones de um fornecedor. Os telefones que saírem da
     * lista são apagados. Só o Administrativo e o Super Admin podem.
     *
     * @param idQuemFaz    o usuário logado
     * @param idFornecedor o fornecedor
     * @param dados        o cadastro novo
     * @return o fornecedor como ficou, com as compras
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se o fornecedor não existir, ou se o nome, o documento,
     *                         o e-mail ou um telefone não forem válidos ou o documento já for de outro
     *                         fornecedor
     */
    FornecedorDTO alterarFornecedor(long idQuemFaz, int idFornecedor, NovoFornecedorDTO dados) throws RemoteException;

    /**
     * Exclui o fornecedor que ainda não tem compra registrada no estoque (cadastro feito por engano). O
     * fornecedor com compras fica, porque o histórico do estoque aponta para ele.
     *
     * @param idQuemFaz    o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param idFornecedor o fornecedor
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se o fornecedor não existir ou se ele tiver compras
     */
    void excluirFornecedor(long idQuemFaz, int idFornecedor) throws RemoteException;
}

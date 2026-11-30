package coreerp.fornecedor;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos fornecedores pela rede: a lista com as compras de cada um e o cadastro.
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
}

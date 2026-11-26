package coreerp.cliente.dao;

import coreerp.cliente.model.Cliente;

import java.util.List;

/**
 * Operações para guardar e buscar os clientes, junto com os endereços e os telefones.
 *
 * O {@link coreerp.cliente.service.ClienteService} confere as regras antes de chamar
 * estes métodos; aqui os dados já chegam no formato do banco.
 */
public interface ClienteDAO {

    /**
     * Grava um cliente novo e define o identificador dele.
     *
     * @param cliente o cliente a gravar
     */
    void salvar(Cliente cliente);

    /**
     * Grava as alterações de um cliente já cadastrado, inclusive os endereços e os
     * telefones adicionados ou removidos.
     *
     * @param cliente o cliente com os dados novos
     * @throws IllegalArgumentException se o cliente não estiver cadastrado
     */
    void atualizar(Cliente cliente);

    /**
     * Exclui um cliente, com os endereços e os telefones dele.
     * Não faz nada se o cliente não existir.
     *
     * @param idCliente o identificador do cliente
     */
    void deletar(int idCliente);

    /**
     * Busca um cliente pelo identificador.
     *
     * @param idCliente o identificador do cliente
     * @return o cliente, ou {@code null} se não existir
     */
    Cliente buscarPorId(int idCliente);

    /**
     * Busca um cliente pelo CPF ou CNPJ.
     *
     * @param cpfCnpj o documento, só com os dígitos
     * @return o cliente, ou {@code null} se não existir
     */
    Cliente buscarPorDocumento(String cpfCnpj);

    /**
     * Lista todos os clientes cadastrados.
     *
     * @return os clientes, na ordem em que foram cadastrados
     */
    List<Cliente> listarTodos();
}

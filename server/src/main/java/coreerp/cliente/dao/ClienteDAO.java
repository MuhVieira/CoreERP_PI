package coreerp.cliente.dao;

import coreerp.cliente.model.Cliente;

import java.util.List;

/**
 * Operações de gravação e leitura dos clientes.
 *
 * Os endereços e os telefones fazem parte do cliente: são gravados, alterados e
 * apagados junto com ele, e já vêm carregados em toda leitura. O CPF ou CNPJ é
 * guardado só com os dígitos, então as buscas por documento recebem o número
 * sem pontuação.
 *
 * O {@link coreerp.cliente.service.ClienteService} confere as regras antes de
 * chamar estes métodos; aqui os dados já chegam no formato do banco.
 */
public interface ClienteDAO {

    /**
     * Grava um cliente novo, com os endereços e os telefones dele. Depois de
     * gravar, o cliente passa a ter o identificador gerado pelo banco.
     *
     * @param cliente o cliente a gravar, ainda sem identificador
     */
    void salvar(Cliente cliente);

    /**
     * Grava as alterações de um cliente já cadastrado, inclusive os endereços e
     * os telefones adicionados ou removidos.
     *
     * @param cliente o cliente com os dados novos
     * @throws IllegalArgumentException se o cliente não estiver cadastrado
     */
    void atualizar(Cliente cliente);

    /**
     * Apaga um cliente, junto com os endereços e os telefones dele. Se não
     * houver cliente com esse identificador, não faz nada.
     *
     * @param idCliente o identificador do cliente
     */
    void deletar(int idCliente);

    /**
     * Busca um cliente pelo identificador.
     *
     * @param idCliente o identificador do cliente
     * @return o cliente, com os endereços e os telefones, ou {@code null} se não existir
     */
    Cliente buscarPorId(int idCliente);

    /**
     * Busca um cliente pelo CPF ou CNPJ.
     *
     * @param cpfCnpj o documento, só com os dígitos
     * @return o cliente, com os endereços e os telefones, ou {@code null} se não existir
     */
    Cliente buscarPorDocumento(String cpfCnpj);

    /**
     * Lista todos os clientes, na ordem em que foram cadastrados.
     *
     * @return os clientes, ou uma lista vazia se não houver nenhum
     */
    List<Cliente> listarTodos();
}

package coreerp.cliente.dao;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link ClienteDAO} que guarda os clientes na memória, sem banco de dados.
 *
 * Serve para testar as regras de clientes sem depender do banco.
 * Os dados somem quando o programa fecha.
 */
public class ClienteEmMemoriaDAO implements ClienteDAO {

    private final Map<Integer, Cliente> clientes = new LinkedHashMap<>();
    private int proximoIdCliente = 1;
    private int proximoIdEndereco = 1;

    /**
     * Cria o DAO vazio.
     */
    public ClienteEmMemoriaDAO() {
    }

    @Override
    public void salvar(Cliente cliente) {
        cliente.setIdCliente(proximoIdCliente);
        clientes.put(proximoIdCliente, cliente);
        proximoIdCliente++;
        numerarEnderecosNovos(cliente);
    }

    @Override
    public void atualizar(Cliente cliente) {
        if (!clientes.containsKey(cliente.getIdCliente())) {
            throw new IllegalArgumentException("Cliente com ID " + cliente.getIdCliente() + " não foi encontrado.");
        }
        clientes.put(cliente.getIdCliente(), cliente);
        numerarEnderecosNovos(cliente);
    }

    @Override
    public void deletar(int idCliente) {
        clientes.remove(idCliente);
    }

    @Override
    public Cliente buscarPorId(int idCliente) {
        return clientes.get(idCliente);
    }

    @Override
    public Cliente buscarPorDocumento(String cpfCnpj) {
        for (Cliente cliente : clientes.values()) {
            if (cliente.getCpfCnpj().equals(cpfCnpj)) {
                return cliente;
            }
        }
        return null;
    }

    @Override
    public List<Cliente> listarTodos() {
        return new ArrayList<>(clientes.values());
    }

    /**
     * Dá um identificador aos endereços que ainda não têm, como o banco faria ao gravar.
     *
     * @param cliente o cliente cujos endereços serão numerados
     */
    private void numerarEnderecosNovos(Cliente cliente) {
        for (Endereco endereco : cliente.getEnderecos()) {
            if (endereco.getIdEndereco() == 0) {
                endereco.setIdEndereco(proximoIdEndereco++);
            }
        }
    }
}

package org.example.cliente.service;
import org.example.cliente.dao.ClienteDAO;
import org.example.cliente.model.Cliente;
import java.util.List;

public class ClienteService {

    private final ClienteDAO clienteDAO;

    public ClienteService(ClienteDAO clienteDAO) {
        this.clienteDAO = clienteDAO;
    }

    public void salvar(Cliente cliente) {
        if (cliente.getNome() == null || cliente.getNome().trim().isEmpty()) { //trim() deleta espaços em branco das pontas e isEmpty() verifica se sobrou alguma letra
            throw new IllegalArgumentException("O nome do cliente não pode estar vazio.");
        }
        if (cliente.getCpfCnpj() != null && !cliente.getCpfCnpj().trim().isEmpty()) {
            Cliente clienteExistente = clienteDAO.buscarPorDocumento(cliente.getCpfCnpj());
            if (clienteExistente != null) {
                throw new IllegalStateException("Já existe um cliente cadastrado com este CPF/CNPJ.");
            }
        }

        clienteDAO.salvar(cliente);
    }

    public void atualizar(Cliente cliente) {
        if (cliente.getIdCliente() <= 0) {
            throw new IllegalArgumentException("ID do cliente inválido para atualização.");
        }
        clienteDAO.atualizar(cliente);
    }

    public void deletar(int idCliente) {
        Cliente cliente = clienteDAO.buscarPorId(idCliente);
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente com ID " + idCliente + " não foi encontrado.");
        }
        clienteDAO.deletar(idCliente);
    }

    public Cliente buscarPorId(int idCliente) {
        return clienteDAO.buscarPorId(idCliente);
    }

    public Cliente buscarPorDocumento(String cpfCnpj) {
        return clienteDAO.buscarPorDocumento(cpfCnpj);
    }

    public List<Cliente> listarTodos() {
        return clienteDAO.listarTodos();
    }
}

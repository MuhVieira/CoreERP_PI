package coreerp.cliente.service;

import coreerp.cliente.dao.ClienteDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.TelefoneCliente;
import java.util.List;

public class ClienteService {

    private final ClienteDAO clienteDAO;

    public ClienteService(ClienteDAO clienteDAO) {
        this.clienteDAO = clienteDAO;
    }

    public void salvar(Cliente cliente) {
        validarClienteObrigatorio(cliente);
        validarNome(cliente);
        validarDocumentoDuplicado(cliente);
        vincularTelefones(cliente);

        clienteDAO.salvar(cliente);
    }

    public void atualizar(Cliente cliente) {
        validarClienteObrigatorio(cliente);
        if (cliente.getIdCliente() <= 0) {
            throw new IllegalArgumentException("ID do cliente inválido para atualização.");
        }
        validarNome(cliente);
        vincularTelefones(cliente);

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

    private void validarClienteObrigatorio(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("O cliente não pode ser nulo.");
        }
    }

    private void validarNome(Cliente cliente) {
        if (cliente.getNome() == null || cliente.getNome().trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do cliente não pode estar vazio.");
        }
    }

    private void validarDocumentoDuplicado(Cliente cliente) {
        if (cliente.getCpfCnpj() != null && !cliente.getCpfCnpj().trim().isEmpty()) {
            Cliente clienteExistente = clienteDAO.buscarPorDocumento(cliente.getCpfCnpj());
            if (clienteExistente != null) {
                throw new IllegalStateException("Já existe um cliente cadastrado com este CPF/CNPJ.");
            }
        }
    }

    private void vincularTelefones(Cliente cliente) {
        List<TelefoneCliente> telefones = cliente.getTelefones();
        if (telefones != null) {
            for (TelefoneCliente telefone : telefones) {
                if (telefone != null) {
                    telefone.setCliente(cliente);
                }
            }
        }
    }
}
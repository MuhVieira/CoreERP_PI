package org.example.client.model.dao;
import org.example.client.model.Cliente;
import java.util.List;

public interface ClienteDAO {
    void salvar(Cliente cliente);
    void atualizar(Cliente cliente);
    void deletar(int idCliente);
    Cliente buscarPorId(int idCliente);
    Cliente buscarPorDocumento(String cpfCnpj);
    List<Cliente> listartodos();
}

package org.example.client.model.dao;
import org.example.client.model.Cliente;
import java.util.ArrayList;
import java.util.List;

public class ClienteEmMemoriaDAO implements ClienteDAO {

    private List<Cliente> clientes = new ArrayList<>(); //clientes é a lista

    public void salvar(Cliente cliente) { //as classes precisam ter os mesmos nomes do ClienteDAO
        this.clientes.add(cliente);
    }

    public void atualizar(Cliente cliente){
        for (int i = 0; i < clientes.size(); i++) {
            if (clientes.get(i).getIdCliente() == cliente.getIdCliente()) {
                clientes.set(i, cliente);
                return;
            }
        }
    }

    public void deletar(Cliente cliente) {
        for (int i = 0; i < clientes.size(); i++) {
            if (clientes.get(i).getIdCliente() == cliente.getIdCliente()) {
                clientes.remove(cliente);
                return;
            }
        }
    }

    public Cliente buscarPorId(int idCliente) {
        for (int i = 0; i < clientes.size(); i++) {
            if (clientes.get(i).getIdCliente() == idCliente) {
                return clientes.get(i);
            }
        }
        return null;
    }

    public List<Cliente> listarTodos() { //list também é um tipo de dado que pode ser usado como int, String, boolean etc
        return clientes;
    }

}

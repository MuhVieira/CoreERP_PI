package org.example.dao;
import org.example.model.Cliente;
import java.util.ArrayList;
import java.util.List;

public class ClienteEmMemoriaDAO implements ClienteDAO {

    private List<Cliente> clientes = new ArrayList<>();

    public void salvar(Cliente cliente) { //as classes precisam ter os mesmos nomes do ClienteDAO
        this.clientes.add(cliente);
    }

    public void atualizar(Cliente cliente){
        this.clientes = new Cliente(clientes);
    }

    public List<Cliente> listarTodos() { //list também é um tipo de dado que pode ser usado como int, String, boolean etc
        return clientes;
    }

}

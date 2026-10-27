package org.example.client.model;
import java.time.LocalDate;
import java.util.List;

public class Cliente {
    private int idCliente;
    private String nome;
    private String cpfCnpj;
    private LocalDate dataNascimento;
    private List<String> telefones;

    public Cliente(int idCliente, String nome, String cpfCnpj, LocalDate dataNascimento, List<String> telefones) {
        this.idCliente = idCliente;
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.dataNascimento = dataNascimento;
        this.telefones = telefones;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpfCnpj() {
        return cpfCnpj;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public List<String> getTelefones() {
        return telefones;
    }

    public void setTelefones() {
        this.telefones = telefones;
    }

    @Override
    public String toString() {
        return "Cliente {" + "idCliente=" + idCliente + ", nome=" + nome + '\'' + ", cpfCnpj=" + cpfCnpj + '\'' + ", dataNascimento=" + dataNascimento + ", telefones=" + telefones + '}';
    }
}

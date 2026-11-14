package org.example.cliente.model;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "Cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cliente") //usamos o "name =" apenas nas colunas que têm um nome diferente das colunas do banco de dados. Se o nome for igual, não precisa do "name ="
    private int idCliente;

    @Column(nullable = false, length = 255)
    private String nome;

    @Column(name = "cpf_cnpj", unique = true, length = 20)
    private String cpfCnpj;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @ManyToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "fk_id_endereco")
    private Endereco endereco;

    @ElementCollection
    @CollectionTable(name = "Telefone", joinColumns = @JoinColumn(name = "fk_id_cliente"))
    @Column(name = "telefone")
    private List<String> telefones;

    public Cliente() {
    }

    public Cliente(int idCliente, String nome, String cpfCnpj, LocalDate dataNascimento, Endereco endereco, List<String> telefones) {
        this.idCliente = idCliente;
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.dataNascimento = dataNascimento;
        this.endereco = endereco;
        this.telefones = telefones;
    }

    public int getIdCliente() { //getters somente retornam as informações existentes no momento
        return idCliente;
    }

    public void setIdCliente(int idCliente) { //setters precisam ter os parâmetros definidos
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

    public void setCpfCnpj(String cpfCnpj) {
        this.cpfCnpj = cpfCnpj;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public Endereco getEndereco() {
        return endereco;
    }

    public void setEndereco(Endereco endereco) {
        this.endereco = endereco;
    }

    public List<String> getTelefones() {
        return telefones;
    }

    public void setTelefones(List<String> telefones) {
        this.telefones = telefones;
    }

    @Override
    public String toString() {
        return "Cliente {" + "idCliente=" + idCliente + ", nome='" + nome + '\'' + ", cpfCnpj='" + cpfCnpj + '\'' + ", dataNascimento=" + dataNascimento + ", endereco=" + endereco + ", telefones=" + telefones + '}';
    }
}
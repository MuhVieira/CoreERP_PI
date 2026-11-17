package org.example.cliente.model;
import jakarta.persistence.*;

@Entity
@Table(name = "Endereco")
public class Endereco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_endereco")
    private int idEndereco;

    @Column(nullable = false)
    private int cep;

    @Column(length = 255)
    private String bairro;

    @Column(nullable = false, length = 255)
    private String rua;

    @Column(nullable = false, unique = true)
    private int numero;

    @Column(length = 255)
    private String complemento;

    public Endereco() {
    }

    public Endereco(int idEndereco, int cep, String bairro, String rua, int numero, String complemento) {
        this.idEndereco = idEndereco;
        this.cep = cep;
        this.bairro = bairro;
        this.rua = rua;
        this.numero = numero;
        this.complemento = complemento;
    }

    public int getIdEndereco() {
        return idEndereco;
    }

    public void setIdEndereco(int idEndereco) {
        this.idEndereco = idEndereco;
    }

    public int getCep() {
        return cep;
    }

    public void setCep(int cep) {
        this.cep = cep;
    }

    public String getBairro() {
        return bairro;
    }

    public void setBairro(String bairro) {
        this.bairro = bairro;
    }

    public String getRua() {
        return rua;
    }

    public void setRua(String rua) {
        this.rua = rua;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getComplemento() {
        return complemento;
    }

    public void setComplemento(String complemento) {
        this.complemento = complemento;
    }

    @Override
    public String toString() {
        return "Endereco{" + "idEndereco=" + idEndereco + ", cep=" + cep + ", bairro=" + bairro + '\'' + ", rua=" + rua + '\'' + ", numero=" + numero + ", complemento" + '\'' + '}';
    }
}

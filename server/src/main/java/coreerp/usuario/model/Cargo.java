package coreerp.usuario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Um cargo da loja, como Atendente ou Confeiteira Chefe (tabela {@code cargo}).
 *
 * <p>Igual ao {@link Setor}: o M01 só lê os cargos, porque o banco exige um cargo para cada
 * funcionário ({@code funcionario.id_cargo} é NOT NULL). Cadastrar cargos e salários é do RH
 * (RF20, UC69), fora do MVP.</p>
 */
@Entity
@Table(name = "cargo")
public class Cargo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cargo")
    private int idCargo;

    @Column(name = "nome_cargo", nullable = false, length = 80, unique = true)
    private String nome;

    @Column(name = "salario_base", nullable = false, precision = 12, scale = 2)
    private BigDecimal salarioBase;

    /**
     * Construtor vazio, exigido pelo Hibernate para montar o objeto a partir do banco.
     */
    public Cargo() {
    }

    /**
     * Cria um cargo ainda sem identificador (ele é gerado pelo banco).
     *
     * @param nome        o nome do cargo, ex.: "Atendente"
     * @param salarioBase o salário base do cargo, que o banco não deixa ser negativo
     */
    public Cargo(String nome, BigDecimal salarioBase) {
        this.nome = nome;
        this.salarioBase = salarioBase;
    }

    /**
     * Devolve o identificador do cargo no banco.
     *
     * @return o {@code id_cargo}, ou 0 se ainda não foi gravado
     */
    public int getIdCargo() {
        return idCargo;
    }

    /**
     * Troca o identificador. Só os DAOs usam, quando gravam o cargo.
     *
     * @param idCargo o identificador gerado
     */
    public void setIdCargo(int idCargo) {
        this.idCargo = idCargo;
    }

    /**
     * Devolve o nome do cargo.
     *
     * @return o nome, ex.: "Gerente Administrativo"
     */
    public String getNome() {
        return nome;
    }

    /**
     * Devolve o salário base do cargo.
     *
     * @return o salário base, com 2 casas
     */
    public BigDecimal getSalarioBase() {
        return salarioBase;
    }
}

package coreerp.usuario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Um setor da loja, como Produção ou Atendimento (tabela {@code setor}).
 *
 * <p>No M01 o setor só aparece porque o banco exige um setor para cada funcionário
 * ({@code funcionario.id_setor} é NOT NULL). O cadastro de setores em si é do RH
 * (RF20, UC69), que ficou fora do MVP; por enquanto os setores vêm do {@code 03_dados.sql}.</p>
 */
@Entity
@Table(name = "setor")
public class Setor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_setor")
    private int idSetor;

    @Column(name = "nome_setor", nullable = false, length = 80, unique = true)
    private String nome;

    /**
     * Construtor vazio, exigido pelo Hibernate para montar o objeto a partir do banco.
     */
    public Setor() {
    }

    /**
     * Cria um setor ainda sem identificador (ele é gerado pelo banco).
     *
     * @param nome o nome do setor, ex.: "Produção"
     */
    public Setor(String nome) {
        this.nome = nome;
    }

    /**
     * Devolve o identificador do setor no banco.
     *
     * @return o {@code id_setor}, ou 0 se ainda não foi gravado
     */
    public int getIdSetor() {
        return idSetor;
    }

    /**
     * Troca o identificador. Só os DAOs usam, quando gravam o setor.
     *
     * @param idSetor o identificador gerado
     */
    public void setIdSetor(int idSetor) {
        this.idSetor = idSetor;
    }

    /**
     * Devolve o nome do setor.
     *
     * @return o nome, ex.: "Atendimento"
     */
    public String getNome() {
        return nome;
    }
}

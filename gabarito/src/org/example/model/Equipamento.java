package org.example.model;

import org.example.exception.RegraDeNegocioException;

import java.math.BigDecimal;
import java.time.LocalDate;

/*
 * CAMADA MODEL — representa UMA COISA do mundo real (aqui, um equipamento da fábrica).
 *
 * Responsabilidades do model:
 *   - Guardar os dados (atributos privados).
 *   - Proteger as próprias regras: um objeto nunca deve ficar num estado inválido
 *     (ex.: horas de uso negativas). Isso é ENCAPSULAMENTO.
 *
 * O que o model NÃO faz:
 *   - Não sabe que existe uma lista, um banco de dados ou um DAO.
 *   - Não imprime nada na tela (nada de System.out aqui).
 */
public class Equipamento {

    // ---------------------------------------------------------------------
    // ATRIBUTOS
    // Todos "private": só a própria classe mexe neles diretamente.
    // Quem estiver de fora precisa passar pelos métodos públicos.
    // ---------------------------------------------------------------------

    // Identificador único. Quem gera é o DAO (veja EquipamentoEmMemoriaDAO),
    // por isso ele NÃO entra no construtor. Começa em 0 = "ainda não salvo".
    private int id;

    // Código de patrimônio, legível para pessoas (ex.: "PAT-0001").
    // "final": definido no construtor e nunca mais muda — por isso não tem setter.
    private final String patrimonio;

    private String nome;

    // Dinheiro em BigDecimal, nunca double (double tem erro de arredondamento:
    // 0.1 + 0.2 = 0.30000000000000004).
    private BigDecimal valorAquisicao;

    // LocalDate guarda só a data (dia/mês/ano), sem hora.
    private LocalDate dataAquisicao;

    // Começa sempre DISPONIVEL. Só muda pelos métodos de regra mais abaixo.
    private StatusEquipamento status;

    // Total de horas trabalhadas desde a última manutenção.
    // NÃO tem setter: só aumenta via registrarUso() e zera via concluirManutencao().
    private double horasDeUso;

    // A cada quantas horas de uso o equipamento precisa de manutenção.
    private double intervaloManutencaoHoras;

    // ---------------------------------------------------------------------
    // CONSTRUTOR
    // Recebe só o que é OBRIGATÓRIO para o objeto existir.
    // O que tem valor inicial fixo (status, horasDeUso, id) é definido aqui dentro.
    // ---------------------------------------------------------------------
    public Equipamento(String patrimonio, String nome, BigDecimal valorAquisicao,
                       LocalDate dataAquisicao, double intervaloManutencaoHoras) {
        this.patrimonio = patrimonio;
        this.nome = nome;
        this.valorAquisicao = valorAquisicao;
        this.dataAquisicao = dataAquisicao;
        this.intervaloManutencaoHoras = intervaloManutencaoHoras;
        this.status = StatusEquipamento.DISPONIVEL;
        this.horasDeUso = 0;
    }

    // ---------------------------------------------------------------------
    // MÉTODOS DE REGRA DE NEGÓCIO
    // Em vez de um setStatus() ou setHorasDeUso() que aceitam qualquer valor,
    // temos métodos que representam o que ACONTECE de verdade com o equipamento.
    // Cada um verifica se a ação é permitida antes de mudar o estado.
    //
    // 👉 No seu módulo: pense em "chegou mercadoria" e "consumiu na produção".
    // ---------------------------------------------------------------------

    /** Soma horas trabalhadas. Só aceita valores positivos. */
    public void registrarUso(double horas) {
        if (horas <= 0) {
            throw new RegraDeNegocioException("As horas de uso devem ser maiores que zero.");
        }
        if (status == StatusEquipamento.EM_MANUTENCAO || status == StatusEquipamento.DESATIVADO) {
            throw new RegraDeNegocioException(
                    "Não é possível registrar uso: equipamento está " + status.getDescricao() + ".");
        }
        this.horasDeUso += horas;
    }

    public void enviarParaManutencao() {
        if (status == StatusEquipamento.DESATIVADO) {
            throw new RegraDeNegocioException("Equipamento desativado não pode ir para manutenção.");
        }
        if (status == StatusEquipamento.EM_MANUTENCAO) {
            throw new RegraDeNegocioException("Equipamento já está em manutenção.");
        }
        this.status = StatusEquipamento.EM_MANUTENCAO;
    }

    public void concluirManutencao() {
        if (status != StatusEquipamento.EM_MANUTENCAO) {
            throw new RegraDeNegocioException("Equipamento não está em manutenção.");
        }
        this.status = StatusEquipamento.DISPONIVEL;
        this.horasDeUso = 0; // manutenção feita: o contador recomeça
    }

    public void desativar() {
        if (status == StatusEquipamento.DESATIVADO) {
            throw new RegraDeNegocioException("Equipamento já está desativado.");
        }
        this.status = StatusEquipamento.DESATIVADO;
    }

    /*
     * MÉTODO CALCULADO: não existe um atributo "precisaDeManutencao".
     * A resposta é calculada na hora a partir de outros atributos, então
     * nunca fica desatualizada.
     *
     * 👉 No seu módulo: "o insumo está abaixo do estoque mínimo?" é o mesmo tipo de pergunta.
     */
    public boolean precisaDeManutencao() {
        return status != StatusEquipamento.DESATIVADO && horasDeUso >= intervaloManutencaoHoras;
    }

    // ---------------------------------------------------------------------
    // GETTERS E SETTERS
    // Getter: permite LER o atributo.
    // Setter: permite ALTERAR o atributo — só existe quando faz sentido mudar
    //         o valor livremente, sem regra nenhuma.
    // ---------------------------------------------------------------------

    public int getId() {
        return id;
    }

    // Público porque o DAO (outro pacote) precisa atribuir o id ao salvar.
    // Ninguém além do DAO deveria chamar este método.
    public void setId(int id) {
        this.id = id;
    }

    public String getPatrimonio() {
        return patrimonio;
    }
    // Sem setPatrimonio(): o atributo é final.

    public String getNome() {
        return nome;
    }

    // Repare: o setter RECEBE um parâmetro e o atribui ao atributo.
    // "this.nome" é o atributo; "nome" sozinho é o parâmetro.
    public void setNome(String nome) {
        this.nome = nome;
    }

    public BigDecimal getValorAquisicao() {
        return valorAquisicao;
    }

    public void setValorAquisicao(BigDecimal valorAquisicao) {
        this.valorAquisicao = valorAquisicao;
    }

    public LocalDate getDataAquisicao() {
        return dataAquisicao;
    }

    public void setDataAquisicao(LocalDate dataAquisicao) {
        this.dataAquisicao = dataAquisicao;
    }

    public StatusEquipamento getStatus() {
        return status;
    }
    // Sem setStatus(): o status só muda pelos métodos de regra.

    public double getHorasDeUso() {
        return horasDeUso;
    }
    // Sem setHorasDeUso(): só muda por registrarUso() e concluirManutencao().

    public double getIntervaloManutencaoHoras() {
        return intervaloManutencaoHoras;
    }

    public void setIntervaloManutencaoHoras(double intervaloManutencaoHoras) {
        this.intervaloManutencaoHoras = intervaloManutencaoHoras;
    }

    // ---------------------------------------------------------------------
    // toString(): define como o objeto aparece quando é impresso.
    // Sem ele, System.out.println(equipamento) mostraria algo como
    // "org.example.model.Equipamento@1b6d3586".
    // ---------------------------------------------------------------------
    @Override
    public String toString() {
        return "Equipamento{" +
                "id=" + id +
                ", patrimonio='" + patrimonio + '\'' +
                ", nome='" + nome + '\'' +
                ", valorAquisicao=" + valorAquisicao +
                ", dataAquisicao=" + dataAquisicao +
                ", status=" + status.getDescricao() +
                ", horasDeUso=" + horasDeUso +
                '}';
    }
}

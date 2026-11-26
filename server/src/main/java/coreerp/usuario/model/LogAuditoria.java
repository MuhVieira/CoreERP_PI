package coreerp.usuario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Uma linha do log de auditoria (tabela {@code log_auditoria}, RF18).
 *
 * <p>No diagrama de casos de uso do M01, o UC03 "Gerenciar usuários" inclui o UC05 "Registrar
 * ação crítica no log de auditoria". Então cadastrar um usuário, trocar o papel ou redefinir a
 * senha grava uma destas linhas, com quem fez, o que fez, a tabela e a hora.</p>
 *
 * <p>Pela RN01, nenhum papel exclui registro de auditoria: esta classe não tem setters, e nenhum
 * DAO tem método para apagar.</p>
 */
@Entity
@Table(name = "log_auditoria")
public class LogAuditoria {

    /** Tamanho da coluna {@code acao_realizada} no banco. */
    public static final int TAMANHO_MAXIMO_ACAO = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_log")
    private int idLog;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_funcionario", nullable = false)
    private Funcionario funcionario;

    @Column(name = "acao_realizada", nullable = false, length = TAMANHO_MAXIMO_ACAO)
    private String acaoRealizada;

    @Column(name = "tabela_afetada", nullable = false, length = 60)
    private String tabelaAfetada;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    /**
     * Construtor vazio, exigido pelo Hibernate para montar o objeto a partir do banco.
     */
    public LogAuditoria() {
    }

    /**
     * Cria o registro de uma ação. Se o texto passar do tamanho da coluna, ele é cortado,
     * para a ação principal não falhar só por causa do log.
     *
     * @param funcionario   quem fez a ação
     * @param acaoRealizada o que foi feito, em linguagem de loja
     * @param tabelaAfetada a tabela que mudou, ex.: {@code "funcionario"}
     * @param dataHora      quando a ação aconteceu
     */
    public LogAuditoria(Funcionario funcionario, String acaoRealizada, String tabelaAfetada,
                        LocalDateTime dataHora) {
        this.funcionario = funcionario;
        this.acaoRealizada = acaoRealizada.length() > TAMANHO_MAXIMO_ACAO
                ? acaoRealizada.substring(0, TAMANHO_MAXIMO_ACAO) : acaoRealizada;
        this.tabelaAfetada = tabelaAfetada;
        this.dataHora = dataHora;
    }

    /**
     * Devolve o identificador do registro.
     *
     * @return o {@code id_log}, ou 0 se ainda não foi gravado
     */
    public int getIdLog() {
        return idLog;
    }

    /**
     * Devolve quem fez a ação.
     *
     * @return o funcionário que estava logado
     */
    public Funcionario getFuncionario() {
        return funcionario;
    }

    /**
     * Devolve o que foi feito.
     *
     * @return a descrição da ação, ex.: "Cadastrou o usuário leonor com o papel Operacional"
     */
    public String getAcaoRealizada() {
        return acaoRealizada;
    }

    /**
     * Devolve a tabela que mudou.
     *
     * @return o nome da tabela, ex.: {@code "funcionario"}
     */
    public String getTabelaAfetada() {
        return tabelaAfetada;
    }

    /**
     * Devolve quando a ação aconteceu.
     *
     * @return a data e a hora da ação
     */
    public LocalDateTime getDataHora() {
        return dataHora;
    }
}

package coreerp.lgpd.remoto;

import coreerp.lgpd.ClienteAnonimizadoDTO;
import coreerp.lgpd.LgpdRemoto;
import coreerp.lgpd.dao.ClientesParaAnonimizar;
import coreerp.lgpd.service.AnonimizacaoService;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.service.ConferenciaDePapel;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * A anonimização de clientes pela rede (implementa o {@link LgpdRemoto} do {@code shared}).
 *
 * <p>Só o Administrativo e o Super Admin anonimizam. A troca dos dados e o registro na auditoria
 * acontecem na mesma transação: ou os dois ficam gravados, ou nenhum (RNF03).</p>
 */
public class LgpdRemotoImpl implements LgpdRemoto {

    private static final String TABELA = "cliente";

    private final EntityManagerFactory fabrica;
    private final ConferenciaDePapel papeis;
    private final Clock relogio;

    /**
     * Cria a implementação.
     *
     * @param fabrica de onde vêm as transações
     * @param papeis  a conferência de quem pode anonimizar
     * @param relogio de onde vem a hora gravada na auditoria
     */
    public LgpdRemotoImpl(EntityManagerFactory fabrica, ConferenciaDePapel papeis, Clock relogio) {
        this.fabrica = fabrica;
        this.papeis = papeis;
        this.relogio = relogio;
    }

    @Override
    public ClienteAnonimizadoDTO anonimizarCliente(long idQuemFaz, int idCliente) {
        Funcionario quem = papeis.gestao(idQuemFaz, "anonimizar clientes");
        EntityManager em = fabrica.createEntityManager();
        try {
            em.getTransaction().begin();
            AnonimizacaoService anonimizacao = new AnonimizacaoService(new ClientesParaAnonimizar(em),
                    (idFuncionario, acao) -> em.persist(new LogAuditoria(em.find(Funcionario.class, idFuncionario),
                            acao, TABELA, LocalDateTime.now(relogio))));
            ClienteAnonimizadoDTO resultado = anonimizacao.anonimizar(idCliente, quem.getIdFuncionario());
            em.getTransaction().commit();
            return resultado;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}

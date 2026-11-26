package coreerp.servidor;

import coreerp.usuario.model.Funcionario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes contra o PostgreSQL de verdade. Só rodam com {@code -Dcoreerp.banco.testar=true}, porque
 * nem toda máquina do grupo tem o banco instalado. Usam a mesma configuração do servidor
 * ({@link ConfiguracaoBanco#lerDoAmbiente()}).
 */
@EnabledIfSystemProperty(named = "coreerp.banco.testar", matches = "true")
class PersistenciaPostgresTest {

    @Test
    void entidadesDoPersistenceXmlBatemComAsTabelasDoBanco() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            assertTrue(persistencia.descricaoDoBanco().startsWith("PostgreSQL"));
        }
    }

    @Test
    void leOsDadosDeTesteDoBanco() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            long insumos = persistencia.consultar(em ->
                    em.createQuery("select count(i) from Insumo i", Long.class).getSingleResult());
            long produtos = persistencia.consultar(em ->
                    em.createQuery("select count(p) from Produto p", Long.class).getSingleResult());

            assertTrue(insumos > 0, "a tabela insumo está vazia: rode o 03_dados.sql");
            assertTrue(produtos > 0, "a tabela produto está vazia: rode o 03_dados.sql");
        }
    }

    @Test
    void leOsFuncionariosMesmoComPapelAntigoNoBanco() {
        try (Persistencia persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente())) {
            List<Funcionario> funcionarios = persistencia.consultar(em ->
                    em.createQuery("select f from Funcionario f order by f.idFuncionario", Funcionario.class)
                            .getResultList());

            assertFalse(funcionarios.isEmpty(), "a tabela funcionario está vazia: rode o 03_dados.sql");
            assertTrue(funcionarios.stream().allMatch(f -> f.getSetor() != null && f.getCargo() != null));
        }
    }
}

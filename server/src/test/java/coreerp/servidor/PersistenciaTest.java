package coreerp.servidor;

import coreerp.insumo.model.Insumo;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenciaTest {

    private Persistencia persistencia;

    @BeforeEach
    void abrirBancoEmMemoria() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Insumo.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:persistencia_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        persistencia = new Persistencia(configuracao.buildSessionFactory());
    }

    @AfterEach
    void fecharBanco() {
        persistencia.close();
    }

    @Test
    void transacaoQueDaCertoFicaGravada() {
        persistencia.executarEmTransacao(em -> em.persist(insumo("Farinha de trigo")));

        long quantos = persistencia.consultar(em ->
                em.createQuery("select count(i) from Insumo i", Long.class).getSingleResult());

        assertEquals(1, quantos);
    }

    @Test
    void transacaoQueFalhaEDesfeitaEDevolveOMesmoErro() {
        IllegalStateException erroDoTrabalho = new IllegalStateException("falhou no meio");

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> persistencia.executarEmTransacao(em -> {
                    em.persist(insumo("Ovo"));
                    throw erroDoTrabalho;
                }));

        long quantos = persistencia.consultar(em ->
                em.createQuery("select count(i) from Insumo i", Long.class).getSingleResult());
        assertSame(erroDoTrabalho, erro);
        assertEquals(0, quantos);
    }

    @Test
    void descricaoDoBancoTrazONomeDoBanco() {
        assertTrue(persistencia.descricaoDoBanco().startsWith("H2"));
    }

    @Test
    void fecharDuasVezesNaoDaErro() {
        persistencia.close();
        persistencia.close();

        assertFalse(persistencia.fabrica().isOpen());
    }

    @Test
    void bancoForaDoArExplicaOMotivoSemMostrarASenha() {
        ConfiguracaoBanco semBanco = new ConfiguracaoBanco("jdbc:postgresql://localhost:1/nenhum", "ninguem", "segredo");

        IllegalStateException erro = assertThrows(IllegalStateException.class, () -> Persistencia.conectar(semBanco));

        assertTrue(erro.getMessage().contains("jdbc:postgresql://localhost:1/nenhum"));
        assertFalse(erro.getMessage().contains("segredo"));
    }

    private static Insumo insumo(String nome) {
        return new Insumo(nome, "g", BigDecimal.ZERO, new BigDecimal("0.01"));
    }
}

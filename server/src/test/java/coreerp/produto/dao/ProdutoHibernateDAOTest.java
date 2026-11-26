package coreerp.produto.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.insumo.model.Insumo;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.produto.service.ProdutoService;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link ProdutoHibernateDAO} com banco H2 em memória: cada teste
 * começa com um banco novo, criado pelas entidades.
 */
class ProdutoHibernateDAOTest {

    private SessionFactory sessionFactory;
    private ProdutoDAO dao;
    private Insumo farinha;
    private Insumo ovo;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Insumo.class);
        configuracao.addAnnotatedClass(Produto.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:produto_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        dao = new ProdutoHibernateDAO(sessionFactory);
        farinha = gravarInsumo("Farinha de trigo", "g", "0.0065");
        ovo = gravarInsumo("Ovo", "un", "0.80");
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private Insumo gravarInsumo(String nome, String unidade, String custoUnitario) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal(custoUnitario));
        EntityManager em = sessionFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(insumo);
            em.getTransaction().commit();
        } finally {
            em.close();
        }
        return insumo;
    }

    private Produto boloComFichaTecnica() {
        Produto bolo = new Produto(0, "Bolo simples", new BigDecimal("60.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("3")));
        return bolo;
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    @Test
    void salvarDefineIdEGravaAFichaTecnica() {
        Produto bolo = boloComFichaTecnica();

        dao.salvar(bolo);
        Produto lido = dao.buscarPorId(bolo.getIdProduto());

        assertTrue(bolo.getIdProduto() > 0);
        assertEquals("Bolo simples", lido.getNome());
        assertValor("60.00", lido.getPrecoUnitario());
        assertEquals(2, lido.getItensReceita().size());
        assertValor("4.35", lido.calcularCusto());
    }

    @Test
    void buscarPorIdInexistenteDevolveNull() {
        assertNull(dao.buscarPorId(99));
    }

    @Test
    void buscarPorNomeIgnoraMaiusculasEEspacos() {
        dao.salvar(boloComFichaTecnica());

        assertEquals("Bolo simples", dao.buscarPorNome("  BOLO simples ").getNome());
        assertNull(dao.buscarPorNome("Pudim"));
    }

    @Test
    void atualizarTrocaOPrecoEAFichaTecnica() {
        Produto bolo = boloComFichaTecnica();
        dao.salvar(bolo);

        Produto lido = dao.buscarPorId(bolo.getIdProduto());
        lido.setPrecoUnitario(new BigDecimal("65.00"));
        lido.removerItemReceita(lido.getItensReceita().get(1));
        dao.atualizar(lido);

        Produto relido = dao.buscarPorId(bolo.getIdProduto());
        assertValor("65.00", relido.getPrecoUnitario());
        assertEquals(1, relido.getItensReceita().size());
        assertEquals("Farinha de trigo", relido.getItensReceita().get(0).getInsumo().getNome());
    }

    @Test
    void atualizarProdutoInexistenteDaErro() {
        Produto inexistente = new Produto(42, "Pudim", new BigDecimal("30.00"));

        assertThrows(IllegalArgumentException.class, () -> dao.atualizar(inexistente));
    }

    @Test
    void deletarApagaOProdutoEAFichaTecnica() {
        Produto bolo = boloComFichaTecnica();
        dao.salvar(bolo);

        dao.deletar(bolo.getIdProduto());

        assertNull(dao.buscarPorId(bolo.getIdProduto()));
        EntityManager em = sessionFactory.createEntityManager();
        try {
            Number linhas = (Number) em.createNativeQuery("SELECT COUNT(*) FROM receita").getSingleResult();
            assertEquals(0, linhas.intValue());
        } finally {
            em.close();
        }
    }

    @Test
    void listarTodosNaOrdemDeCadastro() {
        dao.salvar(boloComFichaTecnica());
        dao.salvar(new Produto(0, "Torta de limão", new BigDecimal("80.00")));

        List<Produto> produtos = dao.listarTodos();

        assertEquals(2, produtos.size());
        assertEquals("Bolo simples", produtos.get(0).getNome());
        assertEquals("Torta de limão", produtos.get(1).getNome());
    }

    @Test
    void produtoServiceFuncionaComOBanco() {
        ProdutoService service = new ProdutoService(dao);
        service.salvar(boloComFichaTecnica());

        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Produto(0, "bolo SIMPLES", new BigDecimal("50.00"))));
        assertValor("4.35", service.calcularCusto(service.listarTodos().get(0).getIdProduto()));
    }
}

package coreerp.fornecedor.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.dao.FornecedorEmMemoriaDAO;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.fornecedor.model.TelefoneFornecedor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FornecedorServiceTest {

    private FornecedorService service;

    @BeforeEach
    void prepararDados() {
        service = new FornecedorService(new FornecedorEmMemoriaDAO());
    }

    private static Fornecedor atacadista() {
        Fornecedor fornecedor = new Fornecedor("  Atacadista Doce Ponto ", "12.345.678/0001-90", " vendas@doceponto.com.br ");
        fornecedor.adicionarTelefone(new TelefoneFornecedor("(11) 3344-1200"));
        return fornecedor;
    }

    @Test
    void salvarGuardaComIdESoOsDigitos() {
        Fornecedor fornecedor = atacadista();

        service.salvar(fornecedor);

        assertEquals(1, fornecedor.getIdFornecedor());
        assertEquals("Atacadista Doce Ponto", fornecedor.getNome());
        assertEquals("12345678000190", fornecedor.getCpfCnpj());
        assertEquals("vendas@doceponto.com.br", fornecedor.getEmail());
        assertEquals("1133441200", fornecedor.getTelefones().get(0).getTelefone());
        assertSame(fornecedor, fornecedor.getTelefones().get(0).getFornecedor());
    }

    @Test
    void aceitaCpfEEmailVazio() {
        Fornecedor feira = new Fornecedor("Feira / hortifruti local", "123.456.789-09", "  ");

        service.salvar(feira);

        assertEquals("12345678909", feira.getCpfCnpj());
        assertNull(feira.getEmail());
    }

    @Test
    void naoAceitaFornecedorNuloNemNomeVazio() {
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Fornecedor("   ", "12345678000190", null)));
    }

    @Test
    void naoAceitaNomeMaiorQueOBanco() {
        Fornecedor fornecedor = new Fornecedor("A".repeat(121), "12345678000190", null);

        assertThrows(RegraDeNegocioException.class, () -> service.salvar(fornecedor));
    }

    @Test
    void documentoPrecisaTer11Ou14Digitos() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Fornecedor("Laticínios Vale Verde", "1234567890", null)));
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Fornecedor("Laticínios Vale Verde", null, null)));
    }

    @Test
    void naoAceitaEmailInvalido() {
        Fornecedor fornecedor = new Fornecedor("Laticínios Vale Verde", "12345678000190", "valeverde.com");

        assertThrows(RegraDeNegocioException.class, () -> service.salvar(fornecedor));
    }

    @Test
    void naoAceitaTelefoneSemDddNemRepetido() {
        Fornecedor semDdd = new Fornecedor("Embalagens Festa Mais", "12345678000190", null);
        semDdd.adicionarTelefone(new TelefoneFornecedor("3021-7788"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(semDdd));

        Fornecedor repetido = new Fornecedor("Embalagens Festa Mais", "12345678000190", null);
        repetido.adicionarTelefone(new TelefoneFornecedor("(11) 99870-2231"));
        repetido.adicionarTelefone(new TelefoneFornecedor("11998702231"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(repetido));
    }

    @Test
    void naoAceitaDocumentoRepetidoMesmoComPontuacaoDiferente() {
        service.salvar(atacadista());

        Fornecedor outro = new Fornecedor("Outro atacadista", "12345678000190", null);
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.salvar(outro));
        assertEquals("Já existe um fornecedor cadastrado com este CPF/CNPJ.", erro.getMessage());
    }

    @Test
    void atualizarMantemOMesmoDocumentoENaoAceitaODeOutro() {
        Fornecedor atacadista = atacadista();
        service.salvar(atacadista);
        Fornecedor laticinios = new Fornecedor("Laticínios Vale Verde", "98765432000110", null);
        service.salvar(laticinios);

        atacadista.setNome("Atacadista Doce Ponto Ltda.");
        service.atualizar(atacadista);
        assertEquals("Atacadista Doce Ponto Ltda.", service.buscarPorId(1).getNome());

        laticinios.setCpfCnpj("12.345.678/0001-90");
        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(laticinios));
    }

    @Test
    void atualizarOuDeletarFornecedorInexistenteDaErro() {
        Fornecedor naoCadastrado = new Fornecedor("Fantasma", "12345678000190", null);
        naoCadastrado.setIdFornecedor(99);

        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(naoCadastrado));
        assertThrows(RegraDeNegocioException.class, () -> service.deletar(99));
    }

    @Test
    void buscarPorDocumentoAceitaPontuacaoEDeletarTira() {
        service.salvar(atacadista());

        assertNotNull(service.buscarPorDocumento("12.345.678/0001-90"));
        assertNull(service.buscarPorDocumento(""));

        service.deletar(1);
        assertTrue(service.listarTodos().isEmpty());
    }

    @Test
    void telefonesNaoMudamPorFora() {
        Fornecedor fornecedor = atacadista();

        assertThrows(UnsupportedOperationException.class,
                () -> fornecedor.getTelefones().add(new TelefoneFornecedor("1133441200")));
    }
}

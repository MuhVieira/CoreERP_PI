package coreerp.cliente.service;

import coreerp.cliente.dao.ClienteEmMemoriaDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.comum.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClienteServiceTest {

    private ClienteService service;

    @BeforeEach
    void prepararDados() {
        service = new ClienteService(new ClienteEmMemoriaDAO());
    }

    private static Endereco centro() {
        return new Endereco("13330-010", " Rua Pedro Gonçalves ", "120", "  ", "Centro", "Indaiatuba", " sp ");
    }

    private static Cliente ana() {
        Cliente cliente = new Cliente("  Ana Paula Ribeiro ", "321.654.987-91", LocalDate.of(1990, 4, 12));
        cliente.adicionarEndereco(centro());
        cliente.adicionarTelefone(new TelefoneCliente("(19) 99123-4567"));
        return cliente;
    }

    @Test
    void deveSalvarClienteComSucesso() {
        Cliente cliente = ana();

        service.salvar(cliente);

        assertEquals(1, cliente.getIdCliente());
        assertEquals("Ana Paula Ribeiro", cliente.getNome());
        assertEquals("32165498791", cliente.getCpfCnpj());
        assertEquals("19991234567", cliente.getTelefones().get(0).getTelefone());
        assertSame(cliente, cliente.getTelefones().get(0).getCliente());
    }

    @Test
    void enderecoFicaNoFormatoDoBanco() {
        Cliente cliente = ana();

        service.salvar(cliente);

        Endereco endereco = cliente.getEnderecos().get(0);
        assertEquals(1, endereco.getIdEndereco());
        assertSame(cliente, endereco.getCliente());
        assertEquals("13330010", endereco.getCep());
        assertEquals("Rua Pedro Gonçalves", endereco.getRua());
        assertNull(endereco.getComplemento());
        assertEquals("SP", endereco.getUf());
    }

    @Test
    void aceitaEmpresaSemDataDeNascimentoNemEndereco() {
        Cliente buffet = new Cliente("Buffet Encanto Festas Ltda", "11.222.333/0001-81", null);

        service.salvar(buffet);

        assertEquals("11222333000181", buffet.getCpfCnpj());
        assertTrue(buffet.getEnderecos().isEmpty());
    }

    @Test
    void deveLancarExcecaoQuandoNomeEstiverVazio() {
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Cliente("   ", "32165498791", null)));
        assertTrue(service.listarTodos().isEmpty());
    }

    @Test
    void naoAceitaNomeMaiorQueOBanco() {
        Cliente cliente = new Cliente("A".repeat(121), "32165498791", null);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.salvar(cliente));
        assertTrue(erro.getMessage().contains("120"));
    }

    @Test
    void documentoPrecisaTer11Ou14Digitos() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Cliente("Ana", "321.654.987", null)));
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Cliente("Ana", null, null)));
    }

    @Test
    void documentoPrecisaTerOsDigitosVerificadoresCertos() {
        RegraDeNegocioException cpf = assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Cliente("Ana", "321.654.987-90", null)));
        assertEquals("O CPF 321.654.987-90 não é válido: confira os dígitos.", cpf.getMessage());

        RegraDeNegocioException cnpj = assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Cliente("Buffet", "11.222.333/0001-80", null)));
        assertEquals("O CNPJ 11.222.333/0001-80 não é válido: confira os dígitos.", cnpj.getMessage());

        RegraDeNegocioException repetidos = assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Cliente("Ana", "111.111.111-11", null)));
        assertTrue(repetidos.getMessage().contains("não é válido"));
        assertEquals(List.of(), service.listarTodos());
    }

    @Test
    void naoAceitaDataDeNascimentoNoFuturo() {
        Cliente cliente = new Cliente("Ana", "32165498791", LocalDate.now().plusDays(1));

        assertThrows(RegraDeNegocioException.class, () -> service.salvar(cliente));
    }

    @Test
    void naoAceitaDocumentoRepetidoMesmoComPontuacaoDiferente() {
        service.salvar(ana());

        Cliente outra = new Cliente("Outra Ana", "32165498791", null);
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(outra));
    }

    @Test
    void cepPrecisaTer8DigitosEUf2Letras() {
        Cliente cepCurto = new Cliente("Ana", "32165498791", null);
        cepCurto.adicionarEndereco(new Endereco("1333-010", "Rua A", "1", null, "Centro", "Indaiatuba", "SP"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(cepCurto));

        Cliente ufErrada = new Cliente("Ana", "32165498791", null);
        ufErrada.adicionarEndereco(new Endereco("13330010", "Rua A", "1", null, "Centro", "Indaiatuba", "São Paulo"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(ufErrada));
    }

    @Test
    void enderecoPrecisaDeRuaNumeroBairroECidade() {
        Cliente semBairro = new Cliente("Ana", "32165498791", null);
        semBairro.adicionarEndereco(new Endereco("13330010", "Rua A", "1", null, " ", "Indaiatuba", "SP"));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.salvar(semBairro));
        assertEquals("O campo \"Bairro\" é obrigatório.", erro.getMessage());
    }

    @Test
    void numeroAceitaLetras() {
        Cliente cliente = new Cliente("Ana", "32165498791", null);
        cliente.adicionarEndereco(new Endereco("13330010", "Rua A", "S/N", "Fundos", "Centro", "Indaiatuba", "SP"));

        service.salvar(cliente);

        assertEquals("S/N", cliente.getEnderecos().get(0).getNumero());
        assertEquals("Fundos", cliente.getEnderecos().get(0).getComplemento());
    }

    @Test
    void naoAceitaTelefoneSemDddNemRepetido() {
        Cliente semDdd = new Cliente("Ana", "32165498791", null);
        semDdd.adicionarTelefone(new TelefoneCliente("99123-4567"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(semDdd));

        Cliente repetido = new Cliente("Ana", "32165498791", null);
        repetido.adicionarTelefone(new TelefoneCliente("19991234567"));
        repetido.adicionarTelefone(new TelefoneCliente("(19) 99123-4567"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(repetido));
    }

    @Test
    void telefoneSegueARegraDoDddEDoTipo() {
        Cliente celularCurto = new Cliente("Ana", "32165498791", null);
        celularCurto.adicionarTelefone(new TelefoneCliente("(19) 9912-3456"));
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.salvar(celularCurto));
        assertEquals("O celular (19) 9912-3456 precisa ter 11 dígitos com o DDD, por exemplo (19) 98111-0003.",
                erro.getMessage());

        Cliente dddComZero = new Cliente("Ana", "32165498791", null);
        dddComZero.adicionarTelefone(new TelefoneCliente("(09) 99123-4567"));
        assertThrows(RegraDeNegocioException.class, () -> service.salvar(dddComZero));

        Cliente fixo = new Cliente("Ana", "32165498791", null);
        fixo.adicionarTelefone(new TelefoneCliente("(19) 3875-1234"));
        service.salvar(fixo);
        assertEquals("1938751234", fixo.getTelefones().get(0).getTelefone());
    }

    @Test
    void telefoneDeOutroClienteNaoEntraNumCadastroNovoNemNaEdicao() {
        Cliente ana = ana();
        service.salvar(ana);
        Cliente carlos = new Cliente("Carlos Eduardo Menezes", "45612378955", null);
        carlos.adicionarTelefone(new TelefoneCliente("(19) 99876-5432"));
        service.salvar(carlos);

        Cliente outraAna = new Cliente("Ana Ribeiro", "78945612319", null);
        outraAna.adicionarTelefone(new TelefoneCliente("19991234567"));
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.salvar(outraAna));
        assertEquals("O telefone (19) 99123-4567 já é do cliente Ana Paula Ribeiro.", erro.getMessage());
        assertEquals(2, service.listarTodos().size());

        ana.setNome("Ana Paula Ribeiro Souza");
        service.atualizar(ana);

        carlos.adicionarTelefone(new TelefoneCliente("(19) 99123-4567"));
        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(carlos));
    }

    @Test
    void atualizarMantemOMesmoDocumentoENaoAceitaODeOutro() {
        Cliente ana = ana();
        service.salvar(ana);
        Cliente carlos = new Cliente("Carlos Eduardo Menezes", "45612378955", null);
        service.salvar(carlos);

        ana.setNome("Ana Paula Ribeiro Souza");
        service.atualizar(ana);
        assertEquals("Ana Paula Ribeiro Souza", service.buscarPorId(ana.getIdCliente()).getNome());

        carlos.setCpfCnpj("321.654.987-91");
        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(carlos));
    }

    @Test
    void atualizarNumeraEnderecoNovo() {
        Cliente ana = ana();
        service.salvar(ana);

        ana.adicionarEndereco(new Endereco("13334170", "Av. Presidente Vargas", "850", "Apto 42",
                "Cidade Nova", "Indaiatuba", "SP"));
        service.atualizar(ana);

        assertEquals(2, ana.getEnderecos().get(1).getIdEndereco());
    }

    @Test
    void atualizarOuDeletarClienteInexistenteDaErro() {
        Cliente naoCadastrado = new Cliente("Fantasma", "32165498791", null);
        naoCadastrado.setIdCliente(99);

        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(naoCadastrado));
        assertThrows(RegraDeNegocioException.class, () -> service.deletar(99));
    }

    @Test
    void buscarPorDocumentoAceitaPontuacaoEDeletarTira() {
        Cliente ana = ana();
        service.salvar(ana);

        assertSame(ana, service.buscarPorDocumento("321.654.987-91"));
        assertNull(service.buscarPorDocumento(""));

        service.deletar(ana.getIdCliente());
        assertNull(service.buscarPorId(ana.getIdCliente()));
    }

    @Test
    void enderecosETelefonesNaoMudamPorFora() {
        Cliente ana = ana();

        assertThrows(UnsupportedOperationException.class, () -> ana.getEnderecos().clear());
        assertThrows(UnsupportedOperationException.class, () -> ana.getTelefones().clear());

        Endereco endereco = ana.getEnderecos().get(0);
        ana.removerEndereco(endereco);
        assertTrue(ana.getEnderecos().isEmpty());
        assertNull(endereco.getCliente());
    }
}

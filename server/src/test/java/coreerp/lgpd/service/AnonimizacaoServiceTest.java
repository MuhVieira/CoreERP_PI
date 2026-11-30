package coreerp.lgpd.service;

import coreerp.comum.Documentos;
import coreerp.comum.RegraDeNegocioException;
import coreerp.lgpd.ClienteAnonimizadoDTO;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnonimizacaoServiceTest {

    private final Map<Integer, DadosPessoais> clientes = new HashMap<>();
    private final List<String> auditoria = new ArrayList<>();
    private final AnonimizacaoService service = new AnonimizacaoService(new CadastroParaAnonimizar() {
        @Override
        public DadosPessoais ler(int idCliente) {
            return clientes.get(idCliente);
        }

        @Override
        public void substituir(int idCliente, DadosPessoais anonimos) {
            clientes.put(idCliente, anonimos);
        }
    }, (funcionario, acao) -> auditoria.add(funcionario + ": " + acao));

    @Test
    void trocaOsDadosPessoaisMantemOsEnderecosDosPedidosERegistraNaAuditoria() {
        clientes.put(1, new DadosPessoais("Ana Paula Ribeiro", "32165498791", LocalDate.of(1990, 4, 12),
                List.of("19991234567", "1938751234"),
                List.of(new DadosPessoais.Endereco(1, "13330010", "Rua Pedro Gonçalves", "120", "Apto 3", "Centro",
                        "Indaiatuba", "SP"))));

        ClienteAnonimizadoDTO feito = service.anonimizar(1, 3);

        assertEquals(new ClienteAnonimizadoDTO(1, "Cliente anonimizado #1", 2, 1), feito);
        DadosPessoais agora = clientes.get(1);
        assertEquals("90000000000001", agora.cpfCnpj());
        assertNull(agora.dataNascimento());
        assertTrue(agora.telefones().isEmpty());
        assertEquals(new DadosPessoais.Endereco(1, "13330000", "Endereço anonimizado", "S/N", null, "-", "Indaiatuba",
                "SP"), agora.enderecos().get(0));
        assertEquals(List.of("3: Anonimizou os dados pessoais do cliente #1 (LGPD)"), auditoria);
    }

    @Test
    void documentoAnonimoCabeNoBancoMasNaoEValido() {
        String documento = AnonimizacaoService.documentoAnonimo(42);

        assertEquals("90000000000042", documento);
        assertTrue(documento.matches("^([0-9]{11}|[0-9]{14})$"));
        assertNotNull(Documentos.problemaNoCpfOuCnpj(documento));
    }

    @Test
    void clienteQueNaoExisteOuJaAnonimizadoERecusado() {
        assertEquals("O cliente #9 não foi encontrado.",
                assertThrows(RegraDeNegocioException.class, () -> service.anonimizar(9, 3)).getMessage());
        clientes.put(2, new DadosPessoais("Cliente anonimizado #2", "90000000000002", null, List.of(), List.of()));
        assertEquals("O cliente #2 já foi anonimizado.",
                assertThrows(RegraDeNegocioException.class, () -> service.anonimizar(2, 3)).getMessage());
        assertTrue(auditoria.isEmpty());
    }
}

package coreerp.cliente;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TelaClientesTest {

    private static ClienteDTO cliente(int id, String nome, String documento, LocalDateTime ultimo, String total) {
        return new ClienteDTO(id, nome, documento, List.of("19991234567"), List.of(), ultimo == null ? 0 : 1,
                ultimo == null ? 0 : 1, ultimo, new BigDecimal(total));
    }

    @Test
    void cpfApareceMascaradoECnpjInteiro() {
        assertEquals("Pessoa física · CPF ***.654.987-**",
                TelaClientes.detalhe(cliente(1, "Ana", "32165498791", null, "0.00")));
        assertEquals("Empresa · CNPJ 11.222.333/0001-81",
                TelaClientes.detalhe(cliente(2, "Buffet", "11222333000181", null, "0.00")));
    }

    @Test
    void haQuantoFoiOUltimoPedido() {
        LocalDate hoje = LocalDate.of(2026, 11, 30);

        assertEquals("hoje", TelaClientes.haQuanto(hoje, hoje));
        assertEquals("ontem", TelaClientes.haQuanto(hoje.minusDays(1), hoje));
        assertEquals("há 9 dias", TelaClientes.haQuanto(hoje.minusDays(9), hoje));
        assertEquals("há 1 mês", TelaClientes.haQuanto(hoje.minusDays(31), hoje));
        assertEquals("há 5 meses", TelaClientes.haQuanto(hoje.minusMonths(5), hoje));
        assertEquals("há mais de 1 ano", TelaClientes.haQuanto(hoje.minusMonths(12), hoje));
    }

    @Test
    void ordenaPeloUltimoPedidoComQuemNuncaPediuNoFimPeloNomeEPeloTotal() {
        ClienteDTO ana = cliente(1, "Ana", "32165498791", LocalDateTime.of(2026, 11, 2, 10, 0), "50.00");
        ClienteDTO bia = cliente(2, "Bia", "45612378955", LocalDateTime.of(2026, 11, 28, 9, 0), "20.00");
        ClienteDTO caio = cliente(3, "Caio", "78945612319", null, "0.00");
        List<ClienteDTO> lista = new ArrayList<>(List.of(caio, ana, bia));

        lista.sort(TelaClientes.ordem("Último pedido"));
        assertEquals(List.of(bia, ana, caio), lista);
        lista.sort(TelaClientes.ordem("Nome"));
        assertEquals(List.of(ana, bia, caio), lista);
        lista.sort(TelaClientes.ordem("Total gasto"));
        assertEquals(List.of(ana, bia, caio), lista);
    }

    @Test
    void clienteAnonimizadoNaoApareceComoEmpresa() {
        ClienteDTO anonimo = cliente(42, "Cliente anonimizado #42", "90000000000042", null, "0.00");

        assertEquals("Dados pessoais anonimizados (LGPD)", TelaClientes.detalhe(anonimo));
        assertEquals(false, anonimo.empresa());
    }

    @Test
    void alteracaoCertaViraODtoComOsDocumentosSoComDigitos() {
        TelaClientes.LeituraDaAlteracao leitura = TelaClientes.lerAlteracao(" Beatriz Lima ", "456.123.789-55",
                "(19) 98111-0003, (19) 3875-1234", List.of(7));

        assertNull(leitura.erro());
        assertEquals(new AlteracaoDoClienteDTO("Beatriz Lima", "45612378955",
                List.of("19981110003", "1938751234"), List.of(7)), leitura.alteracao());
    }

    @Test
    void alteracaoSemNomeOuTelefoneDizOQueCorrigir() {
        assertEquals("Preencha o nome do cliente.",
                TelaClientes.lerAlteracao(" ", "45612378955", "19981110003", List.of()).erro());
        assertEquals("Informe pelo menos um telefone: é por ele que o cliente é "
                + "identificado (RN09).", TelaClientes.lerAlteracao("Bia", "45612378955", " ", List.of()).erro());
    }
}

package coreerp.cozinha;

import coreerp.pedido.FormaEntrega;
import coreerp.pedido.ItemPedidoDTO;
import coreerp.pedido.PedidoDTO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import coreerp.pedido.PersonalizacaoDTO;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A comanda de produção (RF10): o texto, os bytes ESC/POS e a gravação sem impressora. */
class ComandaTest {

    private static final LocalDateTime IMPRESSA = LocalDateTime.of(2026, 12, 2, 9, 30);

    @TempDir
    Path pasta;

    private static PedidoDTO pedido() {
        return new PedidoDTO(9, 1, "Ana Paula Ribeiro", "(19) 99999-0001", LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 5, 15, 0), TipoPedido.ENCOMENDA, FormaEntrega.ENTREGA,
                StatusPedido.EM_PRODUCAO, "Rua das Flores, 200", "Centro", "Tocar o interfone",
                List.of(new ItemPedidoDTO(1, "Bolo de Chocolate", 2, new BigDecimal("89.90"), new BigDecimal("179.80"),
                        "sem lactose"), new ItemPedidoDTO(2, "Brigadeiro gourmet", 30, new BigDecimal("2.50"),
                        new BigDecimal("75.00"), null)),
                new BigDecimal("254.80"), BigDecimal.ZERO, new BigDecimal("254.80"), BigDecimal.ZERO);
    }

    @Test
    void textoTemONumeroAEntregaOsItensEAsRestricoes() {
        String texto = Comanda.paraTexto(pedido(), IMPRESSA);

        assertEquals("""
                COMANDA #9
                Encomenda · entrega
                Entregar: 05/12/2026 15:00
                Cliente: Ana Paula Ribeiro
                ------------------------------------------------
                2x Bolo de Chocolate
                  >> SEM LACTOSE
                30x Brigadeiro gourmet
                ------------------------------------------------
                OBS: Tocar o interfone
                Impressa em 02/12/2026 09:30
                """, texto);
    }

    @Test
    void personalizacaoDoItemSaiDestacadaAntesDaRestricao() {
        PedidoDTO base = pedido();
        ItemPedidoDTO personalizado = new ItemPedidoDTO(3, "Torta de Morango", 1, new BigDecimal("101.00"),
                new BigDecimal("101.00"), "sem lactose", List.of(new PersonalizacaoDTO(true, "Morango",
                new BigDecimal("6.00")), new PersonalizacaoDTO(false, "Ovos", BigDecimal.ZERO)));
        PedidoDTO comPersonalizacao = new PedidoDTO(base.id(), base.idCliente(), base.cliente(), base.telefone(),
                base.dataHora(), base.dataHoraEntrega(), base.tipo(), base.formaEntrega(), base.status(),
                base.endereco(), base.bairro(), null, List.of(personalizado), new BigDecimal("101.00"),
                BigDecimal.ZERO, new BigDecimal("101.00"), BigDecimal.ZERO);

        List<String> linhas = Comanda.linhas(comPersonalizacao, IMPRESSA);

        int item = linhas.indexOf("1x Torta de Morango");
        assertTrue(linhas.get(item + 1).endsWith("  >> COM MORANGO, SEM OVOS"));
        assertTrue(linhas.get(item + 2).endsWith("  >> SEM LACTOSE"));
    }

    @Test
    void bytesEscPosIniciamComAPaginaDosAcentosEFecharComOCorte() {
        byte[] bytes = Comanda.escPos(pedido(), IMPRESSA);

        assertArrayEquals(new byte[]{0x1B, '@', 0x1B, 't', 2}, Arrays.copyOf(bytes, 5));
        assertArrayEquals(new byte[]{0x1B, 'd', 4, 0x1D, 'V', 66, 0}, Arrays.copyOfRange(bytes, bytes.length - 7, bytes.length));
        String comoPagina850 = new String(bytes, Comanda.PAGINA_DE_CODIGO);
        assertTrue(comoPagina850.contains("Encomenda · entrega"));
        assertTrue(comoPagina850.contains("\u001BE\u0001  >> SEM LACTOSE\n\u001BE\u0000"));
    }

    @Test
    void textoLongoQuebraNasPalavrasSemPassarDoPapel() {
        List<String> linhas = Comanda.quebrar("1x " + "Bolo de casamento com três andares ".repeat(3));

        assertTrue(linhas.size() > 1);
        assertTrue(linhas.stream().allMatch(l -> l.length() <= Comanda.COLUNAS));
        assertTrue(linhas.get(1).startsWith("     "));
    }

    @Test
    void semImpressoraAComandaVaiParaArquivo() throws IOException {
        ImpressoraDeComanda impressora = new ImpressoraDeComanda(" ", pasta, nome -> Optional.empty(),
                Clock.fixed(Instant.parse("2026-12-02T12:30:00Z"), ZoneId.of("America/Sao_Paulo")));

        String resultado = impressora.imprimir(pedido());

        assertFalse(impressora.temImpressora());
        Path bin = pasta.resolve("comanda-9-20261202-093000.bin");
        assertTrue(resultado.contains(bin.toAbsolutePath().toString()), resultado);
        assertArrayEquals(Comanda.escPos(pedido(), IMPRESSA), Files.readAllBytes(bin));
        assertTrue(Files.readString(pasta.resolve("comanda-9-20261202-093000.txt"), StandardCharsets.UTF_8)
                .startsWith("COMANDA #9"));
    }

    @Test
    void impressoraConfiguradaQueNaoExisteDaMensagemClara() {
        ImpressoraDeComanda impressora = new ImpressoraDeComanda("ELGIN i9", pasta, nome -> Optional.empty(),
                Clock.systemDefaultZone());

        IOException erro = assertThrows(IOException.class, () -> impressora.imprimir(pedido()));

        assertTrue(impressora.temImpressora());
        assertEquals("A impressora \"ELGIN i9\" não foi encontrada nesta estação. Confira o nome em coreerp.impressora.",
                erro.getMessage());
    }
}

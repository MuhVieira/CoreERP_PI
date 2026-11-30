package coreerp.compras.service;

import coreerp.compras.ItemDeCompraDTO;
import coreerp.compras.ListaDeComprasDTO;
import coreerp.insumo.model.Insumo;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListaDeComprasServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 15, 0);

    private static Insumo insumo(int id, String nome, String saldo, String minimo) {
        Insumo insumo = new Insumo(nome, "kg", new BigDecimal(minimo), new BigDecimal("1.0000"));
        insumo.setIdInsumo(id);
        insumo.setQuantidadeEstoque(new BigDecimal(saldo));
        return insumo;
    }

    private static Pedido pedido(int idProduto, int quantidade, StatusPedido status) {
        Pedido pedido = new Pedido();
        pedido.adicionarItem(new ItemPedido(idProduto, quantidade, BigDecimal.TEN));
        if (status != StatusPedido.AGUARDANDO_PAGAMENTO) {
            pedido.avancarPara(StatusPedido.EM_PRODUCAO);
        }
        return pedido;
    }

    @Test
    void reservaOQueOsPedidosEmAbertoVaoGastarEMandaComprarAteOMinimo() {
        Insumo farinha = insumo(1, "Farinha", "5.000", "2.000");
        Insumo chocolate = insumo(2, "Chocolate", "1.000", "0.500");
        Insumo acucar = insumo(3, "Açúcar", "10.000", "1.000");
        Produto bolo = new Produto(1, "Bolo", BigDecimal.TEN);
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("0.500")));
        bolo.adicionarItemReceita(new ItemReceita(chocolate, new BigDecimal("0.300")));
        List<Pedido> pedidos = List.of(pedido(1, 4, StatusPedido.AGUARDANDO_PAGAMENTO),
                pedido(1, 100, StatusPedido.EM_PRODUCAO));
        ListaDeComprasService service = new ListaDeComprasService(() -> pedidos, () -> List.of(bolo),
                () -> List.of(farinha, chocolate, acucar), Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));

        ListaDeComprasDTO lista = service.calcular();

        assertEquals(AGORA, lista.calculadaEm());
        assertEquals(1, lista.pedidos());
        assertEquals(List.of(new ItemDeCompraDTO(2, "Chocolate", "kg", new BigDecimal("1.000"), new BigDecimal("0.500"),
                new BigDecimal("1.200"), new BigDecimal("-0.200"), new BigDecimal("0.700"), true, null)), lista.itens());
        assertEquals(1, lista.emRuptura());
    }

    @Test
    void dataLimiteEAEntregaMaisProximaEntreOsPedidosQueUsamOInsumo() {
        Insumo farinha = insumo(1, "Farinha", "1.000", "2.000");
        Insumo leite = insumo(4, "Leite", "1.000", "3.000");
        Produto bolo = new Produto(1, "Bolo", BigDecimal.TEN);
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("0.500")));
        Pedido sabado = pedido(1, 1, StatusPedido.AGUARDANDO_PAGAMENTO);
        sabado.setIdPedido(1);
        sabado.setDataHoraEntrega(LocalDateTime.of(2026, 12, 5, 15, 0));
        Pedido quarta = pedido(1, 1, StatusPedido.AGUARDANDO_PAGAMENTO);
        quarta.setIdPedido(2);
        quarta.setDataHoraEntrega(LocalDateTime.of(2026, 12, 2, 10, 0));
        ListaDeComprasService service = new ListaDeComprasService(() -> List.of(sabado, quarta), () -> List.of(bolo),
                () -> List.of(leite, farinha), Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));

        List<ItemDeCompraDTO> itens = service.calcular().itens();

        assertEquals("Farinha", itens.get(0).nome());
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 0), itens.get(0).precisaAte());
        assertEquals("Leite", itens.get(1).nome());
        assertEquals(null, itens.get(1).precisaAte());
    }

    @Test
    void insumoAbaixoDoMinimoSemPedidoTambemEntra() {
        Insumo leite = insumo(4, "Leite", "1.000", "3.000");
        ListaDeComprasService service = new ListaDeComprasService(List::of, List::of, () -> List.of(leite),
                Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));

        ItemDeCompraDTO item = service.calcular().itens().get(0);

        assertEquals(new BigDecimal("2.000"), item.comprar());
        assertEquals(false, item.ruptura());
    }
}

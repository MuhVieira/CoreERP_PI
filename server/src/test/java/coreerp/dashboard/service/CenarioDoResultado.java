package coreerp.dashboard.service;

import coreerp.cliente.model.Cliente;
import coreerp.entrega.model.Entrega;
import coreerp.insumo.model.Insumo;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.model.Pagamento;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Os dados dos testes do resultado, com as contas feitas à mão.
 *
 * <p>Fichas: Bolo = 3 un. de farinha a R$ 2,00 = R$ 6,00; Brigadeiro = 1 un. de chocolate a
 * R$ 0,50; Torta sem ficha (custo zero). Pedidos:</p>
 * <ul>
 *   <li>#1, 30/11 10h, entrega, pronto: 2 Bolos a 50 + 10 Brigadeiros a 2 = 120; taxa de entrega 15,
 *       custo 10; pagos 60 no Pix e 60 no crédito (3,5% = 2,10). Faturamento 135, CMV 17.</li>
 *   <li>#2, 28/11, retirada, concluído: 1 Torta a 30; pago 30 no débito (1,5% = 0,45).</li>
 *   <li>#3, 29/11, entrega, cancelado: 1 Bolo a 50 (fica fora das contas).</li>
 *   <li>#4, 31/10, retirada, aguardando: 1 Bolo a 50, nada pago (fora de novembro).</li>
 *   <li>#5, 30/11 11h, retirada, aguardando: 5 Brigadeiros a 2 = 10; pago 4 no Pix. CMV 2,50.</li>
 * </ul>
 * <p>Novembro: 3 pedidos, faturamento 175,00, CMV 19,50, lucro bruto 155,50, taxas 2,55, entregas
 * 10,00, gastos 100,00, lucro líquido 42,95.</p>
 */
final class CenarioDoResultado {

    final List<Pedido> pedidos = new ArrayList<>();
    final Map<Integer, List<Pagamento>> pagamentos = new HashMap<>();
    final List<Entrega> entregas = new ArrayList<>();
    final List<Produto> produtos = new ArrayList<>();

    CenarioDoResultado() {
        Insumo farinha = new Insumo("Farinha", "un", BigDecimal.ONE, new BigDecimal("2.0000"));
        Insumo chocolate = new Insumo("Chocolate", "un", BigDecimal.ONE, new BigDecimal("0.5000"));
        Produto bolo = new Produto(1, "Bolo", new BigDecimal("50.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("3.000")));
        Produto brigadeiro = new Produto(2, "Brigadeiro", new BigDecimal("2.00"));
        brigadeiro.adicionarItemReceita(new ItemReceita(chocolate, new BigDecimal("1.000")));
        produtos.add(bolo);
        produtos.add(brigadeiro);
        produtos.add(new Produto(3, "Torta", new BigDecimal("30.00")));

        Pedido p1 = pedido(1, "Ana", LocalDateTime.of(2026, 11, 30, 10, 0), FormaEntrega.ENTREGA,
                item(1, 2, "50.00"), item(2, 10, "2.00"));
        avancar(p1, StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO);
        Entrega entrega = new Entrega(1, "Diego", new BigDecimal("10.00"), new BigDecimal("15.00"));
        entregas.add(entrega);
        pagar(1, "60.00", FormaPagamento.PIX, "0", TipoPagamento.SINAL);
        pagar(1, "60.00", FormaPagamento.CARTAO_CREDITO, "3.5", TipoPagamento.QUITACAO);

        Pedido p2 = pedido(2, "Bia", LocalDateTime.of(2026, 11, 28, 14, 0), FormaEntrega.RETIRADA, item(3, 1, "30.00"));
        avancar(p2, StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.CONCLUIDO);
        pagar(2, "30.00", FormaPagamento.CARTAO_DEBITO, "1.5", TipoPagamento.INTEGRAL);

        Pedido p3 = pedido(3, "Caio", LocalDateTime.of(2026, 11, 29, 9, 0), FormaEntrega.ENTREGA, item(1, 1, "50.00"));
        p3.cancelar();

        pedido(4, "Davi", LocalDateTime.of(2026, 10, 31, 9, 0), FormaEntrega.RETIRADA, item(1, 1, "50.00"));

        pedido(5, "Eva", LocalDateTime.of(2026, 11, 30, 11, 0), FormaEntrega.RETIRADA, item(2, 5, "2.00"));
        pagar(5, "4.00", FormaPagamento.PIX, "0", TipoPagamento.SINAL);
    }

    ResultadoService service() {
        return new ResultadoService(() -> pedidos, id -> pagamentos.getOrDefault(id, List.of()), () -> entregas,
                () -> produtos, (inicio, fim) -> {
                    LocalDate aluguel = LocalDate.of(2026, 11, 4);
                    return aluguel.isBefore(inicio) || aluguel.isAfter(fim) ? BigDecimal.ZERO : new BigDecimal("100.00");
                });
    }

    private Pedido pedido(int id, String cliente, LocalDateTime quando, FormaEntrega forma, ItemPedido... itens) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(id);
        pedido.setCliente(new Cliente(cliente, "52998224725", null));
        pedido.setDataHoraPedido(quando);
        pedido.setFormaEntrega(forma);
        for (ItemPedido item : itens) {
            pedido.adicionarItem(item);
        }
        pedidos.add(pedido);
        return pedido;
    }

    private static ItemPedido item(int produto, int quantidade, String preco) {
        return new ItemPedido(produto, quantidade, new BigDecimal(preco));
    }

    private static void avancar(Pedido pedido, StatusPedido... passos) {
        for (StatusPedido passo : passos) {
            pedido.avancarPara(passo);
        }
    }

    private void pagar(int idPedido, String valor, FormaPagamento forma, String taxa, TipoPagamento tipo) {
        pagamentos.computeIfAbsent(idPedido, id -> new ArrayList<>()).add(new Pagamento(idPedido, new BigDecimal(valor),
                forma, tipo, new BigDecimal(taxa), LocalDateTime.of(2026, 11, 30, 12, 0)));
    }
}

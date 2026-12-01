package coreerp.pedido.model;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.enums.TipoPersonalizacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

//------------------------------------------

class PedidoTest {

    private static final int ID_BOLO = 1;
    private static final int ID_BRIGADEIRO = 2;
    private static final int ID_GRANULADO = 20;

    private ItemPedido item(int idProduto, int quantidade, String precoUnitario) {
        return new ItemPedido(idProduto, quantidade, new BigDecimal(precoUnitario));
    }

    private Pedido pedidoQuePassouPor(StatusPedido... etapas) {
        Pedido pedido = new Pedido();
        for (StatusPedido etapa : etapas) {
            pedido.avancarPara(etapa);
        }
        return pedido;
    }

//------------------------------------------

    @Test
    void pedidoNovoComecaAguardandoPagamento() {
        Pedido pedido = new Pedido();

        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoNovoAvancaProducao(){
        Pedido pedido = new Pedido();

        pedido.avancarPara(StatusPedido.EM_PRODUCAO);

        assertEquals(StatusPedido.EM_PRODUCAO, pedido.getStatusPedido());
    }

    @Test
    void encomendaPercorreOFluxoCompletoAteConcluido() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO,
                StatusPedido.PRONTO,
                StatusPedido.EM_ROTA,
                StatusPedido.CONCLUIDO);

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void retiradaVaiDeProntoDiretoParaConcluido() {
        Pedido pedido = pedidoQuePassouPor(StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO);

        pedido.avancarPara(StatusPedido.CONCLUIDO);

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void pedidoNovoNaoPulaParaEmRota() {
        Pedido pedido = new Pedido();

        assertThrows(RegraDeNegocioException.class,
                () -> pedido.avancarPara(StatusPedido.EM_ROTA));
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoProntoNaoVoltaParaEmProducao() {
        Pedido pedido = pedidoQuePassouPor(StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO);

        assertThrows(RegraDeNegocioException.class,
                () -> pedido.avancarPara(StatusPedido.EM_PRODUCAO));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoConcluidoNaoMudaMaisDeStatus() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.CONCLUIDO);

        for (StatusPedido destino : StatusPedido.values()) {
            assertThrows(RegraDeNegocioException.class, () -> pedido.avancarPara(destino));
        }
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

//------------------------------------------

    @Test
    void pedidoNovoPodeSerCancelado() {
        Pedido pedido = new Pedido();

        pedido.cancelar();

        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }

    @Test
    void pedidoEmRotaPodeSerCancelado() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.EM_ROTA);

        pedido.cancelar();

        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }

    @Test
    void pedidoConcluidoNaoPodeSerCancelado() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.CONCLUIDO);

        assertThrows(RegraDeNegocioException.class, pedido::cancelar);
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void pedidoCanceladoNaoPodeSerCanceladoDeNovo() {
        Pedido pedido = new Pedido();
        pedido.cancelar();

        assertThrows(RegraDeNegocioException.class, pedido::cancelar);
        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }

//------------------------------------------

    @Test
    void pedidoNovoNaoTemItensETotalZero() {
        Pedido pedido = new Pedido();

        assertTrue(pedido.getItens().isEmpty());
        assertEquals(new BigDecimal("0.00"), pedido.calcularTotal());
    }

    @Test
    void itemAdicionadoApareceNoPedido() {
        Pedido pedido = new Pedido();
        ItemPedido bolo = item(ID_BOLO, 2, "10.00");

        pedido.adicionarItem(bolo);

        assertEquals(List.of(bolo), pedido.getItens());
    }

    @Test
    void totalSomaOsSubtotaisDosItensComAsPersonalizacoes() {
        Pedido pedido = new Pedido();
        ItemPedido brigadeiro = item(ID_BRIGADEIRO, 1, "5.50");
        brigadeiro.adicionarPersonalizacao(new Personalizacao(
                ID_GRANULADO, "Granulado", TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), new BigDecimal("2.00")));

        pedido.adicionarItem(item(ID_BOLO, 2, "10.00"));
        pedido.adicionarItem(brigadeiro);

        assertEquals(new BigDecimal("27.50"), pedido.calcularTotal());
    }

    @Test
    void personalizacaoNaoEntraNaObservacaoENaoRepeteOIngrediente() {
        ItemPedido brigadeiro = item(ID_BRIGADEIRO, 1, "5.50");
        brigadeiro.anotar("sem lactose");
        brigadeiro.adicionarPersonalizacao(new Personalizacao(
                ID_GRANULADO, "Granulado", TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), new BigDecimal("2.00")));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> brigadeiro.adicionarPersonalizacao(new Personalizacao(ID_GRANULADO, "Granulado",
                        TipoPersonalizacao.REMOVER, new BigDecimal("1"), BigDecimal.ZERO)));

        assertEquals("O ingrediente Granulado já foi adicionado ou tirado deste item.", erro.getMessage());
        assertEquals("sem lactose", brigadeiro.getObservacao());
        assertEquals(new BigDecimal("7.50"), brigadeiro.getPrecoUnitario());
        assertEquals(1, brigadeiro.getPersonalizacoes().size());
    }

    @Test
    void naoAceitaOMesmoProdutoDuasVezes() {
        Pedido pedido = new Pedido();
        pedido.adicionarItem(item(ID_BOLO, 2, "10.00"));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> pedido.adicionarItem(item(ID_BOLO, 1, "10.00")));

        assertEquals("O produto com ID " + ID_BOLO + " já está no pedido: remova o item e adicione de novo "
                + "com a quantidade total.", erro.getMessage());
        assertEquals(1, pedido.getItens().size());
    }

    @Test
    void produtoRemovidoPodeVoltarAoPedido() {
        Pedido pedido = new Pedido();
        ItemPedido bolo = item(ID_BOLO, 2, "10.00");
        pedido.adicionarItem(bolo);
        pedido.removerItem(bolo);

        pedido.adicionarItem(item(ID_BOLO, 3, "10.00"));

        assertEquals(new BigDecimal("30.00"), pedido.calcularTotal());
    }

    @Test
    void naoAceitaItemNulo() {
        Pedido pedido = new Pedido();

        assertThrows(RegraDeNegocioException.class, () -> pedido.adicionarItem(null));
        assertTrue(pedido.getItens().isEmpty());
    }

    @Test
    void removerItemTiraDoPedidoEDiminuiOTotal() {
        Pedido pedido = new Pedido();
        ItemPedido bolo = item(ID_BOLO, 2, "10.00");
        ItemPedido brigadeiro = item(ID_BRIGADEIRO, 1, "5.50");
        pedido.adicionarItem(bolo);
        pedido.adicionarItem(brigadeiro);

        pedido.removerItem(bolo);

        assertEquals(List.of(brigadeiro), pedido.getItens());
        assertEquals(new BigDecimal("5.50"), pedido.calcularTotal());
    }

    @Test
    void naoRemoveItemQueNaoEDoPedido() {
        Pedido pedido = new Pedido();
        pedido.adicionarItem(item(ID_BOLO, 2, "10.00"));

        assertThrows(RegraDeNegocioException.class,
                () -> pedido.removerItem(item(ID_BRIGADEIRO, 1, "5.50")));
        assertEquals(1, pedido.getItens().size());
    }

    @Test
    void listaDeItensNaoPodeSerAlteradaPorFora() {
        Pedido pedido = new Pedido();

        assertThrows(UnsupportedOperationException.class,
                () -> pedido.getItens().add(item(ID_BOLO, 1, "10.00")));
    }

    @Test
    void naoAdicionaItemDepoisQueOPedidoEntraEmProducao() {
        Pedido pedido = pedidoQuePassouPor(StatusPedido.EM_PRODUCAO);

        assertThrows(RegraDeNegocioException.class,
                () -> pedido.adicionarItem(item(ID_BOLO, 1, "10.00")));
        assertTrue(pedido.getItens().isEmpty());
    }

    @Test
    void naoRemoveItemDepoisQueOPedidoEntraEmProducao() {
        Pedido pedido = new Pedido();
        ItemPedido bolo = item(ID_BOLO, 2, "10.00");
        pedido.adicionarItem(bolo);
        pedido.avancarPara(StatusPedido.EM_PRODUCAO);

        assertThrows(RegraDeNegocioException.class, () -> pedido.removerItem(bolo));
        assertEquals(List.of(bolo), pedido.getItens());
    }
}

package coreerp.entrega.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.entrega.dao.EntregaDAO;
import coreerp.entrega.model.Entrega;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Regras do registro das entregas (RF08, UC49).
 *
 * <p>Um pedido de entrega, já pronto, sai com o nome do entregador, o custo do deslocamento e a
 * taxa cobrada do cliente; a data e hora da saída vêm do relógio do servidor. Cada pedido tem no
 * máximo uma entrega: se ela foi combinada antes (sem a saída), a saída completa a mesma entrega.
 * A mudança do pedido para "Em rota" é do módulo de pedidos: o service recebe quem faz isso e, se
 * o pedido recusar, desfaz a entrega gravada.</p>
 */
public class EntregaService {

    private static final DateTimeFormatter DATA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final EntregaDAO entregas;
    private final IntFunction<Pedido> pedidos;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param entregas onde as entregas são gravadas
     * @param pedidos  como buscar um pedido pelo identificador ({@code null} se não existir)
     * @param relogio  de onde vem a data e hora da saída
     */
    public EntregaService(EntregaDAO entregas, IntFunction<Pedido> pedidos, Clock relogio) {
        this.entregas = entregas;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    /**
     * Registra a saída do pedido para entrega e pede ao módulo de pedidos para passá-lo a "Em rota".
     *
     * @param idPedido           o pedido que está saindo
     * @param entregador         quem leva o pedido
     * @param custoEntrega       o custo do deslocamento; {@code null} vale zero
     * @param taxaCobradaCliente a taxa cobrada do cliente; {@code null} vale zero
     * @param marcarEmRota       quem passa o pedido para "Em rota"; se lançar exceção, a entrega é
     *                           desfeita e a exceção continua
     * @return a entrega gravada, com a saída
     * @throws RegraDeNegocioException se o pedido não existir, não for de entrega, não estiver pronto
     *                                 ou já tiver saído, se faltar o entregador ou se algum valor for
     *                                 negativo
     */
    public Entrega registrarSaida(int idPedido, String entregador, BigDecimal custoEntrega,
                                  BigDecimal taxaCobradaCliente, IntConsumer marcarEmRota) {
        Pedido pedido = pedidos.apply(idPedido);
        if (pedido == null) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " não foi encontrado.");
        }
        if (pedido.getFormaEntrega() != FormaEntrega.ENTREGA) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " é de retirada no balcão: não sai para entrega.");
        }
        if (pedido.getStatusPedido() != StatusPedido.PRONTO) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " precisa estar pronto para sair para entrega.");
        }
        String nome = entregador == null ? "" : entregador.trim();
        if (nome.isEmpty()) {
            throw new RegraDeNegocioException("Informe quem vai levar o pedido.");
        }
        if (nome.length() > Entrega.TAMANHO_DO_ENTREGADOR) {
            throw new RegraDeNegocioException("O nome do entregador pode ter até " + Entrega.TAMANHO_DO_ENTREGADOR
                    + " letras.");
        }
        BigDecimal custo = valor(custoEntrega, "O custo da entrega não pode ser negativo.");
        BigDecimal taxa = valor(taxaCobradaCliente, "A taxa de entrega não pode ser negativa.");
        LocalDateTime agora = LocalDateTime.now(relogio);

        Entrega existente = entregas.buscarPorPedido(idPedido);
        if (existente != null && existente.saiu()) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " já saiu para entrega em "
                    + existente.getDataHoraSaida().format(DATA_E_HORA) + ".");
        }
        if (existente == null) {
            Entrega nova = new Entrega(idPedido, nome, custo, taxa);
            nova.registrarSaida(nome, custo, taxa, agora);
            entregas.salvar(nova);
            mudarStatus(idPedido, marcarEmRota, () -> entregas.remover(nova.getIdEntrega()));
            return nova;
        }
        String entregadorAntes = existente.getEntregador();
        BigDecimal custoAntes = existente.getCustoEntrega();
        BigDecimal taxaAntes = existente.getTaxaCobradaCliente();
        existente.registrarSaida(nome, custo, taxa, agora);
        entregas.atualizar(existente);
        mudarStatus(idPedido, marcarEmRota, () -> {
            existente.registrarSaida(entregadorAntes, custoAntes, taxaAntes, null);
            entregas.atualizar(existente);
        });
        return existente;
    }

    /**
     * Busca a entrega de um pedido.
     *
     * @param idPedido o identificador do pedido
     * @return a entrega, ou {@code null} se o pedido não tem entrega
     */
    public Entrega buscarDoPedido(int idPedido) {
        return entregas.buscarPorPedido(idPedido);
    }

    /**
     * Lista as entregas que saíram entre duas datas, da saída mais antiga para a mais recente. As
     * entregas combinadas que ainda não saíram ficam de fora.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return as entregas do período
     * @throws RegraDeNegocioException se faltar uma das datas ou o início for depois do fim
     */
    public List<Entrega> listarDoPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new RegraDeNegocioException("Informe o começo e o fim do período.");
        }
        if (inicio.isAfter(fim)) {
            throw new RegraDeNegocioException("O começo do período precisa ser antes do fim.");
        }
        return entregas.listarTodas().stream()
                .filter(Entrega::saiu)
                .filter(e -> !e.getDataHoraSaida().toLocalDate().isBefore(inicio)
                        && !e.getDataHoraSaida().toLocalDate().isAfter(fim))
                .sorted(Comparator.comparing(Entrega::getDataHoraSaida))
                .toList();
    }

    private static BigDecimal valor(BigDecimal valor, String seNegativo) {
        BigDecimal certo = valor == null ? BigDecimal.ZERO : valor;
        if (certo.signum() < 0) {
            throw new RegraDeNegocioException(seNegativo);
        }
        return certo.setScale(2, RoundingMode.HALF_UP);
    }

    private static void mudarStatus(int idPedido, IntConsumer marcarEmRota, Runnable desfazer) {
        try {
            marcarEmRota.accept(idPedido);
        } catch (RuntimeException recusado) {
            desfazer.run();
            throw recusado;
        }
    }
}

package coreerp.relatorio.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.DiaDoResultadoDTO;
import coreerp.dashboard.ProdutoVendidoDTO;
import coreerp.dashboard.ResultadoDoPeriodoDTO;
import coreerp.dashboard.service.ResultadoService;
import coreerp.relatorio.MargemDoPedidoDTO;
import coreerp.relatorio.TipoDeRelatorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Os relatórios por período (RF15), montados com as contas do {@link ResultadoService}.
 *
 * <p>O CSV sai com ponto e vírgula, vírgula decimal e datas em dd/mm/aaaa, como o Excel e o
 * LibreOffice em português esperam. Textos com ponto e vírgula ou aspas vão entre aspas.</p>
 */
public class RelatorioService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ResultadoService resultados;

    /**
     * Cria o service.
     *
     * @param resultados as contas do resultado
     */
    public RelatorioService(ResultadoService resultados) {
        this.resultados = resultados;
    }

    /**
     * O resultado do período (vendas, CMV e margem por produto e por dia).
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return o resultado
     */
    public ResultadoDoPeriodoDTO vendas(LocalDate inicio, LocalDate fim) {
        return resultados.resultadoEntre(inicio, fim);
    }

    /**
     * A margem de cada pedido do período.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return as margens
     */
    public List<MargemDoPedidoDTO> margemPorPedido(LocalDate inicio, LocalDate fim) {
        return resultados.margensEntre(inicio, fim);
    }

    /**
     * Monta o CSV de um relatório.
     *
     * @param tipo   qual relatório
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return o texto do arquivo
     * @throws RegraDeNegocioException se o tipo faltar ou o período estiver errado
     */
    public String exportarCsv(TipoDeRelatorio tipo, LocalDate inicio, LocalDate fim) {
        if (tipo == null) {
            throw new RegraDeNegocioException("Escolha o relatório.");
        }
        StringBuilder csv = new StringBuilder();
        switch (tipo) {
            case VENDAS_POR_PRODUTO -> {
                csv.append("produto;quantidade;receita;custo_insumos;lucro_bruto;margem_percentual\n");
                for (ProdutoVendidoDTO p : vendas(inicio, fim).produtos()) {
                    linha(csv, texto(p.nome()), String.valueOf(p.quantidade()), valor(p.receita()), valor(p.custo()),
                            valor(p.lucroBruto()), valor(p.margem()));
                }
            }
            case MARGEM_POR_PEDIDO -> {
                csv.append("pedido;cliente;data;receita;custo_insumos;taxas;custo_entrega;lucro;margem_percentual\n");
                for (MargemDoPedidoDTO m : margemPorPedido(inicio, fim)) {
                    linha(csv, String.valueOf(m.idPedido()), texto(m.cliente()), m.dataHoraPedido().format(DATA_HORA),
                            valor(m.receita()), valor(m.custoInsumos()), valor(m.taxas()), valor(m.custoEntrega()),
                            valor(m.lucro()), valor(m.margem()));
                }
            }
            case VENDAS_POR_DIA -> {
                csv.append("dia;faturamento;lucro_bruto\n");
                for (DiaDoResultadoDTO d : vendas(inicio, fim).dias()) {
                    linha(csv, d.dia().format(DATA), valor(d.faturamento()), valor(d.lucroBruto()));
                }
            }
        }
        return csv.toString();
    }

    private static void linha(StringBuilder csv, String... campos) {
        csv.append(String.join(";", campos)).append('\n');
    }

    private static String valor(BigDecimal valor) {
        return valor.toPlainString().replace('.', ',');
    }

    private static String texto(String texto) {
        if (texto.contains(";") || texto.contains("\"")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}

package coreerp.relatorio;

/**
 * Os relatórios que podem ser exportados em CSV (RF15).
 */
public enum TipoDeRelatorio {

    /** Vendas, CMV e margem de cada produto no período. */
    VENDAS_POR_PRODUTO("vendas-por-produto"),

    /** Receita, custos, lucro e margem de cada pedido no período (RN05). */
    MARGEM_POR_PEDIDO("margem-por-pedido"),

    /** Faturamento e lucro bruto de cada dia do período. */
    VENDAS_POR_DIA("vendas-por-dia");

    private final String nomeDoArquivo;

    TipoDeRelatorio(String nomeDoArquivo) {
        this.nomeDoArquivo = nomeDoArquivo;
    }

    /**
     * O começo do nome do arquivo exportado.
     *
     * @return ex.: {@code "vendas-por-produto"}
     */
    public String getNomeDoArquivo() {
        return nomeDoArquivo;
    }
}

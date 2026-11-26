package coreerp.financeiro;

/**
 * Categoria de uma conta a pagar (M08, RF03).
 *
 * <p>Fica no {@code shared} porque a tela mostra e filtra pela categoria. O contador
 * precisa de tudo categorizado para fechar o mês, por isso uma conta lançada sem
 * categoria fica como {@link #SEM_CATEGORIA} e aparece nas pendências do Financeiro.</p>
 */
public enum CategoriaDespesa {

    /** Ingredientes comprados dos fornecedores. */
    INSUMOS("Insumos"),
    /** Caixas, potes, fitas e etiquetas. */
    EMBALAGENS("Embalagens"),
    /** Aluguel da loja. */
    ALUGUEL("Aluguel"),
    /** Conta de água. */
    AGUA("Água"),
    /** Conta de energia elétrica. */
    ENERGIA("Energia"),
    /** Botijões de gás. */
    GAS("Gás"),
    /** Internet e telefone. */
    INTERNET("Internet"),
    /** Salários dos funcionários. */
    SALARIOS("Salários"),
    /** Retirada dos sócios. */
    PRO_LABORE("Pró-labore"),
    /** Diárias de motoboy e custos de entrega. */
    ENTREGAS("Entregas"),
    /** DAS do Simples Nacional e outras guias. */
    IMPOSTOS("Impostos"),
    /** Qualquer outra despesa da loja. */
    OUTRAS("Outras despesas"),
    /** Ainda falta escolher a categoria. */
    SEM_CATEGORIA("Sem categoria");

    private final String rotulo;

    CategoriaDespesa(String rotulo) {
        this.rotulo = rotulo;
    }

    /**
     * Nome para mostrar na tela.
     *
     * @return o nome da categoria, ex.: "Pró-labore"
     */
    public String getRotulo() {
        return rotulo;
    }

    /**
     * O nome para mostrar, para a categoria aparecer certa numa lista de escolha.
     *
     * @return o mesmo que {@link #getRotulo()}
     */
    @Override
    public String toString() {
        return rotulo;
    }
}

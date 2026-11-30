package coreerp.insumo;

/**
 * O que o ajuste manual faz no estoque. Todo ajuste precisa de motivo e fica no log de auditoria
 * (RF18).
 */
public enum TipoDeAjuste {

    /** Sobrou na contagem física: soma no estoque. */
    PARA_MAIS("Ajuste para mais (sobrou na contagem)"),

    /** Faltou na contagem física: tira do estoque. */
    PARA_MENOS("Ajuste para menos (faltou na contagem)"),

    /** Estragou, venceu ou caiu: tira do estoque como perda. */
    PERDA("Perda (estragou, venceu, caiu)");

    private final String nomeExibicao;

    TipoDeAjuste(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    /**
     * O nome que a tela mostra.
     *
     * @return ex.: "Perda (estragou, venceu, caiu)"
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }

    @Override
    public String toString() {
        return nomeExibicao;
    }
}

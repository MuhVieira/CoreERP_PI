package coreerp.dashboard.service;

/**
 * Dá acesso ao {@link CenarioDoResultado} para os testes de outros pacotes.
 */
public final class CenarioDoResultadoPublico {

    private CenarioDoResultadoPublico() {
    }

    /**
     * O service do resultado com os dados do cenário.
     *
     * @return o service
     */
    public static ResultadoService service() {
        return new CenarioDoResultado().service();
    }
}

package coreerp.fiscal.remoto;

import coreerp.fiscal.FiscalRemoto;
import coreerp.fiscal.NotaFiscalDTO;
import coreerp.fiscal.ResumoFiscalDTO;
import coreerp.fiscal.service.FiscalService;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A parte fiscal pela rede (implementa o {@link FiscalRemoto} do {@code shared}).
 */
public class FiscalRemotoImpl implements FiscalRemoto {

    private final FiscalService fiscal;

    /**
     * Cria a implementação.
     *
     * @param fiscal o service fiscal
     */
    public FiscalRemotoImpl(FiscalService fiscal) {
        this.fiscal = fiscal;
    }

    @Override
    public ResumoFiscalDTO resumo(LocalDate inicio, LocalDate fim, BigDecimal aliquota) {
        return fiscal.resumo(inicio, fim, aliquota);
    }

    @Override
    public NotaFiscalDTO emitirNota(int idPedido) {
        return fiscal.emitirNota(idPedido);
    }
}

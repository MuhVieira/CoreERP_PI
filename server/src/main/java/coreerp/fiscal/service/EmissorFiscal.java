package coreerp.fiscal.service;

import coreerp.fiscal.NotaFiscalDTO;
import coreerp.pedido.model.Pedido;

/**
 * Quem emite a nota de verdade (RF21): a integração com a SEFAZ ou com um serviço de notas.
 *
 * <p>Ainda não há implementação: emitir exige certificado digital e credenciamento. O servidor usa
 * {@link #NENHUM} até lá.</p>
 */
@FunctionalInterface
public interface EmissorFiscal {

    /** O emissor de quando nada está ligado: recusa a emissão com uma mensagem clara. */
    EmissorFiscal NENHUM = pedido -> {
        throw new UnsupportedOperationException("A emissão de nota ainda não está ligada a um emissor (SEFAZ).");
    };

    /**
     * Emite a nota de um pedido.
     *
     * @param pedido o pedido, já conferido
     * @return a nota autorizada
     */
    NotaFiscalDTO emitir(Pedido pedido);
}

package coreerp.importacao;

import java.io.Serializable;

/**
 * Um problema numa linha do CSV (RF19).
 *
 * @param linha    o número da linha no arquivo (a 1 é o cabeçalho)
 * @param mensagem o que corrigir, para o operador
 */
public record ErroDeImportacaoDTO(int linha, String mensagem) implements Serializable {
}

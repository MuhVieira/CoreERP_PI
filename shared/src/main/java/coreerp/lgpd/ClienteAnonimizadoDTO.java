package coreerp.lgpd;

import java.io.Serializable;

/**
 * O resultado da anonimização de um cliente (RNF03).
 *
 * @param idCliente          o cliente anonimizado
 * @param nomeNovo           o nome que ficou no lugar do original
 * @param telefonesRemovidos quantos telefones foram apagados
 * @param enderecosTrocados  quantos endereços tiveram a rua, o número e o complemento trocados
 */
public record ClienteAnonimizadoDTO(int idCliente, String nomeNovo, int telefonesRemovidos, int enderecosTrocados)
        implements Serializable {
}

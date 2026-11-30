package coreerp.cliente;

import java.io.Serializable;

/**
 * O cadastro rápido de um cliente, feito no novo pedido (RF11, RNF03): nome, telefone e o CPF ou
 * CNPJ que o banco exige.
 *
 * @param nome     o nome do cliente (ou a razão social, se for empresa)
 * @param cpfCnpj  o CPF ou o CNPJ, com ou sem pontuação
 * @param telefone o telefone com o DDD, com ou sem pontuação
 */
public record NovoClienteDTO(String nome, String cpfCnpj, String telefone) implements Serializable {
}

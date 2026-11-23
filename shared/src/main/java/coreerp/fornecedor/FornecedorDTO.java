package coreerp.fornecedor;

import coreerp.financeiro.CategoriaDespesa;

import java.io.Serializable;

/**
 * O que a tela manda para o servidor
 *
 * @param name   nome do fornecedor
 * @param cpfCnpj  cnpj/cpf do fornecedor
 * @param email   email do fornecedor
 */

public record FornecedorDTO (String name, String cpfCnpj, String email) implements Serializable {
}

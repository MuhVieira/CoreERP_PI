package coreerp.fornecedor;

import java.io.Serializable;
import java.util.List;

/**
 * Os dados de um fornecedor que passam pela rede entre a estação e o servidor.
 *
 * @param idFornecedor o identificador do fornecedor, ou 0 se ainda não foi cadastrado
 * @param nome         o nome do fornecedor
 * @param cpfCnpj      o CPF ou CNPJ do fornecedor
 * @param email        o e-mail do fornecedor, ou {@code null}
 * @param telefones    os telefones do fornecedor, com o DDD
 */
public record FornecedorDTO(int idFornecedor, String nome, String cpfCnpj, String email,
                            List<String> telefones) implements Serializable {

    /**
     * Guarda uma cópia da lista de telefones, sem permitir alteração; {@code null} vira lista vazia.
     */
    public FornecedorDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
    }
}

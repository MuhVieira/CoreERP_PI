package coreerp.fornecedor;

import java.io.Serializable;
import java.util.List;

/**
 * O que a tela manda para cadastrar um fornecedor.
 *
 * @param nome      o nome ou a razão social
 * @param cpfCnpj   o CPF ou o CNPJ, com ou sem pontuação
 * @param email     o e-mail, ou vazio
 * @param telefones os telefones com o DDD, com ou sem pontuação
 */
public record NovoFornecedorDTO(String nome, String cpfCnpj, String email, List<String> telefones)
        implements Serializable {

    /** Copia a lista de telefones, para o registro não mudar depois de criado. */
    public NovoFornecedorDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
    }
}

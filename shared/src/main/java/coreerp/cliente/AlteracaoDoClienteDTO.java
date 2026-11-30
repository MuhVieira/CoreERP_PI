package coreerp.cliente;

import java.io.Serializable;
import java.util.List;

/**
 * A alteração do cadastro de um cliente pela ficha (M04, RF11).
 *
 * @param nome               o nome
 * @param cpfCnpj            o CPF ou o CNPJ
 * @param telefones          todos os telefones que ficam (pelo menos um, RN09); os que saírem da lista são apagados
 * @param enderecosRemovidos os endereços que saem do cadastro; endereço já usado em pedido não pode sair
 */
public record AlteracaoDoClienteDTO(String nome, String cpfCnpj, List<String> telefones,
                                    List<Integer> enderecosRemovidos) implements Serializable {

    /** Guarda cópias das listas, que nunca ficam nulas. */
    public AlteracaoDoClienteDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
        enderecosRemovidos = enderecosRemovidos == null ? List.of() : List.copyOf(enderecosRemovidos);
    }
}

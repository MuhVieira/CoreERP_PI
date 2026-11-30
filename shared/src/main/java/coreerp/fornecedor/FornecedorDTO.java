package coreerp.fornecedor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Um fornecedor como a tela de fornecedores mostra: o cadastro e o que já foi comprado dele, pelas
 * entradas de compra do estoque.
 *
 * @param idFornecedor o identificador no banco
 * @param nome         o nome ou a razão social
 * @param cpfCnpj      o CPF ou o CNPJ, só os dígitos
 * @param email        o e-mail, ou {@code null}
 * @param telefones    os telefones, só os dígitos
 * @param insumos      os insumos que já entraram no estoque comprados dele, em ordem alfabética
 * @param comprasNoMes o total das entradas de compra do mês corrente (quantidade × custo pago)
 * @param ultimaCompra a data e a hora da última entrada de compra, ou {@code null}
 */
public record FornecedorDTO(int idFornecedor, String nome, String cpfCnpj, String email, List<String> telefones,
                            List<String> insumos, BigDecimal comprasNoMes, LocalDateTime ultimaCompra)
        implements Serializable {

    /** Copia as listas, para o registro não mudar depois de criado. */
    public FornecedorDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
        insumos = insumos == null ? List.of() : List.copyOf(insumos);
    }
}

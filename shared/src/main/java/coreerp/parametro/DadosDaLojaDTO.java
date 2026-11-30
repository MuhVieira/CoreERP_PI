package coreerp.parametro;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Os dados da loja que o usuário Administrativo configura na aba Loja (M12, RF14).
 *
 * <p>O imposto estimado entra no resumo fiscal do Financeiro (RF21), a margem mínima marca os
 * produtos com margem baixa e a capacidade diária limita quantas encomendas a cozinha aceita para
 * o mesmo dia (RF12, CT05).</p>
 *
 * @param nome             o nome da loja
 * @param cnpj             o CNPJ, só os dígitos, ou vazio
 * @param telefone         o telefone ou WhatsApp, só os dígitos, ou vazio
 * @param endereco         o endereço da loja, ou vazio
 * @param regimeTributario o regime tributário, como "Simples Nacional"
 * @param impostoEstimado  o percentual do imposto estimado sobre a venda, de 0 a 100
 * @param margemMinima     a margem mínima dos produtos, em percentual, de 0 a 100
 * @param capacidadeDiaria quantas encomendas a cozinha aceita para o mesmo dia; {@code 0} é sem limite
 */
public record DadosDaLojaDTO(String nome, String cnpj, String telefone, String endereco, String regimeTributario,
                             BigDecimal impostoEstimado, BigDecimal margemMinima, int capacidadeDiaria)
        implements Serializable {
}

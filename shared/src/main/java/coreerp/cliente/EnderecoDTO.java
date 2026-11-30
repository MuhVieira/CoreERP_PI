package coreerp.cliente;

import java.io.Serializable;

/**
 * Um endereço de um cliente (M04), como o novo pedido mostra para escolher a entrega.
 *
 * @param id          o identificador do endereço, o que vai no {@code NovoPedidoDTO}
 * @param cep         o CEP, só com os 8 dígitos
 * @param rua         a rua
 * @param numero      o número, que pode ter letras ("123A", "S/N")
 * @param complemento o complemento, ou {@code null}
 * @param bairro      o bairro
 * @param cidade      a cidade
 * @param uf          a sigla do estado
 */
public record EnderecoDTO(int id, String cep, String rua, String numero, String complemento, String bairro,
                          String cidade, String uf) implements Serializable {

    /**
     * O endereço numa linha, como aparece no pedido.
     *
     * @return ex.: {@code "Rua Pedro Gonçalves, 120 - Apto 42 - Centro, Indaiatuba/SP"}
     */
    public String porExtenso() {
        StringBuilder texto = new StringBuilder().append(rua).append(", ").append(numero);
        if (complemento != null && !complemento.isBlank()) {
            texto.append(" - ").append(complemento.trim());
        }
        return texto.append(" - ").append(bairro).append(", ").append(cidade).append('/').append(uf).toString();
    }
}

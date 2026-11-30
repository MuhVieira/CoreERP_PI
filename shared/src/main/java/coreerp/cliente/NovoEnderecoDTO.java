package coreerp.cliente;

import java.io.Serializable;

/**
 * Um endereço novo para um cliente já cadastrado, como o novo pedido monta na entrega.
 *
 * <p>Os campos podem chegar com pontuação (CEP com traço) e espaços nas pontas: o servidor
 * confere e grava no formato do banco.</p>
 *
 * @param cep         o CEP, com ou sem traço
 * @param rua         a rua
 * @param numero      o número ("S/N" quando não tiver)
 * @param complemento o complemento, ou {@code null}/vazio
 * @param bairro      o bairro
 * @param cidade      a cidade
 * @param uf          a sigla do estado
 */
public record NovoEnderecoDTO(String cep, String rua, String numero, String complemento, String bairro,
                              String cidade, String uf) implements Serializable {
}

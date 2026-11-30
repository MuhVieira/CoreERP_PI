package coreerp.lgpd.service;

import java.time.LocalDate;
import java.util.List;

/**
 * Os dados pessoais de um cliente, como a anonimização lê e grava (RNF03).
 *
 * @param nome           o nome
 * @param cpfCnpj        o CPF ou CNPJ, só com os dígitos
 * @param dataNascimento a data de nascimento, ou {@code null}
 * @param telefones      os telefones, só com os dígitos
 * @param enderecos      os endereços
 */
public record DadosPessoais(String nome, String cpfCnpj, LocalDate dataNascimento, List<String> telefones,
                            List<Endereco> enderecos) {

    /**
     * Guarda cópias das listas.
     */
    public DadosPessoais {
        telefones = List.copyOf(telefones);
        enderecos = List.copyOf(enderecos);
    }

    /**
     * Um endereço do cliente. O identificador é mantido, porque pedidos antigos apontam para ele.
     *
     * @param idEndereco  o identificador
     * @param cep         o CEP, só com os 8 dígitos
     * @param rua         a rua
     * @param numero      o número
     * @param complemento o complemento, ou {@code null}
     * @param bairro      o bairro
     * @param cidade      a cidade
     * @param uf          a sigla do estado
     */
    public record Endereco(int idEndereco, String cep, String rua, String numero, String complemento, String bairro,
                           String cidade, String uf) {
    }
}

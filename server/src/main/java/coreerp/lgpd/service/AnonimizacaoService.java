package coreerp.lgpd.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.lgpd.ClienteAnonimizadoDTO;
import coreerp.lgpd.LgpdRemoto;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Anonimiza um cliente pela LGPD (RNF03), sem apagar os pedidos.
 *
 * <p>O que muda:</p>
 * <ul>
 *   <li>nome: "Cliente anonimizado #id";</li>
 *   <li>CPF/CNPJ: 14 dígitos começando com 9 e terminando no identificador (o banco exige 11 ou 14
 *       dígitos e não deixa repetir, então o valor é único e não é um CNPJ válido);</li>
 *   <li>data de nascimento: apagada;</li>
 *   <li>telefones: apagados (o cliente deixa de ser achado pelo telefone, RN09);</li>
 *   <li>endereços: rua "Endereço anonimizado", número "S/N", sem complemento e bairro "-"; ficam a
 *       cidade, a UF e os 5 primeiros dígitos do CEP, que servem para estatística e não identificam
 *       a pessoa. O identificador do endereço não muda, porque os pedidos apontam para ele.</li>
 * </ul>
 * <p>A auditoria recebe quem pediu e a ação, como as outras ações críticas (RF18).</p>
 */
public class AnonimizacaoService {

    /** O começo do nome de um cliente anonimizado. */
    public static final String NOME_ANONIMO = LgpdRemoto.NOME_ANONIMO;

    private final CadastroParaAnonimizar cadastro;
    private final BiConsumer<Integer, String> auditoria;

    /**
     * Cria o service.
     *
     * @param cadastro  onde ler e gravar os dados do cliente
     * @param auditoria registra a ação: recebe o funcionário e o texto da ação
     */
    public AnonimizacaoService(CadastroParaAnonimizar cadastro, BiConsumer<Integer, String> auditoria) {
        this.cadastro = cadastro;
        this.auditoria = auditoria;
    }

    /**
     * Anonimiza um cliente.
     *
     * @param idCliente     o cliente
     * @param idFuncionario quem pediu
     * @return o que foi trocado
     * @throws RegraDeNegocioException se o cliente não existir ou já estiver anonimizado
     */
    public ClienteAnonimizadoDTO anonimizar(int idCliente, int idFuncionario) {
        DadosPessoais original = cadastro.ler(idCliente);
        if (original == null) {
            throw new RegraDeNegocioException("O cliente #" + idCliente + " não foi encontrado.");
        }
        if (original.nome().startsWith(NOME_ANONIMO)) {
            throw new RegraDeNegocioException("O cliente #" + idCliente + " já foi anonimizado.");
        }
        DadosPessoais anonimos = anonimos(idCliente, original);
        cadastro.substituir(idCliente, anonimos);
        auditoria.accept(idFuncionario, "Anonimizou os dados pessoais do cliente #" + idCliente + " (LGPD)");
        return new ClienteAnonimizadoDTO(idCliente, anonimos.nome(), original.telefones().size(), original.enderecos().size());
    }

    /**
     * Monta os dados anônimos de um cliente, sem gravar.
     *
     * @param idCliente o cliente
     * @param original  os dados de hoje
     * @return os dados que ficam no lugar
     */
    static DadosPessoais anonimos(int idCliente, DadosPessoais original) {
        List<DadosPessoais.Endereco> enderecos = new ArrayList<>();
        for (DadosPessoais.Endereco e : original.enderecos()) {
            enderecos.add(new DadosPessoais.Endereco(e.idEndereco(), e.cep().substring(0, 5) + "000",
                    "Endereço anonimizado", "S/N", null, "-", e.cidade(), e.uf()));
        }
        return new DadosPessoais(NOME_ANONIMO + idCliente, documentoAnonimo(idCliente), null, List.of(), enderecos);
    }

    /**
     * O CPF/CNPJ que fica no lugar do original: 14 dígitos, "9" e o identificador com zeros à
     * esquerda. É único por cliente e não passa no dígito verificador.
     *
     * @param idCliente o cliente
     * @return ex.: {@code "90000000000042"}
     */
    static String documentoAnonimo(int idCliente) {
        return "9" + String.format("%013d", idCliente);
    }
}

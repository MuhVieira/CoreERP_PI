package coreerp.parametro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.service.TaxasDePagamento;
import coreerp.comum.Documentos;
import coreerp.parametro.DadosDaLojaDTO;
import coreerp.parametro.dao.ParametrosDAO;
import coreerp.pedido.service.ParametrosDoPedido;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioDAO;
import coreerp.usuario.model.Funcionario;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Regras dos parâmetros que o usuário Administrativo muda sem alterar o código (M12, RF14).
 *
 * <p>Cuida do percentual do sinal e do valor a partir do qual a encomenda é grande (RN02) e da
 * taxa de cada forma de pagamento (D3) e dos dados da loja, com a capacidade diária da cozinha
 * (RF12). Só o gerente (papel Administrativo) ou o Super Admin muda.
 * O {@code PedidoService} consulta {@link #parametrosDoPedido()} e o {@code PagamentoService}
 * consulta {@link #taxasDePagamento()} a cada regra, então o valor novo vale no próximo pedido ou
 * pagamento, sem reiniciar o servidor.</p>
 *
 * <p>O momento da baixa de estoque (ao entrar em produção, RN03) e o que cada papel acessa (RN01)
 * ficam fixos no código.</p>
 */
public class ParametroService {

    private static final BigDecimal CEM = new BigDecimal("100");

    /** Os dados da loja enquanto ninguém grava outros. */
    public static final DadosDaLojaDTO LOJA_PADRAO = new DadosDaLojaDTO("Sabor & Magia Confeitaria", "", "", "",
            "Simples Nacional", new BigDecimal("6"), new BigDecimal("55"), 10);

    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DO_ENDERECO = 150;
    private static final int TAMANHO_DO_REGIME = 40;
    private static final int CAPACIDADE_MAXIMA = 999;
    private static final String NOME = ParametrosDAO.PREFIXO_DA_LOJA + "nome";
    private static final String CNPJ = ParametrosDAO.PREFIXO_DA_LOJA + "cnpj";
    private static final String TELEFONE = ParametrosDAO.PREFIXO_DA_LOJA + "telefone";
    private static final String ENDERECO = ParametrosDAO.PREFIXO_DA_LOJA + "endereco";
    private static final String REGIME = ParametrosDAO.PREFIXO_DA_LOJA + "regimeTributario";
    private static final String IMPOSTO = ParametrosDAO.PREFIXO_DA_LOJA + "impostoEstimado";
    private static final String MARGEM = ParametrosDAO.PREFIXO_DA_LOJA + "margemMinima";
    private static final String CAPACIDADE = ParametrosDAO.PREFIXO_DA_LOJA + "capacidadeDiaria";

    private final ParametrosDAO dao;
    private final FuncionarioDAO funcionarios;

    /**
     * Cria o service de parâmetros.
     *
     * @param dao          onde os parâmetros são gravados
     * @param funcionarios de onde vem o papel de quem pede a mudança
     */
    public ParametroService(ParametrosDAO dao, FuncionarioDAO funcionarios) {
        this.dao = dao;
        this.funcionarios = funcionarios;
    }

    /**
     * Devolve os parâmetros dos pedidos que valem agora: o percentual do sinal e o valor da grande
     * encomenda gravados ou, se ninguém mudou, os padrões ({@link ParametrosDoPedido#padrao()}).
     *
     * @return os parâmetros atuais
     * @throws RegraDeNegocioException se algum valor gravado não puder ser lido
     */
    public ParametrosDoPedido parametrosDoPedido() {
        ParametrosDoPedido padrao = ParametrosDoPedido.padrao();
        BigDecimal percentual = dao.buscarPercentualSinal();
        BigDecimal valorMinimo = dao.buscarNumero(ParametrosDAO.VALOR_MINIMO_GRANDE_ENCOMENDA);
        return new ParametrosDoPedido(percentual != null ? percentual : padrao.percentualSinal(),
                valorMinimo != null ? valorMinimo : padrao.valorMinimoGrandeEncomenda());
    }

    /**
     * Devolve a taxa de cada forma de pagamento que vale agora: a gravada pelo gerente ou, se ninguém
     * mudou, a padrão ({@link TaxasDePagamento#padrao()}).
     *
     * @return as taxas atuais
     * @throws RegraDeNegocioException se alguma taxa gravada não puder ser lida
     */
    public TaxasDePagamento taxasDePagamento() {
        Map<FormaPagamento, BigDecimal> taxas = new EnumMap<>(TaxasDePagamento.padrao().percentuais());
        for (FormaPagamento forma : FormaPagamento.values()) {
            BigDecimal gravada = dao.buscarNumero(ParametrosDAO.taxaDe(forma.name()));
            if (gravada != null) {
                taxas.put(forma, gravada);
            }
        }
        return new TaxasDePagamento(taxas);
    }

    /**
     * Muda o valor a partir do qual a encomenda é grande e pede sinal antes da produção (RN02, RF14).
     *
     * @param idQuemPede o identificador do funcionário logado, que precisa ser Administrativo ou
     *                   Super Admin no banco
     * @param valor      o valor novo em reais, com até 2 casas; {@code 0} faz toda encomenda pedir sinal
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, ou se o
     *         valor faltar, for negativo ou tiver mais de 2 casas
     */
    public void alterarValorMinimoGrandeEncomenda(int idQuemPede, BigDecimal valor) {
        conferirQuemPede(idQuemPede, "o valor da grande encomenda");
        if (valor == null) {
            throw new RegraDeNegocioException("Informe o valor a partir do qual a encomenda é grande.");
        }
        if (valor.signum() < 0) {
            throw new RegraDeNegocioException("O valor da grande encomenda não pode ser negativo.");
        }
        if (valor.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("O valor da grande encomenda deve ter no máximo 2 casas depois da vírgula.");
        }
        dao.salvarNumero(ParametrosDAO.VALOR_MINIMO_GRANDE_ENCOMENDA, valor.setScale(2));
    }

    /**
     * Muda a taxa de uma forma de pagamento (D3, RF14). Vale a partir do próximo pagamento
     * registrado; os já gravados mantêm a taxa da época.
     *
     * @param idQuemPede o identificador do funcionário logado, que precisa ser Administrativo ou
     *                   Super Admin no banco
     * @param forma      a forma de pagamento
     * @param percentual a taxa nova, de 0 a 100, com até 2 casas (ex.: {@code 3.15})
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se faltar a
     *         forma ou a taxa, ou se a taxa estiver fora de 0 a 100 ou tiver mais de 2 casas
     */
    public void alterarTaxaDePagamento(int idQuemPede, FormaPagamento forma, BigDecimal percentual) {
        conferirQuemPede(idQuemPede, "as taxas de pagamento");
        if (forma == null) {
            throw new RegraDeNegocioException("Escolha a forma de pagamento.");
        }
        if (percentual == null) {
            throw new RegraDeNegocioException("Informe a taxa de " + forma.getNomeExibicao() + ".");
        }
        if (percentual.signum() < 0 || percentual.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("A taxa de " + forma.getNomeExibicao() + " deve ficar entre 0 e 100%.");
        }
        if (percentual.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("A taxa deve ter no máximo 2 casas depois da vírgula.");
        }
        dao.salvarNumero(ParametrosDAO.taxaDe(forma.name()), percentual.stripTrailingZeros());
    }

    private void conferirQuemPede(int idQuemPede, String oQue) {
        Funcionario quemPede = funcionarios.buscarPorId(idQuemPede);
        if (quemPede == null
                || (quemPede.getPapel() != Papel.ADMINISTRATIVO && quemPede.getPapel() != Papel.SUPER_ADMIN)) {
            throw new RegraDeNegocioException("Só um usuário Administrativo pode alterar " + oQue + ".");
        }
    }

    /**
     * Muda o percentual do sinal da grande encomenda (RN02, RF14).
     *
     * @param idQuemPede o identificador do funcionário logado, que precisa ser Administrativo ou
     *                   Super Admin no banco
     * @param percentual o percentual novo, de 0 a 100, com até 2 casas (ex.: {@code 30})
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se o
     *         percentual faltar, estiver fora de 0 a 100 ou tiver mais de 2 casas
     */
    public void alterarPercentualSinal(int idQuemPede, BigDecimal percentual) {
        conferirQuemPede(idQuemPede, "o percentual do sinal");
        if (percentual == null) {
            throw new RegraDeNegocioException("Informe o percentual do sinal.");
        }
        if (percentual.signum() < 0 || percentual.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("O percentual do sinal deve ficar entre 0 e 100.");
        }
        if (percentual.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("O percentual do sinal deve ter no máximo 2 casas depois da vírgula.");
        }
        dao.salvarPercentualSinal(percentual.stripTrailingZeros());
    }

    /**
     * Os dados da loja que valem agora; o que ninguém gravou vem de {@link #LOJA_PADRAO}.
     *
     * @return os dados da loja
     * @throws RegraDeNegocioException se um número gravado no arquivo não for número
     */
    public DadosDaLojaDTO dadosDaLoja() {
        return new DadosDaLojaDTO(texto(NOME, LOJA_PADRAO.nome()), texto(CNPJ, LOJA_PADRAO.cnpj()),
                texto(TELEFONE, LOJA_PADRAO.telefone()), texto(ENDERECO, LOJA_PADRAO.endereco()),
                texto(REGIME, LOJA_PADRAO.regimeTributario()), numero(IMPOSTO, LOJA_PADRAO.impostoEstimado()),
                numero(MARGEM, LOJA_PADRAO.margemMinima()),
                numero(CAPACIDADE, BigDecimal.valueOf(LOJA_PADRAO.capacidadeDiaria())).intValue());
    }

    /**
     * Quantas encomendas a cozinha aceita para o mesmo dia (RF12).
     *
     * @return a capacidade diária; {@code 0} é sem limite
     */
    public int capacidadeDiaria() {
        return dadosDaLoja().capacidadeDiaria();
    }

    /**
     * Grava os dados da loja de uma vez (RF14).
     *
     * @param idQuemPede o funcionário logado, que precisa ser Administrativo ou Super Admin
     * @param dados      os dados novos
     * @return os dados como ficaram gravados
     * @throws RegraDeNegocioException se quem pede não puder, se faltar o nome, se o CNPJ ou o telefone
     *                                 não forem válidos, se o imposto ou a margem estiverem fora de 0 a
     *                                 100 ou se a capacidade estiver fora de 0 a 999
     */
    public DadosDaLojaDTO alterarDadosDaLoja(int idQuemPede, DadosDaLojaDTO dados) {
        conferirQuemPede(idQuemPede, "os dados da loja");
        if (dados == null) {
            throw new RegraDeNegocioException("Os dados da loja não foram informados.");
        }
        String nome = limpo(dados.nome());
        if (nome.isEmpty()) {
            throw new RegraDeNegocioException("Preencha o nome da loja.");
        }
        limitar(nome, TAMANHO_DO_NOME, "O nome da loja");
        String cnpj = Documentos.digitos(limpo(dados.cnpj()));
        if (!cnpj.isEmpty() && (cnpj.length() != Documentos.DIGITOS_DO_CNPJ || !Documentos.cnpjValido(cnpj))) {
            throw new RegraDeNegocioException("O CNPJ da loja não é válido: confira os dígitos.");
        }
        String telefone = limpo(dados.telefone());
        if (!telefone.isEmpty()) {
            String problema = Documentos.problemaNoTelefone(telefone);
            if (problema != null) {
                throw new RegraDeNegocioException(problema);
            }
            telefone = Documentos.digitos(telefone);
        }
        String endereco = limpo(dados.endereco());
        limitar(endereco, TAMANHO_DO_ENDERECO, "O endereço da loja");
        String regime = limpo(dados.regimeTributario());
        limitar(regime, TAMANHO_DO_REGIME, "O regime tributário");
        BigDecimal imposto = percentual(dados.impostoEstimado(), "O imposto estimado");
        BigDecimal margem = percentual(dados.margemMinima(), "A margem mínima");
        if (dados.capacidadeDiaria() < 0 || dados.capacidadeDiaria() > CAPACIDADE_MAXIMA) {
            throw new RegraDeNegocioException("A capacidade da cozinha deve ficar entre 0 (sem limite) e "
                    + CAPACIDADE_MAXIMA + " encomendas por dia.");
        }
        Map<String, String> valores = new LinkedHashMap<>();
        valores.put(NOME, nome);
        valores.put(CNPJ, cnpj);
        valores.put(TELEFONE, telefone);
        valores.put(ENDERECO, endereco);
        valores.put(REGIME, regime);
        valores.put(IMPOSTO, imposto.toPlainString());
        valores.put(MARGEM, margem.toPlainString());
        valores.put(CAPACIDADE, Integer.toString(dados.capacidadeDiaria()));
        dao.salvarTextos(valores);
        return dadosDaLoja();
    }

    private String texto(String nome, String padrao) {
        String gravado = dao.buscarTexto(nome);
        return gravado == null ? padrao : gravado;
    }

    private BigDecimal numero(String nome, BigDecimal padrao) {
        String gravado = dao.buscarTexto(nome);
        if (gravado == null || gravado.isBlank()) {
            return padrao;
        }
        try {
            return new BigDecimal(gravado.trim());
        } catch (NumberFormatException e) {
            throw new RegraDeNegocioException("O dado da loja " + nome + " gravado no servidor não é número: "
                    + gravado + ".");
        }
    }

    private static String limpo(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private static void limitar(String texto, int tamanho, String oQue) {
        if (texto.length() > tamanho) {
            throw new RegraDeNegocioException(oQue + " pode ter no máximo " + tamanho + " caracteres.");
        }
    }

    private static BigDecimal percentual(BigDecimal valor, String oQue) {
        if (valor == null) {
            throw new RegraDeNegocioException("Informe " + oQue.toLowerCase(Locale.ROOT) + ".");
        }
        if (valor.signum() < 0 || valor.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException(oQue + " deve ficar entre 0 e 100%.");
        }
        if (valor.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException(oQue + " deve ter no máximo 2 casas depois da vírgula.");
        }
        return valor.stripTrailingZeros().scale() < 0 ? valor.setScale(0) : valor.stripTrailingZeros();
    }
}

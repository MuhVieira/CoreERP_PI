package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.dao.ContaPagarDAO;
import coreerp.financeiro.model.ContaPagar;
import coreerp.usuario.dao.FuncionarioDAO;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Regras das contas a pagar (M08, RF03): lançar, pagar e cancelar.
 *
 * <p>Cada mudança fica no log de auditoria com quem fez (RF18). O setor da despesa, obrigatório no
 * banco, vem da categoria ({@link #nomeDoSetor}).</p>
 */
public class ContaPagarService {

    private static final String TABELA = "despesa";

    private final ContaPagarDAO dao;
    private final FuncionarioDAO funcionarios;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param dao          onde as contas ficam guardadas
     * @param funcionarios de onde vêm quem lança a despesa e os setores
     * @param relogio      de onde vem a data de hoje
     */
    public ContaPagarService(ContaPagarDAO dao, FuncionarioDAO funcionarios, Clock relogio) {
        this.dao = dao;
        this.funcionarios = funcionarios;
        this.relogio = relogio;
    }

    /**
     * Lança uma despesa nova, pendente.
     *
     * @param idQuemLanca quem está lançando
     * @param descricao   o que é a conta (até {@value ContaPagar#TAMANHO_DA_DESCRICAO} letras)
     * @param favorecido  quem recebe o pagamento, ou {@code null}
     * @param categoria   a categoria; {@code null} vira {@link CategoriaDespesa#SEM_CATEGORIA}
     * @param valor       o valor, maior que zero
     * @param vencimento  a data de vencimento
     * @param comprovante o nome do arquivo do comprovante, ou {@code null}
     * @return a conta lançada, com o identificador
     * @throws RegraDeNegocioException se faltar a descrição, o valor ou o vencimento, se a descrição for
     *                                 longa demais, ou se o usuário ou o setor não estiverem cadastrados
     */
    public ContaPagar lancar(long idQuemLanca, String descricao, String favorecido, CategoriaDespesa categoria,
                             BigDecimal valor, LocalDate vencimento, String comprovante) {
        if (vazio(descricao)) {
            throw new RegraDeNegocioException("Informe a descrição da despesa.");
        }
        if (descricao.trim().length() > ContaPagar.TAMANHO_DA_DESCRICAO) {
            throw new RegraDeNegocioException("A descrição da despesa pode ter até "
                    + ContaPagar.TAMANHO_DA_DESCRICAO + " letras.");
        }
        if (valor == null || valor.signum() <= 0) {
            throw new RegraDeNegocioException("O valor da despesa deve ser maior que zero.");
        }
        if (vencimento == null) {
            throw new RegraDeNegocioException("Informe a data de vencimento da despesa.");
        }
        Funcionario quem = buscarFuncionario(idQuemLanca);
        CategoriaDespesa daConta = categoria == null ? CategoriaDespesa.SEM_CATEGORIA : categoria;
        ContaPagar conta = new ContaPagar(descricao.trim(), vazio(favorecido) ? null : favorecido.trim(),
                daConta, valor, vencimento);
        if (!vazio(comprovante)) {
            conta.setComprovante(comprovante.trim());
        }
        conta.definirResponsaveis(idDoSetor(nomeDoSetor(daConta)), quem.getIdFuncionario());
        dao.salvar(conta, registro(quem, "Lançou a despesa " + conta.getDescricao() + " de R$ " + valor.toPlainString()));
        return conta;
    }

    /**
     * Marca uma conta como paga hoje.
     *
     * @param idQuemPaga     quem está registrando o pagamento
     * @param idConta        a conta
     * @param formaPagamento como foi paga
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir, já estiver paga ou cancelada, se faltar a
     *                                 forma ou se o usuário não estiver cadastrado
     */
    public ContaPagar pagar(long idQuemPaga, long idConta, String formaPagamento) {
        ContaPagar conta = buscarExistente(idConta);
        if (vazio(formaPagamento)) {
            throw new RegraDeNegocioException("Informe como a conta foi paga (ex.: Pix, boleto).");
        }
        Funcionario quem = buscarFuncionario(idQuemPaga);
        conta.pagar(hoje(), formaPagamento.trim());
        dao.atualizar(conta, registro(quem, "Alteração de status de despesa para PAGA: " + conta.getDescricao()));
        return conta;
    }

    /**
     * Cancela uma conta lançada errado. Ela continua na lista, com o motivo.
     *
     * @param idQuemCancela quem está cancelando
     * @param idConta       a conta
     * @param motivo        por que está sendo cancelada
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir ou não estiver pendente, se faltar o motivo
     *                                 ou se o usuário não estiver cadastrado
     */
    public ContaPagar cancelar(long idQuemCancela, long idConta, String motivo) {
        ContaPagar conta = buscarExistente(idConta);
        if (vazio(motivo)) {
            throw new RegraDeNegocioException("Informe o motivo do cancelamento.");
        }
        Funcionario quem = buscarFuncionario(idQuemCancela);
        conta.cancelar(motivo.trim());
        dao.atualizar(conta, registro(quem, "Alteração de status de despesa para CANCELADA: "
                + conta.getDescricao() + " (" + motivo.trim() + ")"));
        return conta;
    }

    /**
     * Lista todas as contas a pagar.
     *
     * @return as contas, inclusive as pagas e as canceladas
     */
    public List<ContaPagar> listarTodas() {
        return dao.listarTodas();
    }

    /**
     * Soma o que foi pago em despesas num período, para os gastos gerais do painel (RF16).
     *
     * @param inicio primeiro dia
     * @param fim    último dia
     * @return a soma das contas pagas com a data do pagamento dentro do período
     */
    public BigDecimal pagoNoPeriodo(LocalDate inicio, LocalDate fim) {
        BigDecimal soma = BigDecimal.ZERO;
        for (ContaPagar conta : dao.listarTodas()) {
            LocalDate pagaEm = conta.getPagaEm();
            if (pagaEm != null && !pagaEm.isBefore(inicio) && !pagaEm.isAfter(fim)) {
                soma = soma.add(conta.getValor());
            }
        }
        return soma;
    }

    /**
     * Devolve a data de hoje pelo relógio do servidor.
     *
     * @return hoje
     */
    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    /**
     * Diz em qual setor da loja (tabela {@code setor}) entra a despesa de cada categoria.
     *
     * @param categoria a categoria
     * @return o nome do setor: "Entrega" para entregas, "Estoque" para insumos e embalagens,
     *         "Produção" para o gás e "Administrativo" para o resto
     */
    public static String nomeDoSetor(CategoriaDespesa categoria) {
        return switch (categoria) {
            case ENTREGAS -> "Entrega";
            case INSUMOS, EMBALAGENS -> "Estoque";
            case GAS -> "Produção";
            default -> "Administrativo";
        };
    }

    private int idDoSetor(String nome) {
        for (Setor setor : funcionarios.listarSetores()) {
            if (setor.getNome().equalsIgnoreCase(nome)) {
                return setor.getIdSetor();
            }
        }
        throw new RegraDeNegocioException("O setor " + nome + " não está cadastrado no banco.");
    }

    private Funcionario buscarFuncionario(long idFuncionario) {
        Funcionario quem = funcionarios.buscarPorId((int) idFuncionario);
        if (quem == null) {
            throw new RegraDeNegocioException("O usuário #" + idFuncionario + " não foi encontrado.");
        }
        return quem;
    }

    private LogAuditoria registro(Funcionario quem, String acao) {
        return new LogAuditoria(quem, acao, TABELA, LocalDateTime.now(relogio));
    }

    private ContaPagar buscarExistente(long idConta) {
        ContaPagar conta = dao.buscarPorId(idConta);
        if (conta == null) {
            throw new RegraDeNegocioException("A conta a pagar " + idConta + " não foi encontrada.");
        }
        return conta;
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}

package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.dao.ContaPagarDAO;
import coreerp.financeiro.model.ContaPagar;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Regras das contas a pagar (M08, RF03): lançar despesa, pagar e cancelar.
 *
 * <p>Toda mudança passa por aqui antes de chegar ao {@link ContaPagarDAO}. Erro de regra
 * vira {@link RegraDeNegocioException}, com a mensagem que a tela mostra.</p>
 *
 * <p>O {@link Clock} diz qual é o dia de hoje. No servidor é o relógio do computador;
 * nos testes, um dia fixo, para o resultado não mudar conforme a data em que o teste roda.</p>
 */
public class ContaPagarService {

    private final ContaPagarDAO dao;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param dao     onde as contas ficam guardadas
     * @param relogio de onde vem a data de hoje
     */
    public ContaPagarService(ContaPagarDAO dao, Clock relogio) {
        this.dao = dao;
        this.relogio = relogio;
    }

    /**
     * Lança uma despesa nova, pendente.
     *
     * @param descricao   o que é a conta (obrigatório)
     * @param favorecido  quem recebe o pagamento (opcional)
     * @param categoria   categoria; {@code null} vira {@link CategoriaDespesa#SEM_CATEGORIA}
     * @param valor       valor, maior que zero
     * @param vencimento  data de vencimento (obrigatório)
     * @param comprovante nome do arquivo do comprovante (opcional)
     * @return a conta criada, já com o identificador
     * @throws RegraDeNegocioException se faltar descrição ou vencimento, ou se o valor não for maior que zero
     */
    public ContaPagar lancar(String descricao, String favorecido, CategoriaDespesa categoria,
                             BigDecimal valor, LocalDate vencimento, String comprovante) {
        if (vazio(descricao)) {
            throw new RegraDeNegocioException("Informe a descrição da despesa.");
        }
        if (valor == null || valor.signum() <= 0) {
            throw new RegraDeNegocioException("O valor da despesa deve ser maior que zero.");
        }
        if (vencimento == null) {
            throw new RegraDeNegocioException("Informe a data de vencimento da despesa.");
        }
        ContaPagar conta = new ContaPagar(descricao.trim(), vazio(favorecido) ? null : favorecido.trim(),
                categoria == null ? CategoriaDespesa.SEM_CATEGORIA : categoria, valor, vencimento);
        if (!vazio(comprovante)) {
            conta.setComprovante(comprovante.trim());
        }
        dao.salvar(conta);
        return conta;
    }

    /**
     * Marca a conta como paga hoje.
     *
     * @param idConta        a conta
     * @param formaPagamento como foi paga, ex.: "Pix"
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir, se faltar a forma ou se ela não estiver pendente
     */
    public ContaPagar pagar(long idConta, String formaPagamento) {
        ContaPagar conta = buscarExistente(idConta);
        if (vazio(formaPagamento)) {
            throw new RegraDeNegocioException("Informe como a conta foi paga (ex.: Pix, boleto).");
        }
        conta.pagar(hoje(), formaPagamento.trim());
        dao.atualizar(conta);
        return conta;
    }

    /**
     * Cancela uma conta lançada errado. Ela continua guardada, com o motivo.
     *
     * @param idConta a conta
     * @param motivo  por que está sendo cancelada (obrigatório)
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir, se faltar o motivo ou se ela não estiver pendente
     */
    public ContaPagar cancelar(long idConta, String motivo) {
        ContaPagar conta = buscarExistente(idConta);
        if (vazio(motivo)) {
            throw new RegraDeNegocioException("Informe o motivo do cancelamento.");
        }
        conta.cancelar(motivo.trim());
        dao.atualizar(conta);
        return conta;
    }

    /**
     * Lista todas as contas a pagar.
     *
     * @return as contas, na ordem em que foram lançadas
     */
    public List<ContaPagar> listarTodas() {
        return dao.listarTodas();
    }

    /**
     * A data de hoje, segundo o relógio do service.
     *
     * @return a data de hoje
     */
    public LocalDate hoje() {
        return LocalDate.now(relogio);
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

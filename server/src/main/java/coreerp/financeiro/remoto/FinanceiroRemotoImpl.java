package coreerp.financeiro.remoto;

import coreerp.financeiro.ContaPagarDTO;
import coreerp.financeiro.ContaReceberDTO;
import coreerp.financeiro.FinanceiroRemoto;
import coreerp.financeiro.FluxoDeCaixaDTO;
import coreerp.financeiro.NovaDespesaDTO;
import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.model.ContaPagar;
import coreerp.financeiro.model.ContaReceber;
import coreerp.financeiro.model.Recebimento;
import coreerp.financeiro.service.ContaPagarService;
import coreerp.financeiro.service.ContaReceberService;
import coreerp.financeiro.service.FluxoDeCaixaService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * O que a tela do Financeiro chama pela rede (implementa o {@link FinanceiroRemoto} do {@code shared}).
 *
 * <p>Não tem regra de negócio: recebe a chamada, passa para o service do módulo e converte
 * a entidade em DTO para devolver à estação. Os métodos são {@code synchronized} para que
 * duas estações mexendo na mesma conta ao mesmo tempo não se atropelem.</p>
 */
public class FinanceiroRemotoImpl implements FinanceiroRemoto {

    private final ContaPagarService contasPagar;
    private final ContaReceberService contasReceber;
    private final FluxoDeCaixaService fluxoDeCaixa;

    /**
     * Cria a implementação com os services do Financeiro.
     *
     * @param contasPagar   regras das contas a pagar
     * @param contasReceber regras das contas a receber
     * @param fluxoDeCaixa  cálculo do fluxo de caixa
     */
    public FinanceiroRemotoImpl(ContaPagarService contasPagar, ContaReceberService contasReceber,
                                FluxoDeCaixaService fluxoDeCaixa) {
        this.contasPagar = contasPagar;
        this.contasReceber = contasReceber;
        this.fluxoDeCaixa = fluxoDeCaixa;
    }

    @Override
    public synchronized List<ContaPagarDTO> listarContasPagar() {
        LocalDate hoje = contasPagar.hoje();
        return contasPagar.listarTodas().stream()
                .sorted(Comparator.comparing(ContaPagar::getVencimento))
                .map(c -> paraDTO(c, hoje))
                .toList();
    }

    @Override
    public synchronized List<ContaReceberDTO> listarContasReceber() {
        LocalDate hoje = contasReceber.hoje();
        return contasReceber.listarTodas().stream()
                .sorted(Comparator.comparing(ContaReceber::getVencimento))
                .map(c -> paraDTO(c, hoje))
                .toList();
    }

    @Override
    public synchronized ContaPagarDTO lancarDespesa(long idQuemFaz, NovaDespesaDTO despesa) {
        if (despesa == null) {
            throw new RegraDeNegocioException("Preencha os dados da despesa.");
        }
        ContaPagar conta = contasPagar.lancar(idQuemFaz, despesa.descricao(), despesa.favorecido(), despesa.categoria(),
                despesa.valor(), despesa.vencimento(), despesa.comprovante());
        return paraDTO(conta, contasPagar.hoje());
    }

    @Override
    public synchronized ContaPagarDTO pagarConta(long idQuemFaz, long idConta, String formaPagamento) {
        return paraDTO(contasPagar.pagar(idQuemFaz, idConta, formaPagamento), contasPagar.hoje());
    }

    @Override
    public synchronized ContaPagarDTO cancelarConta(long idQuemFaz, long idConta, String motivo) {
        return paraDTO(contasPagar.cancelar(idQuemFaz, idConta, motivo), contasPagar.hoje());
    }

    @Override
    public synchronized ContaReceberDTO receberConta(long idConta, BigDecimal valor, String formaPagamento) {
        return paraDTO(contasReceber.registrarRecebimento(idConta, valor, formaPagamento), contasReceber.hoje());
    }

    @Override
    public synchronized FluxoDeCaixaDTO fluxoDeCaixa(LocalDate inicio, LocalDate fim) {
        return fluxoDeCaixa.calcular(inicio, fim);
    }

    private static ContaPagarDTO paraDTO(ContaPagar c, LocalDate hoje) {
        return new ContaPagarDTO(c.getId(), c.getDescricao(), c.getFavorecido(), c.getCategoria(), c.getValor(),
                c.getVencimento(), c.situacaoEm(hoje), c.getPagaEm(), c.getFormaPagamento(), c.getComprovante(),
                c.getMotivoCancelamento());
    }

    private static ContaReceberDTO paraDTO(ContaReceber c, LocalDate hoje) {
        Recebimento ultimo = c.getUltimoRecebimento();
        return new ContaReceberDTO(c.getId(), c.getIdPedido(), c.getCliente(), c.getDescricao(), c.getValorTotal(),
                c.getValorRecebido(), c.getSaldo(), c.getVencimento(), c.situacaoEm(hoje),
                ultimo == null ? null : ultimo.data(), ultimo == null ? null : ultimo.formaPagamento());
    }
}

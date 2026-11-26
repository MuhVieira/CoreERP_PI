package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.FluxoDeCaixaDTO;
import coreerp.financeiro.SemanaDoFluxoDTO;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.dao.ContaPagarDAO;
import coreerp.financeiro.dao.ContaReceberDAO;
import coreerp.financeiro.model.ContaPagar;
import coreerp.financeiro.model.ContaReceber;
import coreerp.financeiro.model.Recebimento;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Fluxo de caixa (M08, RF05): entradas e saídas de um período, dia a dia, agrupadas por semana.
 *
 * <p>Como cada valor entra na conta:</p>
 * <ul>
 *   <li><b>Realizado</b> (já aconteceu): cada valor recebido, no dia em que foi recebido, e cada
 *       conta paga, no dia em que foi paga.</li>
 *   <li><b>Previsto</b> (ainda vai acontecer): o saldo de cada conta a receber pendente e o valor
 *       de cada conta a pagar pendente, no dia do vencimento. Conta atrasada entra como prevista
 *       para hoje, porque o dinheiro ainda não entrou nem saiu.</li>
 *   <li>Contas canceladas não entram.</li>
 * </ul>
 *
 * <p>O saldo de cada dia começa no saldo inicial do caixa (o dinheiro que a loja tinha antes
 * do primeiro lançamento no sistema). A reserva mínima é o saldo que a loja não quer furar;
 * por enquanto ela é informada aqui, e depois vem dos parâmetros (M12).</p>
 */
public class FluxoDeCaixaService {

    private static final int MAXIMO_DE_DIAS = 366;

    private final ContaPagarDAO contasPagar;
    private final ContaReceberDAO contasReceber;
    private final Clock relogio;
    private final BigDecimal saldoInicial;
    private final BigDecimal reservaMinima;

    /**
     * Cria o service.
     *
     * @param contasPagar   de onde vêm as contas a pagar
     * @param contasReceber de onde vêm as contas a receber
     * @param relogio       de onde vem a data de hoje
     * @param saldoInicial  dinheiro no caixa antes do primeiro lançamento do sistema
     * @param reservaMinima saldo mínimo que a loja quer manter no caixa
     */
    public FluxoDeCaixaService(ContaPagarDAO contasPagar, ContaReceberDAO contasReceber, Clock relogio,
                               BigDecimal saldoInicial, BigDecimal reservaMinima) {
        this.contasPagar = contasPagar;
        this.contasReceber = contasReceber;
        this.relogio = relogio;
        this.saldoInicial = saldoInicial;
        this.reservaMinima = reservaMinima;
    }

    /**
     * Calcula o fluxo de caixa do período.
     *
     * @param inicio primeiro dia do período
     * @param fim    último dia do período
     * @return as semanas do período e os totais previstos de hoje até o fim
     * @throws RegraDeNegocioException se faltar uma data, se o fim for antes do início
     *                                 ou se o período passar de um ano
     */
    public FluxoDeCaixaDTO calcular(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new RegraDeNegocioException("Informe o início e o fim do período.");
        }
        if (fim.isBefore(inicio)) {
            throw new RegraDeNegocioException("O fim do período não pode ser antes do início.");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) >= MAXIMO_DE_DIAS) {
            throw new RegraDeNegocioException("O período do fluxo de caixa pode ter no máximo um ano.");
        }
        LocalDate hoje = LocalDate.now(relogio);

        // Movimentos do caixa por dia: [0] = entradas, [1] = saídas
        TreeMap<LocalDate, BigDecimal[]> movimentos = new TreeMap<>();
        BigDecimal saldoHoje = saldoInicial;
        BigDecimal entradasPrevistas = BigDecimal.ZERO;
        BigDecimal saidasPrevistas = BigDecimal.ZERO;

        for (ContaReceber conta : contasReceber.listarTodas()) {
            for (Recebimento r : conta.getRecebimentos()) {
                somar(movimentos, r.data(), r.valor(), 0);
                if (!r.data().isAfter(hoje)) {
                    saldoHoje = saldoHoje.add(r.valor());
                }
            }
            if (conta.getSituacao() == SituacaoConta.PENDENTE) {
                LocalDate dia = diaPrevisto(conta.getVencimento(), hoje);
                somar(movimentos, dia, conta.getSaldo(), 0);
                if (!dia.isAfter(fim)) {
                    entradasPrevistas = entradasPrevistas.add(conta.getSaldo());
                }
            }
        }
        for (ContaPagar conta : contasPagar.listarTodas()) {
            if (conta.getSituacao() == SituacaoConta.PAGA) {
                somar(movimentos, conta.getPagaEm(), conta.getValor(), 1);
                if (!conta.getPagaEm().isAfter(hoje)) {
                    saldoHoje = saldoHoje.subtract(conta.getValor());
                }
            } else if (conta.getSituacao() == SituacaoConta.PENDENTE) {
                LocalDate dia = diaPrevisto(conta.getVencimento(), hoje);
                somar(movimentos, dia, conta.getValor(), 1);
                if (!dia.isAfter(fim)) {
                    saidasPrevistas = saidasPrevistas.add(conta.getValor());
                }
            }
        }

        // Saldo na véspera do início: saldo inicial + tudo que aconteceu (ou foi previsto) antes
        BigDecimal saldo = saldoInicial;
        for (Map.Entry<LocalDate, BigDecimal[]> m : movimentos.headMap(inicio, false).entrySet()) {
            saldo = saldo.add(m.getValue()[0]).subtract(m.getValue()[1]);
        }

        List<SemanaDoFluxoDTO> semanas = new ArrayList<>();
        BigDecimal menorPrevisto = null;
        LocalDate diaMenorPrevisto = null;
        LocalDate inicioSemana = inicio;
        while (!inicioSemana.isAfter(fim)) {
            LocalDate fimSemana = inicioSemana.plusDays(6).isAfter(fim) ? fim : inicioSemana.plusDays(6);
            BigDecimal entradas = BigDecimal.ZERO;
            BigDecimal saidas = BigDecimal.ZERO;
            BigDecimal menorDaSemana = null;
            LocalDate diaMenorDaSemana = null;
            for (LocalDate dia = inicioSemana; !dia.isAfter(fimSemana); dia = dia.plusDays(1)) {
                BigDecimal[] doDia = movimentos.get(dia);
                if (doDia != null) {
                    entradas = entradas.add(doDia[0]);
                    saidas = saidas.add(doDia[1]);
                    saldo = saldo.add(doDia[0]).subtract(doDia[1]);
                }
                if (menorDaSemana == null || saldo.compareTo(menorDaSemana) < 0) {
                    menorDaSemana = saldo;
                    diaMenorDaSemana = dia;
                }
                if (!dia.isBefore(hoje) && (menorPrevisto == null || saldo.compareTo(menorPrevisto) < 0)) {
                    menorPrevisto = saldo;
                    diaMenorPrevisto = dia;
                }
            }
            semanas.add(new SemanaDoFluxoDTO(inicioSemana, fimSemana, entradas, saidas, saldo,
                    menorDaSemana, diaMenorDaSemana, andamento(inicioSemana, fimSemana, hoje)));
            inicioSemana = fimSemana.plusDays(1);
        }
        if (menorPrevisto == null) {
            // O período inteiro já passou: não há previsão, vale o saldo do último dia
            menorPrevisto = saldo;
            diaMenorPrevisto = fim;
        }
        return new FluxoDeCaixaDTO(inicio, fim, saldoHoje, entradasPrevistas, saidasPrevistas,
                menorPrevisto, diaMenorPrevisto, reservaMinima, semanas);
    }

    private static LocalDate diaPrevisto(LocalDate vencimento, LocalDate hoje) {
        return vencimento.isBefore(hoje) ? hoje : vencimento;
    }

    private static void somar(Map<LocalDate, BigDecimal[]> movimentos, LocalDate dia, BigDecimal valor, int lado) {
        BigDecimal[] doDia = movimentos.computeIfAbsent(dia, d -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        doDia[lado] = doDia[lado].add(valor);
    }

    private static SemanaDoFluxoDTO.Andamento andamento(LocalDate inicio, LocalDate fim, LocalDate hoje) {
        if (fim.isBefore(hoje)) {
            return SemanaDoFluxoDTO.Andamento.REALIZADA;
        }
        if (inicio.isAfter(hoje)) {
            return SemanaDoFluxoDTO.Andamento.PREVISTA;
        }
        return SemanaDoFluxoDTO.Andamento.EM_ANDAMENTO;
    }
}

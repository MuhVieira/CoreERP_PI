package coreerp.financeiro;

import coreerp.comum.RegraDeNegocioException;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato do Financeiro (M08: RF03 contas a pagar, RF04 contas a receber, RF05 fluxo de caixa),
 * usado pela tela do Financeiro e implementado no servidor.
 *
 * <p>Todo erro de regra (valor zerado, conta já paga, motivo vazio...) chega na tela como
 * {@link RegraDeNegocioException}, com a mensagem pronta para mostrar. Uma
 * {@link RemoteException} quer dizer que o servidor está fora do ar.</p>
 *
 * <p>As contas a receber nascem dos pedidos: quem cria é o módulo de Pedidos, dentro do
 * servidor. Por isso este contrato não tem um método para criar conta a receber.</p>
 */
public interface FinanceiroRemoto extends Remote {

    /**
     * Lista todas as contas a pagar, inclusive as pagas e as canceladas.
     *
     * @return as contas, da que vence primeiro para a que vence por último
     * @throws RemoteException se a estação não conseguir falar com o servidor
     */
    List<ContaPagarDTO> listarContasPagar() throws RemoteException;

    /**
     * Lista todas as contas a receber, inclusive as recebidas e as canceladas.
     *
     * @return as contas, da que vence primeiro para a que vence por último
     * @throws RemoteException se a estação não conseguir falar com o servidor
     */
    List<ContaReceberDTO> listarContasReceber() throws RemoteException;

    /**
     * Lança uma despesa nova (RF03).
     *
     * @param despesa os dados digitados na tela
     * @return a conta criada, já com o identificador
     * @throws RegraDeNegocioException se faltar descrição ou vencimento, ou se o valor não for maior que zero
     * @throws RemoteException         se a estação não conseguir falar com o servidor
     */
    ContaPagarDTO lancarDespesa(NovaDespesaDTO despesa) throws RegraDeNegocioException, RemoteException;

    /**
     * Marca uma conta a pagar como paga hoje.
     *
     * @param idConta        a conta
     * @param formaPagamento como foi paga, ex.: "Pix"
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir, já estiver paga ou cancelada, ou se faltar a forma
     * @throws RemoteException         se a estação não conseguir falar com o servidor
     */
    ContaPagarDTO pagarConta(long idConta, String formaPagamento) throws RegraDeNegocioException, RemoteException;

    /**
     * Cancela uma conta a pagar lançada errado. Ela continua na lista, com o motivo.
     *
     * @param idConta a conta
     * @param motivo  por que está sendo cancelada
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir, não estiver pendente ou se faltar o motivo
     * @throws RemoteException         se a estação não conseguir falar com o servidor
     */
    ContaPagarDTO cancelarConta(long idConta, String motivo) throws RegraDeNegocioException, RemoteException;

    /**
     * Registra um valor recebido hoje numa conta a receber. Pode ser o saldo inteiro ou só uma parte.
     *
     * @param idConta        a conta
     * @param valor          quanto foi recebido
     * @param formaPagamento como foi recebido, ex.: "Pix"
     * @return a conta atualizada, com o saldo novo
     * @throws RegraDeNegocioException se a conta não existir ou não estiver pendente, se faltar a forma,
     *                                 ou se o valor for zero ou maior que o saldo
     * @throws RemoteException         se a estação não conseguir falar com o servidor
     */
    ContaReceberDTO receberConta(long idConta, BigDecimal valor, String formaPagamento)
            throws RegraDeNegocioException, RemoteException;

    /**
     * Calcula o fluxo de caixa de um período, semana a semana (RF05).
     *
     * @param inicio primeiro dia do período
     * @param fim    último dia do período
     * @return entradas, saídas e saldo do período, realizado e previsto
     * @throws RegraDeNegocioException se faltar uma das datas ou se o fim for antes do início
     * @throws RemoteException         se a estação não conseguir falar com o servidor
     */
    FluxoDeCaixaDTO fluxoDeCaixa(LocalDate inicio, LocalDate fim) throws RegraDeNegocioException, RemoteException;
}

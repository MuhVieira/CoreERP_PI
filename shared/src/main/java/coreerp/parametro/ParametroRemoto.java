package coreerp.parametro;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos parâmetros que o usuário Administrativo muda sem alterar o código (M12, RF14),
 * usado pela tela de parâmetros e implementado no servidor.
 *
 * <p>São configuráveis o percentual do sinal e o valor a partir do qual a encomenda é grande
 * (RN02), a taxa de cada forma de pagamento (D3) e os dados da loja, com o imposto estimado, a
 * margem mínima e a capacidade diária da cozinha (RF12). O valor novo vale no próximo pedido ou
 * pagamento, sem reiniciar o servidor. O momento da baixa de estoque e os acessos de cada papel
 * ficam fixos no código.</p>
 */
public interface ParametroRemoto extends Remote {

    /**
     * Busca os parâmetros dos pedidos que valem agora: o percentual do sinal configurado (50% se
     * ninguém mudou) e o valor a partir do qual a encomenda pede sinal.
     *
     * @return os parâmetros atuais
     * @throws RegraDeNegocioException se o servidor não conseguir ler os parâmetros gravados
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ParametrosDoPedidoDTO buscarParametrosDoPedido() throws RemoteException;

    /**
     * Muda o percentual do sinal da grande encomenda (RN02, RF14).
     *
     * @param idQuemPede o identificador do usuário logado; o papel dele é lido no banco e precisa
     *                   ser Administrativo ou Super Admin
     * @param percentual o percentual novo, de 0 a 100, com até 2 casas (ex.: {@code 30})
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se o
     *                                 percentual faltar, estiver fora de 0 a 100 ou tiver mais de 2
     *                                 casas, ou se o servidor não conseguir gravar (a mensagem diz
     *                                 qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void alterarPercentualSinal(long idQuemPede, BigDecimal percentual) throws RemoteException;

    /**
     * Muda o valor a partir do qual a encomenda é grande e pede sinal antes da produção (RN02, RF14).
     *
     * @param idQuemPede o identificador do usuário logado, que precisa ser Administrativo ou Super Admin
     * @param valor      o valor novo em reais, com até 2 casas (ex.: {@code 300.00}); {@code 0} faz toda
     *                   encomenda pedir sinal
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, ou se o valor
     *                                 faltar, for negativo ou tiver mais de 2 casas
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void alterarValorMinimoGrandeEncomenda(long idQuemPede, BigDecimal valor) throws RemoteException;

    /**
     * Busca a taxa de cada forma de pagamento que vale agora (D3), na ordem das formas.
     *
     * @return uma taxa por forma de pagamento
     * @throws RegraDeNegocioException se o servidor não conseguir ler as taxas gravadas
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<TaxaDePagamentoDTO> buscarTaxasDePagamento() throws RemoteException;

    /**
     * Muda a taxa de uma forma de pagamento (D3, RF14). Os pagamentos já gravados mantêm a taxa da
     * época.
     *
     * @param idQuemPede o identificador do usuário logado, que precisa ser Administrativo ou Super Admin
     * @param forma      a forma de pagamento
     * @param percentual a taxa nova, de 0 a 100, com até 2 casas (ex.: {@code 3.15})
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se faltar a
     *                                 forma ou a taxa, ou se a taxa estiver fora de 0 a 100 ou tiver
     *                                 mais de 2 casas
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void alterarTaxaDePagamento(long idQuemPede, FormaPagamento forma, BigDecimal percentual) throws RemoteException;

    /**
     * Busca os dados da loja que valem agora. Sem nada gravado, vêm o nome da loja, o Simples
     * Nacional com 6% de imposto, a margem mínima de 55% e a capacidade de 10 encomendas por dia.
     *
     * @return os dados da loja
     * @throws RegraDeNegocioException se o servidor não conseguir ler os dados gravados
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    DadosDaLojaDTO buscarDadosDaLoja() throws RemoteException;

    /**
     * Grava os dados da loja (RF14). A capacidade nova vale na próxima encomenda registrada.
     *
     * @param idQuemPede o identificador do usuário logado, que precisa ser Administrativo ou Super Admin
     * @param dados      os dados novos
     * @return os dados como ficaram gravados (CNPJ e telefone só com os dígitos)
     * @throws RegraDeNegocioException se quem pede não for Administrativo nem Super Admin, se faltar o
     *                                 nome, se o CNPJ ou o telefone não forem válidos, se o imposto ou a
     *                                 margem estiverem fora de 0 a 100, ou se a capacidade for negativa
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    DadosDaLojaDTO alterarDadosDaLoja(long idQuemPede, DadosDaLojaDTO dados) throws RemoteException;
}

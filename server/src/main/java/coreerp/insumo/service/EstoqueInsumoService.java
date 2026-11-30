package coreerp.insumo.service;

import coreerp.insumo.model.Insumo;
import coreerp.insumo.enums.MotivoMovimentacao;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.enums.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Serviço de estoque de insumos. É o único lugar onde a quantidade em estoque muda.
 *
 * Os quatro primeiros métodos são o contrato combinado com a parte de produtos
 * (baixa automática pela ficha técnica).
 */
public interface EstoqueInsumoService {

    /**
     * Busca um insumo pelo identificador, com a quantidade atual em estoque.
     *
     * @param idInsumo o identificador do insumo
     * @return o insumo encontrado, ou {@code null} se não existir
     */
    Insumo buscarInsumo(int idInsumo);

    /**
     * Desconta uma quantidade do estoque de um insumo e registra a movimentação.
     *
     * O estoque pode ficar negativo: pela RN10, a falta de insumo gera um alerta
     * e pede confirmação antes (na verificação de faltas), mas não bloqueia a produção.
     *
     * @param idInsumo   o identificador do insumo
     * @param quantidade a quantidade a descontar, na unidade de medida do insumo
     * @param motivo     por que o insumo está saindo
     * @param idPedido   o pedido que causou a saída
     * @throws IllegalArgumentException se o insumo não existir ou se a quantidade não for maior que zero
     */
    void registrarSaida(int idInsumo, BigDecimal quantidade, MotivoMovimentacao motivo, int idPedido);

    /**
     * Lista as saídas de estoque (produção ou perda) registradas para um pedido.
     *
     * @param idPedido o identificador do pedido
     * @return as movimentações do pedido, na ordem em que foram registradas
     */
    List<MovimentacaoEstoque> listarSaidasDoPedido(int idPedido);

    /**
     * Marca como perda todas as saídas de produção de um pedido, sem mexer no
     * estoque (os insumos já saíram na produção). Usado quando um pedido é
     * cancelado depois de entrar em produção (RN08).
     *
     * @param idPedido o identificador do pedido cancelado
     */
    void reclassificarComoPerda(int idPedido);

    /**
     * Cadastra um insumo novo.
     *
     * @param insumo o insumo, com nome, unidade e custo unitário preenchidos
     * @return o insumo gravado, já com o identificador
     * @throws IllegalArgumentException se algum dado obrigatório estiver faltando ou for inválido
     */
    Insumo cadastrarInsumo(Insumo insumo);

    /**
     * Cadastra vários insumos numa transação só: ou entram todos, ou nenhum (importação por CSV, RF19).
     *
     * @param insumos       os insumos novos, com o estoque inicial zerado
     * @param idFuncionario quem importou, para o log de auditoria
     * @throws IllegalArgumentException se algum insumo tiver dados inválidos
     */
    void cadastrarInsumos(List<Insumo> insumos, Integer idFuncionario);

    /**
     * Atualiza nome, unidade, custo, estoque mínimo e validade de um insumo.
     * A quantidade em estoque <b>não</b> é alterada aqui: use as movimentações.
     *
     * @param insumo o insumo com os dados novos (identificado pelo id)
     * @throws IllegalArgumentException se o insumo não existir ou algum dado for inválido
     */
    void atualizarInsumo(Insumo insumo);

    /**
     * Cadastra um insumo novo pela tela, com o estoque zerado e o log de auditoria (RN12, RF18).
     *
     * @param insumo        o insumo, com nome, unidade, custo e estoque mínimo
     * @param idFuncionario quem cadastrou
     * @return o insumo gravado, já com o identificador
     * @throws IllegalArgumentException se algum dado for inválido ou já existir um insumo com o mesmo nome
     */
    Insumo cadastrarInsumo(Insumo insumo, Integer idFuncionario);

    /**
     * Atualiza o cadastro de um insumo pela tela, com o log de auditoria. O saldo não muda aqui (RN12).
     *
     * @param insumo        o insumo com os dados novos (identificado pelo id)
     * @param idFuncionario quem alterou
     * @throws IllegalArgumentException se o insumo não existir, se algum dado for inválido ou se outro
     *                                  insumo já tiver o mesmo nome
     */
    void atualizarInsumo(Insumo insumo, Integer idFuncionario);

    /**
     * Exclui o insumo que nunca teve movimentação no estoque, com o log de auditoria. Quem chama confere
     * antes se ele não está em nenhuma ficha técnica.
     *
     * @param idInsumo      o identificador do insumo
     * @param idFuncionario quem excluiu
     * @throws IllegalArgumentException se o insumo não existir ou tiver movimentações
     */
    void excluirInsumo(int idInsumo, Integer idFuncionario);

    /**
     * Lista todos os insumos.
     *
     * @return os insumos, em ordem alfabética
     */
    List<Insumo> listarInsumos();

    /**
     * Busca insumos pelo nome.
     *
     * @param trecho parte do nome
     * @return os insumos encontrados
     */
    List<Insumo> buscarInsumosPorNome(String trecho);

    /**
     * Lista os insumos com estoque abaixo do mínimo.
     *
     * @return os insumos abaixo do mínimo
     */
    List<Insumo> listarInsumosAbaixoDoMinimo();

    /**
     * Registra uma entrada de compra, ligada a um fornecedor, e soma no estoque.
     *
     * @param idInsumo      o identificador do insumo
     * @param idFornecedor  o identificador do fornecedor
     * @param quantidade    a quantidade comprada, maior que zero
     * @param custoUnitario o custo pago por unidade de medida, zero ou mais
     * @param idFuncionario quem registrou, ou {@code null} se ainda não houver login
     * @throws IllegalArgumentException se o insumo não existir ou a quantidade ou o custo forem inválidos
     */
    void registrarEntrada(int idInsumo, int idFornecedor, BigDecimal quantidade,
                          BigDecimal custoUnitario, Integer idFuncionario);

    /**
     * Registra um ajuste manual de estoque (RF18: exige quem ajustou e o motivo).
     *
     * @param idInsumo      o identificador do insumo
     * @param tipo          {@link TipoMovimentacao#AJUSTE_ENTRADA} ou {@link TipoMovimentacao#AJUSTE_SAIDA}
     * @param quantidade    a quantidade ajustada, maior que zero
     * @param idFuncionario quem fez o ajuste (obrigatório)
     * @param motivo        o motivo do ajuste (obrigatório, até 200 caracteres)
     * @throws IllegalArgumentException se algum dado for inválido ou o insumo não existir
     */
    void registrarAjuste(int idInsumo, TipoMovimentacao tipo, BigDecimal quantidade,
                         Integer idFuncionario, String motivo);

    /**
     * Registra uma perda manual (insumo estragado, derrubado etc.) e subtrai do estoque.
     *
     * @param idInsumo      o identificador do insumo
     * @param quantidade    a quantidade perdida, maior que zero
     * @param idFuncionario quem registrou, ou {@code null} se ainda não houver login
     * @param motivo        o que aconteceu (opcional, até 200 caracteres)
     * @throws IllegalArgumentException se a quantidade for inválida ou o insumo não existir
     */
    void registrarPerda(int idInsumo, BigDecimal quantidade, Integer idFuncionario, String motivo);

    /**
     * Lista o histórico de movimentações de um insumo.
     *
     * @param idInsumo o identificador do insumo
     * @return as movimentações, da mais recente para a mais antiga
     */
    List<MovimentacaoEstoque> listarMovimentacoes(int idInsumo);

    /**
     * Lista as movimentações de todos os insumos a partir de um momento, da mais recente para a
     * mais antiga, com o insumo de cada uma já carregado.
     *
     * @param inicio o primeiro momento que entra
     * @return as movimentações do período
     */
    List<MovimentacaoEstoque> listarMovimentacoesDesde(LocalDateTime inicio);
}

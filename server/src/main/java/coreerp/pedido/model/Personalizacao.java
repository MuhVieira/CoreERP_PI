package coreerp.pedido.model;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.TipoPersonalizacao;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Personalização de um item do pedido (RN07): um ingrediente adicionado ou removido.
 *
 * <p>É gravada com o item na tabela {@code personalizacao_item}. Ao entrar no item (ver
 * {@link ItemPedido#adicionarPersonalizacao(Personalizacao)}), o preço adicional soma no preço de
 * venda, que fica guardado com o preço da época (RN14). A quantidade é por unidade do produto: o
 * ingrediente adicionado sai do estoque junto com a ficha técnica, e o removido deixa de sair.</p>
 *
 * <p>O nome do insumo serve só para a descrição na hora do registro; o banco guarda o
 * identificador, e quem lê o pedido busca o nome pelo insumo.</p>
 */
@Embeddable
public class Personalizacao {

    @Column(name = "id_insumo", nullable = false)
    private int idInsumo;

    @Transient
    private String nomeInsumo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private TipoPersonalizacao tipo;

    @Column(name = "quantidade", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "preco_adicional", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoAdicional;

    /**
     * Construtor vazio exigido pelo Hibernate.
     */
    protected Personalizacao() {
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Cria uma personalização.
     *
     * @param idInsumo       o identificador do insumo adicionado ou removido
     * @param nomeInsumo     o nome do insumo, usado na descrição que a cozinha lê
     * @param tipo           se o insumo é adicionado ou removido
     * @param quantidade     quanto do insumo, por unidade do produto
     * @param precoAdicional quanto a personalização acrescenta ao preço de cada unidade
     *                       (0 para remover, por padrão)
     * @throws RegraDeNegocioException se faltar o nome ou o tipo, se a quantidade não for maior
     *         que zero, se o preço adicional for vazio ou negativo ou se a remoção tiver preço
     */
    public Personalizacao(int idInsumo, String nomeInsumo, TipoPersonalizacao tipo, BigDecimal quantidade,
                          BigDecimal precoAdicional) {
        if (nomeInsumo == null || nomeInsumo.isBlank()) {
            throw new RegraDeNegocioException("Informe o ingrediente da personalização.");
        }
        if (tipo == null) {
            throw new RegraDeNegocioException("Informe se o ingrediente vai ser adicionado ou removido.");
        }
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraDeNegocioException("A quantidade do ingrediente deve ser maior que zero.");
        }
        if (precoAdicional == null || precoAdicional.signum() < 0) {
            throw new RegraDeNegocioException("O preço adicional não pode ser negativo.");
        }
        if (tipo == TipoPersonalizacao.REMOVER && precoAdicional.signum() > 0) {
            throw new RegraDeNegocioException("Tirar um ingrediente não tem custo para o cliente (RN07).");
        }
        this.idInsumo = idInsumo;
        this.nomeInsumo = nomeInsumo.trim();
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.precoAdicional = precoAdicional;
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Descreve a personalização para a cozinha.
     *
     * @return "com" ou "sem" e o nome do ingrediente, ex.: {@code "sem Cebola"}
     */
    public String descrever() {
        return (tipo == TipoPersonalizacao.ADICIONAR ? "com " : "sem ") + nomeInsumo;
    }

    /**
     * Quanto a personalização muda o consumo do insumo em cada unidade do produto.
     *
     * @return a quantidade, positiva para adicionar e negativa para remover
     */
    public BigDecimal variacaoPorUnidade() {
        return tipo == TipoPersonalizacao.ADICIONAR ? quantidade : quantidade.negate();
    }

    /**
     * Soma o que as personalizações de um item mudam no consumo de cada insumo, por unidade do produto.
     *
     * @param personalizacoes as personalizações do item
     * @return a variação de cada insumo pelo identificador, na ordem em que aparecem
     */
    public static Map<Integer, BigDecimal> variacoesPorUnidade(List<Personalizacao> personalizacoes) {
        Map<Integer, BigDecimal> variacoes = new LinkedHashMap<>();
        for (Personalizacao p : personalizacoes) {
            variacoes.merge(p.getIdInsumo(), p.variacaoPorUnidade(), BigDecimal::add);
        }
        return variacoes;
    }

    /**
     * Devolve o insumo adicionado ou removido.
     *
     * @return o identificador do insumo
     */
    public int getIdInsumo() {
        return idInsumo;
    }

    /**
     * Devolve o nome do insumo adicionado ou removido.
     *
     * @return o nome do insumo, sem espaços nas pontas
     */
    public String getNomeInsumo() {
        return nomeInsumo;
    }

    /**
     * Devolve se o insumo é adicionado ou removido.
     *
     * @return o tipo da personalização
     */
    public TipoPersonalizacao getTipo() {
        return tipo;
    }

    /**
     * Devolve quanto do insumo é adicionado ou removido, por unidade do produto.
     *
     * @return a quantidade do insumo
     */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /**
     * Devolve quanto a personalização acrescenta ao preço de cada unidade.
     *
     * @return o preço adicional, nunca negativo
     */
    public BigDecimal getPrecoAdicional() {
        return precoAdicional;
    }
}

package coreerp.pedido.model;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.TipoPersonalizacao;

import java.math.BigDecimal;

/**
 * Personalização de um item do pedido (RN07): um ingrediente adicionado ou removido.
 *
 * <p>O banco atual não tem tabela de personalização. Por isso ela não é uma entidade: ao entrar
 * no item (ver {@link ItemPedido#adicionarPersonalizacao(Personalizacao)}), o preço adicional
 * soma no preço de venda e a descrição ("com Granulado", "sem Cebola") vai para a observação do
 * item, que são as colunas que o {@code item_pedido} tem.</p>
 */
public class Personalizacao {

    private final int idInsumo;

    private final String nomeInsumo;

    private final TipoPersonalizacao tipo;

    private final BigDecimal quantidade;

    private final BigDecimal precoAdicional;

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
     *         que zero ou se o preço adicional for vazio ou negativo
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

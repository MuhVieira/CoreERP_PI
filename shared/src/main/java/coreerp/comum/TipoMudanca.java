package coreerp.comum;

/**
 * O tipo de dado que mudou no servidor, enviado às estações pelo callback RMI
 * ({@link OuvinteDeMudancas}) para que só as telas ligadas àquela área recarreguem.
 */
public enum TipoMudanca {

    /** Pedidos, pagamentos e entregas. */
    PEDIDOS,

    /** Clientes, endereços e anonimização LGPD. */
    CLIENTES,

    /** Catálogo de produtos e fichas técnicas. */
    PRODUTOS,

    /** Insumos, entradas, ajustes e importação de estoque. */
    ESTOQUE,

    /** Cadastro de fornecedores. */
    FORNECEDORES,

    /** Contas a pagar e recebimentos do financeiro. */
    FINANCEIRO,

    /** Funcionários, usuários, papéis e senhas. */
    USUARIOS,

    /** Parâmetros, taxas, dados da loja e cópias de segurança. */
    PARAMETROS
}

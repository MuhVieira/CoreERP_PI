package coreerp.principal;

import coreerp.usuario.Papel;
import coreerp.visual.Icone;

import java.util.EnumSet;
import java.util.Set;

/**
 * Os itens do menu lateral: cada módulo do CoreERP, em que grupo aparece,
 * e quem pode ver (RN01).
 *
 * <p>Os textos vêm do protótipo ({@code Backoffice Shell.dc.html}). Os módulos marcados
 * como fora do MVP ficam escondidos do menu até alguém implementá-los: para mostrar,
 * é só trocar {@code false} por {@code true} na coluna "no MVP".</p>
 */
public enum Modulo {

    //        ícone, rótulo, grupo, descrição, ação principal do cabeçalho, está no MVP?, quem vê
    DASHBOARD(Icone.LAYOUT_DASHBOARD, "Dashboard", Grupo.OPERACAO, "Faturamento, gastos e lucro do período", null, true, Acesso.GESTAO),
    PEDIDOS(Icone.SHOPPING_BAG, "Pedidos", Grupo.OPERACAO, "Encomendas de hoje e dos próximos dias", "Novo pedido", true, Acesso.TODOS),
    COZINHA(Icone.CHEF_HAT, "Cozinha", Grupo.OPERACAO, "Comandas por hora de entrega: a produzir, em produção e pronto", null, true, Acesso.TODOS),
    PRODUTOS(Icone.CAKE_SLICE, "Produtos e Fichas", Grupo.OPERACAO, "Catálogo, fichas técnicas e margem de cada produto", "Novo produto", true, Acesso.GESTAO),
    ESTOQUE(Icone.PACKAGE, "Estoque", Grupo.OPERACAO, "Insumos e embalagens com saldo, consumo previsto e movimentações", "Registrar entrada", true, Acesso.TODOS),
    COMPRAS(Icone.SHOPPING_BAG, "Compras", Grupo.OPERACAO, "Lista de compras gerada pelos pedidos dos próximos dias", "Atualizar lista de compras", false, Acesso.GESTAO),
    CLIENTES(Icone.USERS, "Clientes", Grupo.OPERACAO, "Histórico e recorrência por telefone", "Cadastrar cliente", true, Acesso.TODOS),
    FORNECEDORES(Icone.TRUCK, "Fornecedores", Grupo.OPERACAO, "Quem vende os insumos e as embalagens da loja", "Cadastrar fornecedor", true, Acesso.GESTAO),
    ENTREGAS(Icone.BIKE, "Entregas", Grupo.OPERACAO, "Entregas do dia por região", "Montar entregas do dia", false, Acesso.GESTAO),

    FINANCEIRO(Icone.WALLET, "Financeiro", Grupo.GESTAO, "Contas a pagar e a receber, caixa e lucro por pedido", "Lançar despesa", true, Acesso.GESTAO),
    NOTAS(Icone.FILE_TEXT, "Notas Fiscais", Grupo.GESTAO, "Notas dos pedidos concluídos", "Emitir nota", false, Acesso.GESTAO),
    RH(Icone.USER, "RH", Grupo.GESTAO, "Funcionários da loja: dados pessoais, setor, cargo, dependentes e telefones", "Cadastrar funcionário", true, Acesso.SUPER_ADMIN),
    DP(Icone.CLIPBOARD_LIST, "DP", Grupo.GESTAO, "Faltas, atestados, horas extras e retorno do contador", "Registrar ocorrência", false, Acesso.GESTAO),
    FECHAMENTO(Icone.CALENDAR, "Fechamento do mês", Grupo.GESTAO, "Pendências, pacote para o contador e retorno", "Gerar pacote do mês", false, Acesso.GESTAO),

    CONFIGURACOES(Icone.SETTINGS, "Configurações", Grupo.SISTEMA, "Usuários, regras, pagamentos e dados da loja", "Cadastrar usuário", true, Acesso.GESTAO);

    /** Os grupos do menu lateral, na ordem em que aparecem. */
    public enum Grupo {
        /** O dia a dia da loja. */ OPERACAO("Operação"),
        /** Dinheiro e pessoas. */ GESTAO("Gestão"),
        /** Configurações. */ SISTEMA("Sistema");

        private final String rotulo;

        Grupo(String rotulo) {
            this.rotulo = rotulo;
        }

        /**
         * Nome do grupo.
         *
         * @return o nome do grupo para mostrar na tela
         */
        public String getRotulo() {
            return rotulo;
        }
    }

    /** Quem pode ver cada módulo (RN01). */
    private enum Acesso {
        /** Os 3 papéis, inclusive o Operacional (atendimento, cozinha, estoque). */
        TODOS(EnumSet.allOf(Papel.class)),
        /** Só Administrativo e Super Admin. O Operacional não vê valores nem gestão. */
        GESTAO(EnumSet.of(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)),
        /** Só o Super Admin, que cuida dos usuários e dos funcionários (RN01). */
        SUPER_ADMIN(EnumSet.of(Papel.SUPER_ADMIN));

        private final Set<Papel> papeis;

        Acesso(Set<Papel> papeis) {
            this.papeis = papeis;
        }
    }

    private final Icone icone;
    private final String rotulo;
    private final Grupo grupo;
    private final String descricao;
    private final String acaoPrincipal;
    private final boolean noMvp;
    private final Acesso acesso;

    Modulo(Icone icone, String rotulo, Grupo grupo, String descricao, String acaoPrincipal,
           boolean noMvp, Acesso acesso) {
        this.icone = icone;
        this.rotulo = rotulo;
        this.grupo = grupo;
        this.descricao = descricao;
        this.acaoPrincipal = acaoPrincipal;
        this.noMvp = noMvp;
        this.acesso = acesso;
    }

    /**
     * Diz se o módulo aparece no menu para quem tem esse papel.
     *
     * @param papel o papel do usuário logado
     * @return {@code true} se o módulo está no MVP e o papel tem acesso (RN01)
     */
    public boolean visivelPara(Papel papel) {
        return noMvp && acesso.papeis.contains(papel);
    }

    /**
     * Ícone do menu.
     *
     * @return o ícone Lucide do módulo
     */
    public Icone getIcone() {
        return icone;
    }

    /**
     * Nome do módulo.
     *
     * @return o nome no menu e no título da página
     */
    public String getRotulo() {
        return rotulo;
    }

    /**
     * Grupo do menu.
     *
     * @return o grupo do menu
     */
    public Grupo getGrupo() {
        return grupo;
    }

    /**
     * Descrição curta.
     *
     * @return a frase abaixo do título da página
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Ação principal.
     *
     * @return o texto do botão de ação principal, ou {@code null} se não houver
     */
    public String getAcaoPrincipal() {
        return acaoPrincipal;
    }

}

package coreerp.principal;

import coreerp.backup.BackupRemoto;
import coreerp.cliente.ClienteRemoto;
import coreerp.compras.ComprasRemoto;
import coreerp.dashboard.DashboardRemoto;
import coreerp.entrega.EntregaRemoto;
import coreerp.comum.NotificacaoRemoto;
import coreerp.comum.Rede;
import coreerp.fiscal.FiscalRemoto;
import coreerp.fornecedor.FornecedorRemoto;
import coreerp.financeiro.FinanceiroRemoto;
import coreerp.importacao.ImportacaoRemoto;
import coreerp.insumo.InsumoRemoto;
import coreerp.lgpd.LgpdRemoto;
import coreerp.pagamento.PagamentoRemoto;
import coreerp.parametro.ParametroRemoto;
import coreerp.pedido.PedidoRemoto;
import coreerp.produto.ProdutoRemoto;
import coreerp.relatorio.RelatorioRemoto;
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.UsuarioRemoto;

import java.rmi.Remote;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Único lugar da estação que sabe onde está o servidor.
 *
 * <p>Cada método devolve um contrato do {@code shared} (ex.: {@link UsuarioRemoto}).
 * As telas chamam os métodos dele como se o objeto estivesse na estação, e o RMI leva a
 * chamada até o servidor. Um erro de rede chega na tela como {@link java.rmi.RemoteException},
 * e um erro de regra, como {@link coreerp.comum.RegraDeNegocioException}.</p>
 *
 * <p>O IP do servidor vem de {@code -Dcoreerp.servidor=192.168.0.10}
 * (sem ela, {@code localhost}, para rodar tudo numa máquina só).</p>
 *
 * <p>Para ligar um módulo novo, crie um método igual a {@link #pedidos()}:</p>
 * <pre>{@code
 * public static ProdutoRemoto produtos() {
 *     return remoto(ProdutoRemoto.class);
 * }
 * }</pre>
 */
public final class ConexaoHost {

    private static final Map<Class<?>, Remote> REMOTOS = new ConcurrentHashMap<>();

    private ConexaoHost() {
    }

    /**
     * O login (M01).
     *
     * @return o contrato que confere usuário e senha no servidor
     */
    public static UsuarioRemoto usuarios() {
        return remoto(UsuarioRemoto.class);
    }

    /**
     * A gestão de usuários (M01): cadastrar, trocar o papel e redefinir a senha.
     * O servidor só aceita os pedidos do Super Admin.
     *
     * @return o contrato da aba "Usuários e papéis" no servidor
     */
    public static GestaoDeUsuariosRemoto gestaoDeUsuarios() {
        return remoto(GestaoDeUsuariosRemoto.class);
    }

    /**
     * O Financeiro (M08): contas a pagar, contas a receber e fluxo de caixa.
     *
     * @return o contrato do Financeiro no servidor
     */
    public static FinanceiroRemoto financeiro() {
        return remoto(FinanceiroRemoto.class);
    }

    /**
     * Os pedidos (M05): registrar, acompanhar o status e a fila da Cozinha.
     *
     * @return o contrato dos pedidos no servidor
     */
    public static PedidoRemoto pedidos() {
        return remoto(PedidoRemoto.class);
    }

    /**
     * Os pagamentos dos pedidos (M06): registrar e ver o histórico.
     *
     * @return o contrato dos pagamentos no servidor
     */
    public static PagamentoRemoto pagamentos() {
        return remoto(PagamentoRemoto.class);
    }

    /**
     * Os parâmetros (M12): o percentual do sinal que vale agora e a mudança pelo gerente.
     *
     * @return o contrato dos parâmetros no servidor
     */
    public static ParametroRemoto parametros() {
        return remoto(ParametroRemoto.class);
    }

    /**
     * Os produtos (M03): o catálogo com preço e custo pela ficha técnica, só leitura.
     *
     * @return o contrato dos produtos no servidor
     */
    public static ProdutoRemoto produtos() {
        return remoto(ProdutoRemoto.class);
    }

    /**
     * Os clientes (M04): a lista com o resumo dos pedidos, o cadastro rápido e o endereço novo
     * da entrega.
     *
     * @return o contrato dos clientes no servidor
     */
    public static ClienteRemoto clientes() {
        return remoto(ClienteRemoto.class);
    }

    /**
     * As entregas (RF08): a saída do pedido com o entregador, o custo e a taxa.
     *
     * @return o contrato das entregas no servidor
     */
    public static EntregaRemoto entregas() {
        return remoto(EntregaRemoto.class);
    }

    /**
     * O painel (RF16): faturamento, lucro e saldos a receber calculados pelo servidor.
     *
     * @return o contrato do painel no servidor
     */
    public static DashboardRemoto dashboard() {
        return remoto(DashboardRemoto.class);
    }

    /**
     * Os fornecedores: a lista com as compras de cada um e o cadastro.
     *
     * @return o contrato dos fornecedores no servidor
     */
    public static FornecedorRemoto fornecedores() {
        return remoto(FornecedorRemoto.class);
    }

    /**
     * O estoque de insumos (M03): os saldos com o consumo previsto, o histórico, as entradas e os ajustes.
     *
     * @return o contrato do estoque no servidor
     */
    public static InsumoRemoto estoque() {
        return remoto(InsumoRemoto.class);
    }

    /**
     * A lista de compras (RF13) pelos pedidos em aberto, pelas fichas técnicas e pelo estoque.
     *
     * @return o contrato da lista de compras no servidor
     */
    public static ComprasRemoto compras() {
        return remoto(ComprasRemoto.class);
    }

    /**
     * A importação de insumos por CSV (RF19).
     *
     * @return o contrato da importação no servidor
     */
    public static ImportacaoRemoto importacao() {
        return remoto(ImportacaoRemoto.class);
    }

    /**
     * Os relatórios por período (RF15): margem por pedido e exportação em CSV.
     *
     * @return o contrato dos relatórios no servidor
     */
    public static RelatorioRemoto relatorios() {
        return remoto(RelatorioRemoto.class);
    }

    /**
     * O resumo fiscal com o imposto estimado (RF09).
     *
     * @return o contrato fiscal no servidor
     */
    public static FiscalRemoto fiscal() {
        return remoto(FiscalRemoto.class);
    }

    /**
     * A anonimização de clientes pela LGPD (RNF03).
     *
     * @return o contrato da LGPD no servidor
     */
    public static LgpdRemoto lgpd() {
        return remoto(LgpdRemoto.class);
    }

    /**
     * A cópia de segurança do banco (RNF05), só para o Super Admin.
     *
     * @return o contrato da cópia de segurança no servidor
     */
    public static BackupRemoto backup() {
        return remoto(BackupRemoto.class);
    }

    /**
     * Os avisos de mudança em tempo real (callback RMI) enviados pelo servidor às estações.
     *
     * @return o contrato de inscrição de avisos no servidor
     */
    public static NotificacaoRemoto notificacoes() {
        return remoto(NotificacaoRemoto.class);
    }

    /**
     * IP ou nome do servidor, lido de {@value Rede#PROPRIEDADE_SERVIDOR}.
     *
     * @return o endereço configurado, ou {@code localhost}
     */
    public static String enderecoDoServidor() {
        String valor = System.getProperty(Rede.PROPRIEDADE_SERVIDOR);
        return valor == null || valor.isBlank() ? "localhost" : valor.trim();
    }

    private static <T extends Remote> T remoto(Class<T> contrato) {
        Remote representante = REMOTOS.computeIfAbsent(contrato,
                c -> RemotoSobDemanda.criar(contrato, enderecoDoServidor(), Rede.portaDoServidor()));
        return contrato.cast(representante);
    }
}

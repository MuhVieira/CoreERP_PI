package coreerp.principal;

import javax.swing.JComponent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Onde cada dupla "pendura" as suas telas no menu.
 *
 * <p><b>Para colocar uma tela nova no sistema</b>, acrescente uma linha no bloco
 * {@code static} abaixo, ligando o item do menu à classe da tela. Exemplo:</p>
 *
 * <pre>{@code
 * TELAS.put(Modulo.CLIENTES, coreerp.cliente.TelaClientes::new);
 * }</pre>
 *
 * <p>Módulo sem tela registrada abre a {@link TelaEmConstrucao}, então o menu
 * já funciona inteiro desde o primeiro dia.</p>
 */
public final class RegistroDeTelas {

    private static final Map<Modulo, Supplier<? extends JComponent>> TELAS = new EnumMap<>(Modulo.class);

    static {
        // As telas entram aqui, uma linha por tela.
        TELAS.put(Modulo.DASHBOARD, coreerp.dashboard.TelaDashboard::new);
        TELAS.put(Modulo.FINANCEIRO, coreerp.financeiro.TelaFinanceiro::new);
        TELAS.put(Modulo.PEDIDOS, coreerp.pedido.TelaPedidos::new);
        TELAS.put(Modulo.CONFIGURACOES, coreerp.configuracao.TelaConfiguracoes::new);
        TELAS.put(Modulo.COZINHA, coreerp.cozinha.TelaCozinha::new);
        TELAS.put(Modulo.CLIENTES, coreerp.cliente.TelaClientes::new);
        TELAS.put(Modulo.PRODUTOS, coreerp.produto.TelaProdutos::new);
        TELAS.put(Modulo.ESTOQUE, coreerp.estoque.TelaEstoque::new);
        TELAS.put(Modulo.FORNECEDORES, coreerp.fornecedor.TelaFornecedores::new);
        TELAS.put(Modulo.RH, coreerp.rh.TelaFuncionarios::new);
    }

    private RegistroDeTelas() {
    }

    /**
     * Cria a tela de um módulo.
     *
     * @param modulo o item do menu
     * @return a tela registrada, ou uma {@link TelaEmConstrucao}
     */
    public static JComponent criar(Modulo modulo) {
        Supplier<? extends JComponent> fabrica = TELAS.get(modulo);
        return fabrica != null ? fabrica.get() : new TelaEmConstrucao(modulo);
    }
}

package coreerp.fornecedor;

import coreerp.principal.Tela;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Campos;
import coreerp.visual.Formatos;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fornecedores (Dupla 2): cadastro simples usado pelas compras guiadas (D1), pelo estoque
 * (fornecedor de cada insumo) e pelo financeiro (contas a pagar).
 *
 * <p>O protótipo não tinha esta tela; ela segue o mesmo padrão das outras listagens.
 * O prazo de reposição é o que as compras guiadas usam para calcular "comprar até quando".</p>
 */
public class TelaFornecedores extends JPanel implements Tela {

    /** Um fornecedor. */
    record Fornecedor(String nome, String categoria, String telefone, String contato, int prazoDias,
                      String fornece, BigDecimal comprasNoMes, boolean ativo) { }

    private final List<Fornecedor> todos = fornecedoresDeExemplo();
    private final List<Fornecedor> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Fornecedor", "Contato", "Prazo de reposição", "O que fornece", "Compras no mês", "Situação");
    private final JTextField busca = Campos.busca("Buscar fornecedor", 320);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);

    /** Monta a tela. */
    public TelaFornecedores() {
        super(new BorderLayout(0, Tema.SP_5));
        setOpaque(false);

        add(Blocos.coluna(Tema.SP_4, Alerta.dadosDeExemplo("A lista abaixo é fixa, não é a da loja."),
                new Alerta(Alerta.Tipo.INFORMACAO, "O prazo de reposição define até quando cada compra precisa ser feita.",
                "Ex.: Embalagens Festa Mais entrega em 4 dias, então a caixa do pedido de sábado precisa ser pedida até terça.", null)),
                BorderLayout.NORTH);

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.setRowHeight(64);
        tabela.colunaDireita(2, 4);
        tabela.largura(0, 260, false).largura(1, 200, false).largura(2, 140, false)
                .largura(3, 280, false).largura(4, 140, false).largura(5, 110, false);
        tabela.minimo(1, 130).minimo(4, 115).minimo(5, 95);
        tabela.aoClicarNaLinha(linha -> JOptionPane.showMessageDialog(this,
                "Editar " + mostrados.get(linha).nome() + ": dados de contato, prazo de reposição e insumos fornecidos.",
                "Fornecedor", JOptionPane.INFORMATION_MESSAGE));

        add(tabela.emCartao(busca, rodape), BorderLayout.CENTER);
        filtrar();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        mostrados.clear();
        tabela.limpar();
        for (Fornecedor f : todos) {
            if (termo.isEmpty() || f.nome().toLowerCase(Locale.ROOT).contains(termo)
                    || f.fornece().toLowerCase(Locale.ROOT).contains(termo)) {
                mostrados.add(f);
            }
        }
        for (Fornecedor f : mostrados) {
            String prazo = f.prazoDias() == 0 ? "mesmo dia" : f.prazoDias() == 1 ? "1 dia" : f.prazoDias() + " dias";
            tabela.linha(
                    new Tabela.Duas(f.nome(), f.categoria()),
                    new Tabela.Duas(f.telefone(), f.contato()),
                    new Tabela.Texto(prazo, Tema.TEXTO_1, Tema.Peso.MEDIO),
                    Tabela.Texto.suave(f.fornece()),
                    Tabela.Texto.valor(Formatos.moeda(f.comprasNoMes())),
                    f.ativo() ? new Tabela.Selo("Ativo", SeloStatus.Tom.VERDE) : new Tabela.Selo("Inativo", SeloStatus.Tom.CINZA));
        }
        rodape.setText(mostrados.size() + " fornecedores  ·  inativar em vez de apagar (o histórico de compras continua)");
        tabela.repaint();
    }

    /** Botão "Cadastrar fornecedor" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        JOptionPane.showMessageDialog(this, "Cadastro: nome, CNPJ (opcional), telefone, prazo de reposição e insumos fornecidos.",
                "Cadastrar fornecedor", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (seção 9 do contexto do design)
    // ------------------------------------------------------------------

    private static List<Fornecedor> fornecedoresDeExemplo() {
        return List.of(
                new Fornecedor("Atacadista Doce Ponto", "Insumos secos", "(11) 3344-1200", "Vendedor: Sérgio", 2,
                        "Farinha, açúcar, chocolate, granulado, ovos", new BigDecimal("1940.00"), true),
                new Fornecedor("Laticínios Vale Verde", "Laticínios", "(11) 3877-5410", "Pedidos por WhatsApp", 1,
                        "Leite condensado, creme de leite, manteiga", new BigDecimal("1286.40"), true),
                new Fornecedor("Embalagens Festa Mais", "Embalagens", "(11) 3021-7788", "Vendedora: Paula", 4,
                        "Caixas de bolo, potes 250 ml, forminhas", new BigDecimal("912.00"), true),
                new Fornecedor("Feira / hortifruti local", "Frutas", "(11) 99870-2231", "Seu Antônio", 0,
                        "Morango, limão, frutas da estação", new BigDecimal("348.00"), true),
                new Fornecedor("Distribuidora Chocolates Sul", "Insumos secos", "(11) 3555-0090", "Sem contato recente", 3,
                        "Chocolate 50% cacau (substituído)", new BigDecimal("0.00"), false));
    }
}

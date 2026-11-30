package coreerp.produto;

import coreerp.principal.Tela;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Campos;
import coreerp.visual.Chips;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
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
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Produtos e Fichas (M03, Dupla 2): catálogo com preço, custo pela ficha técnica e margem.
 *
 * <p>A margem é calculada assim: (preço − custo da ficha) ÷ preço. Produto com margem
 * abaixo do mínimo (55% no exemplo, configurável) aparece em vermelho e no alerta do topo.</p>
 *
 * <p>O editor do produto (abas Dados, Ficha técnica, Personalização, Catálogo) é a próxima
 * tela desta dupla; o botão "Editar" mostra só um aviso por enquanto.</p>
 */
public class TelaProdutos extends JPanel implements Tela {

    /** Um produto do catálogo. */
    record Produto(String nome, String categoria, BigDecimal preco, BigDecimal custoFicha,
                   int itensNaFicha, int vendidosNoMes, boolean visivel) {
        BigDecimal margem() {
            return preco.subtract(custoFicha).multiply(new BigDecimal("100")).divide(preco, 1, RoundingMode.HALF_UP);
        }
    }

    private static final BigDecimal MARGEM_MINIMA = new BigDecimal("55"); // virá das configurações

    private final List<Produto> todos = produtosDeExemplo();
    private final List<Produto> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Produto", "Categoria", "Preço", "Custo pela ficha", "Margem", "Catálogo", "Ações");
    private final JTextField busca = Campos.busca("Buscar produto", 320);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private String filtro = "Todos";

    /** Monta a tela. */
    public TelaProdutos() {
        super(new BorderLayout(0, Tema.SP_5));
        setOpaque(false);

        List<Produto> abaixo = todos.stream().filter(p -> p.margem().compareTo(MARGEM_MINIMA) < 0).toList();
        String nomes = abaixo.stream().map(Produto::nome).collect(Collectors.joining(" e "));
        Alerta margem = new Alerta(Alerta.Tipo.ATENCAO, abaixo.size() + " produtos estão com margem abaixo de "
                + MARGEM_MINIMA + "%: " + nomes + ".", null, "Ver produtos");
        add(Blocos.coluna(Tema.SP_4, Alerta.dadosDeExemplo("Os produtos da loja, com o custo da ficha, aparecem "
                + "no Novo pedido."),
                margem), BorderLayout.NORTH);

        Chips chips = new Chips(t -> {
            filtro = t;
            filtrar();
        });
        chips.adicionar("Todos", todos.size(), null);
        for (String categoria : List.of("Bolos de festa", "Bolos caseiros", "Doces", "Tortas", "Casamento")) {
            chips.adicionar(categoria, (int) todos.stream().filter(p -> p.categoria().equals(categoria)).count(), null);
        }
        chips.adicionar("Margem abaixo do mínimo", abaixo.size(), SeloStatus.Tom.VERMELHO);
        margem.getBotao().addActionListener(e -> chips.escolher("Margem abaixo do mínimo"));

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.setRowHeight(64);
        tabela.colunaDireita(2, 3, 4, 6);
        tabela.largura(0, 300, false).largura(1, 140, false).largura(2, 110, false).largura(3, 130, false)
                .largura(4, 110, false).largura(5, 110, false).largura(6, 120, true);
        tabela.minimo(2, 110).minimo(3, 105).minimo(4, 95).minimo(5, 100);
        tabela.aoClicar(6, linha -> JOptionPane.showMessageDialog(this,
                "Editor de \"" + mostrados.get(linha).nome() + "\": abas Dados, Ficha técnica, Personalização e Catálogo.\n"
                        + "A margem é recalculada na hora quando o preço ou a ficha mudam.",
                "Editar produto", JOptionPane.INFORMATION_MESSAGE));

        add(tabela.emCartao(Blocos.coluna(Tema.SP_3, busca, chips), rodape), BorderLayout.CENTER);
        filtrar();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        mostrados.clear();
        tabela.limpar();
        for (Produto p : todos) {
            boolean passa = switch (filtro) {
                case "Todos" -> true;
                case "Margem abaixo do mínimo" -> p.margem().compareTo(MARGEM_MINIMA) < 0;
                default -> p.categoria().equals(filtro);
            };
            if (passa && (termo.isEmpty() || p.nome().toLowerCase(Locale.ROOT).contains(termo))) {
                mostrados.add(p);
            }
        }
        for (Produto p : mostrados) {
            boolean baixa = p.margem().compareTo(MARGEM_MINIMA) < 0;
            tabela.linha(
                    new Tabela.Duas(p.nome(), p.itensNaFicha() + " itens na ficha · " + p.vendidosNoMes() + " vendidos em outubro"),
                    Tabela.Texto.suave(p.categoria()),
                    Tabela.Texto.valor(Formatos.moeda(p.preco())),
                    Tabela.Texto.suave(Formatos.moeda(p.custoFicha())),
                    baixa ? new Tabela.Selo(Formatos.percentual(p.margem()), SeloStatus.Tom.VERMELHO, Icone.TRIANGLE_ALERT)
                            : new Tabela.Selo(Formatos.percentual(p.margem()), SeloStatus.Tom.VERDE, Icone.TRENDING_UP),
                    p.visivel() ? new Tabela.Selo("Visível", SeloStatus.Tom.VERDE) : new Tabela.Selo("Oculto", SeloStatus.Tom.CINZA),
                    new Tabela.Acao("Editar", Icone.PENCIL));
        }
        rodape.setText(mostrados.size() + " de " + todos.size() + " produtos  ·  margem mínima: " + MARGEM_MINIMA + "%");
        tabela.repaint();
    }

    /** Botão "Novo produto" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        JOptionPane.showMessageDialog(this, "Abre o editor de produto vazio (Dados, Ficha técnica, Personalização, Catálogo).",
                "Novo produto", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (seção 9 do contexto do design)
    // ------------------------------------------------------------------

    private static List<Produto> produtosDeExemplo() {
        return List.of(
                new Produto("Bolo de festa 2 kg", "Bolos de festa", new BigDecimal("260.00"), new BigDecimal("86.96"), 13, 18, true),
                new Produto("Bolo de festa 1 kg", "Bolos de festa", new BigDecimal("150.00"), new BigDecimal("46.15"), 11, 11, true),
                new Produto("Naked cake 1,5 kg", "Bolos de festa", new BigDecimal("220.00"), new BigDecimal("60.00"), 10, 6, true),
                new Produto("Brigadeiro gourmet · cento", "Doces", new BigDecimal("190.00"), new BigDecimal("73.40"), 6, 24, true),
                new Produto("Bolo de pote", "Doces", new BigDecimal("14.00"), new BigDecimal("7.92"), 8, 96, true),
                new Produto("Torta de limão", "Tortas", new BigDecimal("95.00"), new BigDecimal("34.91"), 8, 9, true),
                new Produto("Bolo de cenoura caseiro", "Bolos caseiros", new BigDecimal("45.00"), new BigDecimal("21.60"), 7, 5, false),
                new Produto("Bolo de casamento 3 andares", "Casamento", new BigDecimal("1800.00"), new BigDecimal("612.00"), 18, 1, true));
    }
}

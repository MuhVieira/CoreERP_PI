package coreerp.produto;

import coreerp.dashboard.DashboardRemoto;
import coreerp.dashboard.ProdutoVendidoDTO;
import coreerp.estoque.TelaEstoque;
import coreerp.insumo.InsumoDTO;
import coreerp.insumo.InsumoRemoto;
import coreerp.parametro.ParametroRemoto;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.usuario.Papel;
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
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

/**
 * Produtos e Fichas (M03, Dupla 2): o catálogo do servidor com o preço, o custo pela ficha técnica
 * (preço de hoje de cada insumo), a margem e quanto foi vendido no mês.
 *
 * <p>A margem é calculada assim: (preço − custo da ficha) ÷ preço. Produto com margem abaixo da
 * margem mínima da loja (Configurações › Loja, 55% se ninguém mudou) aparece em vermelho e no alerta
 * do topo. "Ver ficha" abre os insumos do produto, do que mais pesa no custo para o que menos pesa,
 * e dali o produto pode ser alterado ou, pela gestão, excluído se nunca foi vendido. "Novo produto"
 * cadastra o produto com a ficha técnica; o servidor confere o papel (só a gestão) e grava no log de
 * auditoria.</p>
 */
public class TelaProdutos extends JPanel implements Tela {

    private static final String TODOS = "Todos";
    private static final String ABAIXO = "Margem baixa";

    private final ProdutoRemoto remoto;
    private final DashboardRemoto painel;
    private final ParametroRemoto parametros;
    private final InsumoRemoto insumos;
    private BigDecimal margemMinima = new BigDecimal("55");
    private final List<ProdutoDTO> todos = new ArrayList<>();
    private final List<ProdutoDTO> mostrados = new ArrayList<>();
    private final Map<Integer, Integer> vendidosNoMes = new HashMap<>();
    private final Tabela tabela = new Tabela("Produto", "Preço", "Custo pela ficha", "Margem", "Vendidos no mês", "Ações");
    private final JTextField busca = Campos.busca("Buscar produto", 320);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final JPanel areaChips = new JPanel(new BorderLayout());
    private String filtro = TODOS;

    /** Monta a tela. O catálogo só é buscado em {@link #aoAbrir()}. */
    public TelaProdutos() {
        this(ConexaoHost.produtos(), ConexaoHost.dashboard(), ConexaoHost.parametros(), ConexaoHost.estoque());
    }

    /**
     * Monta a tela com os contratos do servidor.
     *
     * @param remoto     de onde vêm os produtos e as fichas
     * @param painel     de onde vem o que foi vendido no mês
     * @param parametros de onde vem a margem mínima da loja
     * @param insumos    de onde vêm os insumos para montar a ficha técnica
     */
    TelaProdutos(ProdutoRemoto remoto, DashboardRemoto painel, ParametroRemoto parametros, InsumoRemoto insumos) {
        super(new BorderLayout(0, Tema.SP_5));
        this.remoto = remoto;
        this.painel = painel;
        this.parametros = parametros;
        this.insumos = insumos;
        setOpaque(false);
        areaAlerta.setOpaque(false);
        areaChips.setOpaque(false);

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.setRowHeight(64);
        tabela.colunaDireita(1, 2, 3, 4, 5);
        tabela.largura(0, 320, false).largura(1, 120, false).largura(2, 140, false).largura(3, 120, false)
                .largura(4, 140, false).largura(5, 130, true);
        tabela.minimo(1, 105).minimo(2, 110).minimo(3, 95).minimo(4, 110);
        tabela.aoClicar(5, linha -> mostrarFicha(mostrados.get(linha)));
        tabela.aoClicarNaLinha(linha -> mostrarFicha(mostrados.get(linha)));

        montarChips();
        add(areaAlerta, BorderLayout.NORTH);
        add(tabela.emCartao(Blocos.coluna(Tema.SP_3, busca, areaChips), rodape), BorderLayout.CENTER);
        rodape.setText("Buscando os produtos no servidor...");
    }

    /** Botão "Novo produto" do cabeçalho: cadastra o produto com a ficha técnica. */
    @Override
    public void acaoPrincipal() {
        editar(null, List.of());
    }

    /** Toda vez que a tela abre, o catálogo e as vendas do mês são buscados de novo. */
    @Override
    public void aoAbrir() {
        recarregar();
    }

    private void recarregar() {
        new SwingWorker<List<ProdutoDTO>, Void>() {
            private List<ProdutoVendidoDTO> vendidos = List.of();
            private BigDecimal margemDaLoja = margemMinima;

            @Override
            protected List<ProdutoDTO> doInBackground() throws Exception {
                List<ProdutoDTO> produtos = remoto.listarProdutos();
                LocalDate hoje = LocalDate.now();
                vendidos = painel.resultadoEntre(hoje.withDayOfMonth(1), hoje).produtos();
                margemDaLoja = parametros.buscarDadosDaLoja().margemMinima();
                return produtos;
            }

            @Override
            protected void done() {
                try {
                    todos.clear();
                    todos.addAll(get());
                    margemMinima = margemDaLoja;
                    vendidosNoMes.clear();
                    for (ProdutoVendidoDTO v : vendidos) {
                        vendidosNoMes.put(v.idProduto(), v.quantidade());
                    }
                    mostrarMargem();
                    montarChips();
                    filtrar();
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarFalha(Throwable causa) {
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os produtos",
                TelaPedidos.mensagemDeFalha(causa), "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocarAlerta(alerta);
        rodape.setText("Sem conexão com o servidor");
    }

    private void mostrarMargem() {
        List<ProdutoDTO> abaixo = todos.stream().filter(p -> margemBaixa(p, margemMinima)).toList();
        if (abaixo.isEmpty()) {
            trocarAlerta(null);
            return;
        }
        String nomes = abaixo.stream().map(ProdutoDTO::nome).collect(Collectors.joining(", "));
        Alerta alerta = new Alerta(Alerta.Tipo.ATENCAO, abaixo.size()
                + (abaixo.size() == 1 ? " produto está" : " produtos estão") + " com margem abaixo de "
                + Formatos.percentual(margemMinima) + ": " + nomes + ".", null, "Ver produtos");
        alerta.getBotao().addActionListener(e -> {
            filtro = ABAIXO;
            montarChips();
            filtrar();
        });
        trocarAlerta(alerta);
    }

    private void trocarAlerta(Alerta alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    private void montarChips() {
        String escolhido = filtro;
        Chips chips = new Chips(t -> {
            filtro = t;
            filtrar();
        });
        chips.adicionar(TODOS, todos.size(), null);
        chips.adicionar(ABAIXO, (int) todos.stream().filter(p -> margemBaixa(p, margemMinima)).count(),
                SeloStatus.Tom.VERMELHO);
        if (!escolhido.equals(TODOS)) {
            chips.escolher(escolhido);
        }
        areaChips.removeAll();
        areaChips.add(chips, BorderLayout.CENTER);
        areaChips.revalidate();
        areaChips.repaint();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        mostrados.clear();
        tabela.limpar();
        for (ProdutoDTO p : todos) {
            boolean passa = filtro.equals(TODOS) || margemBaixa(p, margemMinima);
            if (passa && (termo.isEmpty() || p.nome().toLowerCase(Locale.ROOT).contains(termo))) {
                mostrados.add(p);
            }
        }
        for (ProdutoDTO p : mostrados) {
            BigDecimal margem = margem(p);
            int vendidos = vendidosNoMes.getOrDefault(p.id(), 0);
            tabela.linha(
                    new Tabela.Duas(p.nome(), p.itensNaFicha() + (p.itensNaFicha() == 1 ? " insumo" : " insumos")
                            + " na ficha"),
                    Tabela.Texto.valor(Formatos.moeda(p.precoUnitario())),
                    Tabela.Texto.suave(Formatos.moeda(p.custoFicha())),
                    margemBaixa(p, margemMinima) ? new Tabela.Selo(Formatos.percentual(margem), SeloStatus.Tom.VERMELHO, Icone.TRIANGLE_ALERT)
                            : new Tabela.Selo(Formatos.percentual(margem), SeloStatus.Tom.VERDE, Icone.TRENDING_UP),
                    Tabela.Texto.suave(vendidos == 0 ? "—" : String.valueOf(vendidos)),
                    new Tabela.Acao("Ver ficha", Icone.FILE_TEXT));
        }
        rodape.setText(mostrados.size() + " de " + todos.size() + " produtos  ·  custo pelo preço de hoje dos insumos"
                + "  ·  margem mínima da loja: " + Formatos.percentual(margemMinima));
        tabela.repaint();
    }

    /**
     * A margem do produto sobre o preço, em porcentagem com 1 casa.
     *
     * @param p o produto
     * @return {@code (preço − custo) × 100 ÷ preço}, ou zero se o preço for zero
     */
    static BigDecimal margem(ProdutoDTO p) {
        if (p.precoUnitario().signum() == 0) {
            return BigDecimal.ZERO;
        }
        return p.precoUnitario().subtract(p.custoFicha()).multiply(new BigDecimal("100"))
                .divide(p.precoUnitario(), 1, RoundingMode.HALF_UP);
    }

    /**
     * Diz se a margem está abaixo da margem mínima da loja.
     *
     * @param p            o produto
     * @param margemMinima a margem mínima, em porcentagem
     * @return {@code true} se a margem for menor que a mínima
     */
    static boolean margemBaixa(ProdutoDTO p, BigDecimal margemMinima) {
        return margem(p).compareTo(margemMinima) < 0;
    }

    private void mostrarFicha(ProdutoDTO p) {
        List<ItemDaFichaDTO> ficha;
        try {
            ficha = remoto.fichaTecnica(p.id());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Ficha técnica", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Tabela itens = new Tabela("Insumo", "Quantidade", "Custo unitário", "Custo no produto");
        itens.colunaDireita(1, 2, 3);
        for (ItemDaFichaDTO i : ficha) {
            itens.linha(i.insumo(), Formatos.quantidade(i.quantidade()) + " " + i.unidade(),
                    Tabela.Texto.suave(TelaEstoque.custoPorUnidade(i.custoUnitario(), i.unidade())),
                    Tabela.Texto.valor(Formatos.moeda(i.custo())));
        }
        JScrollPane rolagem = new JScrollPane(itens);
        rolagem.setPreferredSize(new Dimension(620, Math.min(420, 60 + ficha.size() * 40)));
        JPanel conteudo = new JPanel(new BorderLayout(0, Tema.SP_3));
        conteudo.add(rolagem, BorderLayout.CENTER);
        conteudo.add(new JLabel("Preço " + Formatos.moeda(p.precoUnitario()) + "  ·  custo pela ficha "
                + Formatos.moeda(p.custoFicha()) + "  ·  margem " + Formatos.percentual(margem(p))), BorderLayout.SOUTH);
        String[] opcoes = Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)
                ? new String[]{"Alterar produto", "Excluir produto", "Fechar"}
                : new String[]{"Alterar produto", "Fechar"};
        int escolha = JOptionPane.showOptionDialog(this, conteudo, "Ficha técnica · " + p.nome(),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opcoes, opcoes[opcoes.length - 1]);
        if (escolha == 0) {
            editar(p, ficha);
        } else if (escolha == 1 && opcoes.length == 3) {
            excluir(p);
        }
    }

    private void excluir(ProdutoDTO p) {
        int confirmacao = JOptionPane.showConfirmDialog(this, "Excluir " + p.nome() + "?\n\nO produto e a ficha "
                        + "técnica são apagados. Só sai o produto que nunca foi vendido. Não dá para desfazer, e a "
                        + "ação fica no log de auditoria.", "Excluir produto", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirmacao != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            remoto.excluirProduto(Sessao.idDoUsuario(), p.id());
            JOptionPane.showMessageDialog(this, p.nome() + " excluído.", "Excluir produto",
                    JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Excluir produto",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Abre o formulário do produto e manda ao servidor até gravar ou desistir.
     *
     * @param produto o produto a alterar, ou {@code null} para cadastrar um novo
     * @param ficha   a ficha atual do produto, ou uma lista vazia
     */
    private void editar(ProdutoDTO produto, List<ItemDaFichaDTO> ficha) {
        String titulo = produto == null ? "Novo produto" : "Alterar " + produto.nome();
        List<InsumoDTO> cadastrados;
        try {
            cadastrados = insumos.listarInsumos();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), titulo, JOptionPane.WARNING_MESSAGE);
            return;
        }
        FormularioDeProduto formulario = new FormularioDeProduto(cadastrados, produto, ficha);
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(this, formulario, titulo, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return;
            }
            FormularioDeProduto.Leitura leitura = formulario.ler();
            if (leitura.erro() != null) {
                JOptionPane.showMessageDialog(this, leitura.erro(), "Confira o produto", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                ProdutoDTO gravado = produto == null
                        ? remoto.cadastrarProduto(Sessao.idDoUsuario(), leitura.produto())
                        : remoto.atualizarProduto(Sessao.idDoUsuario(), produto.id(), leitura.produto());
                JOptionPane.showMessageDialog(this, gravado.nome() + (produto == null ? " cadastrado" : " alterado")
                        + ": preço " + Formatos.moeda(gravado.precoUnitario()) + ", custo pela ficha "
                        + Formatos.moeda(gravado.custoFicha()) + ", margem " + Formatos.percentual(margem(gravado))
                        + (produto == null ? "." : ".\nOs pedidos já registrados mantêm o preço da época."),
                        titulo, JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), titulo, JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}

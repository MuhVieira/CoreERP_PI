package coreerp.estoque;

import coreerp.compras.ComprasRemoto;
import coreerp.compras.ItemDeCompraDTO;
import coreerp.compras.ListaDeComprasDTO;
import coreerp.fornecedor.FornecedorDTO;
import coreerp.fornecedor.FornecedorRemoto;
import coreerp.importacao.ErroDeImportacaoDTO;
import coreerp.importacao.ImportacaoRemoto;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;
import coreerp.insumo.InsumoDTO;
import coreerp.insumo.InsumoRemoto;
import coreerp.insumo.MovimentacaoDTO;
import coreerp.insumo.NovoInsumoDTO;
import coreerp.insumo.TipoDeAjuste;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.usuario.Papel;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Chips;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Segmentado;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.io.IOException;
import java.math.RoundingMode;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Estoque (M03, Dupla 2): saldo dos insumos e das embalagens, consumo previsto pelos pedidos dos
 * próximos 7 dias e histórico de movimentações, tudo do servidor.
 *
 * <p>Situação de cada item: <b>Ruptura prevista</b> se o saldo depois do consumo previsto fica
 * negativo; <b>Acabando</b> se fica abaixo do mínimo; <b>Ok</b> nos outros casos. A baixa pela ficha
 * técnica acontece quando o pedido entra em produção (RN03); as entradas, os ajustes e as perdas são
 * registrados aqui, com o motivo e quem fez (RF18).</p>
 *
 * <p>A aba Lista de compras (RF13) mostra o que comprar para os pedidos em aberto voltarem ao estoque
 * mínimo, com a data-limite de cada item. O Administrativo cadastra insumos um a um ("Novo insumo"),
 * altera o cadastro clicando na linha (nome, unidade, mínimo, custo e validade, sem mexer no saldo),
 * exclui dali o insumo que não está em ficha técnica e nunca teve movimentação, e importa vários de uma
 * vez por CSV (RF19).</p>
 */
public class TelaEstoque extends JPanel implements Tela {

    static final String RUPTURA = "Ruptura prevista";
    static final String ACABANDO = "Acabando";
    static final String OK = "Ok";
    private static final String TODAS = "Todas as situações";
    private static final String VENCE = "Vence em até 7 dias";
    private static final int TAMANHO_DO_MOTIVO = 200;
    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DA_UNIDADE = 20;
    private static final DateTimeFormatter MES_ANO = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final InsumoRemoto remoto;
    private final FornecedorRemoto fornecedores;
    private final ComprasRemoto compras;
    private final ImportacaoRemoto importacao;
    private final Tabela listaDeCompras = new Tabela("Insumo", "Saldo", "Reservado", "Mínimo", "Comprar",
            "Data-limite", "Situação");
    private final JLabel rodapeDaLista = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final List<InsumoDTO> todos = new ArrayList<>();
    private final List<InsumoDTO> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Insumo ou embalagem", "Saldo atual", "Unidade", "Mínimo",
            "Validade", "Consumo · 7 dias", "Saldo em 7 dias", "Situação", "Ações");
    private final Tabela historico = new Tabela("Data e hora", "Item", "Tipo", "Quantidade", "Origem", "Quem registrou");
    private final JTextField busca = Campos.busca("Buscar insumo ou embalagem", 300);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JLabel rodapeDoHistorico = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final JPanel areaChips = new JPanel(new BorderLayout());
    private String situacao = TODAS;
    private int diasDoHistorico = 30;

    /** Monta a tela. Os saldos só são buscados em {@link #aoAbrir()}. */
    public TelaEstoque() {
        this(ConexaoHost.estoque(), ConexaoHost.fornecedores(), ConexaoHost.compras(), ConexaoHost.importacao());
    }

    /**
     * Monta a tela com os contratos do servidor.
     *
     * @param remoto       de onde vêm os saldos e as movimentações
     * @param fornecedores de onde vêm os fornecedores da entrada de compra
     * @param compras      de onde vem a lista de compras
     * @param importacao   para onde vai o CSV de insumos
     */
    TelaEstoque(InsumoRemoto remoto, FornecedorRemoto fornecedores, ComprasRemoto compras, ImportacaoRemoto importacao) {
        super(new BorderLayout());
        this.remoto = remoto;
        this.fornecedores = fornecedores;
        this.compras = compras;
        this.importacao = importacao;
        setOpaque(false);
        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Saldos", Icone.PACKAGE.icone(16), criarSaldos());
        abas.addTab("Lista de compras", Icone.CLIPBOARD_LIST.icone(16), criarListaDeCompras());
        abas.addTab("Movimentações", Icone.ARROW_LEFT_RIGHT.icone(16), criarMovimentacoes());
        abas.putClientProperty("JTabbedPane.tabAreaAlignment", "leading");
        add(abas, BorderLayout.CENTER);
    }

    private JComponent criarSaldos() {
        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        tabela.setRowHeight(64);
        tabela.colunaDireita(1, 3, 4, 5, 6, 8);
        tabela.largura(0, 205, false).largura(1, 80, false).largura(2, 75, false).largura(3, 60, false)
                .largura(4, 120, false).largura(5, 120, false).largura(6, 120, false).largura(7, 150, false)
                .largura(8, 125, true);
        tabela.minimo(7, 150);
        tabela.aoClicar(8, linha -> ajustar(mostrados.get(linha)));
        if (Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)) {
            tabela.aoClicarNaLinha(linha -> cadastrar(mostrados.get(linha)));
        }

        areaAlerta.setOpaque(false);
        areaChips.setOpaque(false);
        montarChips();
        JComponent linhaDaBusca = busca;
        if (Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)) {
            Botao novo = new Botao("Novo insumo", Icone.PLUS, Botao.Estilo.SECUNDARIO);
            novo.addActionListener(e -> cadastrar(null));
            Botao importar = new Botao("Importar CSV", Icone.FILE_TEXT, Botao.Estilo.SECUNDARIO);
            importar.addActionListener(e -> importarCsv());
            linhaDaBusca = Blocos.esquerdaDireita(busca, Blocos.linha(Tema.SP_2, novo, importar));
        }
        JPanel barra = Blocos.coluna(Tema.SP_3, linhaDaBusca, areaChips);
        JPanel pagina = new JPanel(new BorderLayout(0, Tema.SP_5));
        pagina.setOpaque(false);
        pagina.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        pagina.add(areaAlerta, BorderLayout.NORTH);
        pagina.add(tabela.emCartao(barra, rodape), BorderLayout.CENTER);
        rodape.setText("Buscando o estoque no servidor...");
        return Blocos.rolavelQueEstica(pagina);
    }

    private JComponent criarListaDeCompras() {
        listaDeCompras.setRowHeight(56);
        listaDeCompras.colunaDireita(1, 2, 3, 4, 5);
        listaDeCompras.largura(0, 220, false).largura(1, 100, false).largura(2, 110, false).largura(3, 90, false)
                .largura(4, 110, false).largura(5, 150, false).largura(6, 150, true);
        JPanel p = new JPanel(new BorderLayout(0, Tema.SP_4));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(new Alerta(Alerta.Tipo.INFORMACAO, "O que comprar para os pedidos em aberto (RF13)",
                "Reservado é o que os pedidos aguardando produção vão gastar pela ficha técnica. Comprar leva o saldo "
                        + "de volta ao mínimo. A data-limite é a entrega mais próxima que usa o insumo.", null),
                BorderLayout.NORTH);
        p.add(listaDeCompras.emCartao(null, rodapeDaLista), BorderLayout.CENTER);
        return p;
    }

    private void recarregarListaDeCompras() {
        new SwingWorker<ListaDeComprasDTO, Void>() {
            @Override
            protected ListaDeComprasDTO doInBackground() throws Exception {
                return compras.listaDeCompras();
            }

            @Override
            protected void done() {
                try {
                    mostrarListaDeCompras(get());
                } catch (ExecutionException e) {
                    listaDeCompras.limpar();
                    rodapeDaLista.setText(TelaPedidos.mensagemDeFalha(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarListaDeCompras(ListaDeComprasDTO lista) {
        listaDeCompras.limpar();
        for (ItemDeCompraDTO i : lista.itens()) {
            listaDeCompras.linha(
                    i.nome(),
                    Tabela.Texto.suave(Formatos.quantidade(i.saldo()) + " " + i.unidade()),
                    Tabela.Texto.suave(Formatos.quantidade(i.reservado()) + " " + i.unidade()),
                    Tabela.Texto.suave(Formatos.quantidade(i.estoqueMinimo()) + " " + i.unidade()),
                    new Tabela.Texto(Formatos.quantidade(i.comprar()) + " " + i.unidade(), Tema.TEXTO_1, Tema.Peso.SEMINEGRITO),
                    dataLimite(i),
                    i.ruptura() ? new Tabela.Selo(RUPTURA, SeloStatus.Tom.VERMELHO)
                            : new Tabela.Selo("Abaixo do mínimo", SeloStatus.Tom.AMBAR));
        }
        rodapeDaLista.setText((lista.itens().isEmpty() ? "Nada a comprar" : lista.itens().size() + " itens para comprar")
                + "  ·  calculada às " + lista.calculadaEm().format(HORA) + " com " + lista.pedidos()
                + (lista.pedidos() == 1 ? " pedido aguardando produção" : " pedidos aguardando produção"));
        listaDeCompras.repaint();
    }

    private static Object dataLimite(ItemDeCompraDTO i) {
        if (i.precisaAte() == null) {
            return Tabela.Texto.suave("repor o mínimo");
        }
        return new Tabela.Duas(Formatos.data(i.precisaAte().toLocalDate()), "entrega às " + i.precisaAte().format(HORA));
    }

    private JComponent criarMovimentacoes() {
        historico.colunaDireita(3);
        Segmentado periodo = new Segmentado(t -> {
            diasDoHistorico = Integer.parseInt(t.substring(0, t.indexOf(' ')));
            recarregarHistorico();
        }, "30 dias", "7 dias", "90 dias");
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(historico.emCartao(periodo, rodapeDoHistorico), BorderLayout.CENTER);
        return p;
    }

    /** Toda vez que a tela abre, os saldos e o histórico são buscados de novo. */
    @Override
    public void aoAbrir() {
        recarregar();
    }

    private void recarregar() {
        new SwingWorker<List<InsumoDTO>, Void>() {
            @Override
            protected List<InsumoDTO> doInBackground() throws Exception {
                return remoto.listarInsumos();
            }

            @Override
            protected void done() {
                try {
                    todos.clear();
                    todos.addAll(get());
                    mostrarRuptura();
                    montarChips();
                    filtrar();
                    recarregarHistorico();
                    recarregarListaDeCompras();
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void recarregarHistorico() {
        int dias = diasDoHistorico;
        new SwingWorker<List<MovimentacaoDTO>, Void>() {
            @Override
            protected List<MovimentacaoDTO> doInBackground() throws Exception {
                return remoto.listarMovimentacoes(dias);
            }

            @Override
            protected void done() {
                try {
                    mostrarHistorico(get());
                } catch (ExecutionException e) {
                    historico.limpar();
                    rodapeDoHistorico.setText(TelaPedidos.mensagemDeFalha(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarFalha(Throwable causa) {
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar o estoque",
                TelaPedidos.mensagemDeFalha(causa), "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocarAlerta(alerta);
        rodape.setText("Sem conexão com o servidor");
    }

    private void mostrarRuptura() {
        List<InsumoDTO> ruptura = todos.stream().filter(i -> situacao(i).equals(RUPTURA)).toList();
        if (ruptura.isEmpty()) {
            trocarAlerta(null);
            return;
        }
        long acabando = todos.stream().filter(i -> situacao(i).equals(ACABANDO)).count();
        StringBuilder detalhe = new StringBuilder();
        for (InsumoDTO i : ruptura) {
            detalhe.append(detalhe.length() > 0 ? " · " : "").append(i.nome()).append(": faltam ")
                    .append(Formatos.quantidade(i.saldoPrevisto().negate())).append(" ").append(i.unidade());
        }
        detalhe.append(". Mais ").append(acabando).append(" acabando.");
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, ruptura.size()
                + (ruptura.size() == 1 ? " item com ruptura prevista" : " itens com ruptura prevista")
                + " nos próximos 7 dias", detalhe.toString(), "Ver itens em ruptura");
        alerta.getBotao().addActionListener(e -> {
            situacao = RUPTURA;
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
        String escolhido = situacao;
        Chips chips = new Chips(t -> {
            situacao = t;
            filtrar();
        });
        chips.adicionar(TODAS, todos.size(), SeloStatus.Tom.CINZA);
        chips.adicionar(RUPTURA, contar(RUPTURA), SeloStatus.Tom.VERMELHO);
        chips.adicionar(ACABANDO, contar(ACABANDO), SeloStatus.Tom.AMBAR);
        chips.adicionar(OK, contar(OK), SeloStatus.Tom.VERDE);
        chips.adicionar(VENCE, (int) todos.stream().filter(i -> venceEmAte7Dias(i, LocalDate.now())).count(),
                SeloStatus.Tom.AMBAR);
        if (!escolhido.equals(TODAS)) {
            chips.escolher(escolhido);
        }
        areaChips.removeAll();
        areaChips.add(chips, BorderLayout.CENTER);
        areaChips.revalidate();
        areaChips.repaint();
    }

    private int contar(String qual) {
        return (int) todos.stream().filter(i -> situacao(i).equals(qual)).count();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        LocalDate hoje = LocalDate.now();
        mostrados.clear();
        tabela.limpar();
        for (InsumoDTO i : todos) {
            boolean passaSituacao = situacao.equals(TODAS)
                    || (situacao.equals(VENCE) ? venceEmAte7Dias(i, hoje) : situacao(i).equals(situacao));
            if (passaSituacao && (termo.isEmpty() || i.nome().toLowerCase(Locale.ROOT).contains(termo))) {
                mostrados.add(i);
            }
        }
        for (int n = 0; n < mostrados.size(); n++) {
            InsumoDTO i = mostrados.get(n);
            String s = situacao(i);
            SeloStatus.Tom tom = s.equals(RUPTURA) ? SeloStatus.Tom.VERMELHO : s.equals(ACABANDO) ? SeloStatus.Tom.AMBAR
                    : SeloStatus.Tom.VERDE;
            Color corSaldo = s.equals(RUPTURA) ? Tema.ACAO_PERIGO : s.equals(ACABANDO) ? new Color(0x8A3B0A) : Tema.TEXTO_1;
            tabela.linha(
                    new Tabela.Duas(i.nome(), custoPorUnidade(i.custoUnitario(), i.unidade())
                            + (i.ultimoFornecedor() == null ? "" : " · " + i.ultimoFornecedor())),
                    new Tabela.Texto(Formatos.quantidade(i.saldo()), corSaldo, Tema.Peso.SEMINEGRITO),
                    Tabela.Texto.suave(i.unidade()),
                    Tabela.Texto.suave(Formatos.quantidade(i.estoqueMinimo())),
                    validade(i, hoje),
                    new Tabela.Duas(Formatos.quantidade(i.consumoPrevisto()),
                            i.pedidos() == 1 ? "1 pedido" : i.pedidos() + " pedidos"),
                    new Tabela.Texto(Formatos.quantidade(i.saldoPrevisto()), corSaldo, Tema.Peso.SEMINEGRITO),
                    new Tabela.Selo(s, tom),
                    new Tabela.Acao("Ajustar", Icone.SLIDERS_HORIZONTAL));
            if (s.equals(RUPTURA)) {
                tabela.destacarLinha(n, new Color(0xFFF7F7));
            }
        }
        rodape.setText(mostrados.size() + " de " + todos.size()
                + " itens  ·  consumo previsto pelos pedidos aguardando produção com entrega em até 7 dias");
        tabela.repaint();
    }

    private void mostrarHistorico(List<MovimentacaoDTO> movimentacoes) {
        historico.limpar();
        for (MovimentacaoDTO m : movimentacoes) {
            boolean perda = "PERDA".equals(m.tipo());
            Color cor = m.entrada() ? new Color(0x166534) : perda ? Tema.ACAO_PERIGO : Tema.TEXTO_1;
            String[] origem = origem(m);
            historico.linha(
                    new Tabela.Duas(Formatos.data(m.dataHora().toLocalDate()), m.dataHora().format(HORA)),
                    m.insumo(),
                    new Tabela.Selo(rotuloDoTipo(m.tipo()), tomDoTipo(m.tipo())),
                    new Tabela.Texto((m.entrada() ? "+ " : "− ") + Formatos.quantidade(m.quantidade()) + " " + m.unidade(),
                            cor, Tema.Peso.SEMINEGRITO),
                    new Tabela.Duas(origem[0], origem[1]),
                    m.quemRegistrou() == null ? "Sistema" : m.quemRegistrou());
        }
        rodapeDoHistorico.setText(movimentacoes.size() + " movimentações nos últimos " + diasDoHistorico
                + " dias  ·  ajustes e perdas sempre com motivo; nada é apagado");
        historico.repaint();
    }

    /**
     * A situação do item depois do consumo previsto.
     *
     * @param i o insumo
     * @return {@value #RUPTURA}, {@value #ACABANDO} ou {@value #OK}
     */
    static String situacao(InsumoDTO i) {
        BigDecimal previsto = i.saldoPrevisto();
        if (previsto.signum() < 0) {
            return RUPTURA;
        }
        return previsto.compareTo(i.estoqueMinimo()) < 0 ? ACABANDO : OK;
    }

    /**
     * Diz se a validade do lote em estoque vence em até 7 dias (ou já venceu).
     *
     * @param i    o insumo
     * @param hoje o dia de hoje
     * @return {@code true} se vence em até 7 dias
     */
    static boolean venceEmAte7Dias(InsumoDTO i, LocalDate hoje) {
        return i.validade() != null && ChronoUnit.DAYS.between(hoje, i.validade()) <= 7;
    }

    /** A célula da validade: data e quanto falta, em âmbar até 7 dias e em vermelho se já venceu. */
    private static Object validade(InsumoDTO i, LocalDate hoje) {
        if (i.validade() == null) {
            return Tabela.Texto.suave("—");
        }
        long dias = ChronoUnit.DAYS.between(hoje, i.validade());
        if (dias < 0) {
            return new Tabela.Duas(Formatos.data(i.validade()), "vencido", Tema.ACAO_PERIGO);
        }
        if (dias <= 7) {
            return new Tabela.Duas(Formatos.data(i.validade()), dias == 0 ? "vence hoje" : "vence em " + dias
                    + (dias == 1 ? " dia" : " dias"), new Color(0x8A3B0A));
        }
        return Tabela.Texto.suave(i.validade().format(MES_ANO));
    }

    /**
     * O custo por unidade com as casas que importam: insumos em grama custam frações de centavo.
     *
     * @param custo   o custo de uma unidade
     * @param unidade a unidade
     * @return ex.: {@code "R$ 0,0045/g"} ou {@code "R$ 3,50/un"}
     */
    public static String custoPorUnidade(BigDecimal custo, String unidade) {
        DecimalFormat f = new DecimalFormat("#,##0.00##", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        return "R$ " + f.format(custo) + "/" + unidade;
    }

    /**
     * O nome do tipo de movimentação para o selo.
     *
     * @param tipo o tipo gravado no banco
     * @return ex.: "Entrada" ou "Perda"
     */
    static String rotuloDoTipo(String tipo) {
        return switch (tipo) {
            case "ENTRADA_COMPRA" -> "Entrada";
            case "AJUSTE_ENTRADA", "AJUSTE_SAIDA" -> "Ajuste";
            case "PERDA" -> "Perda";
            case "SAIDA_PRODUCAO" -> "Saída";
            default -> tipo;
        };
    }

    private static SeloStatus.Tom tomDoTipo(String tipo) {
        return switch (tipo) {
            case "ENTRADA_COMPRA" -> SeloStatus.Tom.VERDE;
            case "PERDA" -> SeloStatus.Tom.VERMELHO;
            case "SAIDA_PRODUCAO" -> SeloStatus.Tom.AZUL;
            default -> SeloStatus.Tom.CINZA;
        };
    }

    /**
     * De onde veio a movimentação, em duas linhas.
     *
     * @param m a movimentação
     * @return a linha principal e a de baixo
     */
    static String[] origem(MovimentacaoDTO m) {
        return switch (m.tipo()) {
            case "SAIDA_PRODUCAO" -> new String[]{"Pedido #" + m.idPedido(), "baixa pela ficha (RN03)"};
            case "ENTRADA_COMPRA" -> new String[]{m.fornecedor() == null ? "Compra" : m.fornecedor(), "compra"};
            case "PERDA" -> m.idPedido() != null
                    ? new String[]{"Pedido #" + m.idPedido(), "cancelado em produção (RN08)"}
                    : new String[]{"Motivo: " + (m.motivo() == null ? "não informado" : m.motivo()), "perda"};
            default -> new String[]{"Motivo: " + (m.motivo() == null ? "não informado" : m.motivo()), "ajuste manual"};
        };
    }

    /**
     * Lê uma quantidade ou um valor digitado no jeito brasileiro.
     *
     * @param texto o que foi digitado, ex.: "1.500" ou "2,5"
     * @return o número, ou {@code null} se estiver vazio ou não for um número maior que zero
     */
    public static BigDecimal lerNumero(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.trim();
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(',', '.');
        } else if (limpo.matches("\\d{1,3}(\\.\\d{3})+")) {
            limpo = limpo.replace(".", "");
        }
        try {
            BigDecimal valor = new BigDecimal(limpo);
            return valor.signum() > 0 ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void ajustar(InsumoDTO item) {
        JComboBox<TipoDeAjuste> tipo = new JComboBox<>(TipoDeAjuste.values());
        JTextField quantidade = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: 200"), 12);
        JTextField motivo = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: contagem física, estragou"),
                TAMANHO_DO_MOTIVO);
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Saldo agora: " + Formatos.quantidade(item.saldo()) + " " + item.unidade()));
        formulario.add(new JLabel("O que aconteceu:"));
        formulario.add(tipo);
        formulario.add(new JLabel("Quantidade (" + item.unidade() + "):"));
        formulario.add(quantidade);
        formulario.add(new JLabel("Motivo (obrigatório):"));
        formulario.add(motivo);
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(this, formulario, "Ajustar estoque · " + item.nome(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return;
            }
            BigDecimal qtd = lerNumero(quantidade.getText());
            String aviso = qtd == null ? "Digite a quantidade, maior que zero, em " + item.unidade() + "."
                    : motivo.getText().isBlank() ? "Informe o motivo: todo ajuste de estoque fica registrado com ele."
                    : null;
            if (aviso != null) {
                JOptionPane.showMessageDialog(this, aviso, "Confira o ajuste", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                InsumoDTO novo = remoto.registrarAjuste(Sessao.idDoUsuario(), item.idInsumo(),
                        (TipoDeAjuste) tipo.getSelectedItem(), qtd, motivo.getText().trim());
                JOptionPane.showMessageDialog(this, "Ajuste registrado. Saldo de " + novo.nome() + ": "
                        + Formatos.quantidade(novo.saldo()) + " " + novo.unidade() + ".", "Ajustar estoque",
                        JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Ajustar estoque",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Cadastra um insumo novo ou altera o cadastro de um existente (só a gestão; o servidor confere).
     * O saldo não muda aqui: ele só muda pelas movimentações (RN12). Na alteração, "Excluir insumo" tira
     * do cadastro o insumo fora das fichas técnicas e sem movimentação.
     *
     * @param atual o insumo a alterar, ou {@code null} para cadastrar um novo
     */
    private void cadastrar(InsumoDTO atual) {
        JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: Leite condensado"), TAMANHO_DO_NOME);
        JTextField unidade = Digitacao.limitar(Campos.estilizar(new JTextField(), "g, ml, kg, l ou un"), TAMANHO_DA_UNIDADE);
        JTextField minimo = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: 1200"), 12);
        JTextField custo = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: 0,0185"), 12);
        JTextField validade = Digitacao.data(Campos.estilizar(new JTextField(), "dd/mm/aaaa"));
        if (atual != null) {
            nome.setText(atual.nome());
            unidade.setText(atual.unidade());
            minimo.setText(numeroParaDigitar(atual.estoqueMinimo()));
            custo.setText(numeroParaDigitar(atual.custoUnitario()));
            validade.setText(atual.validade() == null ? "" : Formatos.data(atual.validade()));
        }
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        if (atual != null) {
            formulario.add(new JLabel("Saldo: " + Formatos.quantidade(atual.saldo()) + " " + atual.unidade()
                    + " (muda só pela entrada, pelo ajuste ou pela perda)"));
        }
        formulario.add(new JLabel("Nome:"));
        formulario.add(nome);
        formulario.add(new JLabel("Unidade de medida:"));
        formulario.add(unidade);
        formulario.add(new JLabel("Estoque mínimo (abaixo dele entra na lista de compras):"));
        formulario.add(minimo);
        formulario.add(new JLabel("Custo de uma unidade (R$, até 4 casas):"));
        formulario.add(custo);
        formulario.add(new JLabel("Validade do lote atual (opcional):"));
        formulario.add(validade);
        String titulo = atual == null ? "Novo insumo" : "Alterar cadastro · " + atual.nome();
        String[] opcoes = atual == null ? new String[]{"OK", "Cancelar"}
                : new String[]{"Salvar", "Excluir insumo", "Cancelar"};
        while (true) {
            int resposta = JOptionPane.showOptionDialog(this, formulario, titulo, JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, opcoes, opcoes[0]);
            if (atual != null && resposta == 1) {
                excluir(atual);
                return;
            }
            if (resposta != 0) {
                return;
            }
            LeituraDoInsumo leitura = lerInsumo(nome.getText(), unidade.getText(), minimo.getText(), custo.getText(),
                    validade.getText());
            if (leitura.erro() != null) {
                JOptionPane.showMessageDialog(this, leitura.erro(), "Confira o insumo", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                InsumoDTO gravado = atual == null
                        ? remoto.cadastrarInsumo(Sessao.idDoUsuario(), leitura.insumo())
                        : remoto.atualizarInsumo(Sessao.idDoUsuario(), atual.idInsumo(), leitura.insumo());
                JOptionPane.showMessageDialog(this, gravado.nome() + (atual == null
                        ? " cadastrado com saldo zero: a primeira quantidade entra pela entrada de compra."
                        : " alterado."), titulo, JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), titulo, JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void excluir(InsumoDTO insumo) {
        int confirmacao = JOptionPane.showConfirmDialog(this, "Excluir " + insumo.nome() + "?\n\nSó sai o insumo que "
                        + "não está em nenhuma ficha técnica e nunca teve movimentação no estoque (saldo agora: "
                        + Formatos.quantidade(insumo.saldo()) + " " + insumo.unidade() + ").\nNão dá para desfazer, "
                        + "e a ação fica no log de auditoria.", "Excluir insumo", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirmacao != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            remoto.excluirInsumo(Sessao.idDoUsuario(), insumo.idInsumo());
            JOptionPane.showMessageDialog(this, insumo.nome() + " excluído.", "Excluir insumo",
                    JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Excluir insumo",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Confere o cadastro do insumo antes de mandar ao servidor, que confere de novo.
     *
     * @param nome     o nome
     * @param unidade  a unidade de medida
     * @param minimo   o estoque mínimo, como digitado (vazio vale zero)
     * @param custo    o custo de uma unidade, como digitado
     * @param validade a validade em dd/mm/aaaa, ou vazio
     * @return o insumo para mandar ou o aviso do que corrigir
     */
    static LeituraDoInsumo lerInsumo(String nome, String unidade, String minimo, String custo, String validade) {
        if (nome == null || nome.isBlank()) {
            return new LeituraDoInsumo(null, "Preencha o nome do insumo.");
        }
        if (unidade == null || unidade.isBlank()) {
            return new LeituraDoInsumo(null, "Preencha a unidade de medida (g, ml, kg, l ou un).");
        }
        BigDecimal valorMinimo = minimo == null || minimo.isBlank() ? BigDecimal.ZERO : lerZeroOuMais(minimo);
        if (valorMinimo == null) {
            return new LeituraDoInsumo(null, "Digite o estoque mínimo, zero ou mais (ex.: 1200).");
        }
        BigDecimal valorCusto = lerZeroOuMais(custo);
        if (valorCusto == null) {
            return new LeituraDoInsumo(null, "Digite o custo de uma unidade, zero ou mais (ex.: 0,0185).");
        }
        LocalDate data = null;
        if (validade != null && !Digitacao.digitos(validade).isEmpty()) {
            try {
                data = LocalDate.parse(validade.trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu")
                        .withResolverStyle(ResolverStyle.STRICT));
            } catch (DateTimeParseException e) {
                return new LeituraDoInsumo(null, "A validade " + validade.trim() + " não é uma data: use dd/mm/aaaa.");
            }
        }
        return new LeituraDoInsumo(new NovoInsumoDTO(nome.trim(), unidade.trim(), valorMinimo, valorCusto, data), null);
    }

    private static BigDecimal lerZeroOuMais(String texto) {
        BigDecimal valor = lerNumero(texto);
        if (valor != null) {
            return valor;
        }
        return texto != null && texto.trim().matches("0+([.,]0*)?") ? BigDecimal.ZERO : null;
    }

    private static String numeroParaDigitar(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /**
     * O resultado da conferência do cadastro do insumo.
     *
     * @param insumo o insumo para mandar ao servidor, ou {@code null}
     * @param erro   o aviso do que corrigir, ou {@code null}
     */
    record LeituraDoInsumo(NovoInsumoDTO insumo, String erro) {
    }

    private void importarCsv() {
        JFileChooser escolha = new JFileChooser();
        escolha.setDialogTitle("Importar insumos por CSV");
        escolha.setFileFilter(new FileNameExtensionFilter("Planilha CSV (separada por ponto e vírgula)", "csv"));
        if (escolha.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String conteudo;
        try {
            conteudo = lerArquivo(escolha.getSelectedFile().toPath());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Não deu para ler o arquivo: " + e.getMessage(), "Importar CSV",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            ResultadoDaImportacaoDTO conferido = importacao.conferirInsumos(conteudo);
            if (!conferido.podeGravar()) {
                JOptionPane.showMessageDialog(this, resumoDaConferencia(conferido), "Nada foi importado",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            int resposta = JOptionPane.showConfirmDialog(this, resumoDaConferencia(conferido) + "\n\nImportar agora?",
                    "Importar CSV", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (resposta != JOptionPane.YES_OPTION) {
                return;
            }
            ResultadoDaImportacaoDTO gravado = importacao.importarInsumos(Sessao.idDoUsuario(), conteudo);
            if (gravado.gravadas() == 0) {
                JOptionPane.showMessageDialog(this, resumoDaConferencia(gravado), "Nada foi importado",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, gravado.gravadas() + (gravado.gravadas() == 1 ? " insumo importado"
                    : " insumos importados") + " com saldo zero. Registre a entrada da compra para dar saldo.",
                    "Importar CSV", JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Importar CSV", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Lê o CSV em UTF-8 ou, se não for, no padrão do Excel no Windows (Windows-1252).
     *
     * @param arquivo o arquivo escolhido
     * @return o texto do arquivo
     * @throws IOException se não der para ler
     */
    static String lerArquivo(Path arquivo) throws IOException {
        try {
            return Files.readString(arquivo, StandardCharsets.UTF_8);
        } catch (CharacterCodingException e) {
            return Files.readString(arquivo, Charset.forName("windows-1252"));
        }
    }

    /**
     * O resumo da conferência do CSV: quantos insumos estão certos e as linhas com erro.
     *
     * @param r o resultado da conferência
     * @return o texto para mostrar
     */
    static String resumoDaConferencia(ResultadoDaImportacaoDTO r) {
        StringBuilder texto = new StringBuilder();
        texto.append(r.validas().size()).append(r.validas().size() == 1 ? " insumo certo" : " insumos certos");
        if (!r.validas().isEmpty()) {
            texto.append(": ").append(String.join(", ", r.validas().stream().map(LinhaDeInsumoDTO::nome).limit(10).toList()))
                    .append(r.validas().size() > 10 ? "..." : "");
        }
        texto.append('.');
        if (!r.erros().isEmpty()) {
            texto.append("\n\n").append(r.erros().size()).append(r.erros().size() == 1 ? " erro" : " erros")
                    .append(" (a importação é tudo ou nada: corrija e tente de novo):");
            for (ErroDeImportacaoDTO erro : r.erros().stream().limit(12).toList()) {
                texto.append("\nLinha ").append(erro.linha()).append(": ").append(erro.mensagem());
            }
            if (r.erros().size() > 12) {
                texto.append("\n...");
            }
        }
        return texto.toString();
    }

    /** Botão "Registrar entrada" do cabeçalho: a compra de um insumo, com o fornecedor e o valor pago. */
    @Override
    public void acaoPrincipal() {
        if (todos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Os insumos ainda não foram carregados do servidor.",
                    "Registrar entrada", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<FornecedorDTO> lista;
        try {
            lista = fornecedores.listarFornecedores();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Registrar entrada",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (lista.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cadastre o fornecedor antes (menu Fornecedores).",
                    "Registrar entrada", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JComboBox<String> insumo = new JComboBox<>(todos.stream().map(i -> i.nome() + " (" + i.unidade() + ")")
                .toArray(String[]::new));
        JComboBox<String> fornecedor = new JComboBox<>(lista.stream().map(FornecedorDTO::nome).toArray(String[]::new));
        JTextField quantidade = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: 5000"), 12);
        JTextField total = Digitacao.valor(Campos.estilizar(new JTextField(), "0,00"));
        JLabel custoAtual = new JLabel();
        insumo.addActionListener(e -> custoAtual.setText("Custo atual: " + custoPorUnidade(
                todos.get(insumo.getSelectedIndex()).custoUnitario(), todos.get(insumo.getSelectedIndex()).unidade())));
        insumo.setSelectedIndex(0);
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Insumo ou embalagem:"));
        formulario.add(insumo);
        formulario.add(custoAtual);
        formulario.add(new JLabel("Fornecedor:"));
        formulario.add(fornecedor);
        formulario.add(new JLabel("Quantidade comprada (na unidade do insumo):"));
        formulario.add(quantidade);
        formulario.add(new JLabel("Valor total pago (R$):"));
        formulario.add(total);
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(this, formulario, "Registrar entrada",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return;
            }
            InsumoDTO escolhido = todos.get(insumo.getSelectedIndex());
            BigDecimal qtd = lerNumero(quantidade.getText());
            BigDecimal valor = lerNumero(total.getText());
            if (qtd == null || valor == null) {
                JOptionPane.showMessageDialog(this, qtd == null
                        ? "Digite a quantidade comprada, maior que zero, em " + escolhido.unidade() + "."
                        : "Digite o valor total pago, ex.: 45,00.", "Confira a entrada", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            BigDecimal custo = valor.divide(qtd, 4, RoundingMode.HALF_UP);
            try {
                InsumoDTO novo = remoto.registrarEntrada(Sessao.idDoUsuario(), escolhido.idInsumo(),
                        lista.get(fornecedor.getSelectedIndex()).idFornecedor(), qtd, custo);
                JOptionPane.showMessageDialog(this, "Entrada registrada a " + custoPorUnidade(custo, novo.unidade())
                        + ". Saldo de " + novo.nome() + ": " + Formatos.quantidade(novo.saldo()) + " " + novo.unidade()
                        + ".", "Registrar entrada", JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Registrar entrada",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}

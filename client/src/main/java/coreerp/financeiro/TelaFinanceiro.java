package coreerp.financeiro;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fiscal.FiscalRemoto;
import coreerp.fiscal.ResumoFiscalDTO;
import coreerp.parametro.DadosDaLojaDTO;
import coreerp.parametro.ParametroRemoto;
import coreerp.pedido.TelaPedidos;
import coreerp.relatorio.MargemDoPedidoDTO;
import coreerp.relatorio.RelatorioRemoto;
import coreerp.relatorio.TipoDeRelatorio;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Tela;
import coreerp.pagamento.FormaPagamento;
import coreerp.principal.Sessao;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Cartao;
import coreerp.visual.CartaoIndicador;
import coreerp.visual.Chips;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.GraficoBarras;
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
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Financeiro (M08 · RF03, RF04, RF05), com três abas:
 * <ol>
 *   <li><b>Contas a pagar e a receber:</b> pendências no topo, indicadores, filtros e a lista
 *       com "Marcar pago" / "Marcar recebido";</li>
 *   <li><b>Fluxo de caixa:</b> entradas e saídas por semana, realizado × previsto, com a reserva mínima;</li>
 *   <li><b>Lucro por pedido:</b> receita − taxas − insumos − entrega de cada pedido (RN05), o resumo
 *       fiscal com o imposto estimado (RF09) e a exportação dos relatórios em CSV (RF15).</li>
 * </ol>
 *
 * <p>As abas 1 e 2 vêm do servidor pelo {@link FinanceiroRemoto}: a lista é recarregada toda vez
 * que a tela abre e depois de cada ação (lançar, pagar, receber, cancelar). As chamadas rodam num
 * {@link SwingWorker}, para a tela não travar esperando a rede. As despesas ficam no banco, e as contas
 * a receber são os pedidos gravados: o valor recebido aqui vira um pagamento do pedido, por isso só
 * aceita as formas dos pedidos. A aba 3 vem do {@link RelatorioRemoto} e do {@link FiscalRemoto}, com as
 * mesmas contas do Dashboard.</p>
 */
public class TelaFinanceiro extends JPanel implements Tela {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA_DIGITADA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_CURTO = DateTimeFormatter.ofPattern("EEE", PT_BR);
    private static final String[] FORMAS = {"Pix", "Boleto", "Dinheiro", "Cartão de débito", "Cartão de crédito", "Transferência"};
    private static final String[] FORMAS_DOS_PEDIDOS = Arrays.stream(FormaPagamento.values())
            .map(FormaPagamento::getNomeExibicao).toArray(String[]::new);
    private static final Color VERDE = new Color(0x166534);
    private static final Color MARROM = new Color(0x8A3B0A);

    /** Uma linha da lista: uma conta a pagar ou uma conta a receber, já no formato da tela. */
    private record Linha(boolean aReceber, long id, LocalDate vencimento, String descricao, String detalhe,
                         String categoria, BigDecimal valor, SituacaoConta situacao, String comprovante,
                         String pagoEm, LocalDate pagoEmData, BigDecimal saldo) {
    }

    /** O que vem do servidor numa recarga. */
    private record Dados(List<ContaPagarDTO> pagar, List<ContaReceberDTO> receber, FluxoDeCaixaDTO fluxo) {
    }

    private final FinanceiroRemoto financeiro = ConexaoHost.financeiro();
    private final RelatorioRemoto relatorios = ConexaoHost.relatorios();
    private final FiscalRemoto fiscal = ConexaoHost.fiscal();
    private final ParametroRemoto parametros = ConexaoHost.parametros();

    /** A margem abaixo da qual o pedido aparece em vermelho, em porcentagem. */
    static final BigDecimal MARGEM_MINIMA = new BigDecimal("40");
    private static final String ESTE_MES = "Este mês";
    private static final String MES_PASSADO = "Mês passado";
    private static final String ULTIMOS_90_DIAS = "Últimos 90 dias";
    private static final String BOM = "\uFEFF";
    private final Tabela tabelaLucro = new Tabela("Pedido", "Receita", "Taxas", "Insumos (ficha)", "Entrega", "Lucro", "Margem");
    private final JLabel rodapeLucro = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlertaLucro = new JPanel(new BorderLayout());
    private final CartaoIndicador receitasDoPeriodo = new CartaoIndicador(Icone.ARROW_DOWN_LEFT, "Receitas", "—", "");
    private final CartaoIndicador despesasDoPeriodo = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "Despesas pagas", "—", "");
    private final CartaoIndicador impostoDoPeriodo = new CartaoIndicador(Icone.RECEIPT, "Imposto estimado", "—", "");
    private final CartaoIndicador resultadoDoPeriodo = new CartaoIndicador(Icone.TRENDING_UP, "Resultado", "—", "");
    private String periodoDoLucro = ESTE_MES;
    private final LocalDate fimDoMes = LocalDate.now().with(TemporalAdjusters.lastDayOfMonth());

    private final List<Linha> linhas = new ArrayList<>();
    private final List<Linha> mostradas = new ArrayList<>();
    private final Tabela tabela = new Tabela("Vencimento", "Descrição", "Categoria", "Valor", "Status", "Comprovante", "Ações");
    private final JTextField busca = Campos.busca("Buscar descrição", 240);
    private final JComboBox<String> categorias = new JComboBox<>();
    private final JLabel rodape = Blocos.texto("Carregando as contas do servidor…", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final CartaoIndicador aPagar = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "A pagar até " + Formatos.dataCurta(fimDoMes), "—", "");
    private final CartaoIndicador aReceber = new CartaoIndicador(Icone.ARROW_DOWN_LEFT, "A receber até " + Formatos.dataCurta(fimDoMes), "—", "");
    private final CartaoIndicador atrasados = new CartaoIndicador(Icone.ALARM_CLOCK, "Atrasados", "—", "");
    private final CartaoIndicador pagoNoMes = new CartaoIndicador(Icone.CIRCLE_CHECK, "Pago no mês", "—", "");
    private final JPanel fluxoConteudo = new JPanel(new BorderLayout());
    private String lado = "Todas";
    private String filtroSituacao = "Todos";
    private static final int TAMANHO_DO_MOTIVO = 200;

    private String situacaoDaCarga = "carregando…";
    private Runnable atualizarCabecalho = () -> { };

    /** Monta a tela com as três abas. Os dados chegam em {@link #aoAbrir()}. */
    public TelaFinanceiro() {
        super(new BorderLayout());
        setOpaque(false);
        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Contas a pagar e a receber", Icone.RECEIPT.icone(16), criarContas());
        abas.addTab("Fluxo de caixa", Icone.CHART_COLUMN.icone(16), criarFluxoDeCaixa());
        abas.addTab("Lucro por pedido", Icone.TRENDING_UP.icone(16), criarLucroPorPedido());
        add(abas, BorderLayout.CENTER);
    }

    @Override
    public void aoAbrir() {
        recarregar();
        recarregarLucro();
    }

    @Override
    public void conectarCabecalho(Runnable atualizar) {
        this.atualizarCabecalho = atualizar;
    }

    @Override
    public String subtitulo() {
        String mes = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR));
        mes = mes.substring(0, 1).toUpperCase(PT_BR) + mes.substring(1);
        return mes + " · " + situacaoDaCarga;
    }

    // ------------------------------------------------------------------
    // Conversa com o servidor
    // ------------------------------------------------------------------

    /** Busca as contas e o fluxo de caixa no servidor e redesenha as abas 1 e 2. */
    private void recarregar() {
        LocalDate hoje = LocalDate.now();
        LocalDate inicio = hoje.minusDays(14).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate fim = inicio.plusDays(34); // 5 semanas: 2 que passaram, a atual e 2 que vêm
        new SwingWorker<Dados, Void>() {
            @Override
            protected Dados doInBackground() throws Exception {
                return new Dados(financeiro.listarContasPagar(), financeiro.listarContasReceber(),
                        financeiro.fluxoDeCaixa(inicio, fim));
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** Uma ação que muda uma conta no servidor (pagar, receber, lançar, cancelar). */
    @FunctionalInterface
    private interface Acao {
        void executar() throws RemoteException;
    }

    /** Executa a ação no servidor fora da tela e, se der certo, recarrega a lista. */
    private void executar(String titulo, Acao acao) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                acao.executar();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    recarregar();
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String mensagem = causa instanceof RegraDeNegocioException ? causa.getMessage()
                            : causa instanceof RemoteException ? "Não foi possível falar com o servidor. "
                            + "Confira se o computador do servidor está ligado e na mesma rede."
                            : "Erro inesperado: " + causa.getMessage();
                    JOptionPane.showMessageDialog(TelaFinanceiro.this, mensagem, titulo, JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrar(Dados dados) {
        LocalDate hoje = LocalDate.now();
        linhas.clear();
        for (ContaPagarDTO c : dados.pagar()) {
            linhas.add(new Linha(false, c.id(), c.vencimento(), c.descricao(),
                    c.situacao() == SituacaoConta.CANCELADA ? "Cancelada: " + c.motivoCancelamento()
                            : c.favorecido() == null ? "" : c.favorecido(),
                    c.categoria().getRotulo(), c.valor(), c.situacao(), c.comprovante(),
                    c.pagaEm() == null ? null : Formatos.dataCurta(c.pagaEm()) + " · " + c.formaPagamento(),
                    c.pagaEm(), null));
        }
        for (ContaReceberDTO c : dados.receber()) {
            String detalhe = c.descricao();
            if (c.valorRecebido().signum() > 0 && c.saldo().signum() > 0) {
                detalhe += " · recebido " + Formatos.moeda(c.valorRecebido()) + " de " + Formatos.moeda(c.valorTotal());
            }
            String titulo = c.cliente() + (c.idPedido() == null ? "" : " · pedido #" + c.idPedido());
            linhas.add(new Linha(true, c.id(), c.vencimento(), titulo, detalhe, "Pedidos",
                    c.situacao() == SituacaoConta.PAGA ? c.valorTotal() : c.saldo(), c.situacao(), null,
                    c.ultimoRecebimento() == null ? null
                            : Formatos.dataCurta(c.ultimoRecebimento()) + " · " + c.formaUltimoRecebimento(),
                    c.ultimoRecebimento(), c.saldo()));
        }
        // Primeiro o que precisa de ação (atrasadas, depois pendentes pelo vencimento);
        // depois o que já foi resolvido, do mais recente para o mais antigo.
        linhas.sort(Comparator.comparingInt((Linha l) -> ordem(l.situacao()))
                .thenComparing((a, b) -> emAberto(a.situacao())
                        ? a.vencimento().compareTo(b.vencimento())
                        : b.vencimento().compareTo(a.vencimento())));
        atualizarAlerta();
        filtrar();
        montarFluxo(dados.fluxo(), hoje);
        situacaoDaCarga = "atualizado às " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        atualizarCabecalho.run();
    }

    private static int ordem(SituacaoConta s) {
        return switch (s) {
            case ATRASADA -> 0;
            case PENDENTE -> 1;
            case PAGA -> 2;
            case CANCELADA -> 3;
        };
    }

    private static boolean emAberto(SituacaoConta s) {
        return s == SituacaoConta.PENDENTE || s == SituacaoConta.ATRASADA;
    }

    private void mostrarFalha(Throwable causa) {
        String titulo = causa instanceof RemoteException ? "Não foi possível falar com o servidor"
                : "Não foi possível carregar o Financeiro";
        String detalhe = causa instanceof RemoteException
                ? "Confira se o computador do servidor está ligado e na mesma rede."
                : causa.getMessage();
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, titulo, detalhe, "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocar(areaAlerta, alerta);
        rodape.setText("Sem conexão com o servidor");
        situacaoDaCarga = "sem conexão com o servidor";
        atualizarCabecalho.run();
        trocar(fluxoConteudo, Blocos.texto("Sem dados do fluxo de caixa: " + titulo.toLowerCase(PT_BR) + ".",
                Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
    }

    private static void trocar(JPanel area, JComponent novo) {
        area.removeAll();
        area.add(novo, BorderLayout.CENTER);
        area.revalidate();
        area.repaint();
    }

    // ------------------------------------------------------------------
    // Aba 1: contas a pagar e a receber (RF03, RF04)
    // ------------------------------------------------------------------

    private JComponent criarContas() {
        areaAlerta.setOpaque(false);
        aReceber.destacar(VERDE, null);
        atrasados.destacar(Tema.ACAO_PERIGO, new Color(0xFBC2C2));
        JPanel indicadores = Blocos.grade(4, Tema.SP_4, aPagar, aReceber, atrasados, pagoNoMes);

        Segmentado ladoSeg = new Segmentado(t -> {
            lado = t;
            filtrar();
        }, "Todas", "A pagar", "A receber");
        Chips chips = new Chips(t -> {
            filtroSituacao = t;
            filtrar();
        });
        chips.adicionar("Todos", null, SeloStatus.Tom.CINZA);
        chips.adicionar("Pendente", null, SeloStatus.Tom.AMBAR);
        chips.adicionar("Atrasado", null, SeloStatus.Tom.VERMELHO);
        chips.adicionar("Pago", null, SeloStatus.Tom.VERDE);
        chips.adicionar("Cancelado", null, SeloStatus.Tom.CINZA);

        categorias.addItem("Todas as categorias");
        categorias.addItem("Pedidos");
        for (CategoriaDespesa c : CategoriaDespesa.values()) {
            categorias.addItem(c.getRotulo());
        }
        categorias.setPreferredSize(new Dimension(200, Tema.ALTURA_CONTROLE));
        categorias.addActionListener(e -> filtrar());

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.colunaDireita(3, 6);
        tabela.largura(0, 110, false).largura(1, 300, false).largura(2, 130, false).largura(3, 125, false)
                .largura(4, 105, false).largura(5, 165, false).largura(6, 175, false);
        tabela.minimo(3, 115).minimo(4, 105).minimo(6, 175);
        tabela.aoClicar(6, linha -> darBaixa(mostradas.get(linha)));
        tabela.aoClicarNaLinha(linha -> oferecerCancelamento(mostradas.get(linha)));

        JPanel barra = Blocos.coluna(Tema.SP_3,
                Blocos.esquerdaDireita(Blocos.linha(Tema.SP_3, ladoSeg, busca), categorias), chips);
        JPanel pagina = new JPanel(new BorderLayout(0, Tema.SP_5));
        pagina.setOpaque(false);
        pagina.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        pagina.add(Blocos.coluna(Tema.SP_5, areaAlerta, indicadores), BorderLayout.NORTH);
        pagina.add(tabela.emCartao(barra, rodape), BorderLayout.CENTER);
        return Blocos.rolavelQueEstica(pagina);
    }

    private void atualizarAlerta() {
        long semCategoria = linhas.stream()
                .filter(l -> !l.aReceber() && l.situacao() != SituacaoConta.CANCELADA
                        && l.categoria().equals(CategoriaDespesa.SEM_CATEGORIA.getRotulo()))
                .count();
        long semComprovante = linhas.stream()
                .filter(l -> !l.aReceber() && l.situacao() == SituacaoConta.PAGA && l.comprovante() == null)
                .count();
        if (semCategoria + semComprovante == 0) {
            trocar(areaAlerta, new JPanel());
            areaAlerta.getComponent(0).setVisible(false);
            return;
        }
        trocar(areaAlerta, new Alerta(Alerta.Tipo.ATENCAO,
                plural(semCategoria, "lançamento", "lançamentos") + " sem categoria e "
                        + plural(semComprovante, "pagamento", "pagamentos") + " sem comprovante",
                "O contador precisa de tudo categorizado e com comprovante para fechar o mês.", null));
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        String categoria = (String) categorias.getSelectedItem();
        mostradas.clear();
        tabela.limpar();
        for (Linha l : linhas) {
            boolean passaLado = lado.equals("Todas") || (lado.equals("A receber") == l.aReceber());
            boolean passaSituacao = switch (filtroSituacao) {
                case "Pendente" -> l.situacao() == SituacaoConta.PENDENTE;
                case "Atrasado" -> l.situacao() == SituacaoConta.ATRASADA;
                case "Pago" -> l.situacao() == SituacaoConta.PAGA;
                case "Cancelado" -> l.situacao() == SituacaoConta.CANCELADA;
                default -> true;
            };
            boolean passaCategoria = categoria == null || categoria.startsWith("Todas") || l.categoria().equals(categoria);
            boolean passaBusca = termo.isEmpty() || l.descricao().toLowerCase(Locale.ROOT).contains(termo)
                    || l.detalhe().toLowerCase(Locale.ROOT).contains(termo);
            if (passaLado && passaSituacao && passaCategoria && passaBusca) {
                mostradas.add(l);
            }
        }
        for (int i = 0; i < mostradas.size(); i++) {
            Linha l = mostradas.get(i);
            boolean atrasada = l.situacao() == SituacaoConta.ATRASADA;
            boolean cancelada = l.situacao() == SituacaoConta.CANCELADA;
            Tabela.Selo status = switch (l.situacao()) {
                case PAGA -> new Tabela.Selo(l.aReceber() ? "Recebido" : "Pago", SeloStatus.Tom.VERDE);
                case ATRASADA -> new Tabela.Selo("Atrasado", SeloStatus.Tom.VERMELHO);
                case PENDENTE -> new Tabela.Selo("Pendente", SeloStatus.Tom.AMBAR);
                case CANCELADA -> new Tabela.Selo("Cancelado", SeloStatus.Tom.CINZA);
            };
            Object categoria2 = l.categoria().equals(CategoriaDespesa.SEM_CATEGORIA.getRotulo())
                    ? new Tabela.Selo("Sem categoria", SeloStatus.Tom.AMBAR, Icone.TAG)
                    : Tabela.Texto.suave(l.categoria());
            Object comprovante = l.comprovante() != null
                    ? new Tabela.Texto(l.comprovante(), Tema.LINK, Tema.Peso.MEDIO)
                    : !l.aReceber() && l.situacao() == SituacaoConta.PAGA
                    ? new Tabela.Selo("Falta anexar", SeloStatus.Tom.AMBAR, Icone.PAPERCLIP)
                    : Tabela.Texto.suave("—");
            Object acao = switch (l.situacao()) {
                case PAGA -> new Tabela.Duas(l.aReceber() ? "Recebido" : "Pago", l.pagoEm());
                case CANCELADA -> Tabela.Texto.suave("—");
                default -> new Tabela.Acao(l.aReceber() ? "Marcar recebido" : "Marcar pago", Icone.CHECK);
            };
            Color corValor = cancelada ? Tema.TEXTO_3 : l.aReceber() ? VERDE : Tema.TEXTO_1;
            tabela.linha(
                    new Tabela.Duas(Formatos.dataCurta(l.vencimento()), diaRelativo(l.vencimento(), atrasada),
                            atrasada ? Tema.ACAO_PERIGO : null),
                    new Tabela.Duas((l.aReceber() ? "↙  " : "↗  ") + l.descricao(), l.detalhe()),
                    categoria2,
                    new Tabela.Texto((l.aReceber() ? "+ " : "− ") + Formatos.moeda(l.valor()), corValor, Tema.Peso.SEMINEGRITO),
                    status, comprovante, acao);
            if (atrasada) {
                tabela.destacarLinha(i, new Color(0xFFF7F7));
            }
        }
        atualizarIndicadores();
        rodape.setText(mostradas.size() + " de " + linhas.size() + " lançamentos  ·  nada é apagado: "
                + "clique numa conta a pagar pendente para cancelar com motivo");
        tabela.repaint();
    }

    private void atualizarIndicadores() {
        LocalDate hoje = LocalDate.now();
        BigDecimal pagar = BigDecimal.ZERO, receber = BigDecimal.ZERO, atrasado = BigDecimal.ZERO, pago = BigDecimal.ZERO;
        int nPagar = 0, nReceber = 0, nAtrasadas = 0;
        for (Linha l : linhas) {
            boolean emAberto = l.situacao() == SituacaoConta.PENDENTE || l.situacao() == SituacaoConta.ATRASADA;
            if (!l.aReceber() && l.situacao() == SituacaoConta.PAGA
                    && l.pagoEmData().getMonth() == hoje.getMonth() && l.pagoEmData().getYear() == hoje.getYear()) {
                pago = pago.add(l.valor());
            }
            if (!emAberto) {
                continue;
            }
            if (l.situacao() == SituacaoConta.ATRASADA) {
                atrasado = atrasado.add(l.valor());
                nAtrasadas++;
            }
            if (l.vencimento().isAfter(fimDoMes)) {
                continue;
            }
            if (l.aReceber()) {
                receber = receber.add(l.valor());
                nReceber++;
            } else {
                pagar = pagar.add(l.valor());
                nPagar++;
            }
        }
        aPagar.mostrar(Formatos.moeda(pagar), plural(nPagar, "conta pendente", "contas pendentes"));
        aReceber.mostrar(Formatos.moeda(receber), plural(nReceber, "recebimento previsto", "recebimentos previstos"));
        atrasados.mostrar(Formatos.moeda(atrasado), nAtrasadas == 0 ? "nada atrasado"
                : plural(nAtrasadas, "conta vencida", "contas vencidas") + " sem baixa");
        pagoNoMes.mostrar(Formatos.moeda(pago), "saídas já realizadas");
    }

    private static String diaRelativo(LocalDate data, boolean atrasada) {
        LocalDate hoje = LocalDate.now();
        String dia = data.format(DIA_CURTO).replace(".", "");
        if (data.equals(hoje)) {
            return "hoje";
        }
        if (atrasada) {
            long dias = java.time.temporal.ChronoUnit.DAYS.between(data, hoje);
            return dia + " · " + plural(dias, "dia", "dias");
        }
        return dia;
    }

    private void darBaixa(Linha l) {
        if (l.situacao() != SituacaoConta.PENDENTE && l.situacao() != SituacaoConta.ATRASADA) {
            return;
        }
        if (l.aReceber()) {
            receber(l);
            return;
        }
        Object forma = JOptionPane.showInputDialog(this,
                "Pagar " + Formatos.moeda(l.valor()) + " de \"" + l.descricao() + "\".\nForma de pagamento:",
                "Marcar pago", JOptionPane.QUESTION_MESSAGE, null, FORMAS, FORMAS[0]);
        if (forma != null) {
            executar("Marcar pago", () -> financeiro.pagarConta(Sessao.idDoUsuario(), l.id(), (String) forma));
        }
    }

    private void receber(Linha l) {
        JTextField valor = Digitacao.valor(Campos.estilizar(
                new JTextField(Formatos.moeda(l.saldo()).replace("R$", "").trim()), "0,00"));
        JComboBox<String> forma = new JComboBox<>(FORMAS_DOS_PEDIDOS);
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 4));
        campos.add(new JLabel("Receber de \"" + l.descricao() + "\". Saldo: " + Formatos.moeda(l.saldo())));
        campos.add(Campos.rotulo("Valor recebido (pode ser só uma parte)"));
        campos.add(valor);
        campos.add(Campos.rotulo("Forma de pagamento"));
        campos.add(forma);
        if (!confirmar(campos, "Marcar recebido", "Registrar recebimento")) {
            return;
        }
        BigDecimal recebido = lerValor(valor.getText());
        if (recebido == null) {
            JOptionPane.showMessageDialog(this, "Digite o valor recebido, por exemplo 240,00.", "Marcar recebido",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        executar("Marcar recebido", () -> financeiro.receberConta(l.id(), recebido, (String) forma.getSelectedItem()));
    }

    private void oferecerCancelamento(Linha l) {
        if (l.aReceber() || (l.situacao() != SituacaoConta.PENDENTE && l.situacao() != SituacaoConta.ATRASADA)) {
            return;
        }
        JTextField campoMotivo = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: lançada em dobro"),
                TAMANHO_DO_MOTIVO);
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 4));
        campos.add(new JLabel("Cancelar \"" + l.descricao() + "\" (" + Formatos.moeda(l.valor()) + ")?"));
        campos.add(new JLabel("A conta continua na lista, marcada como cancelada."));
        campos.add(Campos.rotulo("Motivo (até " + TAMANHO_DO_MOTIVO + " caracteres)"));
        campos.add(campoMotivo);
        if (confirmar(campos, "Cancelar lançamento", "Cancelar lançamento")) {
            String motivo = campoMotivo.getText().trim();
            executar("Cancelar lançamento", () -> financeiro.cancelarConta(Sessao.idDoUsuario(), l.id(), motivo));
        }
    }

    /** Botão "Lançar despesa" do cabeçalho: abre o formulário e manda para o servidor. */
    @Override
    public void acaoPrincipal() {
        JTextField descricao = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: Energia · novembro"), 50);
        JTextField favorecido = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: Enel (opcional)"), 80);
        JComboBox<CategoriaDespesa> categoria = new JComboBox<>(CategoriaDespesa.values());
        categoria.setSelectedItem(CategoriaDespesa.SEM_CATEGORIA);
        JTextField valor = Digitacao.valor(Campos.estilizar(new JTextField(), "ex.: 650,00"));
        JTextField vencimento = Digitacao.data(Campos.estilizar(
                new JTextField(LocalDate.now().plusDays(7).format(DATA_DIGITADA)), "dd/mm/aaaa"));
        JTextField comprovante = Digitacao.limitar(Campos.estilizar(new JTextField(), "nome do arquivo (opcional)"), 120);
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 4));
        campos.setPreferredSize(new Dimension(380, 430));
        campos.add(Campos.rotulo("Descrição *"));
        campos.add(descricao);
        campos.add(Campos.rotulo("Quem recebe"));
        campos.add(favorecido);
        campos.add(Campos.rotulo("Categoria"));
        campos.add(categoria);
        campos.add(Campos.rotulo("Valor (R$) *"));
        campos.add(valor);
        campos.add(Campos.rotulo("Vencimento *"));
        campos.add(vencimento);
        campos.add(Campos.rotulo("Comprovante"));
        campos.add(comprovante);
        while (true) {
            if (!confirmar(campos, "Lançar despesa", "Lançar despesa")) {
                return;
            }
            Digitacao.limparErros(descricao, valor, vencimento);
            BigDecimal v = lerValor(valor.getText());
            LocalDate venc = lerData(vencimento.getText());
            String erro = null;
            if (descricao.getText().isBlank()) {
                Digitacao.marcarErro(descricao);
                erro = "Preencha a descrição da despesa, por exemplo Energia · novembro.";
            } else if (v == null || v.signum() <= 0) {
                Digitacao.marcarErro(valor);
                erro = "Digite o valor da despesa, por exemplo 650,00.";
            } else if (venc == null) {
                Digitacao.marcarErro(vencimento);
                erro = "Digite o vencimento no formato dd/mm/aaaa, por exemplo "
                        + LocalDate.now().format(DATA_DIGITADA) + ".";
            }
            if (erro == null) {
                NovaDespesaDTO nova = new NovaDespesaDTO(descricao.getText(), favorecido.getText(),
                        (CategoriaDespesa) categoria.getSelectedItem(), v, venc, comprovante.getText());
                executar("Lançar despesa", () -> financeiro.lancarDespesa(Sessao.idDoUsuario(), nova));
                return;
            }
            JOptionPane.showMessageDialog(this, erro, "Lançar despesa", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Mostra o formulário com os botões em português; devolve {@code true} se confirmou. */
    private boolean confirmar(JComponent campos, String titulo, String textoConfirmar) {
        Object[] botoes = {textoConfirmar, "Voltar"};
        return JOptionPane.showOptionDialog(this, campos, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, botoes, botoes[0]) == 0;
    }

    /** Lê um valor digitado como "1.234,56", "1234,56" ou "R$ 650". Devolve {@code null} se não for número. */
    static BigDecimal lerValor(String texto) {
        if (texto == null) {
            return null;
        }
        String limpo = texto.replace("R$", "").replace(" ", "").replace(" ", "").trim();
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(",", ".");
        }
        try {
            return limpo.isEmpty() ? null : new BigDecimal(limpo).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate lerData(String texto) {
        try {
            return LocalDate.parse(texto.trim(), DATA_DIGITADA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String plural(long n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }

    // ------------------------------------------------------------------
    // Aba 2: fluxo de caixa (RF05)
    // ------------------------------------------------------------------

    private JComponent criarFluxoDeCaixa() {
        fluxoConteudo.setOpaque(false);
        fluxoConteudo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        fluxoConteudo.add(Blocos.texto("Carregando o fluxo de caixa do servidor…", Tema.Peso.REGULAR,
                Tema.FS_PEQUENO, Tema.TEXTO_2), BorderLayout.NORTH);
        return Blocos.rolavel(fluxoConteudo);
    }

    private void montarFluxo(FluxoDeCaixaDTO f, LocalDate hoje) {
        CartaoIndicador saldoHoje = new CartaoIndicador(Icone.WALLET, "Saldo em caixa hoje",
                Formatos.moeda(f.saldoHoje()), "tudo que entrou menos tudo que saiu");
        CartaoIndicador entradas = new CartaoIndicador(Icone.ARROW_DOWN_LEFT, "Entradas previstas até " + Formatos.dataCurta(f.fim()),
                Formatos.moeda(f.entradasPrevistas()), "saldos de pedidos a receber").destacar(VERDE, null);
        CartaoIndicador saidas = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "Saídas previstas até " + Formatos.dataCurta(f.fim()),
                Formatos.moeda(f.saidasPrevistas()), "contas a pagar pendentes");
        String apoioMenor = "em " + Formatos.dataCurta(f.diaMenorSaldo()) + " · reserva mínima "
                + Formatos.moeda(f.reservaMinima()) + (f.ficaAbaixoDaReserva() ? " ⚠" : "");
        CartaoIndicador menor = new CartaoIndicador(Icone.TRIANGLE_ALERT, "Menor saldo previsto",
                Formatos.moeda(f.menorSaldoPrevisto()), apoioMenor);
        if (f.ficaAbaixoDaReserva()) {
            menor.destacar(MARROM, new Color(0xFCD98A));
        }

        List<String> rotulos = new ArrayList<>();
        double[] valoresEntrada = new double[f.semanas().size()];
        double[] valoresSaida = new double[f.semanas().size()];
        int primeiroPrevisto = f.semanas().size();
        Tabela semanasTabela = new Tabela("Semana", "Entradas", "Saídas", "Saldo no fim da semana", "Situação");
        semanasTabela.setRowHeight(48);
        semanasTabela.colunaDireita(1, 2, 3);
        for (int i = 0; i < f.semanas().size(); i++) {
            SemanaDoFluxoDTO s = f.semanas().get(i);
            rotulos.add(Formatos.dataCurta(s.inicio()));
            valoresEntrada[i] = s.entradas().doubleValue();
            valoresSaida[i] = s.saidas().doubleValue();
            if (s.andamento() != SemanaDoFluxoDTO.Andamento.REALIZADA && primeiroPrevisto == f.semanas().size()) {
                primeiroPrevisto = i;
            }
            boolean abaixo = s.andamento() != SemanaDoFluxoDTO.Andamento.REALIZADA
                    && s.menorSaldo().compareTo(f.reservaMinima()) < 0;
            Object saldo = abaixo
                    ? new Tabela.Texto(Formatos.moeda(s.menorSaldo()) + " (dia " + s.diaMenorSaldo().getDayOfMonth() + ")",
                    MARROM, Tema.Peso.SEMINEGRITO)
                    : Tabela.Texto.valor(Formatos.moeda(s.saldoNoFim()));
            Tabela.Selo situacao = abaixo ? new Tabela.Selo("Abaixo da reserva", SeloStatus.Tom.AMBAR)
                    : switch (s.andamento()) {
                case REALIZADA -> new Tabela.Selo("Realizado", SeloStatus.Tom.CINZA);
                case EM_ANDAMENTO -> new Tabela.Selo("Em andamento", SeloStatus.Tom.AZUL);
                case PREVISTA -> new Tabela.Selo("Previsto", SeloStatus.Tom.CINZA);
            };
            semanasTabela.linha(Formatos.dataCurta(s.inicio()) + " a " + Formatos.dataCurta(s.fim()),
                    Tabela.Texto.valor(Formatos.moeda(s.entradas())), Tabela.Texto.valor(Formatos.moeda(s.saidas())),
                    saldo, situacao);
        }
        GraficoBarras grafico = new GraficoBarras(rotulos, List.of(
                new GraficoBarras.Serie("Entradas", new Color(0x16A34A), valoresEntrada),
                new GraficoBarras.Serie("Saídas", new Color(0xDC2626), valoresSaida)), primeiroPrevisto);
        grafico.setPreferredSize(new Dimension(600, 260));
        Cartao cartaoGrafico = new Cartao(new BorderLayout(0, Tema.SP_3));
        cartaoGrafico.add(Blocos.tituloCartao("Entradas e saídas por semana · realizado × previsto"), BorderLayout.NORTH);
        cartaoGrafico.add(grafico, BorderLayout.CENTER);
        Cartao cartaoTabela = semanasTabela.emCartao(null, null);
        cartaoTabela.setPreferredSize(new Dimension(600, 48 * f.semanas().size() + 44));

        JPanel conteudo = Blocos.coluna(Tema.SP_5,
                Blocos.grade(4, Tema.SP_4, saldoHoje, entradas, saidas, menor), cartaoGrafico, cartaoTabela);
        fluxoConteudo.removeAll();
        fluxoConteudo.add(conteudo, BorderLayout.NORTH);
        fluxoConteudo.revalidate();
        fluxoConteudo.repaint();
    }

    // ------------------------------------------------------------------
    // Aba 3: lucro por pedido, resumo fiscal e relatórios em CSV
    // ------------------------------------------------------------------

    /**
     * Um período de dias.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     */
    record Periodo(LocalDate inicio, LocalDate fim) {
    }

    /** O que vem do servidor para a aba de lucro, com os dados da loja (imposto estimado e regime). */
    private record DadosDoLucro(List<MargemDoPedidoDTO> pedidos, ResumoFiscalDTO resumo, DadosDaLojaDTO loja) {
    }

    private JComponent criarLucroPorPedido() {
        tabelaLucro.setRowHeight(60);
        tabelaLucro.colunaDireita(1, 2, 3, 4, 5, 6);
        tabelaLucro.largura(0, 280, false).largura(1, 120, false).largura(2, 110, false).largura(3, 130, false)
                .largura(4, 110, false).largura(5, 120, false).largura(6, 110, true);
        areaAlertaLucro.setOpaque(false);
        Segmentado periodo = new Segmentado(t -> {
            periodoDoLucro = t;
            recarregarLucro();
        }, ESTE_MES, MES_PASSADO, ULTIMOS_90_DIAS);
        Botao exportar = new Botao("Exportar CSV", Icone.DOWNLOAD, Botao.Estilo.SECUNDARIO);
        exportar.addActionListener(e -> exportarCsv());
        JPanel p = new JPanel(new BorderLayout(0, Tema.SP_5));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(Blocos.coluna(Tema.SP_5, Blocos.esquerdaDireita(periodo, exportar), areaAlertaLucro,
                Blocos.grade(4, Tema.SP_4, receitasDoPeriodo, despesasDoPeriodo, impostoDoPeriodo, resultadoDoPeriodo)),
                BorderLayout.NORTH);
        p.add(tabelaLucro.emCartao(null, rodapeLucro), BorderLayout.CENTER);
        return p;
    }

    private void recarregarLucro() {
        Periodo periodo = periodo(periodoDoLucro, LocalDate.now());
        rodapeLucro.setText("Calculando o lucro dos pedidos no servidor…");
        new SwingWorker<DadosDoLucro, Void>() {
            @Override
            protected DadosDoLucro doInBackground() throws Exception {
                DadosDaLojaDTO loja = parametros.buscarDadosDaLoja();
                return new DadosDoLucro(relatorios.margemPorPedido(periodo.inicio(), periodo.fim()),
                        fiscal.resumo(periodo.inicio(), periodo.fim(), loja.impostoEstimado()), loja);
            }

            @Override
            protected void done() {
                try {
                    mostrarLucro(get(), periodo);
                } catch (ExecutionException e) {
                    tabelaLucro.limpar();
                    Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível calcular o lucro dos pedidos",
                            TelaPedidos.mensagemDeFalha(e.getCause()), "Tentar de novo");
                    alerta.getBotao().addActionListener(ev -> recarregarLucro());
                    trocarAlertaDoLucro(alerta);
                    rodapeLucro.setText("Sem conexão com o servidor");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void trocarAlertaDoLucro(JComponent alerta) {
        areaAlertaLucro.removeAll();
        if (alerta != null) {
            areaAlertaLucro.add(alerta, BorderLayout.CENTER);
        }
        areaAlertaLucro.revalidate();
        areaAlertaLucro.repaint();
    }

    private void mostrarLucro(DadosDoLucro dados, Periodo periodo) {
        ResumoFiscalDTO r = dados.resumo();
        receitasDoPeriodo.mostrar(Formatos.moeda(r.receitas()), "itens e taxas de entrega");
        despesasDoPeriodo.mostrar(Formatos.moeda(r.despesas()), "contas pagas no período");
        impostoDoPeriodo.mostrar(Formatos.moeda(r.impostoEstimado()), Formatos.percentual(r.aliquota())
                + " das receitas · estimativa, não é a apuração oficial");
        resultadoDoPeriodo.mostrar(Formatos.moeda(r.resultado()), "receitas − despesas − imposto");
        List<MargemDoPedidoDTO> baixas = dados.pedidos().stream()
                .filter(m -> m.receita().signum() > 0 && m.margem().compareTo(MARGEM_MINIMA) < 0).toList();
        trocarAlertaDoLucro(baixas.isEmpty() ? null : new Alerta(Alerta.Tipo.ATENCAO, baixas.size()
                + (baixas.size() == 1 ? " pedido ficou" : " pedidos ficaram") + " com margem abaixo de "
                + MARGEM_MINIMA + "%", "Confira o preço, a taxa da forma de pagamento e o custo da entrega desses pedidos.",
                null));
        tabelaLucro.limpar();
        BigDecimal somaReceita = BigDecimal.ZERO;
        BigDecimal somaLucro = BigDecimal.ZERO;
        for (MargemDoPedidoDTO m : dados.pedidos().reversed()) {
            somaReceita = somaReceita.add(m.receita());
            somaLucro = somaLucro.add(m.lucro());
            boolean baixa = m.receita().signum() > 0 && m.margem().compareTo(MARGEM_MINIMA) < 0;
            tabelaLucro.linha(new Tabela.Duas("#" + m.idPedido() + " · " + m.cliente(),
                            Formatos.dataHora(m.dataHoraPedido())),
                    Tabela.Texto.valor(Formatos.moeda(m.receita())),
                    Tabela.Texto.suave("− " + Formatos.moeda(m.taxas())),
                    Tabela.Texto.suave("− " + Formatos.moeda(m.custoInsumos())),
                    Tabela.Texto.suave(m.custoEntrega().signum() == 0 ? "—" : "− " + Formatos.moeda(m.custoEntrega())),
                    new Tabela.Texto(Formatos.moeda(m.lucro()), baixa ? Tema.ACAO_PERIGO : VERDE, Tema.Peso.SEMINEGRITO),
                    baixa ? new Tabela.Selo(Formatos.percentual(m.margem()), SeloStatus.Tom.VERMELHO, Icone.TRIANGLE_ALERT)
                            : new Tabela.Selo(Formatos.percentual(m.margem()), SeloStatus.Tom.VERDE));
        }
        String margemTotal = somaReceita.signum() == 0 ? "—" : Formatos.percentual(
                somaLucro.multiply(new BigDecimal("100")).divide(somaReceita, 1, RoundingMode.HALF_UP));
        rodapeLucro.setText(dados.pedidos().size() + (dados.pedidos().size() == 1 ? " pedido" : " pedidos") + " de "
                + Formatos.data(periodo.inicio()) + " a " + Formatos.data(periodo.fim()) + "  ·  receita "
                + Formatos.moeda(somaReceita) + "  ·  lucro " + Formatos.moeda(somaLucro) + "  ·  margem " + margemTotal
                + "  ·  imposto estimado com " + Formatos.percentual(dados.resumo().aliquota())
                + (dados.loja().regimeTributario().isBlank() ? "" : " (" + dados.loja().regimeTributario() + ")")
                + "  ·  configurável em Configurações › Loja");
        tabelaLucro.repaint();
    }

    private void exportarCsv() {
        TipoDeRelatorio[] tipos = TipoDeRelatorio.values();
        String[] nomes = Arrays.stream(tipos).map(TelaFinanceiro::nomeDoRelatorio).toArray(String[]::new);
        Object escolhido = JOptionPane.showInputDialog(this, "Qual relatório exportar (" + periodoDoLucro.toLowerCase(PT_BR)
                + ")?", "Exportar CSV", JOptionPane.QUESTION_MESSAGE, null, nomes, nomes[0]);
        if (escolhido == null) {
            return;
        }
        TipoDeRelatorio tipo = tipos[Arrays.asList(nomes).indexOf(escolhido)];
        Periodo periodo = periodo(periodoDoLucro, LocalDate.now());
        JFileChooser destino = new JFileChooser();
        destino.setDialogTitle("Salvar o relatório");
        destino.setSelectedFile(new File(nomeDoArquivo(tipo, periodo)));
        if (destino.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path arquivo = comExtensaoCsv(destino.getSelectedFile().toPath());
        try {
            String csv = relatorios.exportarCsv(tipo, periodo.inicio(), periodo.fim());
            Files.writeString(arquivo, BOM + csv, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this, "Relatório salvo em " + arquivo + ".", "Exportar CSV",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Não deu para salvar o arquivo: " + e.getMessage(), "Exportar CSV",
                    JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Exportar CSV", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Os dias de cada opção de período da aba de lucro.
     *
     * @param opcao "Este mês", "Mês passado" ou "Últimos 90 dias"
     * @param hoje  a data de hoje
     * @return o início e o fim do período
     */
    static Periodo periodo(String opcao, LocalDate hoje) {
        return switch (opcao) {
            case MES_PASSADO -> {
                LocalDate inicio = hoje.minusMonths(1).withDayOfMonth(1);
                yield new Periodo(inicio, inicio.with(TemporalAdjusters.lastDayOfMonth()));
            }
            case ULTIMOS_90_DIAS -> new Periodo(hoje.minusDays(89), hoje);
            default -> new Periodo(hoje.withDayOfMonth(1), hoje);
        };
    }

    /**
     * O nome do relatório na tela.
     *
     * @param tipo o relatório
     * @return ex.: "Lucro por pedido"
     */
    static String nomeDoRelatorio(TipoDeRelatorio tipo) {
        return switch (tipo) {
            case VENDAS_POR_PRODUTO -> "Vendas, CMV e margem por produto";
            case MARGEM_POR_PEDIDO -> "Lucro e margem por pedido";
            case VENDAS_POR_DIA -> "Faturamento e lucro bruto por dia";
        };
    }

    /**
     * O nome sugerido para o arquivo exportado.
     *
     * @param tipo    o relatório
     * @param periodo o período
     * @return ex.: {@code "margem-por-pedido_2026-11-01_a_2026-11-30.csv"}
     */
    static String nomeDoArquivo(TipoDeRelatorio tipo, Periodo periodo) {
        return tipo.getNomeDoArquivo() + "_" + periodo.inicio() + "_a_" + periodo.fim() + ".csv";
    }

    /**
     * Garante a extensão {@code .csv} no arquivo escolhido.
     *
     * @param arquivo o caminho escolhido
     * @return o mesmo caminho, com {@code .csv} no fim se faltava
     */
    static Path comExtensaoCsv(Path arquivo) {
        String nome = arquivo.getFileName().toString();
        return nome.toLowerCase(Locale.ROOT).endsWith(".csv") ? arquivo : arquivo.resolveSibling(nome + ".csv");
    }
}

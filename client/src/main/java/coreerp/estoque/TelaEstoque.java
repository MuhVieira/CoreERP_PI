package coreerp.estoque;

import coreerp.principal.Tela;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Campos;
import coreerp.visual.Chips;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Segmentado;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Estoque (M03, Dupla 2): saldo de insumos e embalagens, consumo previsto pelos pedidos
 * dos próximos 7 dias e histórico de movimentações.
 *
 * <p>A coluna Validade mostra a data do lote em estoque ({@code Insumo.dataValidade}): fica
 * âmbar quando vence em até 7 dias e vermelha quando já venceu. Embalagens não têm validade.</p>
 *
 * <p>Situação de cada item: <b>Ruptura prevista</b> se o saldo em 7 dias fica negativo;
 * <b>Acabando</b> se fica abaixo do mínimo; <b>Ok</b> nos outros casos. A baixa automática
 * pela ficha técnica acontece quando o pedido entra em produção (RN03).</p>
 */
public class TelaEstoque extends JPanel implements Tela {

    /** Um insumo ou embalagem. */
    record Item(String nome, boolean embalagem, String custo, String fornecedor, BigDecimal saldo, String unidade,
                BigDecimal minimo, BigDecimal consumo7Dias, int pedidos, LocalDate validade) {
        /** Dias até vencer (negativo se já venceu), ou {@code null} se o item não tem validade. */
        Long diasParaVencer() {
            return validade == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), validade);
        }

        boolean venceEmAte7Dias() {
            Long dias = diasParaVencer();
            return dias != null && dias <= 7;
        }

        BigDecimal saldoEm7Dias() {
            return saldo.subtract(consumo7Dias);
        }

        String situacao() {
            if (saldoEm7Dias().signum() < 0) {
                return "Ruptura prevista";
            }
            return saldoEm7Dias().compareTo(minimo) < 0 ? "Acabando" : "Ok";
        }
    }

    private final List<Item> todos = itensDeExemplo();
    private final List<Item> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Insumo ou embalagem", "Saldo atual", "Unidade", "Mínimo",
            "Validade", "Consumo · 7 dias", "Saldo em 7 dias", "Situação", "Ações");
    private static final DateTimeFormatter MES_ANO = DateTimeFormatter.ofPattern("MM/yyyy");

    private final JTextField busca = Campos.busca("Buscar insumo ou embalagem", 300);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private String tipo = "Todos";
    private String situacao = "Todas as situações";

    /** Monta a tela com as abas Saldos e Movimentações. */
    public TelaEstoque() {
        super(new BorderLayout());
        setOpaque(false);
        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Saldos", Icone.PACKAGE.icone(16), criarSaldos());
        abas.addTab("Movimentações", Icone.ARROW_LEFT_RIGHT.icone(16), criarMovimentacoes());
        abas.putClientProperty("JTabbedPane.tabAreaAlignment", "leading");
        add(abas, BorderLayout.CENTER);
    }

    private JComponent criarSaldos() {
        List<Item> ruptura = todos.stream().filter(i -> i.situacao().equals("Ruptura prevista")).toList();
        long acabando = todos.stream().filter(i -> i.situacao().equals("Acabando")).count();
        StringBuilder detalhe = new StringBuilder();
        for (Item i : ruptura) {
            detalhe.append(detalhe.length() > 0 ? " · " : "").append(i.nome()).append(": faltam ")
                    .append(Formatos.quantidade(i.saldoEm7Dias().negate())).append(" ").append(i.unidade());
        }
        detalhe.append(". Mais ").append(acabando).append(" acabando.");
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, ruptura.size() + " itens com ruptura prevista nos próximos 7 dias",
                detalhe.toString(), "Ver itens em ruptura");

        Segmentado segmentado = new Segmentado(t -> {
            tipo = t;
            filtrar();
        }, "Todos", "Insumos", "Embalagens");
        Chips chips = new Chips(t -> {
            situacao = t;
            filtrar();
        });
        chips.adicionar("Todas as situações", todos.size(), SeloStatus.Tom.CINZA);
        chips.adicionar("Ruptura prevista", ruptura.size(), SeloStatus.Tom.VERMELHO);
        chips.adicionar("Acabando", (int) acabando, SeloStatus.Tom.AMBAR);
        chips.adicionar("Ok", (int) todos.stream().filter(i -> i.situacao().equals("Ok")).count(), SeloStatus.Tom.VERDE);
        chips.adicionar("Vence em até 7 dias", (int) todos.stream().filter(Item::venceEmAte7Dias).count(), SeloStatus.Tom.AMBAR);
        alerta.getBotao().addActionListener(e -> chips.escolher("Ruptura prevista"));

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

        JPanel barra = Blocos.coluna(Tema.SP_3, Blocos.linha(Tema.SP_3, busca, segmentado), chips);
        JPanel pagina = new JPanel(new BorderLayout(0, Tema.SP_5));
        pagina.setOpaque(false);
        pagina.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        pagina.add(Blocos.coluna(Tema.SP_4, Alerta.dadosDeExemplo("Os saldos e as movimentações abaixo são fixos, "
                + "não são os da loja."), alerta),
                BorderLayout.NORTH);
        pagina.add(tabela.emCartao(barra, rodape), BorderLayout.CENTER);
        filtrar();
        return Blocos.rolavelQueEstica(pagina);
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        mostrados.clear();
        tabela.limpar();
        for (Item i : todos) {
            boolean passaTipo = tipo.equals("Todos") || (tipo.equals("Embalagens") == i.embalagem());
            boolean passaSituacao = situacao.equals("Todas as situações")
                    || (situacao.equals("Vence em até 7 dias") ? i.venceEmAte7Dias() : i.situacao().equals(situacao));
            if (passaTipo && passaSituacao && (termo.isEmpty() || i.nome().toLowerCase(Locale.ROOT).contains(termo))) {
                mostrados.add(i);
            }
        }
        for (int n = 0; n < mostrados.size(); n++) {
            Item i = mostrados.get(n);
            String s = i.situacao();
            SeloStatus.Tom tom = s.equals("Ruptura prevista") ? SeloStatus.Tom.VERMELHO : s.equals("Acabando") ? SeloStatus.Tom.AMBAR : SeloStatus.Tom.VERDE;
            Color corSaldo = s.equals("Ruptura prevista") ? Tema.ACAO_PERIGO : s.equals("Acabando") ? new Color(0x8A3B0A) : Tema.TEXTO_1;
            tabela.linha(
                    new Tabela.Duas(i.nome(), (i.embalagem() ? "Embalagem" : "Insumo") + " · " + i.custo() + " · " + i.fornecedor()),
                    new Tabela.Texto(Formatos.quantidade(i.saldo()), corSaldo, Tema.Peso.SEMINEGRITO),
                    Tabela.Texto.suave(i.unidade()),
                    Tabela.Texto.suave(Formatos.quantidade(i.minimo())),
                    validade(i),
                    new Tabela.Duas(Formatos.quantidade(i.consumo7Dias()), i.pedidos() + " pedidos"),
                    new Tabela.Texto(Formatos.quantidade(i.saldoEm7Dias()), corSaldo, Tema.Peso.SEMINEGRITO),
                    new Tabela.Selo(s, tom),
                    new Tabela.Acao("Ajustar", Icone.SLIDERS_HORIZONTAL));
            if (s.equals("Ruptura prevista")) {
                tabela.destacarLinha(n, new Color(0xFFF7F7));
            }
        }
        rodape.setText(mostrados.size() + " de " + todos.size() + " itens  ·  consumo previsto pelos pedidos já registrados");
        tabela.repaint();
    }

    /** A célula da validade: data e quanto falta, em âmbar até 7 dias e em vermelho se já venceu. */
    private static Object validade(Item i) {
        Long dias = i.diasParaVencer();
        if (dias == null) {
            return Tabela.Texto.suave("—");
        }
        if (dias < 0) {
            return new Tabela.Duas(Formatos.data(i.validade()), "vencido", Tema.ACAO_PERIGO);
        }
        if (dias <= 7) {
            return new Tabela.Duas(Formatos.data(i.validade()), dias == 0 ? "vence hoje" : "vence em " + dias
                    + (dias == 1 ? " dia" : " dias"), new Color(0x8A3B0A));
        }
        return Tabela.Texto.suave(i.validade().format(MES_ANO));
    }

    private void ajustar(Item item) {
        JOptionPane.showMessageDialog(this, "Ajuste ou perda de \"" + item.nome() + "\": quantidade e motivo obrigatório.\n"
                + "A movimentação aparece na aba Movimentações.", "Ajustar estoque", JOptionPane.INFORMATION_MESSAGE);
    }

    private JComponent criarMovimentacoes() {
        Tabela mov = new Tabela("Data e hora", "Item", "Tipo", "Quantidade", "Origem", "Quem registrou");
        mov.colunaDireita(3);
        mov.linha(new Tabela.Duas("12/10/2026", "09:40"), "Leite condensado", new Tabela.Selo("Saída", SeloStatus.Tom.AZUL),
                new Tabela.Texto("− 4 lata", Tema.TEXTO_1, Tema.Peso.SEMINEGRITO), new Tabela.Duas("Pedido #1051", "baixa pela ficha (RN03)"), "Sistema");
        mov.linha(new Tabela.Duas("12/10/2026", "08:15"), "Morango", new Tabela.Selo("Perda", SeloStatus.Tom.VERMELHO),
                new Tabela.Texto("− 1 bandeja", Tema.ACAO_PERIGO, Tema.Peso.SEMINEGRITO), new Tabela.Duas("Motivo: estragou", "registrado na abertura"), "José");
        mov.linha(new Tabela.Duas("11/10/2026", "16:20"), "Caixa de bolo 2 kg", new Tabela.Selo("Entrada", SeloStatus.Tom.VERDE),
                new Tabela.Texto("+ 10 un", new Color(0x166534), Tema.Peso.SEMINEGRITO), new Tabela.Duas("Embalagens Festa Mais", "NF 4521"), "Lucas");
        mov.linha(new Tabela.Duas("11/10/2026", "10:05"), "Chocolate em pó 50%", new Tabela.Selo("Ajuste", SeloStatus.Tom.CINZA),
                new Tabela.Texto("− 0,2 kg", Tema.TEXTO_1, Tema.Peso.SEMINEGRITO), new Tabela.Duas("Inventário", "contagem física"), "José");
        mov.linha(new Tabela.Duas("10/10/2026", "14:30"), "Farinha de trigo", new Tabela.Selo("Entrada", SeloStatus.Tom.VERDE),
                new Tabela.Texto("+ 10 kg", new Color(0x166534), Tema.Peso.SEMINEGRITO), new Tabela.Duas("Atacadista Doce Ponto", "NF 88213"), "Lucas");
        mov.linha(new Tabela.Duas("10/10/2026", "09:10"), "Ovos", new Tabela.Selo("Saída", SeloStatus.Tom.AZUL),
                new Tabela.Texto("− 12 un", Tema.TEXTO_1, Tema.Peso.SEMINEGRITO), new Tabela.Duas("Pedido #1042", "baixa pela ficha (RN03)"), "Sistema");
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(mov.emCartao(null, Blocos.texto("Ajustes e perdas sempre com motivo; nada é apagado.",
                Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)), BorderLayout.CENTER);
        return p;
    }

    /** Botão "Registrar entrada" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        JOptionPane.showMessageDialog(this, "Registrar entrada: item, quantidade, custo e fornecedor (ou importar o XML da nota).",
                "Registrar entrada", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (seção 9 do contexto do design)
    // ------------------------------------------------------------------

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    /** Validade contada a partir de hoje, para os exemplos sempre mostrarem algo vencendo. */
    private static LocalDate daqui(int dias) {
        return LocalDate.now().plusDays(dias);
    }

    private static List<Item> itensDeExemplo() {
        return List.of(
                new Item("Leite condensado", false, "R$ 6,90/lata", "Laticínios Vale Verde", n("4"), "lata", n("12"), n("26"), 7, daqui(130)),
                new Item("Morango", false, "R$ 8,50/bandeja", "Feira local", n("1"), "bandeja", n("4"), n("6"), 4, daqui(2)),
                new Item("Caixa de bolo 2 kg", true, "R$ 9,80/un", "Embalagens Festa Mais", n("3"), "un", n("5"), n("3"), 3, null),
                new Item("Ovos", false, "R$ 0,85/un", "Atacadista Doce Ponto", n("60"), "un", n("30"), n("42"), 8, daqui(6)),
                new Item("Chocolate em pó 50%", false, "R$ 38,00/kg", "Atacadista Doce Ponto", n("1.8"), "kg", n("1"), n("0.9"), 6, daqui(270)),
                new Item("Pote 250 ml com tampa", true, "R$ 1,30/un", "Embalagens Festa Mais", n("140"), "un", n("60"), n("96"), 4, null),
                new Item("Farinha de trigo", false, "R$ 4,20/kg", "Atacadista Doce Ponto", n("12"), "kg", n("5"), n("4.2"), 9, daqui(95)),
                new Item("Açúcar", false, "R$ 4,80/kg", "Atacadista Doce Ponto", n("15"), "kg", n("5"), n("5.5"), 9, daqui(210)),
                new Item("Creme de leite", false, "R$ 3,60/caixa", "Laticínios Vale Verde", n("30"), "caixa", n("12"), n("14"), 6, daqui(60)),
                new Item("Manteiga", false, "R$ 42,00/kg", "Laticínios Vale Verde", n("4"), "kg", n("2"), n("1.5"), 5, daqui(18)),
                new Item("Forminha nº 4", true, "R$ 6,50/cento", "Embalagens Festa Mais", n("8"), "cento", n("3"), n("2"), 2, null),
                new Item("Chocolate granulado", false, "R$ 29,00/kg", "Atacadista Doce Ponto", n("3"), "kg", n("1"), n("0.8"), 3, daqui(150)));
    }
}

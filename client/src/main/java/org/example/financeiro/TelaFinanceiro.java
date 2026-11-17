package org.example.financeiro;

import org.example.principal.Tela;
import org.example.visual.Alerta;
import org.example.visual.Blocos;
import org.example.visual.Campos;
import org.example.visual.Cartao;
import org.example.visual.CartaoIndicador;
import org.example.visual.Chips;
import org.example.visual.Formatos;
import org.example.visual.GraficoBarras;
import org.example.visual.Icone;
import org.example.visual.Segmentado;
import org.example.visual.SeloStatus;
import org.example.visual.Tabela;
import org.example.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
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
import java.awt.Dimension;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Financeiro (M08, Dupla 3 · RF03, RF04, RF05), com três abas:
 * <ol>
 *   <li><b>Contas a pagar e a receber:</b> pendências no topo, indicadores, filtros e a lista
 *       com "Marcar pago" / "Marcar recebido";</li>
 *   <li><b>Fluxo de caixa:</b> entradas e saídas por semana, realizado × previsto, com a reserva mínima;</li>
 *   <li><b>Lucro por pedido:</b> receita − taxas − insumos − entrega − imposto estimado (D3).</li>
 * </ol>
 *
 * <p>Os indicadores são calculados a partir da própria lista, então marcar uma conta como
 * paga atualiza os números na hora. No sistema final, a lista vem do {@code ContaPagarService} /
 * {@code ContaReceberService} no Host, e "Marcar pago" chama o service.</p>
 */
public class TelaFinanceiro extends JPanel implements Tela {

    /** Situação de uma conta. */
    enum Situacao { PENDENTE, ATRASADO, PAGO }

    /** Uma conta a pagar ou a receber (no sistema final: ContaPagarDTO / ContaReceberDTO). */
    static final class Conta {
        final String vencimento;
        final String diaSemana;
        final String descricao;
        final String detalhe;
        final String categoria;
        final BigDecimal valor;
        final boolean aReceber;
        Situacao situacao;
        String comprovante;
        String pagoEm;

        Conta(String vencimento, String diaSemana, String descricao, String detalhe, String categoria,
              String valor, boolean aReceber, Situacao situacao, String comprovante, String pagoEm) {
            this.vencimento = vencimento;
            this.diaSemana = diaSemana;
            this.descricao = descricao;
            this.detalhe = detalhe;
            this.categoria = categoria;
            this.valor = new BigDecimal(valor);
            this.aReceber = aReceber;
            this.situacao = situacao;
            this.comprovante = comprovante;
            this.pagoEm = pagoEm;
        }
    }

    private final List<Conta> contas = contasDeExemplo();
    private final List<Conta> mostradas = new ArrayList<>();
    private final Tabela tabela = new Tabela("Vencimento", "Descrição", "Categoria", "Valor", "Status", "Comprovante", "Ações");
    private final JTextField busca = Campos.busca("Buscar descrição", 240);
    private final JComboBox<String> categorias = new JComboBox<>();
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final CartaoIndicador aPagar = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "A pagar até 31/10", "", "");
    private final CartaoIndicador aReceber = new CartaoIndicador(Icone.ARROW_DOWN_LEFT, "A receber até 31/10", "", "");
    private final CartaoIndicador atrasados = new CartaoIndicador(Icone.ALARM_CLOCK, "Atrasados", "", "");
    private final CartaoIndicador pagoNoMes = new CartaoIndicador(Icone.CIRCLE_CHECK, "Pago no mês", "", "");
    private String lado = "Todas";
    private String filtroSituacao = "Todos";

    /** Monta a tela com as três abas. */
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
    public String subtitulo() {
        return "Outubro de 2026 · atualizado hoje, 12/10";
    }

    // ------------------------------------------------------------------
    // Aba 1: contas a pagar e a receber
    // ------------------------------------------------------------------

    private JComponent criarContas() {
        long semCategoria = contas.stream().filter(c -> c.categoria.equals("Sem categoria")).count();
        long semComprovante = contas.stream().filter(c -> c.situacao == Situacao.PAGO && c.comprovante == null).count();
        Alerta pendencias = new Alerta(Alerta.Tipo.ATENCAO,
                semCategoria + " lançamentos sem categoria e " + semComprovante + " pagamentos sem comprovante",
                "O Escritório Contábil Exatus precisa de tudo categorizado e com comprovante para fechar outubro.",
                "Resolver pendências");

        aReceber.destacar(new Color(0x166534), null);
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
        chips.adicionar("Todos", contas.size(), SeloStatus.Tom.CINZA);
        chips.adicionar("Pendente", null, SeloStatus.Tom.AMBAR);
        chips.adicionar("Atrasado", null, SeloStatus.Tom.VERMELHO);
        chips.adicionar("Pago", null, SeloStatus.Tom.VERDE);

        categorias.addItem("Todas as categorias");
        contas.stream().map(c -> c.categoria).distinct().sorted().forEach(categorias::addItem);
        categorias.setPreferredSize(new Dimension(200, Tema.ALTURA_CONTROLE));
        categorias.addActionListener(e -> filtrar());

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.colunaDireita(3, 6);
        tabela.largura(0, 110, false).largura(1, 270, false).largura(2, 130, false).largura(3, 125, false)
                .largura(4, 105, false).largura(5, 195, false).largura(6, 175, false);
        tabela.aoClicar(6, linha -> darBaixa(mostradas.get(linha)));

        JPanel barra = Blocos.coluna(Tema.SP_3,
                Blocos.esquerdaDireita(Blocos.linha(Tema.SP_3, ladoSeg, busca), categorias), chips);
        JPanel pagina = new JPanel(new BorderLayout(0, Tema.SP_5));
        pagina.setOpaque(false);
        pagina.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        pagina.add(Blocos.coluna(Tema.SP_5, pendencias, indicadores), BorderLayout.NORTH);
        pagina.add(tabela.emCartao(barra, rodape), BorderLayout.CENTER);
        filtrar();
        return pagina;
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        String categoria = (String) categorias.getSelectedItem();
        mostradas.clear();
        tabela.limpar();
        for (Conta c : contas) {
            boolean passaLado = lado.equals("Todas") || (lado.equals("A receber") == c.aReceber);
            boolean passaSituacao = filtroSituacao.equals("Todos") || c.situacao.name().equalsIgnoreCase(filtroSituacao);
            boolean passaCategoria = categoria == null || categoria.startsWith("Todas") || c.categoria.equals(categoria);
            boolean passaBusca = termo.isEmpty() || c.descricao.toLowerCase(Locale.ROOT).contains(termo);
            if (passaLado && passaSituacao && passaCategoria && passaBusca) {
                mostradas.add(c);
            }
        }
        for (int i = 0; i < mostradas.size(); i++) {
            Conta c = mostradas.get(i);
            boolean atrasada = c.situacao == Situacao.ATRASADO;
            Tabela.Selo status = switch (c.situacao) {
                case PAGO -> new Tabela.Selo(c.aReceber ? "Recebido" : "Pago", SeloStatus.Tom.VERDE);
                case ATRASADO -> new Tabela.Selo("Atrasado", SeloStatus.Tom.VERMELHO);
                case PENDENTE -> new Tabela.Selo("Pendente", SeloStatus.Tom.AMBAR);
            };
            Object categoria2 = c.categoria.equals("Sem categoria")
                    ? new Tabela.Selo("Sem categoria", SeloStatus.Tom.AMBAR, Icone.TAG)
                    : Tabela.Texto.suave(c.categoria);
            Object comprovante = c.comprovante != null
                    ? new Tabela.Texto(c.comprovante, Tema.LINK, Tema.Peso.MEDIO)
                    : c.situacao == Situacao.PAGO ? new Tabela.Selo("Falta anexar", SeloStatus.Tom.AMBAR, Icone.PAPERCLIP)
                    : Tabela.Texto.suave("—");
            Object acao = c.situacao == Situacao.PAGO
                    ? new Tabela.Duas(c.aReceber ? "Recebido" : "Pago", c.pagoEm)
                    : new Tabela.Acao(c.aReceber ? "Marcar recebido" : "Marcar pago", Icone.CHECK);
            tabela.linha(
                    new Tabela.Duas(c.vencimento, c.diaSemana, atrasada ? Tema.ACAO_PERIGO : null),
                    new Tabela.Duas((c.aReceber ? "↙  " : "↗  ") + c.descricao, c.detalhe),
                    categoria2,
                    new Tabela.Texto((c.aReceber ? "+ " : "− ") + Formatos.moeda(c.valor),
                            c.aReceber ? new Color(0x166534) : Tema.TEXTO_1, Tema.Peso.SEMINEGRITO),
                    status, comprovante, acao);
            if (atrasada) {
                tabela.destacarLinha(i, new Color(0xFFF7F7));
            }
        }
        atualizarIndicadores();
        rodape.setText(mostradas.size() + " de " + contas.size() + " lançamentos  ·  nada é apagado: lançamento errado é cancelado com motivo");
        tabela.repaint();
    }

    private void atualizarIndicadores() {
        BigDecimal pagar = BigDecimal.ZERO, receber = BigDecimal.ZERO, atrasado = BigDecimal.ZERO, pago = BigDecimal.ZERO;
        int nPagar = 0, nReceber = 0;
        String atrasoPagar = "", atrasoReceber = "";
        for (Conta c : contas) {
            if (c.situacao == Situacao.PAGO) {
                if (!c.aReceber) {
                    pago = pago.add(c.valor);
                }
                continue;
            }
            if (c.aReceber) {
                receber = receber.add(c.valor);
                nReceber++;
            } else {
                pagar = pagar.add(c.valor);
                nPagar++;
            }
            if (c.situacao == Situacao.ATRASADO) {
                atrasado = atrasado.add(c.valor);
                if (c.aReceber) {
                    atrasoReceber = c.descricao.split(" · ")[0];
                } else {
                    atrasoPagar = c.descricao.split(" · ")[0];
                }
            }
        }
        aPagar.mostrar(Formatos.moeda(pagar), nPagar + " contas pendentes");
        aReceber.mostrar(Formatos.moeda(receber), nReceber + " recebimentos previstos");
        atrasados.mostrar(Formatos.moeda(atrasado), atrasado.signum() == 0 ? "nada atrasado"
                : "pagar: " + (atrasoPagar.isEmpty() ? "—" : atrasoPagar) + " · receber: " + (atrasoReceber.isEmpty() ? "—" : atrasoReceber));
        pagoNoMes.mostrar(Formatos.moeda(pago), "saídas já realizadas");
    }

    private void darBaixa(Conta c) {
        if (c.situacao == Situacao.PAGO) {
            return;
        }
        String[] formas = {"Pix", "Boleto", "Dinheiro", "Cartão de débito"};
        Object forma = JOptionPane.showInputDialog(this,
                (c.aReceber ? "Receber " : "Pagar ") + Formatos.moeda(c.valor) + " de \"" + c.descricao + "\".\nForma:",
                c.aReceber ? "Marcar recebido" : "Marcar pago", JOptionPane.QUESTION_MESSAGE, null, formas, formas[0]);
        if (forma == null) {
            return;
        }
        c.situacao = Situacao.PAGO;
        c.pagoEm = "12/10 · " + forma;
        filtrar();
    }

    /** Botão "Lançar despesa" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        JOptionPane.showMessageDialog(this, "Lançamento rápido: descrição, valor, vencimento, categoria e comprovante (opcional).\n"
                + "Abre numa gaveta à direita, sem sair da lista.", "Lançar despesa", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Aba 2: fluxo de caixa (RF05)
    // ------------------------------------------------------------------

    private JComponent criarFluxoDeCaixa() {
        CartaoIndicador saldoHoje = new CartaoIndicador(Icone.WALLET, "Saldo em caixa hoje", "R$ 9.348,20", "Pix, conta e dinheiro no caixa");
        CartaoIndicador entradas = new CartaoIndicador(Icone.ARROW_DOWN_LEFT, "Entradas previstas até 31/10", "R$ 12.480,00",
                "pedidos agendados e saldos a receber").destacar(new Color(0x166534), null);
        CartaoIndicador saidas = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "Saídas previstas até 31/10", "R$ 9.866,20", "contas a pagar e DAS");
        CartaoIndicador menor = new CartaoIndicador(Icone.TRIANGLE_ALERT, "Menor saldo previsto", "R$ 2.940,00",
                "em 20/10 · abaixo da reserva mínima de R$ 3.000,00").destacar(new Color(0x8A3B0A), new Color(0xFCD98A));

        String[] semanas = {"28/09", "05/10", "12/10", "19/10", "26/10"};
        GraficoBarras grafico = new GraficoBarras(List.of(semanas), List.of(
                new GraficoBarras.Serie("Entradas", new Color(0x16A34A), new double[]{4210, 4890, 3240, 4600, 4640}),
                new GraficoBarras.Serie("Saídas", new Color(0xDC2626), new double[]{2980, 11960, 1580, 6470, 1816})), 2);
        grafico.setPreferredSize(new Dimension(600, 260));
        Cartao cartaoGrafico = new Cartao(new BorderLayout(0, Tema.SP_3));
        cartaoGrafico.add(Blocos.tituloCartao("Entradas e saídas por semana · realizado × previsto"), BorderLayout.NORTH);
        cartaoGrafico.add(grafico, BorderLayout.CENTER);

        Tabela semanasTabela = new Tabela("Semana", "Entradas", "Saídas", "Saldo no fim da semana", "Situação");
        semanasTabela.setRowHeight(48);
        semanasTabela.colunaDireita(1, 2, 3);
        semanasTabela.linha("28/09 a 04/10", Tabela.Texto.valor("R$ 4.210,00"), Tabela.Texto.valor("R$ 2.980,00"), Tabela.Texto.valor("R$ 15.488,00"), new Tabela.Selo("Realizado", SeloStatus.Tom.CINZA));
        semanasTabela.linha("05/10 a 11/10", Tabela.Texto.valor("R$ 4.890,00"), Tabela.Texto.valor("R$ 11.960,00"), Tabela.Texto.valor("R$ 8.418,00"), new Tabela.Selo("Realizado", SeloStatus.Tom.CINZA));
        semanasTabela.linha("12/10 a 18/10", Tabela.Texto.valor("R$ 3.240,00"), Tabela.Texto.valor("R$ 1.580,00"), Tabela.Texto.valor("R$ 10.078,00"), new Tabela.Selo("Em andamento", SeloStatus.Tom.AZUL));
        semanasTabela.linha("19/10 a 25/10", Tabela.Texto.valor("R$ 4.600,00"), Tabela.Texto.valor("R$ 6.470,00"), new Tabela.Texto("R$ 2.940,00 (dia 20)", new Color(0x8A3B0A), Tema.Peso.SEMINEGRITO), new Tabela.Selo("Abaixo da reserva", SeloStatus.Tom.AMBAR));
        semanasTabela.linha("26/10 a 31/10", Tabela.Texto.valor("R$ 4.640,00"), Tabela.Texto.valor("R$ 1.816,00"), Tabela.Texto.valor("R$ 11.032,00"), new Tabela.Selo("Previsto", SeloStatus.Tom.CINZA));
        Cartao cartaoTabela = semanasTabela.emCartao(null, null);
        cartaoTabela.setPreferredSize(new Dimension(600, 48 * 5 + 44));

        JPanel conteudo = Blocos.coluna(Tema.SP_5,
                Blocos.grade(4, Tema.SP_4, saldoHoje, entradas, saidas, menor), cartaoGrafico, cartaoTabela);
        conteudo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        return Blocos.rolavel(conteudo);
    }

    // ------------------------------------------------------------------
    // Aba 3: lucro por pedido (D3)
    // ------------------------------------------------------------------

    private JComponent criarLucroPorPedido() {
        Tabela t = new Tabela("Pedido", "Receita", "Taxas", "Insumos (ficha)", "Entrega", "Imposto (6%)", "Lucro", "Margem");
        t.colunaDireita(1, 2, 3, 4, 5, 6, 7);
        t.largura(0, 260, false);
        BigDecimal minimo = new BigDecimal("40"); // alerta abaixo de 40% (configurável)
        Object[][] pedidos = {
                {"#1052 · Mariana Souza", "Bolo de festa 2 kg + brigadeiro", "480.00", "4.75", "151.20", "12.00"},
                {"#1043 · Patrícia Oliveira", "Bolo de casamento 3 andares", "1800.00", "17.82", "612.00", "12.00"},
                {"#1051 · Beatriz Santos", "6× Bolo de pote", "84.00", "1.15", "47.52", "0.00"},
                {"#1042 · Carlos Henrique Lima", "2× Brigadeiro gourmet · cento", "380.00", "11.97", "146.80", "0.00"},
                {"#1047 · Café da Praça ME", "20× Bolo de pote · boleto", "292.00", "3.20", "158.40", "12.00"},
                {"#1050 · João Pedro Alves", "Torta de limão", "107.00", "1.06", "34.91", "12.00"}};
        BigDecimal somaReceita = BigDecimal.ZERO, somaLucro = BigDecimal.ZERO;
        for (Object[] p : pedidos) {
            BigDecimal receita = new BigDecimal((String) p[2]);
            BigDecimal taxas = new BigDecimal((String) p[3]);
            BigDecimal insumos = new BigDecimal((String) p[4]);
            BigDecimal entrega = new BigDecimal((String) p[5]);
            BigDecimal imposto = receita.multiply(new BigDecimal("0.06")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lucro = receita.subtract(taxas).subtract(insumos).subtract(entrega).subtract(imposto);
            BigDecimal margem = lucro.multiply(new BigDecimal("100")).divide(receita, 1, RoundingMode.HALF_UP);
            somaReceita = somaReceita.add(receita);
            somaLucro = somaLucro.add(lucro);
            boolean baixa = margem.compareTo(minimo) < 0;
            t.linha(new Tabela.Duas((String) p[0], (String) p[1]),
                    Tabela.Texto.valor(Formatos.moeda(receita)),
                    Tabela.Texto.suave("− " + Formatos.moeda(taxas)),
                    Tabela.Texto.suave("− " + Formatos.moeda(insumos)),
                    Tabela.Texto.suave(entrega.signum() == 0 ? "retirada" : "− " + Formatos.moeda(entrega)),
                    Tabela.Texto.suave("− " + Formatos.moeda(imposto)),
                    new Tabela.Texto(Formatos.moeda(lucro), baixa ? Tema.ACAO_PERIGO : new Color(0x166534), Tema.Peso.SEMINEGRITO),
                    baixa ? new Tabela.Selo(Formatos.percentual(margem), SeloStatus.Tom.VERMELHO, Icone.TRIANGLE_ALERT)
                            : new Tabela.Selo(Formatos.percentual(margem), SeloStatus.Tom.VERDE));
        }
        BigDecimal margemTotal = somaLucro.multiply(new BigDecimal("100")).divide(somaReceita, 1, RoundingMode.HALF_UP);
        JLabel totais = Blocos.texto("Total: receita " + Formatos.moeda(somaReceita) + " · lucro " + Formatos.moeda(somaLucro)
                + " · margem " + Formatos.percentual(margemTotal) + "  ·  alerta abaixo de " + minimo + "%", Tema.Peso.MEDIO, Tema.FS_PEQUENO, Tema.TEXTO_1);
        JPanel p = new JPanel(new BorderLayout(0, Tema.SP_5));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(new Alerta(Alerta.Tipo.INFORMACAO, "Lucro real = receita − taxa da forma de pagamento − insumos e embalagem pela ficha − entrega − imposto estimado (6% Simples)",
                null, null), BorderLayout.NORTH);
        p.add(t.emCartao(null, totais), BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (seção 9 do contexto do design)
    // ------------------------------------------------------------------

    private static List<Conta> contasDeExemplo() {
        return new ArrayList<>(List.of(
                new Conta("08/10", "qui · 4 dias", "Água · setembro", "Sabesp", "Água", "180.00", false, Situacao.ATRASADO, null, null),
                new Conta("08/10", "qui · 4 dias", "Café da Praça ME · pedido #1030", "Faturado em boleto", "Pedidos", "280.00", true, Situacao.ATRASADO, null, null),
                new Conta("05/10", "seg", "Aluguel da loja", "Imobiliária Central", "Aluguel", "2800.00", false, Situacao.PAGO, "boleto-aluguel-out.pdf", "05/10 · Boleto"),
                new Conta("05/10", "seg", "Salários de setembro · José e Leonor", "Folha (retorno do contador)", "Salários", "4200.00", false, Situacao.PAGO, "holerites-set.pdf", "05/10 · Pix"),
                new Conta("05/10", "seg", "Pró-labore · Lucas", "Lucas", "Pró-labore", "3000.00", false, Situacao.PAGO, "pix-prolabore.pdf", "05/10 · Pix"),
                new Conta("06/10", "ter", "Atacadista Doce Ponto · NF 88213", "Atacadista Doce Ponto", "Insumos", "1940.00", false, Situacao.PAGO, "nf-88213.pdf", "06/10 · Pix"),
                new Conta("09/10", "sex", "Laticínios Vale Verde · NF 5512", "Laticínios Vale Verde", "Insumos", "1286.40", false, Situacao.PAGO, null, "09/10 · Pix"),
                new Conta("10/10", "sáb", "Diárias do Rafael · 05 a 09/10", "Rafael (motoboy)", "Entregas", "504.40", false, Situacao.PAGO, null, "10/10 · Pix"),
                new Conta("15/10", "qui", "Energia · Enel", "Enel", "Sem categoria", "650.00", false, Situacao.PENDENTE, null, null),
                new Conta("15/10", "qui", "Gás · 2 botijões P13", "Distribuidora local", "Gás", "240.00", false, Situacao.PENDENTE, null, null),
                new Conta("15/10", "qui", "Internet · Vivo Fibra", "Vivo", "Internet", "120.00", false, Situacao.PENDENTE, null, null),
                new Conta("14/10", "qua", "Patrícia Oliveira · sinal do pedido #1043", "Bolo de casamento", "Pedidos", "900.00", true, Situacao.PENDENTE, null, null),
                new Conta("17/10", "sáb", "Mariana Souza · saldo do pedido #1052", "Na entrega", "Pedidos", "240.00", true, Situacao.PENDENTE, null, null),
                new Conta("17/10", "sáb", "Diárias do Rafael · 12 a 16/10", "Rafael (motoboy)", "Entregas", "540.00", false, Situacao.PENDENTE, null, null),
                new Conta("18/10", "dom", "Embalagens Festa Mais · pedido de hoje", "Embalagens Festa Mais", "Sem categoria", "312.00", false, Situacao.PENDENTE, null, null),
                new Conta("20/10", "ter", "DAS · Simples Nacional", "Guia do contador", "Impostos", "1105.00", false, Situacao.PENDENTE, null, null)));
    }
}

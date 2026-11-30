package coreerp.dashboard;

import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Cartao;
import coreerp.visual.CartaoIndicador;
import coreerp.visual.Formatos;
import coreerp.visual.GraficoBarras;
import coreerp.visual.Icone;
import coreerp.visual.LinhaQueQuebra;
import coreerp.visual.Segmentado;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tema;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Dashboard / painel gerencial (M02, Dupla 3 · RF16).
 *
 * <p>Mostra faturamento, lucro bruto, gastos gerais e lucro líquido do período escolhido
 * (hoje, semana ou mês), mais os cards do início do dia do protótipo: pedidos por status,
 * o que entra no caixa hoje, contas da semana e o lucro dia a dia.</p>
 *
 * <p>Fórmula proposta no CHECKLIST da Dupla 3 (RN05, a validar com o cliente):</p>
 * <pre>
 *   lucro bruto   = faturamento − custo de insumos e embalagens (CMV)
 *   lucro líquido = lucro bruto − taxas da maquininha − gastos gerais
 * </pre>
 *
 * <p>Quando o {@code DashboardService} existir, {@link #numerosDoPeriodo(String)} vira uma
 * chamada a ele, que devolve um {@code DashboardDTO}. Esta tela só mostra; quem calcula é o Host.</p>
 */
public class TelaDashboard extends JPanel implements Tela {

    /** Os números de um período (no sistema final, vêm no DashboardDTO). */
    record Numeros(BigDecimal faturamento, BigDecimal cmv, BigDecimal taxas, BigDecimal gastosGerais, int pedidos) {
        BigDecimal lucroBruto() {
            return faturamento.subtract(cmv);
        }

        BigDecimal lucroLiquido() {
            return lucroBruto().subtract(taxas).subtract(gastosGerais);
        }
    }

    private final CartaoIndicador faturamento = new CartaoIndicador(Icone.CIRCLE_DOLLAR_SIGN, "Faturamento", "", "");
    private final CartaoIndicador lucroBruto = new CartaoIndicador(Icone.TRENDING_UP, "Lucro bruto", "", "");
    private final CartaoIndicador gastos = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "Gastos gerais", "", "");
    private final CartaoIndicador lucroLiquido = new CartaoIndicador(Icone.WALLET, "Lucro líquido", "", "");

    /** Monta o painel. */
    public TelaDashboard() {
        super(new BorderLayout());
        setOpaque(false);

        Segmentado periodo = new Segmentado(this::mostrarPeriodo, "Hoje", "Esta semana", "Este mês");
        JPanel topo = Blocos.esquerdaDireita(
                Blocos.texto("Resultado do período", Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1), periodo);

        lucroLiquido.destacar(new Color(0x166534), null);
        JPanel indicadores = Blocos.grade(4, Tema.SP_4, faturamento, lucroBruto, gastos, lucroLiquido);

        JPanel meio = new JPanel(new GridLayout(1, 2, Tema.SP_5, 0));
        meio.setOpaque(false);
        meio.add(cartaoPedidos());
        meio.add(cartaoAReceber());

        JPanel baixo = new JPanel(new GridLayout(1, 2, Tema.SP_5, 0));
        baixo.setOpaque(false);
        baixo.add(cartaoLucroDoMes());
        baixo.add(cartaoContasDaSemana());

        Alerta exemplo = Alerta.dadosDeExemplo("Os números abaixo são fixos. Os pedidos e as contas de verdade "
                + "estão em Pedidos e em Financeiro.");
        add(Blocos.rolavel(Blocos.coluna(Tema.SP_5, exemplo, topo, indicadores, meio, baixo)), BorderLayout.CENTER);
        mostrarPeriodo("Hoje");
    }

    @Override
    public String subtitulo() {
        String nome = Sessao.usuario() != null ? Sessao.usuario().nome() : "";
        int hora = LocalTime.now().getHour();
        String saudacao = hora < 12 ? "Bom dia" : hora < 18 ? "Boa tarde" : "Boa noite";
        return saudacao + ", " + nome + "  ·  " + Formatos.diaDaSemana(LocalDate.now());
    }

    private void mostrarPeriodo(String periodo) {
        Numeros n = numerosDoPeriodo(periodo);
        BigDecimal margem = n.faturamento().signum() == 0 ? BigDecimal.ZERO
                : n.lucroBruto().multiply(new BigDecimal("100")).divide(n.faturamento(), 1, java.math.RoundingMode.HALF_UP);
        faturamento.mostrar(Formatos.moeda(n.faturamento()), n.pedidos() + " pedidos no período");
        lucroBruto.mostrar(Formatos.moeda(n.lucroBruto()), Formatos.percentual(margem) + " · menos " + Formatos.moeda(n.cmv()) + " de insumos");
        gastos.mostrar(Formatos.moeda(n.gastosGerais()), "contas pagas no período");
        lucroLiquido.mostrar(Formatos.moeda(n.lucroLiquido()), "depois de " + Formatos.moeda(n.taxas()) + " em taxas");
    }

    // ------------------------------------------------------------------
    // Cards
    // ------------------------------------------------------------------

    private JComponent cartaoPedidos() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel titulo = Blocos.tituloCartao("Pedidos de hoje");
        titulo.setIcon(Icone.SHOPPING_BAG.icone(18, Tema.AZUL_700));
        titulo.setIconTextGap(Tema.SP_2);
        c.add(titulo);
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.linha(Tema.SP_3, Blocos.texto("9", Tema.Peso.SEMINEGRITO, 32f, Tema.TEXTO_1),
                Blocos.texto("7 entregas · 2 retiradas", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2)));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        int[] quantidades = {1, 3, 3, 1, 1};
        SeloStatus.Tom[] tons = {SeloStatus.Tom.AMBAR, SeloStatus.Tom.AZUL, SeloStatus.Tom.ROXO, SeloStatus.Tom.CIANO, SeloStatus.Tom.VERDE};
        String[] nomes = {"Aguardando pagamento", "Em produção", "Pronto", "Em rota / retirada", "Concluído"};
        c.add(new BarraDeStatus(quantidades, new Color[]{new Color(0xD97706), new Color(0x2563EB), new Color(0x7C3AED),
                new Color(0x0891B2), new Color(0x16A34A)}));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        JPanel grade = new JPanel(new LinhaQueQuebra(Tema.SP_2, Tema.SP_2)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        grade.setOpaque(false);
        for (int i = 0; i < nomes.length; i++) {
            JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, Tema.SP_2, 0));
            item.setOpaque(false);
            item.add(new SeloStatus(nomes[i], tons[i]));
            item.add(Blocos.texto(String.valueOf(quantidades[i]), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1, Tema.TEXTO_1));
            grade.add(item);
        }
        c.add(grade);
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(new Alerta(Alerta.Tipo.PERIGO, "#1043 · Bolo de casamento (dom 18/10) bloqueado",
                "Patrícia Oliveira · falta R$ 900,00 de sinal para ir para a cozinha.", null));
        alinhar(c);
        return c;
    }

    private JComponent cartaoAReceber() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel titulo = Blocos.tituloCartao("A receber hoje");
        titulo.setIcon(Icone.HAND_COINS.icone(18, new Color(0x166534)));
        titulo.setIconTextGap(Tema.SP_2);
        c.add(titulo);
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.linha(Tema.SP_3, Blocos.texto("R$ 695,00", Tema.Peso.SEMINEGRITO, 30f, Tema.TEXTO_1),
                Blocos.texto("em 6 pedidos", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2)));
        String[][] linhas = {
                {"10:00", "Rodrigo Mendes", "#1048 · saldo na retirada", "92.50"},
                {"15:00", "Sandra Lopes", "#1061 · dinheiro na entrega · troco p/ R$ 100", "65.00"},
                {"15:30", "Luana Ferreira", "#1065 · Pix na entrega", "110.00"},
                {"16:30", "Carlos Henrique Lima", "#1042 · saldo na retirada", "190.00"},
                {"17:30", "Pedro Henrique Costa", "#1064 · Pix na entrega", "47.50"},
                {"18:00", "Família Andrade", "#1067 · dinheiro na entrega", "190.00"}};
        for (String[] l : linhas) {
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_2));
            JPanel quem = Blocos.linha(Tema.SP_4, Blocos.texto(l[0], Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_2),
                    Blocos.coluna(1, Blocos.texto(l[1], Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1),
                            Blocos.texto(l[2], Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3)));
            c.add(Blocos.esquerdaDireita(quem, Blocos.texto(Formatos.moeda(l[3]), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1)));
        }
        alinhar(c);
        return c;
    }

    private JComponent cartaoLucroDoMes() {
        Cartao c = new Cartao(new BorderLayout(0, Tema.SP_3));
        JLabel titulo = Blocos.tituloCartao("Lucro bruto dia a dia · outubro");
        titulo.setIcon(Icone.CHART_COLUMN.icone(18, Tema.ACAO_PRIMARIA));
        titulo.setIconTextGap(Tema.SP_2);
        JPanel cabecalho = Blocos.coluna(Tema.SP_2, titulo, Blocos.linha(Tema.SP_3,
                Blocos.texto("R$ 6.812,40", Tema.Peso.SEMINEGRITO, 26f, Tema.TEXTO_1),
                new SeloStatus("+12% vs. setembro", SeloStatus.Tom.VERDE, Icone.TRENDING_UP)));
        double[] valores = {420, 380, 610, 840, 900, 300, 410, 640, 560, 810, 980, 0};
        String[] dias = {"01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12"};
        GraficoBarras grafico = new GraficoBarras(List.of(dias),
                List.of(new GraficoBarras.Serie("Lucro bruto", Tema.ACAO_PRIMARIA, valores)), dias.length);
        grafico.setPreferredSize(new Dimension(400, 170));
        c.add(cabecalho, BorderLayout.NORTH);
        c.add(grafico, BorderLayout.CENTER);
        c.add(Blocos.texto("Receita R$ 11.010,00 · margem 61,9% · ticket médio R$ 172,03", Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3),
                BorderLayout.SOUTH);
        return c;
    }

    private JComponent cartaoContasDaSemana() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel titulo = Blocos.tituloCartao("Contas a pagar da semana");
        titulo.setIcon(Icone.CALENDAR.icone(18, new Color(0x8A3B0A)));
        titulo.setIconTextGap(Tema.SP_2);
        c.add(titulo);
        c.add(Box.createVerticalStrut(Tema.SP_2));
        Object[][] contas = {
                {"08/10", "qui", "Água · setembro", "180.00", true},
                {"15/10", "qui", "Gás · 2 botijões P13", "240.00", false},
                {"15/10", "qui", "Internet · Vivo Fibra", "120.00", false},
                {"17/10", "sáb", "Diárias do Rafael · 12 a 16/10", "540.00", false},
                {"18/10", "dom", "Embalagens Festa Mais · pedido de hoje", "312.00", false}};
        for (Object[] l : contas) {
            boolean atrasada = (Boolean) l[4];
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_2));
            Color corData = atrasada ? Tema.ACAO_PERIGO : Tema.TEXTO_1;
            JPanel esquerda = Blocos.linha(Tema.SP_4,
                    Blocos.coluna(0, Blocos.texto((String) l[0], Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, corData),
                            Blocos.texto((String) l[1], Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3)),
                    Blocos.texto((String) l[2], Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_1),
                    atrasada ? new SeloStatus("Atrasada", SeloStatus.Tom.VERMELHO) : new JLabel());
            c.add(Blocos.esquerdaDireita(esquerda, Blocos.texto(Formatos.moeda((String) l[3]), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1)));
        }
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.texto("Saldo em caixa hoje R$ 9.348,20 · menor saldo previsto R$ 2.940,00 em 20/10",
                Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3));
        alinhar(c);
        return c;
    }

    private static void alinhar(JPanel painel) {
        for (java.awt.Component comp : painel.getComponents()) {
            if (comp instanceof JComponent j) {
                j.setAlignmentX(LEFT_ALIGNMENT);
                if (j instanceof JPanel) {
                    j.setMaximumSize(new Dimension(Integer.MAX_VALUE, j.getPreferredSize().height));
                }
            }
        }
    }

    /** Barra colorida com a proporção de pedidos em cada status. */
    private static final class BarraDeStatus extends JComponent {
        private final int[] quantidades;
        private final Color[] cores;

        BarraDeStatus(int[] quantidades, Color[] cores) {
            this.quantidades = quantidades;
            this.cores = cores;
            setPreferredSize(new Dimension(300, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setClip(new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            int total = 0;
            for (int q : quantidades) {
                total += q;
            }
            int x = 0;
            for (int i = 0; i < quantidades.length; i++) {
                int w = (int) Math.round((double) getWidth() * quantidades[i] / Math.max(1, total));
                g2.setColor(cores[i]);
                g2.fillRect(x, 0, i == quantidades.length - 1 ? getWidth() - x : w, getHeight());
                x += w;
            }
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (no sistema final: DashboardService devolve um DashboardDTO)
    // ------------------------------------------------------------------

    private static Numeros numerosDoPeriodo(String periodo) {
        return switch (periodo) {
            case "Esta semana" -> new Numeros(new BigDecimal("3240.00"), new BigDecimal("1231.20"),
                    new BigDecimal("38.90"), new BigDecimal("540.00"), 19);
            case "Este mês" -> new Numeros(new BigDecimal("11010.00"), new BigDecimal("4197.60"),
                    new BigDecimal("132.40"), new BigDecimal("4090.00"), 64);
            default -> new Numeros(new BigDecimal("1284.00"), new BigDecimal("481.50"),
                    new BigDecimal("12.40"), BigDecimal.ZERO, 9);
        };
    }
}

package coreerp.dashboard;

import coreerp.comum.Rede;
import coreerp.pedido.StatusExibicao;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.ConexaoHost;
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
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.rmi.registry.LocateRegistry;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

/**
 * Painel principal (M02, RF16): faturamento, lucro bruto, gastos gerais e lucro líquido do período
 * escolhido (hoje, últimos 7 dias ou este mês), os pedidos por status, os saldos a receber, o lucro
 * bruto dia a dia e os produtos que mais faturaram.
 *
 * <p>Os números vêm do servidor pelo {@link DashboardRemoto}, que faz as contas com os pedidos,
 * os pagamentos, as entregas, as fichas técnicas e os gastos gravados (RN05). A tela só mostra:
 * cada vez que abre, ou que o período muda, ela busca o painel de novo.</p>
 */
public class TelaDashboard extends JPanel implements Tela {

    /** Quantos saldos a receber o cartão mostra. */
    static final int SALDOS_NO_CARTAO = 6;

    /** Quantos produtos o cartão mostra. */
    static final int PRODUTOS_NO_CARTAO = 5;

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final StatusPedido[] STATUS_NA_BARRA = {StatusPedido.AGUARDANDO_PAGAMENTO, StatusPedido.EM_PRODUCAO,
            StatusPedido.PRONTO, StatusPedido.EM_ROTA, StatusPedido.CONCLUIDO, StatusPedido.CANCELADO};
    private static final Color[] CORES_NA_BARRA = {new Color(0xD97706), new Color(0x2563EB), new Color(0x7C3AED),
            new Color(0x0891B2), new Color(0x16A34A), new Color(0xDC2626)};

    private final Callable<DashboardRemoto> origem;
    private final CartaoIndicador faturamento = new CartaoIndicador(Icone.CIRCLE_DOLLAR_SIGN, "Faturamento", "", "");
    private final CartaoIndicador lucroBruto = new CartaoIndicador(Icone.TRENDING_UP, "Lucro bruto", "", "");
    private final CartaoIndicador gastos = new CartaoIndicador(Icone.ARROW_UP_RIGHT, "Gastos gerais", "", "");
    private final CartaoIndicador lucroLiquido = new CartaoIndicador(Icone.WALLET, "Lucro líquido", "", "");
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final JPanel meio = new JPanel(new GridLayout(1, 2, Tema.SP_5, 0));
    private final JPanel baixo = new JPanel(new GridLayout(1, 2, Tema.SP_5, 0));
    private final JLabel rodape = Blocos.texto(" ", Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3);
    private PeriodoDoPainel periodo = PeriodoDoPainel.HOJE;
    private int carga;

    /**
     * Monta o painel buscando o {@link DashboardRemoto} no servidor configurado a cada carga.
     */
    public TelaDashboard() {
        this(TelaDashboard::procurarNoServidor);
    }

    /**
     * Monta o painel com um {@link DashboardRemoto} já em mãos.
     *
     * @param remoto o painel no servidor
     */
    public TelaDashboard(DashboardRemoto remoto) {
        this(() -> remoto);
    }

    /**
     * Monta o painel com a origem do {@link DashboardRemoto}. Os números só são buscados em
     * {@link #aoAbrir()}.
     *
     * @param origem de onde vem o painel no servidor
     */
    TelaDashboard(Callable<DashboardRemoto> origem) {
        super(new BorderLayout());
        this.origem = origem;
        setOpaque(false);

        String[] nomes = new String[PeriodoDoPainel.values().length];
        for (PeriodoDoPainel p : PeriodoDoPainel.values()) {
            nomes[p.ordinal()] = p.getNomeExibicao();
        }
        Segmentado escolha = new Segmentado(this::escolherPeriodo, nomes);
        JPanel topo = Blocos.esquerdaDireita(
                Blocos.texto("Resultado do período", Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1), escolha);

        lucroLiquido.destacar(new Color(0x166534), null);
        JPanel indicadores = Blocos.grade(4, Tema.SP_4, faturamento, lucroBruto, gastos, lucroLiquido);
        areaAlerta.setOpaque(false);
        meio.setOpaque(false);
        baixo.setOpaque(false);
        add(Blocos.rolavel(Blocos.coluna(Tema.SP_5, areaAlerta, topo, indicadores, meio, baixo, rodape)),
                BorderLayout.CENTER);
        mostrarCarregando();
    }

    @Override
    public String subtitulo() {
        String nome = Sessao.usuario() != null ? Sessao.usuario().nome() : "";
        int hora = LocalTime.now().getHour();
        String saudacao = hora < 12 ? "Bom dia" : hora < 18 ? "Boa tarde" : "Boa noite";
        return saudacao + ", " + nome + "  ·  " + Formatos.diaDaSemana(LocalDate.now());
    }

    /** Toda vez que a tela abre, o painel é buscado de novo. */
    @Override
    public void aoAbrir() {
        carregar();
    }

    private void escolherPeriodo(String nome) {
        for (PeriodoDoPainel p : PeriodoDoPainel.values()) {
            if (p.getNomeExibicao().equals(nome)) {
                periodo = p;
            }
        }
        carregar();
    }

    private void carregar() {
        int esta = ++carga;
        PeriodoDoPainel pedido = periodo;
        rodape.setText("Buscando os números no servidor...");
        new SwingWorker<PainelDTO, Void>() {
            @Override
            protected PainelDTO doInBackground() throws Exception {
                return origem.call().painel(pedido);
            }

            @Override
            protected void done() {
                if (esta != carga) {
                    return;
                }
                try {
                    mostrar(get());
                    trocarAlerta(null);
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarFalha(Throwable causa) {
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar o painel",
                TelaPedidos.mensagemDeFalha(causa), "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            carregar();
        });
        trocarAlerta(alerta);
        rodape.setText("Sem conexão com o servidor");
    }

    private void trocarAlerta(Alerta alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    private void mostrarCarregando() {
        for (CartaoIndicador c : List.of(faturamento, lucroBruto, gastos, lucroLiquido)) {
            c.mostrar("—", " ");
        }
    }

    private void mostrar(PainelDTO painel) {
        ResultadoDoPeriodoDTO r = painel.resultado();
        faturamento.mostrar(Formatos.moeda(r.faturamento()), textoDosPedidos(r));
        lucroBruto.mostrar(Formatos.moeda(r.lucroBruto()), "margem " + Formatos.percentual(r.margemBruta())
                + " · insumos " + Formatos.moeda(r.custoInsumos()));
        gastos.mostrar(Formatos.moeda(r.gastosGerais()), "contas pagas no período");
        lucroLiquido.mostrar(Formatos.moeda(r.lucroLiquido()), "taxas " + Formatos.moeda(r.taxasDePagamento())
                + " · entregas " + Formatos.moeda(r.custoDeEntrega()));

        meio.removeAll();
        meio.add(cartaoPedidos(r));
        meio.add(cartaoAReceber(painel));
        baixo.removeAll();
        baixo.add(cartaoLucroDiaADia(painel));
        baixo.add(cartaoProdutos(r));
        rodape.setText("Calculado pelo servidor às " + painel.calculadoEm().format(HORA)
                + " · custo dos insumos pela ficha técnica e pelo custo de hoje de cada insumo");
        revalidate();
        repaint();
    }

    /**
     * O texto de apoio do faturamento.
     *
     * @param r o resultado do período
     * @return ex.: {@code "3 pedidos · ticket médio R$ 58,33"}
     */
    static String textoDosPedidos(ResultadoDoPeriodoDTO r) {
        if (r.pedidos() == 0) {
            return "nenhum pedido no período";
        }
        return r.pedidos() + (r.pedidos() == 1 ? " pedido" : " pedidos") + " · ticket médio "
                + Formatos.moeda(r.ticketMedio());
    }

    private JComponent cartaoPedidos(ResultadoDoPeriodoDTO r) {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(titulo("Pedidos do período", Icone.SHOPPING_BAG, Tema.AZUL_700));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.linha(Tema.SP_3, Blocos.texto(String.valueOf(r.pedidos()), Tema.Peso.SEMINEGRITO, 32f, Tema.TEXTO_1),
                Blocos.texto(r.entregas() + (r.entregas() == 1 ? " entrega · " : " entregas · ") + r.retiradas()
                        + (r.retiradas() == 1 ? " retirada" : " retiradas"), Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2)));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        int[] quantidades = new int[STATUS_NA_BARRA.length];
        for (int i = 0; i < STATUS_NA_BARRA.length; i++) {
            quantidades[i] = r.quantosEm(STATUS_NA_BARRA[i]);
        }
        c.add(new BarraDeStatus(quantidades, CORES_NA_BARRA));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        JPanel grade = new JPanel(new LinhaQueQuebra(Tema.SP_2, Tema.SP_2)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        grade.setOpaque(false);
        for (int i = 0; i < STATUS_NA_BARRA.length; i++) {
            StatusExibicao exibicao = StatusExibicao.de(STATUS_NA_BARRA[i]);
            JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, Tema.SP_2, 0));
            item.setOpaque(false);
            item.add(new SeloStatus(exibicao.getTexto(), exibicao.getTom()));
            item.add(Blocos.texto(String.valueOf(quantidades[i]), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1, Tema.TEXTO_1));
            grade.add(item);
        }
        c.add(grade);
        if (r.quantosEm(StatusPedido.CANCELADO) > 0) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(Blocos.texto("Os cancelados aparecem aqui, mas ficam fora do faturamento e do lucro.",
                    Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3));
        }
        alinhar(c);
        return c;
    }

    private JComponent cartaoAReceber(PainelDTO painel) {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(titulo("A receber dos pedidos em aberto", Icone.HAND_COINS, new Color(0x166534)));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        int quantos = painel.aReceber().size();
        c.add(Blocos.linha(Tema.SP_3, Blocos.texto(Formatos.moeda(painel.totalAReceber()), Tema.Peso.SEMINEGRITO, 30f,
                        Tema.TEXTO_1),
                Blocos.texto(quantos == 0 ? "nenhum saldo em aberto" : "em " + quantos + (quantos == 1 ? " pedido" : " pedidos"),
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2)));
        for (SaldoAReceberDTO s : painel.aReceber().subList(0, Math.min(SALDOS_NO_CARTAO, quantos))) {
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_2));
            StatusExibicao status = StatusExibicao.de(s.status());
            JPanel quem = Blocos.linha(Tema.SP_4, Blocos.texto("#" + s.idPedido(), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_2),
                    Blocos.coluna(1, Blocos.texto(s.cliente(), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1),
                            Blocos.texto(status.getTexto() + " · pedido de " + Formatos.data(s.dataHoraPedido().toLocalDate()),
                                    Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3)));
            c.add(Blocos.esquerdaDireita(quem, Blocos.texto(Formatos.moeda(s.saldo()), Tema.Peso.SEMINEGRITO,
                    Tema.FS_CORPO, Tema.TEXTO_1)));
        }
        if (quantos > SALDOS_NO_CARTAO) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(Blocos.texto("e mais " + (quantos - SALDOS_NO_CARTAO) + " em Pedidos", Tema.Peso.REGULAR,
                    Tema.FS_LEGENDA, Tema.TEXTO_3));
        }
        alinhar(c);
        return c;
    }

    private JComponent cartaoLucroDiaADia(PainelDTO painel) {
        ResultadoDoPeriodoDTO r = painel.resultado();
        Cartao c = new Cartao(new BorderLayout(0, Tema.SP_3));
        JLabel titulo = titulo("Lucro bruto dia a dia · " + painel.periodo().getNomeExibicao().toLowerCase(),
                Icone.CHART_COLUMN, Tema.ACAO_PRIMARIA);
        JPanel cabecalho = Blocos.coluna(Tema.SP_2, titulo,
                Blocos.texto(Formatos.moeda(r.lucroBruto()), Tema.Peso.SEMINEGRITO, 26f, Tema.TEXTO_1));
        c.add(cabecalho, BorderLayout.NORTH);
        if (r.dias().size() > 1) {
            List<String> rotulos = new ArrayList<>();
            double[] valores = new double[r.dias().size()];
            for (int i = 0; i < r.dias().size(); i++) {
                DiaDoResultadoDTO dia = r.dias().get(i);
                rotulos.add(String.format("%02d", dia.dia().getDayOfMonth()));
                valores[i] = dia.lucroBruto().doubleValue();
            }
            GraficoBarras grafico = new GraficoBarras(rotulos,
                    List.of(new GraficoBarras.Serie("Lucro bruto", Tema.ACAO_PRIMARIA, valores)), rotulos.size());
            grafico.setPreferredSize(new Dimension(400, 170));
            c.add(grafico, BorderLayout.CENTER);
        } else {
            c.add(Blocos.texto("Escolha os últimos 7 dias ou este mês para ver o gráfico.", Tema.Peso.REGULAR,
                    Tema.FS_CORPO, Tema.TEXTO_2), BorderLayout.CENTER);
        }
        c.add(Blocos.texto("Faturamento " + Formatos.moeda(r.faturamento()) + " · margem "
                        + Formatos.percentual(r.margemBruta()) + " · ticket médio " + Formatos.moeda(r.ticketMedio()),
                Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3), BorderLayout.SOUTH);
        return c;
    }

    private JComponent cartaoProdutos(ResultadoDoPeriodoDTO r) {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(titulo("Produtos que mais faturaram", Icone.SHOPPING_BAG, new Color(0x8A3B0A)));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        if (r.produtos().isEmpty()) {
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.texto("Nenhum produto vendido no período.", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2));
        }
        for (ProdutoVendidoDTO p : r.produtos().subList(0, Math.min(PRODUTOS_NO_CARTAO, r.produtos().size()))) {
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_2));
            JPanel esquerda = Blocos.coluna(0, Blocos.texto(p.nome(), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1),
                    Blocos.texto(p.quantidade() + " vendidos · margem " + Formatos.percentual(p.margem()),
                            Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3));
            c.add(Blocos.esquerdaDireita(esquerda, Blocos.texto(Formatos.moeda(p.receita()), Tema.Peso.SEMINEGRITO,
                    Tema.FS_CORPO, Tema.TEXTO_1)));
        }
        alinhar(c);
        return c;
    }

    private static JLabel titulo(String texto, Icone icone, Color cor) {
        JLabel titulo = Blocos.tituloCartao(texto);
        titulo.setIcon(icone.icone(18, cor));
        titulo.setIconTextGap(Tema.SP_2);
        return titulo;
    }

    private static void alinhar(JPanel painel) {
        for (Component comp : painel.getComponents()) {
            if (comp instanceof JComponent j) {
                j.setAlignmentX(LEFT_ALIGNMENT);
                if (j instanceof JPanel) {
                    j.setMaximumSize(new Dimension(Integer.MAX_VALUE, j.getPreferredSize().height));
                }
            }
        }
    }

    private static DashboardRemoto procurarNoServidor() throws Exception {
        return (DashboardRemoto) LocateRegistry.getRegistry(ConexaoHost.enderecoDoServidor(), Rede.portaDoServidor())
                .lookup(Rede.nomeNoRegistro(DashboardRemoto.class));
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
            g2.setClip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            int total = 0;
            for (int q : quantidades) {
                total += q;
            }
            g2.setColor(Tema.SUPERFICIE_SUAVE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            int x = 0;
            for (int i = 0; i < quantidades.length && total > 0; i++) {
                int w = (int) Math.round((double) getWidth() * quantidades[i] / total);
                g2.setColor(cores[i]);
                g2.fillRect(x, 0, w, getHeight());
                x += w;
            }
            g2.dispose();
        }
    }
}

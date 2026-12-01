package coreerp.cozinha;

import coreerp.comum.TipoMudanca;
import coreerp.entrega.SaidaParaEntregaDTO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.ItemPedidoDTO;
import coreerp.pedido.PedidoDTO;
import coreerp.pedido.PedidoRemoto;
import coreerp.pedido.TelaPedidos;
import coreerp.pedido.TipoPedido;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.time.Duration;
import java.time.LocalDate;
import java.rmi.RemoteException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Cozinha (prancheta 4 do design): quadro de produção com as colunas
 * A produzir → Em produção → Pronto, com os pedidos do servidor ({@link PedidoRemoto}).
 *
 * <ul>
 *   <li><b>A produzir:</b> pedidos aguardando pagamento que já podem ir para a cozinha, ou seja,
 *       sem grande encomenda esperando o sinal mínimo (RN02). "Iniciar produção" confere o estoque
 *       (RN10), pede a confirmação se faltar insumo e libera o pedido, o que baixa o estoque (RN03).</li>
 *   <li><b>Em produção:</b> "Marcar pronto".</li>
 *   <li><b>Pronto:</b> na entrega, "Saiu para entrega" pergunta o entregador, o custo e a taxa
 *       ({@link DialogoSaidaParaEntrega}, RF08); na retirada, o pedido espera o cliente no balcão, onde
 *       é concluído pela tela de Pedidos.</li>
 * </ul>
 *
 * <p>A comanda mostra os itens, a observação de cada item em faixa forte e a observação do pedido
 * (RF10). O botão da impressora manda a comanda para a térmica da estação ({@link ImpressoraDeComanda});
 * com a impressora configurada, ela também sai sozinha ao iniciar a produção. O quadro busca os
 * pedidos ao abrir e de novo a cada {@value #SEGUNDOS_ENTRE_ATUALIZACOES} segundos enquanto está na
 * tela, para a cozinha ver o que o balcão registrou em outra máquina. As comandas seguem a hora
 * combinada da entrega ou da retirada, da mais próxima para a mais distante.</p>
 *
 * <p>O design original é para tablet (botões grandes). Esta versão é a de desktop,
 * com os mesmos elementos.</p>
 */
public class TelaCozinha extends JPanel implements Tela {

    /** De quanto em quanto tempo o quadro busca os pedidos de novo, enquanto está na tela. */
    static final int SEGUNDOS_ENTRE_ATUALIZACOES = 10;

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HORA_COM_SEGUNDOS = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** As colunas do quadro. */
    enum Etapa { A_PRODUZIR, EM_PRODUCAO, PRONTO, EM_ENTREGA }

    private final PedidoRemoto pedidos;
    private final ImpressoraDeComanda impressora = ImpressoraDeComanda.daEstacao();
    private final List<PedidoDTO> comandas = new ArrayList<>();
    private final JPanel quadro = new JPanel(new GridLayout(1, 4, Tema.SP_4, 0));
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final SeloStatus data = new SeloStatus(Formatos.diaDaSemana(LocalDate.now()), SeloStatus.Tom.CINZA,
            Icone.CALENDAR);
    private final JLabel resumoTopo = new JLabel("Buscando os pedidos no servidor...");
    private final Timer atualizacao = new Timer(SEGUNDOS_ENTRE_ATUALIZACOES * 1000, _ -> atualizarSeVisivel());
    private boolean buscando;
    private boolean ocupado;

    /** Monta o quadro. Os pedidos são buscados no servidor em {@link #aoAbrir()}. */
    public TelaCozinha() {
        super(new BorderLayout(0, Tema.SP_4));
        this.pedidos = ConexaoHost.pedidos();
        setOpaque(false);
        quadro.setOpaque(false);
        areaAlerta.setOpaque(false);

        resumoTopo.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_CORPO));
        resumoTopo.setForeground(Tema.TEXTO_2);
        add(Blocos.coluna(Tema.SP_3, Blocos.linha(Tema.SP_3, data, resumoTopo), areaAlerta), BorderLayout.NORTH);
        add(quadro, BorderLayout.CENTER);
        montar();
    }

    @Override
    public void aoAbrir() {
        recarregar();
        atualizacao.start();
    }

    @Override
    public void aoReceberMudanca(TipoMudanca tipo) {
        recarregar();
    }

    private void atualizarSeVisivel() {
        if (isShowing()) {
            recarregar();
        }
    }

    /** Busca os pedidos no servidor e redesenha o quadro. Não busca se já houver uma chamada em andamento. */
    private void recarregar() {
        if (buscando || ocupado) {
            return;
        }
        buscando = true;
        new SwingWorker<List<PedidoDTO>, Void>() {
            @Override
            protected List<PedidoDTO> doInBackground() throws Exception {
                return pedidos.listarPedidos();
            }

            @Override
            protected void done() {
                buscando = false;
                try {
                    comandas.clear();
                    comandas.addAll(doQuadro(get()));
                    trocarAlerta(null);
                    resumoTopo.setText(resumo(comandas.size(), LocalDateTime.now()));
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível buscar os pedidos no servidor",
                            (causa instanceof RemoteException
                                    ? "Confira se o servidor está ligado e na mesma rede."
                                    : TelaPedidos.mensagemDeFalha(causa)) + " O quadro tenta de novo sozinho.",
                            "Tentar agora");
                    alerta.getBotao().addActionListener(ev -> {
                        alerta.getBotao().setEnabled(false);
                        recarregar();
                    });
                    trocarAlerta(alerta);
                    resumoTopo.setText("Sem conexão com o servidor.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                montar();
            }
        }.execute();
    }

    @FunctionalInterface
    private interface Chamada<T> {
        T executar() throws Exception;
    }

    private <T> void noServidor(String titulo, Chamada<T> chamada, Consumer<T> depois) {
        ocupado = true;
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return chamada.executar();
            }

            @Override
            protected void done() {
                ocupado = false;
                try {
                    depois.accept(get());
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(TelaCozinha.this, TelaPedidos.mensagemDeFalha(e.getCause()),
                            titulo, JOptionPane.WARNING_MESSAGE);
                    recarregar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void iniciarProducao(PedidoDTO pedido) {
        noServidor("Iniciar produção", () -> pedidos.verificarFaltas(pedido.id()), faltas -> {
            boolean confirmou = false;
            if (!faltas.isEmpty()) {
                int resposta = JOptionPane.showConfirmDialog(this, TelaPedidos.alertaDeFaltas(faltas)
                                + "\n\nIniciar a produção mesmo assim?", "Estoque insuficiente",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (resposta != JOptionPane.YES_OPTION) {
                    recarregar();
                    return;
                }
                confirmou = true;
            }
            boolean comConfirmacao = confirmou;
            noServidor("Iniciar produção", () -> {
                pedidos.liberarParaProducao(pedido.id(), Sessao.idDoUsuario(), comConfirmacao);
                return null;
            }, _ -> {
                if (impressora.temImpressora()) {
                    imprimirComanda(pedido);
                }
                recarregar();
            });
        });
    }

    private void imprimirComanda(PedidoDTO pedido) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return impressora.imprimir(pedido);
            }

            @Override
            protected void done() {
                try {
                    String resultado = get();
                    if (!impressora.temImpressora()) {
                        JOptionPane.showMessageDialog(TelaCozinha.this, resultado, "Imprimir comanda",
                                JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(TelaCozinha.this, e.getCause().getMessage(), "Imprimir comanda",
                            JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void marcarPronto(PedidoDTO pedido) {
        noServidor("Marcar pronto", () -> {
            pedidos.marcarComoPronto(pedido.id(), Sessao.idDoUsuario());
            return null;
        }, _ -> recarregar());
    }

    private void sairParaEntrega(PedidoDTO pedido) {
        noServidor("Saiu para entrega", () -> ConexaoHost.entregas().buscarDoPedido(pedido.id()), combinada -> {
            SaidaParaEntregaDTO saida = DialogoSaidaParaEntrega.perguntar(this, pedido.id(), pedido.cliente(), combinada);
            if (saida == null) {
                return;
            }
            noServidor("Saiu para entrega", () -> ConexaoHost.entregas().registrarSaida(Sessao.idDoUsuario(), saida),
                    _ -> recarregar());
        });
    }

    private void concluirEntrega(PedidoDTO pedido) {
        noServidor("Concluir entrega", () -> {
            pedidos.concluir(pedido.id(), Sessao.idDoUsuario());
            return null;
        }, _ -> recarregar());
    }

    private void trocarAlerta(JComponent alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    private void montar() {
        quadro.removeAll();
        quadro.add(coluna("A produzir", Etapa.A_PRODUZIR, new Color(0xFFF8EB), new Color(0x8A3B0A), new Color(0xD97706)));
        quadro.add(coluna("Em produção", Etapa.EM_PRODUCAO, new Color(0xEEF4FF), new Color(0x1E3F9E), new Color(0x2563EB)));
        quadro.add(coluna("Pronto", Etapa.PRONTO, new Color(0xF4F0FF), new Color(0x5B21B6), new Color(0x7C3AED)));
        quadro.add(coluna("Em entrega", Etapa.EM_ENTREGA, new Color(0xECFDF5), new Color(0x065F46), new Color(0x059669)));
        quadro.revalidate();
        quadro.repaint();
    }

    private JComponent coluna(String titulo, Etapa etapa, Color fundo, Color corTitulo, Color ponto) {
        List<PedidoDTO> daColuna = comandas.stream().filter(p -> etapa(p) == etapa).toList();

        JPanel lista = new JPanel();
        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        for (PedidoDTO p : daColuna) {
            JComponent cartao = new CartaoComanda(p, etapa);
            cartao.setAlignmentX(Component.LEFT_ALIGNMENT);
            lista.add(cartao);
            lista.add(Box.createVerticalStrut(Tema.SP_3));
        }
        if (daColuna.isEmpty()) {
            lista.add(Blocos.texto("Nada aqui agora", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3));
        }

        JLabel nome = Blocos.texto(titulo, Tema.Peso.SEMINEGRITO, Tema.FS_H2 + 2, corTitulo);
        nome.setIcon(new PontoIcone(ponto));
        nome.setIconTextGap(Tema.SP_2);
        JLabel contador = Blocos.texto(" " + daColuna.size() + " ", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, corTitulo);
        contador.setOpaque(true);
        contador.setBackground(Color.WHITE);
        contador.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

        JPanel coluna = new JPanel(new BorderLayout(0, Tema.SP_3)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fundo);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        coluna.setOpaque(false);
        coluna.setBorder(BorderFactory.createEmptyBorder(16, 12, 12, 12));
        coluna.add(Blocos.linha(Tema.SP_2, nome, contador), BorderLayout.NORTH);
        coluna.add(Blocos.rolavel(lista), BorderLayout.CENTER);
        return coluna;
    }

    /**
     * Em qual coluna o pedido aparece.
     *
     * @param pedido o pedido do servidor
     * @return a coluna, ou {@code null} se o pedido não é da cozinha agora (esperando o sinal mínimo,
     *         concluído ou cancelado)
     */
    static Etapa etapa(PedidoDTO pedido) {
        return switch (pedido.status()) {
            case AGUARDANDO_PAGAMENTO -> TelaPedidos.faltaSinal(pedido) ? null : Etapa.A_PRODUZIR;
            case EM_PRODUCAO -> Etapa.EM_PRODUCAO;
            case PRONTO -> Etapa.PRONTO;
            case EM_ROTA -> Etapa.EM_ENTREGA;
            default -> null;
        };
    }

    /**
     * Separa os pedidos que vão para o quadro, do mais antigo para o mais novo.
     *
     * @param doServidor todos os pedidos do servidor
     * @return só os que têm coluna na cozinha, do que precisa sair primeiro (data combinada da entrega
     *         ou da retirada, RF01) para o último; sem data combinada, vale a hora do registro
     */
    static List<PedidoDTO> doQuadro(List<PedidoDTO> doServidor) {
        return doServidor.stream()
                .filter(p -> etapa(p) != null)
                .sorted(Comparator.comparing(TelaCozinha::horaDeSair).thenComparingInt(PedidoDTO::id))
                .toList();
    }

    /**
     * Quando o pedido precisa sair da cozinha: a data combinada da entrega ou da retirada, ou a hora
     * do registro nos pedidos sem data combinada.
     *
     * @param pedido o pedido
     * @return a data e a hora
     */
    static LocalDateTime horaDeSair(PedidoDTO pedido) {
        return pedido.dataHoraEntrega() != null ? pedido.dataHoraEntrega() : pedido.dataHora();
    }

    /**
     * Há quanto tempo o pedido foi registrado, para o cabeçalho da comanda.
     *
     * @param registro quando o pedido foi registrado
     * @param agora    a hora atual
     * @return ex.: "agora há pouco", "há 25 min", "há 2h10" ou, de outro dia, "desde 27/11"
     */
    static String haQuantoTempo(LocalDateTime registro, LocalDateTime agora) {
        if (!registro.toLocalDate().equals(agora.toLocalDate())) {
            return "desde " + Formatos.dataCurta(registro.toLocalDate());
        }
        long minutos = Math.max(0, Duration.between(registro, agora).toMinutes());
        if (minutos < 1) {
            return "agora há pouco";
        }
        if (minutos < 60) {
            return "há " + minutos + " min";
        }
        return String.format(Locale.ROOT, "há %dh%02d", minutos / 60, minutos % 60);
    }

    /**
     * A linha de um item na comanda.
     *
     * @param item o item do pedido
     * @return ex.: "6×  Bolo de pote"
     */
    static String linhaDoItem(ItemPedidoDTO item) {
        return item.quantidade() + "×  " + item.produto();
    }

    /**
     * O texto ao lado da data, no topo do quadro.
     *
     * @param quantas quantas comandas há no quadro
     * @param agora   a hora da última busca
     * @return ex.: "3 comandas no quadro  ·  atualizado às 14:05:10"
     */
    static String resumo(int quantas, LocalDateTime agora) {
        String comandas = quantas == 1 ? "1 comanda no quadro" : quantas + " comandas no quadro";
        return comandas + "  ·  atualizado às " + agora.format(HORA_COM_SEGUNDOS);
    }

    /** O cartão de uma comanda: cabeçalho (número, tipo, hora) e corpo (cliente, itens, observações, botões). */
    private final class CartaoComanda extends JPanel {

        private static final int ALTURA_CABECALHO = 68;
        private final PedidoDTO pedido;
        private final Etapa etapa;

        CartaoComanda(PedidoDTO pedido, Etapa etapa) {
            super(new BorderLayout());
            this.pedido = pedido;
            this.etapa = etapa;
            setOpaque(false);
            add(criarCabecalho(), BorderLayout.NORTH);
            add(criarCorpo(), BorderLayout.CENTER);
        }

        private boolean entrega() {
            return pedido.formaEntrega() == FormaEntrega.ENTREGA;
        }

        private JComponent criarCabecalho() {
            JLabel numero = new JLabel("#" + pedido.id());
            numero.setFont(Tema.fonteMono(17f).deriveFont(java.awt.Font.BOLD));
            numero.setForeground(Tema.TEXTO_1);
            JLabel tipo = Blocos.texto(entrega() ? "Entrega" : "Retirada", Tema.Peso.MEDIO, Tema.FS_PEQUENO, Tema.TEXTO_1);
            tipo.setIcon((entrega() ? Icone.BIKE : Icone.STORE).icone(14, Tema.TEXTO_1));
            tipo.setIconTextGap(4);
            LocalDateTime sair = horaDeSair(pedido);
            JLabel hora = Blocos.texto(sair.format(HORA), Tema.Peso.SEMINEGRITO, 22f, Tema.TEXTO_1);
            hora.setHorizontalAlignment(JLabel.RIGHT);
            JLabel quando = Blocos.texto(pedido.dataHoraEntrega() != null && pedido.tipo() == TipoPedido.ENCOMENDA
                            ? (entrega() ? "Entrega " : "Retirada ") + sair.format(DIA)
                            : "Pedido " + haQuantoTempo(pedido.dataHora(), LocalDateTime.now()),
                    Tema.Peso.MEDIO, Tema.FS_LEGENDA, Tema.TEXTO_2);
            JPanel direita = Blocos.coluna(0, hora, quando);
            hora.setAlignmentX(Component.RIGHT_ALIGNMENT);
            quando.setAlignmentX(Component.RIGHT_ALIGNMENT);
            JPanel p = Blocos.esquerdaDireita(Blocos.linha(Tema.SP_3, numero, tipo), direita);
            p.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            p.setPreferredSize(new Dimension(10, ALTURA_CABECALHO));
            return p;
        }

        private JComponent criarCorpo() {
            JPanel corpo = new JPanel();
            corpo.setOpaque(false);
            corpo.setLayout(new BoxLayout(corpo, BoxLayout.Y_AXIS));
            corpo.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
            corpo.add(Blocos.texto(pedido.cliente(), Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2));
            if (etapa == Etapa.EM_ENTREGA && (pedido.endereco() != null || pedido.bairro() != null)) {
                String destino = pedido.endereco() != null && !pedido.endereco().isBlank()
                        ? (pedido.bairro() != null && !pedido.bairro().isBlank()
                                ? pedido.endereco() + " · " + pedido.bairro()
                                : pedido.endereco())
                        : pedido.bairro();
                corpo.add(Box.createVerticalStrut(4));
                corpo.add(Blocos.texto(destino, Tema.Peso.MEDIO, Tema.FS_PEQUENO, new Color(0x065F46)));
            }
            for (ItemPedidoDTO item : pedido.itens()) {
                corpo.add(Box.createVerticalStrut(6));
                corpo.add(Blocos.texto(linhaDoItem(item), Tema.Peso.SEMINEGRITO, 19f, Tema.TEXTO_1));
                if (item.personalizacaoEmTexto() != null) {
                    corpo.add(Box.createVerticalStrut(Tema.SP_2));
                    corpo.add(new FaixaRestricao(item.personalizacaoEmTexto().toUpperCase(Locale.ROOT)));
                }
                if (item.observacao() != null && !item.observacao().isBlank()) {
                    corpo.add(Box.createVerticalStrut(Tema.SP_2));
                    corpo.add(new FaixaRestricao(item.observacao().toUpperCase(Locale.ROOT)));
                }
            }
            if (pedido.observacoes() != null && !pedido.observacoes().isBlank()) {
                corpo.add(Box.createVerticalStrut(Tema.SP_2));
                JLabel obs = Blocos.texto(pedido.observacoes(), Tema.Peso.MEDIO, Tema.FS_CORPO, new Color(0x8A3B0A));
                obs.setIcon(Icone.MESSAGE_SQUARE_TEXT.icone(16, new Color(0x8A3B0A)));
                obs.setIconTextGap(Tema.SP_2);
                obs.setOpaque(true);
                obs.setBackground(new Color(0xFEF3C7));
                obs.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                corpo.add(obs);
            }
            corpo.add(Box.createVerticalStrut(Tema.SP_3));
            corpo.add(criarBotoes());
            for (Component comp : corpo.getComponents()) {
                ((JComponent) comp).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
            return corpo;
        }

        private JComponent criarBotoes() {
            JButton principal = switch (etapa) {
                case A_PRODUZIR -> {
                    JButton b = new BotaoCozinha("Iniciar produção", Icone.PLAY, new Color(0x1E40AF), Color.WHITE);
                    b.addActionListener(_ -> iniciarProducao(pedido));
                    yield b;
                }
                case EM_PRODUCAO -> {
                    JButton b = new BotaoCozinha("Marcar pronto", Icone.CHECK, new Color(0x5B21B6), Color.WHITE);
                    b.addActionListener(_ -> marcarPronto(pedido));
                    yield b;
                }
                case PRONTO -> {
                    if (entrega()) {
                        JButton b = new BotaoCozinha("Saiu para entrega", Icone.BIKE, new Color(0xEDE9FE),
                                new Color(0x5B21B6));
                        b.addActionListener(_ -> sairParaEntrega(pedido));
                        yield b;
                    }
                    JButton b = new BotaoCozinha("Aguardando no balcão", Icone.STORE, Tema.SUPERFICIE_SUAVE,
                            Tema.TEXTO_2);
                    b.setEnabled(false);
                    b.setToolTipText("O pedido de retirada é concluído no balcão, pela tela de Pedidos.");
                    yield b;
                }
                case EM_ENTREGA -> {
                    if (pedido.saldoDevedor().signum() <= 0) {
                        JButton b = new BotaoCozinha("Concluir entrega", Icone.CHECK, new Color(0x059669), Color.WHITE);
                        b.addActionListener(_ -> concluirEntrega(pedido));
                        yield b;
                    }
                    JButton b = new BotaoCozinha("Aguardando quitação", Icone.BIKE, new Color(0xD1FAE5),
                            new Color(0x065F46));
                    b.setEnabled(false);
                    b.setToolTipText("Saldo devedor de " + Formatos.moeda(pedido.saldoDevedor())
                            + ": quite ou conclua com exceção pela tela de Pedidos.");
                    yield b;
                }
            };
            JButton imprimir = new Botao("", Icone.PRINTER, Botao.Estilo.SECUNDARIO);
            imprimir.setToolTipText("Imprimir comanda");
            imprimir.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            imprimir.addActionListener(_ -> imprimirComanda(pedido));

            JPanel linha = new JPanel(new BorderLayout(Tema.SP_2, 0));
            linha.setOpaque(false);
            linha.add(principal, BorderLayout.CENTER);
            JPanel extras = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tema.SP_2, 0));
            extras.setOpaque(false);
            extras.add(imprimir);
            linha.add(extras, BorderLayout.EAST);
            linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            return linha;
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape forma = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 22, 22);
            g2.setClip(forma);
            g2.setColor(Tema.SUPERFICIE);
            g2.fill(forma);
            g2.setColor(Tema.SUPERFICIE_SUAVE);
            g2.fillRect(0, 0, getWidth(), ALTURA_CABECALHO);
            g2.setClip(null);
            g2.setColor(Tema.BORDA);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(forma);
            g2.dispose();
        }
    }

    /** Faixa forte com a observação do item (restrição alimentar ou personalização), como pede o RF10. */
    private static final class FaixaRestricao extends JLabel {

        FaixaRestricao(String texto) {
            super(texto);
            setFont(Tema.fonte(Tema.Peso.NEGRITO, Tema.FS_CORPO + 1));
            setForeground(Color.WHITE);
            setIcon(Icone.TRIANGLE_ALERT.icone(16, Color.WHITE));
            setIconTextGap(Tema.SP_2);
            setOpaque(true);
            setBackground(new Color(0xB91C1C));
            setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Botão grande colorido da cozinha. */
    private static final class BotaoCozinha extends JButton {

        private final Color fundo;

        BotaoCozinha(String texto, Icone icone, Color fundo, Color textoCor) {
            super(texto, icone.icone(18, textoCor));
            this.fundo = fundo;
            setForeground(textoCor);
            setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1));
            setIconTextGap(6);
            setMargin(new java.awt.Insets(0, 8, 0, 8));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(10, 46));
        }

        @Override
        public void setEnabled(boolean habilitado) {
            super.setEnabled(habilitado);
            setCursor(Cursor.getPredefinedCursor(habilitado ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isEnabled() && getModel().isRollover() ? fundo.darker() : fundo);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Pontinho colorido antes do nome da coluna. */
    private record PontoIcone(Color cor) implements javax.swing.Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(cor);
            g2.fillOval(x, y + 1, 10, 10);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }
}

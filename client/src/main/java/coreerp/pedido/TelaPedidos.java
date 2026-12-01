package coreerp.pedido;

import coreerp.comum.RegraDeNegocioException;
import coreerp.comum.TipoMudanca;
import coreerp.principal.ConexaoHost;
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

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.rmi.RemoteException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Tela de Pedidos (M05, Dupla 1): a lista dos pedidos registrados no servidor, com busca e filtro
 * por status.
 *
 * <p>Esta tela também abre o {@link TelaNovoPedido novo pedido} (botão do cabeçalho)
 * e o {@link TelaDetalhePedido detalhe} (clique numa linha). As três ficam empilhadas num
 * {@link CardLayout}, e "Voltar para pedidos" volta para a lista.</p>
 *
 * <p>A lista vem do {@link PedidoRemoto} sempre que a tela abre e sempre que o usuário volta do
 * detalhe ou do novo pedido. Os valores (total, saldo e sinal mínimo) já chegam calculados pelo
 * servidor no {@link PedidoDTO}; a tela só mostra.</p>
 */
public class TelaPedidos extends JPanel implements Tela {

    private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final PedidoRemoto pedidos;
    private final CardLayout pilha = new CardLayout();
    private final Tabela tabela = new Tabela("Pedido", "Cliente", "Registro e entrega", "Itens", "Total", "Saldo", "Status");
    private final List<PedidoDTO> todos = new ArrayList<>();
    private final List<PedidoDTO> mostrados = new ArrayList<>();
    private final JTextField busca = Campos.busca("Buscar por cliente ou número", 300);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final JPanel areaChips = new JPanel(new BorderLayout());
    private String filtroStatus = "Todos";
    private final TelaNovoPedido novoPedido = new TelaNovoPedido(this::voltarParaLista);
    private TelaDetalhePedido detalheAberto;
    private String parte = "lista";
    private int numeroAberto;
    private Runnable atualizarCabecalho = () -> { };

    /** Monta a tela de pedidos. Os pedidos são buscados no servidor em {@link #aoAbrir()}. */
    public TelaPedidos() {
        this.pedidos = ConexaoHost.pedidos();
        setLayout(pilha);
        setOpaque(false);
        add(criarLista(), "lista");
        add(novoPedido, "novo");
    }

    private JComponent criarLista() {
        areaAlerta.setOpaque(false);
        areaChips.setOpaque(false);
        montarChips();

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.colunaDireita(4, 5);
        tabela.largura(0, 90, false).largura(1, 200, false).largura(2, 210, false)
                .largura(3, 200, false).largura(4, 125, false).largura(5, 125, false).largura(6, 215, false);
        tabela.minimo(0, 58).minimo(1, 95).minimo(2, 125).minimo(3, 60).minimo(4, 105).minimo(5, 105).minimo(6, 182);
        tabela.aoClicarNaLinha(linha -> abrirDetalhe(mostrados.get(linha)));

        JPanel barra = Blocos.coluna(Tema.SP_3, busca, areaChips);
        JPanel pagina = new JPanel(new BorderLayout(0, Tema.SP_5));
        pagina.setOpaque(false);
        pagina.add(areaAlerta, BorderLayout.NORTH);
        pagina.add(tabela.emCartao(barra, rodape), BorderLayout.CENTER);
        return pagina;
    }

    /** Busca os pedidos no servidor e redesenha a lista. */
    private void recarregar() {
        rodape.setText("Buscando os pedidos no servidor...");
        new SwingWorker<List<PedidoDTO>, Void>() {
            @Override
            protected List<PedidoDTO> doInBackground() throws Exception {
                return pedidos.listarPedidos();
            }

            @Override
            protected void done() {
                try {
                    mostrarPedidos(get());
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarPedidos(List<PedidoDTO> doServidor) {
        todos.clear();
        todos.addAll(doServidor.reversed());
        long semSinal = todos.stream().filter(TelaPedidos::faltaSinal).count();
        trocarAlerta(semSinal == 0 ? null : new Alerta(Alerta.Tipo.ATENCAO, semSinal == 1
                ? "1 grande encomenda está sem o sinal mínimo e não pode ir para a cozinha (RN02)."
                : semSinal + " grandes encomendas estão sem o sinal mínimo e não podem ir para a cozinha (RN02).",
                null, null));
        montarChips();
        filtrar();
    }

    private void mostrarFalha(Throwable causa) {
        todos.clear();
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os pedidos do servidor",
                causa instanceof RemoteException
                        ? "Confira se o computador do servidor está ligado, na mesma rede e com o banco conectado."
                        : mensagemDeFalha(causa), "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocarAlerta(alerta);
        montarChips();
        filtrar();
        rodape.setText("Sem conexão com o servidor.");
    }

    private void trocarAlerta(JComponent alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    private void montarChips() {
        filtroStatus = "Todos";
        Chips chips = new Chips(texto -> {
            filtroStatus = texto;
            filtrar();
        });
        chips.adicionar("Todos", todos.size(), null);
        for (StatusExibicao s : StatusExibicao.values()) {
            long n = todos.stream().filter(p -> StatusExibicao.de(p.status()) == s).count();
            chips.adicionar(s.getTexto(), (int) n, s.getTom());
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
        for (PedidoDTO p : todos) {
            StatusExibicao status = StatusExibicao.de(p.status());
            boolean passaStatus = filtroStatus.equals("Todos") || status.getTexto().equals(filtroStatus);
            boolean passaBusca = termo.isEmpty() || p.cliente().toLowerCase(Locale.ROOT).contains(termo)
                    || String.valueOf(p.id()).contains(termo);
            if (passaStatus && passaBusca) {
                mostrados.add(p);
            }
        }
        for (int i = 0; i < mostrados.size(); i++) {
            PedidoDTO p = mostrados.get(i);
            StatusExibicao status = StatusExibicao.de(p.status());
            boolean semSinal = faltaSinal(p);
            Tabela.Selo selo = semSinal
                    ? new Tabela.Selo("Bloqueado · sem sinal", SeloStatus.Tom.VERMELHO, Icone.LOCK)
                    : new Tabela.Selo(status.getTexto(), status.getTom());
            tabela.linha(
                    new Tabela.Texto("#" + p.id(), Tema.TEXTO_1, Tema.Peso.SEMINEGRITO),
                    new Tabela.Duas(p.cliente(), p.telefone() == null ? "Sem telefone" : telefone(p.telefone())),
                    new Tabela.Duas(Formatos.dataHora(p.dataHora()), comoEntrega(p)),
                    resumoDosItens(p.itens()),
                    Tabela.Texto.valor(Formatos.moeda(p.total())),
                    celulaDoSaldo(p),
                    selo);
            if (semSinal) {
                tabela.destacarLinha(i, new Color(0xFFF7F7));
            }
        }
        rodape.setText(mostrados.size() + " de " + todos.size() + " pedidos  ·  clique num pedido para ver o detalhe");
        tabela.revalidate();
        tabela.repaint();
    }

    private static Tabela.Texto celulaDoSaldo(PedidoDTO p) {
        if (p.status() == StatusPedido.CANCELADO) {
            return Tabela.Texto.suave("—");
        }
        if (p.saldoDevedor().signum() > 0) {
            return new Tabela.Texto(Formatos.moeda(p.saldoDevedor()), Tema.ACAO_PERIGO, Tema.Peso.SEMINEGRITO);
        }
        return Tabela.Texto.suave("Pago");
    }

    private void abrirDetalhe(PedidoDTO pedido) {
        if (detalheAberto != null) {
            remove(detalheAberto);
        }
        detalheAberto = new TelaDetalhePedido(pedido, this::voltarParaLista);
        add(detalheAberto, "detalhe");
        numeroAberto = pedido.id();
        mostrarParte("detalhe");
    }

    private void voltarParaLista() {
        mostrarParte("lista");
        recarregar();
    }

    private void mostrarParte(String nova) {
        parte = nova;
        pilha.show(this, nova);
        atualizarCabecalho.run();
    }

    /** Botão "Novo pedido" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        mostrarParte("novo");
        novoPedido.carregar();
    }

    @Override
    public void conectarCabecalho(Runnable atualizar) {
        this.atualizarCabecalho = atualizar;
    }

    @Override
    public String titulo() {
        return switch (parte) {
            case "novo" -> "Novo pedido";
            case "detalhe" -> "Pedido #" + numeroAberto;
            default -> null;
        };
    }

    @Override
    public String caminho() {
        return titulo();
    }

    @Override
    public String subtitulo() {
        return switch (parte) {
            case "novo" -> "Incluindo um pedido novo: escolha o cliente, os itens e a entrega";
            case "detalhe" -> "Andamento, itens e pagamentos deste pedido";
            default -> null;
        };
    }

    @Override
    public JComponent direitaDoCabecalho() {
        return parte.equals("novo") ? novoPedido.controlesDoCabecalho() : null;
    }

    @Override
    public boolean mostrarAcaoPrincipal() {
        return parte.equals("lista");
    }

    @Override
    public void aoAbrir() {
        voltarParaLista();
    }

    @Override
    public void aoReceberMudanca(TipoMudanca tipo) {
        if ("lista".equals(parte)) {
            recarregar();
        } else if ("detalhe".equals(parte) && detalheAberto != null) {
            detalheAberto.recarregar();
        }
    }

    /**
     * Diz se a grande encomenda ainda está esperando o sinal mínimo para ir à cozinha (RN02).
     *
     * @param pedido o pedido do servidor
     * @return {@code true} se ele aguarda pagamento e o que foi pago não chega ao sinal mínimo
     */
    public static boolean faltaSinal(PedidoDTO pedido) {
        return pedido.status() == StatusPedido.AGUARDANDO_PAGAMENTO
                && pedido.totalPago().compareTo(pedido.sinalMinimo()) < 0;
    }

    /**
     * Resume os itens numa linha, ex.: "2× Bolo de pote + 1 item".
     *
     * @param itens os itens do pedido
     * @return o primeiro item, com a quantidade quando passa de 1, e quantos itens há além dele
     */
    static String resumoDosItens(List<ItemPedidoDTO> itens) {
        if (itens.isEmpty()) {
            return "Sem itens";
        }
        ItemPedidoDTO primeiro = itens.getFirst();
        String texto = primeiro.quantidade() > 1 ? primeiro.quantidade() + "× " + primeiro.produto() : primeiro.produto();
        int outros = itens.size() - 1;
        if (outros == 0) {
            return texto;
        }
        return texto + " + " + outros + (outros == 1 ? " item" : " itens");
    }

    /**
     * Como o pedido chega ao cliente, ex.: "Entrega · Centro".
     *
     * @param pedido o pedido do servidor
     * @return "Retirada no balcão", ou "Entrega" com o bairro quando ele existir
     */
    static String comoEntrega(PedidoDTO pedido) {
        String como;
        if (pedido.formaEntrega() == FormaEntrega.RETIRADA) {
            como = "Retirada no balcão";
        } else {
            como = pedido.bairro() == null || pedido.bairro().isBlank() ? "Entrega" : "Entrega · " + pedido.bairro();
        }
        if (pedido.tipo() == TipoPedido.ENCOMENDA && pedido.dataHoraEntrega() != null) {
            como += " · " + pedido.dataHoraEntrega().format(DIA_E_HORA);
        }
        return como;
    }

    /**
     * Escreve o telefone gravado só com números no jeito de ler, ex.: "(11) 98421-3307".
     *
     * @param numeros o telefone como vem do cadastro
     * @return o celular (11 dígitos) ou o fixo (10 dígitos) com DDD e hífen; outro formato volta igual
     */
    static String telefone(String numeros) {
        return switch (numeros.length()) {
            case 11 -> "(" + numeros.substring(0, 2) + ") " + numeros.substring(2, 7) + "-" + numeros.substring(7);
            case 10 -> "(" + numeros.substring(0, 2) + ") " + numeros.substring(2, 6) + "-" + numeros.substring(6);
            default -> numeros;
        };
    }

    /**
     * O texto do alerta de estoque insuficiente (RN10), antes de o pedido ir para a cozinha.
     *
     * @param faltas os insumos que faltam, como o servidor devolveu
     * @return uma linha por insumo, com quanto precisa e quanto tem
     */
    public static String alertaDeFaltas(List<FaltaInsumoDTO> faltas) {
        StringBuilder texto = new StringBuilder("Falta estoque para produzir este pedido (RN10):\n");
        for (FaltaInsumoDTO f : faltas) {
            texto.append("\n• ").append(f.insumo()).append(": precisa de ")
                    .append(Formatos.quantidade(f.necessario())).append(' ').append(f.unidadeMedida())
                    .append(", tem ").append(Formatos.quantidade(f.disponivel()));
        }
        return texto.toString();
    }

    /**
     * A frase para o operador quando uma chamada ao servidor falha.
     *
     * @param causa o erro que a chamada lançou
     * @return a mensagem da regra, ou uma explicação do erro de rede
     */
    public static String mensagemDeFalha(Throwable causa) {
        if (causa instanceof RegraDeNegocioException) {
            return causa.getMessage();
        }
        if (causa instanceof RemoteException) {
            return "Não foi possível falar com o servidor. Confira se o computador do servidor está ligado, "
                    + "na mesma rede e com o banco conectado.";
        }
        return "Erro inesperado: " + causa.getMessage();
    }
}

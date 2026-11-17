package org.example.pedido;

import org.example.principal.Tela;
import org.example.visual.Alerta;
import org.example.visual.Blocos;
import org.example.visual.Campos;
import org.example.visual.Chips;
import org.example.visual.Formatos;
import org.example.visual.Icone;
import org.example.visual.SeloStatus;
import org.example.visual.Tabela;
import org.example.visual.Tema;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tela de Pedidos (M05, Dupla 1): a lista de encomendas, com busca e filtro por status.
 *
 * <p>Esta tela também abre o {@link TelaNovoPedido novo pedido} (botão do cabeçalho)
 * e o {@link TelaDetalhePedido detalhe} (clique numa linha). As três ficam empilhadas num
 * {@link CardLayout}, e "Voltar para pedidos" volta para a lista.</p>
 *
 * <p><b>Dados de exemplo:</b> a lista vem de {@link #pedidosDeExemplo()}. Quando o
 * {@code PedidoService} estiver pronto, troque por uma chamada a ele dentro de um SwingWorker.</p>
 */
public class TelaPedidos extends JPanel implements Tela {

    /** Um pedido na lista. Quando existir o {@code PedidoDTO}, ele substitui este record. */
    record PedidoResumo(int numero, String cliente, String telefone, String entrega, String comoEntrega,
                        String itens, BigDecimal total, BigDecimal pago, StatusExibicao status, boolean semSinal) {
        BigDecimal saldo() {
            return total.subtract(pago);
        }
    }

    private final CardLayout pilha = new CardLayout();
    private final Tabela tabela = new Tabela("Pedido", "Cliente", "Entrega", "Itens", "Total", "Saldo", "Status");
    private final List<PedidoResumo> todos = pedidosDeExemplo();
    private final List<PedidoResumo> mostrados = new ArrayList<>();
    private final JTextField busca = Campos.busca("Buscar por cliente ou número", 300);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private String filtroStatus = "Todos";
    private final TelaNovoPedido novoPedido = new TelaNovoPedido(this::voltarParaLista);
    private String parte = "lista";          // "lista", "novo" ou "detalhe"
    private int numeroAberto;
    private Runnable atualizarCabecalho = () -> { };

    /** Monta a tela de pedidos. */
    public TelaPedidos() {
        setLayout(pilha);
        setOpaque(false);
        add(criarLista(), "lista");
        add(novoPedido, "novo");
        filtrar();
    }

    // ------------------------------------------------------------------

    private JComponent criarLista() {
        long semSinal = todos.stream().filter(PedidoResumo::semSinal).count();
        Alerta alerta = new Alerta(Alerta.Tipo.ATENCAO, semSinal == 1
                ? "1 pedido desta semana está sem sinal e não pode ir para a cozinha."
                : semSinal + " pedidos desta semana estão sem sinal e não podem ir para a cozinha.",
                null, "Ver pedidos sem sinal");

        Chips chips = new Chips(texto -> {
            filtroStatus = texto;
            filtrar();
        });
        chips.adicionar("Todos", todos.size(), null);
        for (StatusExibicao s : StatusExibicao.values()) {
            long n = todos.stream().filter(p -> p.status() == s).count();
            chips.adicionar(s.getTexto(), (int) n, s.getTom());
        }

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.colunaDireita(4, 5);
        tabela.largura(0, 90, false).largura(1, 200, false).largura(2, 190, false)
                .largura(3, 180, false).largura(4, 125, false).largura(5, 125, false).largura(6, 215, false);
        tabela.aoClicarNaLinha(linha -> abrirDetalhe(mostrados.get(linha)));

        JPanel barra = Blocos.coluna(Tema.SP_3, busca, chips);
        JPanel pagina = new JPanel(new BorderLayout(0, Tema.SP_5));
        pagina.setOpaque(false);
        pagina.add(alerta, BorderLayout.NORTH);
        pagina.add(tabela.emCartao(barra, rodape), BorderLayout.CENTER);
        return pagina;
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        mostrados.clear();
        tabela.limpar();
        for (PedidoResumo p : todos) {
            boolean passaStatus = filtroStatus.equals("Todos") || p.status().getTexto().equals(filtroStatus);
            boolean passaBusca = termo.isEmpty() || p.cliente().toLowerCase(Locale.ROOT).contains(termo)
                    || String.valueOf(p.numero()).contains(termo);
            if (passaStatus && passaBusca) {
                mostrados.add(p);
            }
        }
        for (int i = 0; i < mostrados.size(); i++) {
            PedidoResumo p = mostrados.get(i);
            boolean deve = p.saldo().signum() > 0;
            Tabela.Selo status = p.semSinal()
                    ? new Tabela.Selo("Bloqueado · sem sinal", SeloStatus.Tom.VERMELHO, Icone.LOCK)
                    : new Tabela.Selo(p.status().getTexto(), p.status().getTom());
            tabela.linha(
                    new Tabela.Texto("#" + p.numero(), Tema.TEXTO_1, Tema.Peso.SEMINEGRITO),
                    new Tabela.Duas(p.cliente(), p.telefone()),
                    new Tabela.Duas(p.entrega(), p.comoEntrega()),
                    p.itens(),
                    Tabela.Texto.valor(Formatos.moeda(p.total())),
                    p.status() == StatusExibicao.CANCELADO ? Tabela.Texto.suave("—")
                            : deve ? new Tabela.Texto(Formatos.moeda(p.saldo()), Tema.ACAO_PERIGO, Tema.Peso.SEMINEGRITO)
                            : Tabela.Texto.suave("Pago"),
                    status);
            if (p.semSinal()) {
                tabela.destacarLinha(i, new Color(0xFFF7F7));
            }
        }
        rodape.setText(mostrados.size() + " de " + todos.size() + " pedidos  ·  clique num pedido para ver o detalhe");
        tabela.revalidate();
        tabela.repaint();
    }

    private void abrirDetalhe(PedidoResumo pedido) {
        add(new TelaDetalhePedido(pedido, this::voltarParaLista), "detalhe");
        numeroAberto = pedido.numero();
        mostrarParte("detalhe");
    }

    private void voltarParaLista() {
        mostrarParte("lista");
    }

    /** Troca a parte visível e pede para a janela principal redesenhar o cabeçalho. */
    private void mostrarParte(String nova) {
        parte = nova;
        pilha.show(this, nova);
        atualizarCabecalho.run();
    }

    /** Botão "Novo pedido" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        mostrarParte("novo");
    }

    // ------------------------------------------------------------------
    // Cabeçalho: muda conforme a parte aberta (lista, novo pedido, detalhe)
    // ------------------------------------------------------------------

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
            case "detalhe" -> "Andamento, itens, pagamentos e lucro deste pedido";
            default -> null;
        };
    }

    @Override
    public javax.swing.JComponent direitaDoCabecalho() {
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

    // ------------------------------------------------------------------
    // Dados de exemplo (seção 9 do contexto do design)
    // ------------------------------------------------------------------

    private static List<PedidoResumo> pedidosDeExemplo() {
        return List.of(
                new PedidoResumo(1052, "Mariana Souza", "(11) 98421-3307", "sáb 17/10 · 14:20", "Entrega · Jardim Primavera",
                        "Bolo de festa 2 kg + 1 item", new BigDecimal("480.00"), new BigDecimal("240.00"), StatusExibicao.AGUARDANDO_PAGAMENTO, false),
                new PedidoResumo(1043, "Patrícia Oliveira", "(11) 98877-6655", "dom 18/10 · 10:00", "Entrega · Centro",
                        "Bolo de casamento 3 andares", new BigDecimal("1800.00"), BigDecimal.ZERO, StatusExibicao.AGUARDANDO_PAGAMENTO, true),
                new PedidoResumo(1053, "Fernanda Rocha", "(11) 99145-7780", "sex 16/10 · 16:00", "Retirada no balcão",
                        "Naked cake 1,5 kg", new BigDecimal("238.00"), BigDecimal.ZERO, StatusExibicao.AGUARDANDO_PAGAMENTO, false),
                new PedidoResumo(1050, "João Pedro Alves", "(11) 96655-4433", "hoje · 13:30", "Entrega · Jardim Primavera",
                        "Torta de limão", new BigDecimal("107.00"), new BigDecimal("107.00"), StatusExibicao.EM_PRODUCAO, false),
                new PedidoResumo(1051, "Beatriz Santos", "(11) 95544-3322", "hoje · 14:00", "Retirada no balcão",
                        "6× Bolo de pote", new BigDecimal("84.00"), new BigDecimal("84.00"), StatusExibicao.EM_PRODUCAO, false),
                new PedidoResumo(1042, "Carlos Henrique Lima", "(11) 97330-1122", "hoje · 16:30", "Retirada no balcão",
                        "2× Brigadeiro gourmet · cento", new BigDecimal("380.00"), new BigDecimal("190.00"), StatusExibicao.EM_PRODUCAO, false),
                new PedidoResumo(1045, "Lívia Castro", "(11) 99210-4410", "hoje · 14:30", "Entrega · Jardim Primavera",
                        "Torta de limão", new BigDecimal("107.00"), new BigDecimal("107.00"), StatusExibicao.PRONTO, false),
                new PedidoResumo(1041, "Mariana Souza", "(11) 98421-3307", "hoje · 17:00", "Retirada no balcão",
                        "Bolo de festa 2 kg", new BigDecimal("260.00"), new BigDecimal("260.00"), StatusExibicao.PRONTO, false),
                new PedidoResumo(1044, "Rodrigo Mendes", "(11) 94433-2211", "hoje · 11:00", "Entrega · Vila Nova",
                        "Bolo de festa 2 kg", new BigDecimal("272.00"), new BigDecimal("179.50"), StatusExibicao.EM_ROTA, false),
                new PedidoResumo(1040, "Café da Praça ME", "(11) 3214-5566", "ontem · 09:00", "Entrega · Centro",
                        "20× Bolo de pote", new BigDecimal("292.00"), new BigDecimal("292.00"), StatusExibicao.CONCLUIDO, false),
                new PedidoResumo(1038, "Beatriz Santos", "(11) 95544-3322", "sex 09/10 · 15:00", "Retirada no balcão",
                        "Torta de limão", new BigDecimal("95.00"), new BigDecimal("95.00"), StatusExibicao.CONCLUIDO, false),
                new PedidoResumo(1039, "Fernanda Rocha", "(11) 99145-7780", "sex 09/10 · 18:00", "Entrega · Centro",
                        "Bolo de pote · 10 un", new BigDecimal("152.00"), BigDecimal.ZERO, StatusExibicao.CANCELADO, false)
        );
    }
}

package org.example.pedido;

import org.example.visual.Alerta;
import org.example.visual.Blocos;
import org.example.visual.Botao;
import org.example.visual.Cartao;
import org.example.visual.Formatos;
import org.example.visual.Icone;
import org.example.visual.SeloStatus;
import org.example.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Detalhe do pedido (prancheta 2 do design): linha do tempo do status, itens com
 * personalização e restrições, cliente, pagamentos com saldo devedor e lucro real do pedido.
 *
 * <p>Os botões funcionam com os dados de exemplo: aprovar e avançar o status, registrar
 * pagamento (o saldo cai) e cancelar com motivo. As regras aparecem na tela:</p>
 * <ul>
 *   <li>RN02: grande encomenda sem 50% de sinal fica bloqueada e não vai para a cozinha;</li>
 *   <li>RN04: só conclui com saldo zero;</li>
 *   <li>RN07: remover ingrediente não muda o preço; restrição alimentar em destaque vermelho.</li>
 * </ul>
 *
 * <p>Quando a Dupla 1 terminar o {@code PedidoService}, os dados de exemplo saem e cada
 * botão chama o service (dentro de um SwingWorker). As regras ficam no Host, não aqui.</p>
 */
public class TelaDetalhePedido extends JPanel {

    // --- dados de exemplo do pedido #1052 (Mariana Souza · Festa) ---------------------------

    private record Adicional(String texto, BigDecimal preco) { }

    private record Item(int qtd, String nome, String detalhe, BigDecimal preco,
                        List<Adicional> adicionais, List<String> removidos, String restricao) { }

    private record Pagamento(String forma, String quando, BigDecimal valor) { }

    private static final BigDecimal PERCENTUAL_SINAL = new BigDecimal("50");    // virá do ParametroService (M12)
    private static final BigDecimal LIMITE_GRANDE_ENCOMENDA = new BigDecimal("500.00"); // também do M12

    private final int numero;
    private final String cliente;
    private final String telefone;
    private final boolean entrega;
    private final BigDecimal taxaEntrega;
    private final Runnable voltar;
    private final List<Item> itens = new ArrayList<>();
    private final List<Pagamento> pagamentos = new ArrayList<>();
    private final boolean grandeEncomenda;
    private final boolean exemploCompleto;
    private StatusExibicao status;
    private String motivoCancelamento;

    /**
     * Cria o detalhe a partir do pedido escolhido na lista.
     *
     * <p>O #1052 tem o exemplo completo do design (adicional, ingrediente removido,
     * restrição alimentar). Os outros mostram os dados que a lista tem.</p>
     *
     * @param pedido o pedido escolhido na lista
     * @param voltar o que fazer em "Voltar para pedidos"
     */
    TelaDetalhePedido(TelaPedidos.PedidoResumo pedido, Runnable voltar) {
        super(new BorderLayout());
        this.numero = pedido.numero();
        this.cliente = pedido.cliente();
        this.telefone = pedido.telefone();
        this.entrega = pedido.comoEntrega().startsWith("Entrega");
        this.taxaEntrega = entrega ? new BigDecimal("12.00") : BigDecimal.ZERO;
        this.voltar = voltar;
        this.status = pedido.status();
        this.grandeEncomenda = pedido.total().compareTo(LIMITE_GRANDE_ENCOMENDA) > 0 || numero == 1052;
        this.exemploCompleto = numero == 1052;
        setOpaque(false);

        if (exemploCompleto) {
            preencherExemploCompleto();
        } else {
            itens.add(new Item(1, pedido.itens(), pedido.comoEntrega(), pedido.total().subtract(taxaEntrega),
                    List.of(), List.of(), null));
            if (pedido.pago().signum() > 0) {
                pagamentos.add(new Pagamento("Pix", "registrado no pedido", pedido.pago()));
            }
        }
        montar();
    }

    private void preencherExemploCompleto() {
        itens.add(new Item(1, "Bolo de festa 2 kg", "Massa de chocolate · recheio de brigadeiro", new BigDecimal("260.00"),
                List.of(new Adicional("Morango", new BigDecimal("18.00"))), List.of("Sem coco"),
                "Vai em destaque na comanda. A ficha técnica deste bolo já desconta o coco ralado da baixa de estoque."));
        itens.add(new Item(1, "Brigadeiro gourmet · cento", "Forminha nº 4", new BigDecimal("190.00"),
                List.of(), List.of(), null));
        pagamentos.add(new Pagamento("Pix · sinal", "12/10/2026 09:14", new BigDecimal("240.00")));
    }

    // ------------------------------------------------------------------
    // Contas (no sistema final, quem calcula é o Host)
    // ------------------------------------------------------------------

    private BigDecimal subtotal() {
        BigDecimal s = BigDecimal.ZERO;
        for (Item i : itens) {
            s = s.add(i.preco().multiply(BigDecimal.valueOf(i.qtd())));
            for (Adicional a : i.adicionais()) {
                s = s.add(a.preco());
            }
        }
        return s;
    }

    private BigDecimal total() {
        return subtotal().add(taxaEntrega);
    }

    private BigDecimal pago() {
        return pagamentos.stream().map(Pagamento::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal saldo() {
        return total().subtract(pago());
    }

    private BigDecimal sinalMinimo() {
        return total().multiply(PERCENTUAL_SINAL).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private boolean bloqueadoSemSinal() {
        return grandeEncomenda && status == StatusExibicao.AGUARDANDO_PAGAMENTO && pago().compareTo(sinalMinimo()) < 0;
    }

    // ------------------------------------------------------------------
    // Montagem (refeita a cada mudança de status ou pagamento)
    // ------------------------------------------------------------------

    private void montar() {
        removeAll();
        JPanel pagina = new JPanel(new BorderLayout(Tema.SP_6, Tema.SP_5));
        pagina.setOpaque(false);

        JPanel topo = Blocos.coluna(Tema.SP_4, Blocos.link("Voltar para pedidos", Icone.ARROW_LEFT, voltar), criarTitulo());
        if (bloqueadoSemSinal()) {
            topo = Blocos.coluna(Tema.SP_4, topo, new Alerta(Alerta.Tipo.PERIGO,
                    "Bloqueado: falta " + Formatos.moeda(sinalMinimo().subtract(pago())) + " de sinal para ir para a cozinha",
                    "Grande encomenda exige " + PERCENTUAL_SINAL + "% de sinal (RN02). Registre o pagamento para liberar.", null));
        }
        if (status == StatusExibicao.CANCELADO) {
            topo = Blocos.coluna(Tema.SP_4, topo, new Alerta(Alerta.Tipo.PERIGO, "Pedido cancelado",
                    "Motivo: " + motivoCancelamento, null));
        }

        JPanel colunas = new JPanel(new BorderLayout(Tema.SP_5, 0));
        colunas.setOpaque(false);
        colunas.add(criarItens(), BorderLayout.CENTER);
        JPanel direita = Blocos.coluna(Tema.SP_5, criarCliente(), criarPagamentos(), criarLucro());
        direita.setPreferredSize(new Dimension(420, direita.getPreferredSize().height));
        colunas.add(direita, BorderLayout.EAST);

        JPanel corpo = Blocos.coluna(Tema.SP_5, topo, criarAndamento(), colunas);
        add(Blocos.rolavel(corpo), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private JComponent criarTitulo() {
        // O número do pedido já aparece no título do cabeçalho; aqui fica o status
        SeloStatus selo = bloqueadoSemSinal()
                ? new SeloStatus("Bloqueado · sem sinal", SeloStatus.Tom.VERMELHO, Icone.LOCK)
                : new SeloStatus(status.getTexto(), status.getTom());

        SeloStatus tipo = grandeEncomenda
                ? new SeloStatus(exemploCompleto ? "Festa · grande encomenda" : "Grande encomenda", SeloStatus.Tom.CINZA, Icone.PARTY_POPPER)
                : new SeloStatus("Pedido comum", SeloStatus.Tom.CINZA, Icone.SHOPPING_BAG);
        JLabel criado = Blocos.texto(exemploCompleto ? "Criado em 12/10/2026 às 08:52 pelo WhatsApp · registrado por Leonor"
                        : "Pedido de exemplo · os detalhes completos virão do PedidoService",
                Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2);
        JPanel linha1 = Blocos.linha(Tema.SP_3, selo, tipo);
        JPanel esquerda = Blocos.coluna(Tema.SP_3, linha1, criado);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tema.SP_3, 0));
        botoes.setOpaque(false);
        if (status != StatusExibicao.CONCLUIDO && status != StatusExibicao.CANCELADO) {
            Botao cancelar = new Botao("Cancelar pedido", Icone.BAN, Botao.Estilo.SECUNDARIO_PERIGO);
            cancelar.addActionListener(e -> cancelar());
            botoes.add(cancelar);
        }
        Botao imprimir = new Botao("Imprimir comanda", Icone.PRINTER, Botao.Estilo.SECUNDARIO);
        imprimir.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "A comanda sai em tela ou PDF no MVP (impressão térmica fica como melhoria).",
                "Imprimir comanda", JOptionPane.INFORMATION_MESSAGE));
        botoes.add(imprimir);
        String textoAvancar = switch (status) {
            case AGUARDANDO_PAGAMENTO -> "Aprovar e enviar para produção";
            case EM_PRODUCAO -> "Marcar como pronto";
            case PRONTO -> "Saiu para entrega";
            case EM_ROTA -> "Concluir pedido";
            default -> null;
        };
        if (textoAvancar != null) {
            Botao avancar = new Botao(textoAvancar, Icone.CHEF_HAT, Botao.Estilo.PRIMARIO);
            avancar.setEnabled(!bloqueadoSemSinal());
            avancar.addActionListener(e -> avancar());
            botoes.add(avancar);
        }

        JPanel alinhar = new JPanel(new BorderLayout());
        alinhar.setOpaque(false);
        alinhar.add(botoes, BorderLayout.SOUTH);
        return Blocos.esquerdaDireita(esquerda, alinhar);
    }

    private JComponent criarAndamento() {
        Cartao c = new Cartao(new BorderLayout(0, Tema.SP_4));
        c.add(Blocos.tituloCartao("Andamento"), BorderLayout.NORTH);
        c.add(new LinhaDoTempo(status), BorderLayout.CENTER);
        return c;
    }

    private JComponent criarItens() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        int quantidade = itens.stream().mapToInt(Item::qtd).sum();
        c.add(Blocos.esquerdaDireita(Blocos.tituloCartao("Itens"),
                Blocos.texto(quantidade + " itens", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)));

        for (Item item : itens) {
            c.add(Box.createVerticalStrut(Tema.SP_4));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_4));
            JLabel nome = Blocos.texto(item.qtd() + "×  " + item.nome(), Tema.Peso.SEMINEGRITO, Tema.FS_H3, Tema.TEXTO_1);
            c.add(Blocos.esquerdaDireita(nome, Blocos.texto(Formatos.moeda(item.preco()), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1)));
            c.add(recuo(Blocos.texto(item.detalhe(), Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)));
            for (Adicional a : item.adicionais()) {
                c.add(Box.createVerticalStrut(Tema.SP_2));
                JPanel l = Blocos.linha(Tema.SP_3, new SeloStatus(a.texto(), SeloStatus.Tom.VERDE, Icone.PLUS),
                        Blocos.texto("Adicional", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
                c.add(recuo(Blocos.esquerdaDireita(l, Blocos.texto(Formatos.moeda(a.preco()), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1))));
            }
            for (String r : item.removidos()) {
                c.add(Box.createVerticalStrut(Tema.SP_2));
                JPanel l = Blocos.linha(Tema.SP_3, new SeloStatus(r, SeloStatus.Tom.CINZA, Icone.MINUS),
                        Blocos.texto("Ingrediente removido · não muda o preço (RN07)", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
                c.add(recuo(Blocos.esquerdaDireita(l, Blocos.texto("—", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3))));
            }
            if (item.restricao() != null) {
                c.add(Box.createVerticalStrut(Tema.SP_3));
                Alerta restricao = new Alerta(Alerta.Tipo.PERIGO, "Restrição alimentar: "
                        + item.removidos().get(0).toLowerCase(), item.restricao(), null);
                c.add(recuo(restricao));
            }
        }
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.divisoria());
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linhaValor("Subtotal", Formatos.moeda(subtotal()), false));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linhaValor("Taxa de entrega", Formatos.moeda(taxaEntrega), false));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linhaValor("Total", Formatos.moeda(total()), true));
        alinharEsquerda(c);
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(c, BorderLayout.NORTH);
        return topo;
    }

    private JComponent criarCliente() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Blocos.esquerdaDireita(Blocos.tituloCartao("Cliente"), exemploCompleto
                ? new SeloStatus("Recorrente · 7 pedidos", SeloStatus.Tom.VERDE, Icone.REPEAT) : null));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.texto(cliente, Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        JLabel fone = Blocos.texto(telefone, Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_1);
        fone.setIcon(Icone.PHONE.icone(16, Tema.TEXTO_2));
        fone.setIconTextGap(Tema.SP_2);
        c.add(Blocos.linha(Tema.SP_3, fone, Blocos.link("Abrir WhatsApp", null, () -> { })));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        String textoEndereco = !entrega ? "Retirada no balcão"
                : exemploCompleto ? "<html>Rua das Acácias, 214, ap. 32<br>Jardim Primavera</html>" : "Endereço do cadastro do cliente";
        JLabel endereco = Blocos.texto(textoEndereco,
                Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_1);
        endereco.setIcon(Icone.MAP_PIN.icone(16, Tema.TEXTO_2));
        endereco.setIconTextGap(Tema.SP_2);
        c.add(endereco);
        c.add(Box.createVerticalStrut(Tema.SP_3));
        JLabel historico = Blocos.link("Ver histórico de pedidos", null, () -> { });
        c.add(historico);
        alinharEsquerda(c);
        return c;
    }

    private JComponent criarPagamentos() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Blocos.tituloCartao("Pagamentos"));
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linhaValor("Total do pedido", Formatos.moeda(total()), false));
        for (Pagamento p : pagamentos) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_3));
            JLabel forma = Blocos.texto("<html>" + p.forma() + "<br><span style='font-size:9px;color:#64748B'>"
                    + p.quando() + "</span></html>", Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1);
            forma.setIcon(Icone.QR_CODE.icone(18, new Color(0x166534)));
            forma.setIconTextGap(Tema.SP_3);
            c.add(Blocos.esquerdaDireita(forma, Blocos.texto(Formatos.moeda(p.valor()), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1)));
        }
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.divisoria());
        c.add(Box.createVerticalStrut(Tema.SP_3));
        JLabel saldo = Blocos.texto(Formatos.moeda(saldo()), Tema.Peso.SEMINEGRITO, 24f,
                saldo().signum() > 0 ? Tema.TEXTO_1 : new Color(0x166534));
        c.add(Blocos.esquerdaDireita(Blocos.texto("Saldo devedor", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1), saldo));
        c.add(Box.createVerticalStrut(Tema.SP_3));

        boolean sinalOk = pago().compareTo(sinalMinimo()) >= 0;
        String textoSinal = "Sinal mínimo (" + PERCENTUAL_SINAL + "%): " + Formatos.moeda(sinalMinimo())
                + (sinalOk ? " · pago" : " · falta " + Formatos.moeda(sinalMinimo().subtract(pago())));
        c.add(new SeloStatus(textoSinal, sinalOk ? SeloStatus.Tom.VERDE : SeloStatus.Tom.VERMELHO,
                sinalOk ? Icone.CIRCLE_CHECK : Icone.LOCK));

        if (saldo().signum() > 0 && status != StatusExibicao.CANCELADO) {
            c.add(Box.createVerticalStrut(Tema.SP_4));
            Botao registrar = new Botao("Registrar pagamento", Icone.BANKNOTE, Botao.Estilo.SECUNDARIO);
            registrar.addActionListener(e -> registrarPagamento());
            c.add(registrar);
        }
        alinharEsquerda(c);
        return c;
    }

    private JComponent criarLucro() {
        // D3: lucro real = receita − taxa da forma de pagamento − insumos/embalagem (ficha) − entrega − imposto estimado
        BigDecimal receita = total();
        BigDecimal taxaPix = receita.multiply(new BigDecimal("0.0099")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal insumos = exemploCompleto ? new BigDecimal("151.20")   // custo pela ficha técnica (Dupla 2)
                : subtotal().multiply(new BigDecimal("0.315")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal imposto = receita.multiply(new BigDecimal("0.06")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal lucro = receita.subtract(taxaPix).subtract(insumos).subtract(taxaEntrega).subtract(imposto);
        BigDecimal margem = lucro.multiply(new BigDecimal("100")).divide(receita, 1, RoundingMode.HALF_UP);

        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Blocos.esquerdaDireita(Blocos.tituloCartao("Lucro do pedido"),
                new SeloStatus(Formatos.percentual(margem) + " de margem", SeloStatus.Tom.VERDE, Icone.TRENDING_UP)));
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linhaValor("Receita", Formatos.moeda(receita), false));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linhaValor("Taxa do Pix (0,99%)", "− " + Formatos.moeda(taxaPix), false));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linhaValor("Insumos e embalagem (ficha)", "− " + Formatos.moeda(insumos), false));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        if (entrega) {
            c.add(Blocos.linhaValor("Entrega (Rafael)", "− " + Formatos.moeda(taxaEntrega), false));
        }
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linhaValor("Imposto estimado (6% Simples)", "− " + Formatos.moeda(imposto), false));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.divisoria());
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.linhaValor("Lucro", Formatos.moeda(lucro), true));
        alinharEsquerda(c);
        return c;
    }

    // ------------------------------------------------------------------
    // Ações
    // ------------------------------------------------------------------

    private void avancar() {
        if (status == StatusExibicao.EM_ROTA && saldo().signum() > 0) {
            JOptionPane.showMessageDialog(this,
                    "Ainda falta receber " + Formatos.moeda(saldo()) + ".\nRegistre o pagamento antes de concluir (RN04).",
                    "Não dá para concluir", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (status == StatusExibicao.AGUARDANDO_PAGAMENTO) {
            JOptionPane.showMessageDialog(this,
                    "Pedido enviado para a cozinha. A baixa de estoque pela ficha técnica acontece agora (RN03).",
                    "Enviado para produção", JOptionPane.INFORMATION_MESSAGE);
        }
        status = switch (status) {
            case AGUARDANDO_PAGAMENTO -> StatusExibicao.EM_PRODUCAO;
            case EM_PRODUCAO -> StatusExibicao.PRONTO;
            case PRONTO -> StatusExibicao.EM_ROTA;
            case EM_ROTA -> StatusExibicao.CONCLUIDO;
            default -> status;
        };
        montar();
    }

    private void registrarPagamento() {
        String digitado = JOptionPane.showInputDialog(this, "Valor recebido (saldo: " + Formatos.moeda(saldo()) + "):",
                saldo().toPlainString().replace('.', ','));
        if (digitado == null) {
            return;
        }
        try {
            BigDecimal valor = new BigDecimal(digitado.trim().replace(".", "").replace(',', '.'));
            if (valor.signum() <= 0 || valor.compareTo(saldo()) > 0) {
                JOptionPane.showMessageDialog(this, "Digite um valor maior que zero e até o saldo devedor.",
                        "Valor inválido", JOptionPane.WARNING_MESSAGE);
                return;
            }
            pagamentos.add(new Pagamento("Pix", "agora", valor));
            montar();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Digite só o número, ex.: 240,00.", "Valor inválido", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cancelar() {
        String motivo = JOptionPane.showInputDialog(this,
                "Por que o pedido está sendo cancelado? (obrigatório)", "Cancelar pedido #" + numero, JOptionPane.WARNING_MESSAGE);
        if (motivo == null || motivo.isBlank()) {
            return;
        }
        if (status == StatusExibicao.EM_PRODUCAO || status == StatusExibicao.PRONTO) {
            motivo += " · perda registrada (RN08)";
        }
        motivoCancelamento = motivo.trim();
        status = StatusExibicao.CANCELADO;
        montar();
    }

    // ------------------------------------------------------------------

    private static JComponent recuo(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(4, 26, 0, 0));
        p.add(c, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    private static void alinharEsquerda(JPanel painel) {
        for (java.awt.Component comp : painel.getComponents()) {
            if (comp instanceof JComponent j) {
                j.setAlignmentX(LEFT_ALIGNMENT);
                if (j instanceof JPanel) {
                    j.setMaximumSize(new Dimension(Integer.MAX_VALUE, j.getPreferredSize().height));
                }
            }
        }
    }

    // ------------------------------------------------------------------

    /** A linha do tempo com os 5 passos do pedido. */
    private static final class LinhaDoTempo extends JComponent {

        private static final String[] PASSOS = {"Aguardando pagamento/aprovação", "Em produção", "Pronto", "Em rota", "Concluído"};
        private final int atual;
        private final boolean cancelado;

        LinhaDoTempo(StatusExibicao status) {
            this.cancelado = status == StatusExibicao.CANCELADO;
            this.atual = switch (status) {
                case AGUARDANDO_PAGAMENTO, CANCELADO -> 0;
                case EM_PRODUCAO -> 1;
                case PRONTO -> 2;
                case EM_ROTA -> 3;
                case CONCLUIDO -> 4;
            };
            setPreferredSize(new Dimension(800, 92));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int n = PASSOS.length;
            int largura = getWidth() / n;
            int r = 18;
            for (int i = 0; i < n; i++) {
                int cx = i * largura + r + 2;
                int cy = r + 2;
                if (i < n - 1) { // linha até o próximo passo
                    g2.setColor(i < atual ? new Color(0x16A34A) : Tema.BORDA_FORTE);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawLine(cx + r + 6, cy, cx + largura - r - 6, cy);
                }
                boolean feito = i < atual || (i == atual && atual == n - 1);
                boolean agora = i == atual && !feito;
                Color fundo, borda, icone;
                if (cancelado && agora) {
                    fundo = new Color(0xFEE2E2); borda = new Color(0xDC2626); icone = new Color(0x991B1B);
                } else if (feito) {
                    fundo = new Color(0xDCFCE7); borda = new Color(0x16A34A); icone = new Color(0x166534);
                } else if (agora) {
                    fundo = new Color(0xFEF3C7); borda = new Color(0xD97706); icone = new Color(0x8A3B0A);
                } else {
                    fundo = Tema.SUPERFICIE_SUAVE; borda = Tema.BORDA_FORTE; icone = Tema.TEXTO_3;
                }
                g2.setColor(fundo);
                g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
                g2.setColor(borda);
                g2.setStroke(new BasicStroke(agora ? 2.5f : 1.5f));
                g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                Icone simbolo = feito ? Icone.CHECK : switch (i) {
                    case 0 -> cancelado ? Icone.BAN : Icone.CLOCK;
                    case 1 -> Icone.CHEF_HAT;
                    case 2 -> Icone.PACKAGE;
                    case 3 -> Icone.BIKE;
                    default -> Icone.CIRCLE_CHECK;
                };
                simbolo.icone(16, icone).paintIcon(this, g2, cx - 8, cy - 8);

                g2.setFont(Tema.fonte(agora || feito ? Tema.Peso.SEMINEGRITO : Tema.Peso.REGULAR, Tema.FS_CORPO));
                g2.setColor(agora ? (cancelado ? new Color(0x991B1B) : new Color(0x8A3B0A)) : feito ? Tema.TEXTO_1 : Tema.TEXTO_3);
                FontMetrics fm = g2.getFontMetrics();
                String texto = cancelado && agora ? "Cancelado" : PASSOS[i];
                g2.drawString(cortar(texto, fm, largura - 12), cx - r, cy + r + 24);
                g2.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_LEGENDA));
                g2.setColor(Tema.TEXTO_3);
                g2.drawString(i == 0 ? "12/10/2026 08:52" : (i <= atual ? "agora" : "—"), cx - r, cy + r + 44);
            }
            g2.dispose();
        }

        private static String cortar(String s, FontMetrics fm, int max) {
            if (fm.stringWidth(s) <= max) {
                return s;
            }
            while (s.length() > 3 && fm.stringWidth(s + "…") > max) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "…";
        }
    }
}

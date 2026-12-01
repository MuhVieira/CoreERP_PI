package coreerp.pedido;

import coreerp.cozinha.DialogoSaidaParaEntrega;
import coreerp.entrega.SaidaParaEntregaDTO;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.NovoPagamentoDTO;
import coreerp.pagamento.PagamentoDTO;
import coreerp.pagamento.PagamentoRemoto;
import coreerp.pagamento.TipoPagamento;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.usuario.Papel;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Cartao;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tema;
import coreerp.pedido.PersonalizacaoDTO;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Detalhe do pedido (prancheta 2 do design): linha do tempo do status, itens com as observações,
 * cliente, pagamentos com saldo devedor e o que a loja recebe depois das taxas.
 *
 * <p>O pedido e o histórico de pagamentos vêm do servidor ({@link PedidoRemoto} e
 * {@link PagamentoRemoto}). Cada botão chama o servidor dentro de um {@link SwingWorker}, e depois
 * a tela busca o pedido de novo. As regras são conferidas no servidor; quando uma delas impede a
 * ação, a mensagem dele aparece para o operador:</p>
 * <ul>
 *   <li>RN02: a grande encomenda sem o sinal mínimo fica bloqueada e não vai para a cozinha;</li>
 *   <li>RN04: só conclui com saldo zero, ou com a exceção do Administrativo, com justificativa;</li>
 *   <li>RN08: cancelar um pedido que já entrou em produção registra a perda dos insumos;</li>
 *   <li>RN10: falta de estoque aparece num alerta antes de liberar para a cozinha.</li>
 * </ul>
 */
public class TelaDetalhePedido extends JPanel {

    private static final int TAMANHO_DA_JUSTIFICATIVA = 150;

    private final PedidoRemoto pedidos;
    private final PagamentoRemoto pagamentosRemoto;
    private final Runnable voltar;
    private PedidoDTO pedido;
    private List<PagamentoDTO> pagamentos = List.of();
    private boolean pagamentosCarregados;
    private boolean ocupado;
    private String falha;

    /**
     * Cria o detalhe a partir do pedido escolhido na lista e busca no servidor a versão atual e os
     * pagamentos.
     *
     * @param pedido o pedido escolhido na lista
     * @param voltar o que fazer em "Voltar para pedidos"
     */
    TelaDetalhePedido(PedidoDTO pedido, Runnable voltar) {
        super(new BorderLayout());
        this.pedidos = ConexaoHost.pedidos();
        this.pagamentosRemoto = ConexaoHost.pagamentos();
        this.pedido = pedido;
        this.voltar = voltar;
        setOpaque(false);
        montar();
        recarregar();
    }

    private record Carga(PedidoDTO pedido, List<PagamentoDTO> pagamentos) { }

    void recarregar() {
        int id = pedido.id();
        new SwingWorker<Carga, Void>() {
            @Override
            protected Carga doInBackground() throws Exception {
                return new Carga(pedidos.buscar(id), pagamentosRemoto.listarDoPedido(id));
            }

            @Override
            protected void done() {
                try {
                    Carga carga = get();
                    pedido = carga.pedido();
                    pagamentos = carga.pagamentos();
                    pagamentosCarregados = true;
                    falha = null;
                } catch (ExecutionException e) {
                    falha = TelaPedidos.mensagemDeFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                ocupado = false;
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
        montar();
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return chamada.executar();
            }

            @Override
            protected void done() {
                try {
                    depois.accept(get());
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(TelaDetalhePedido.this, TelaPedidos.mensagemDeFalha(e.getCause()),
                            titulo, JOptionPane.WARNING_MESSAGE);
                    recarregar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void montar() {
        removeAll();
        JPanel topo = Blocos.coluna(Tema.SP_4, Blocos.link("Voltar para pedidos", Icone.ARROW_LEFT, voltar), criarTitulo());
        if (falha != null) {
            Alerta semServidor = new Alerta(Alerta.Tipo.PERIGO,
                    "Não foi possível atualizar o pedido pelo servidor", falha, "Tentar de novo");
            semServidor.getBotao().setEnabled(!ocupado);
            semServidor.getBotao().addActionListener(e -> {
                ocupado = true;
                montar();
                recarregar();
            });
            topo = Blocos.coluna(Tema.SP_4, topo, semServidor);
        }
        if (TelaPedidos.faltaSinal(pedido)) {
            Alerta semSinal = new Alerta(Alerta.Tipo.PERIGO,
                    "Bloqueado: falta " + Formatos.moeda(pedido.sinalMinimo().subtract(pedido.totalPago()))
                            + " de sinal para ir para a cozinha",
                    "A grande encomenda exige " + Formatos.moeda(pedido.sinalMinimo())
                            + " de sinal (RN02). Registre o pagamento para liberar.", "Registrar pagamento");
            semSinal.getBotao().setIcon(Icone.BANKNOTE.icone(16));
            semSinal.getBotao().setEnabled(!ocupado && pagamentosCarregados);
            semSinal.getBotao().addActionListener(e -> registrarPagamento());
            topo = Blocos.coluna(Tema.SP_4, topo, semSinal);
        }
        if (pedido.status() == StatusPedido.CANCELADO) {
            topo = Blocos.coluna(Tema.SP_4, topo, new Alerta(Alerta.Tipo.PERIGO, "Pedido cancelado",
                    "Não recebe mais pagamentos nem vai para a cozinha.", null));
        }

        JPanel colunas = new JPanel(new BorderLayout(Tema.SP_5, 0));
        colunas.setOpaque(false);
        colunas.add(criarItens(), BorderLayout.CENTER);
        JPanel direita = Blocos.coluna(Tema.SP_5, criarCliente(), criarPagamentos(), criarRecebido());
        direita.setPreferredSize(new Dimension(420, direita.getPreferredSize().height));
        colunas.add(direita, BorderLayout.EAST);

        JPanel corpo = Blocos.coluna(Tema.SP_5, topo, criarAndamento(), colunas);
        add(Blocos.rolavel(corpo), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private JComponent criarTitulo() {
        StatusExibicao status = StatusExibicao.de(pedido.status());
        SeloStatus selo = TelaPedidos.faltaSinal(pedido)
                ? new SeloStatus("Bloqueado · sem sinal", SeloStatus.Tom.VERMELHO, Icone.LOCK)
                : new SeloStatus(status.getTexto(), status.getTom());
        SeloStatus tipo = switch (pedido.tipo()) {
            case ENCOMENDA -> pedido.sinalMinimo().signum() > 0
                    ? new SeloStatus("Grande encomenda", SeloStatus.Tom.CINZA, Icone.PARTY_POPPER)
                    : new SeloStatus("Encomenda", SeloStatus.Tom.CINZA, Icone.PARTY_POPPER);
            case BALCAO -> new SeloStatus("Balcão", SeloStatus.Tom.CINZA, Icone.SHOPPING_BAG);
        };
        JLabel criado = Blocos.texto("Registrado em " + Formatos.dataHora(pedido.dataHora()) + " · "
                + TelaPedidos.comoEntrega(pedido), Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2);
        JPanel esquerda = Blocos.coluna(Tema.SP_3, Blocos.linha(Tema.SP_3, selo, tipo), criado);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tema.SP_3, 0));
        botoes.setOpaque(false);
        if (!pedido.status().isFinal()) {
            Botao cancelar = new Botao("Cancelar pedido", Icone.BAN, Botao.Estilo.SECUNDARIO_PERIGO);
            cancelar.setEnabled(!ocupado);
            cancelar.addActionListener(e -> cancelar());
            botoes.add(cancelar);
        }
        String textoAvancar = textoDoAvanco(pedido.status(), pedido.formaEntrega());
        if (textoAvancar != null) {
            Botao avancar = new Botao(textoAvancar, Icone.CHEF_HAT, Botao.Estilo.PRIMARIO);
            avancar.setEnabled(!ocupado && !TelaPedidos.faltaSinal(pedido));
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
        c.add(new LinhaDoTempo(pedido.status(), pedido.dataHora()), BorderLayout.CENTER);
        return c;
    }

    private JComponent criarItens() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        int quantidade = pedido.itens().stream().mapToInt(ItemPedidoDTO::quantidade).sum();
        c.add(Blocos.esquerdaDireita(Blocos.tituloCartao("Itens"),
                Blocos.texto(quantidade + (quantidade == 1 ? " unidade" : " unidades"),
                        Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)));

        for (ItemPedidoDTO item : pedido.itens()) {
            c.add(Box.createVerticalStrut(Tema.SP_4));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_4));
            JLabel nome = Blocos.texto(item.quantidade() + "×  " + item.produto(), Tema.Peso.SEMINEGRITO, Tema.FS_H3, Tema.TEXTO_1);
            c.add(Blocos.esquerdaDireita(nome, Blocos.texto(Formatos.moeda(item.subtotal()), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1)));
            c.add(recuo(Blocos.texto(Formatos.moeda(item.precoUnitario()) + " cada", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)));
            if (!item.personalizacoes().isEmpty()) {
                c.add(Box.createVerticalStrut(Tema.SP_3));
                c.add(recuo(new Alerta(Alerta.Tipo.INFORMACAO, "Personalização (RN07)",
                        textoDaPersonalizacao(item.personalizacoes()), null)));
            }
            if (item.observacao() != null && !item.observacao().isBlank()) {
                c.add(Box.createVerticalStrut(Tema.SP_3));
                c.add(recuo(new Alerta(Alerta.Tipo.ATENCAO, "Restrições", item.observacao(), null)));
            }
        }
        if (pedido.observacoes() != null && !pedido.observacoes().isBlank()) {
            c.add(Box.createVerticalStrut(Tema.SP_4));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_4));
            c.add(Blocos.texto("Observações do pedido", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1));
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.texto(pedido.observacoes(), Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2));
        }
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.divisoria());
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linhaValor("Total", Formatos.moeda(pedido.total()), true));
        alinharEsquerda(c);
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(c, BorderLayout.NORTH);
        return topo;
    }

    private JComponent criarCliente() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Blocos.tituloCartao("Cliente"));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.texto(pedido.cliente(), Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        JLabel fone = Blocos.texto(pedido.telefone() == null ? "Sem telefone no cadastro" : TelaPedidos.telefone(pedido.telefone()),
                Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_1);
        fone.setIcon(Icone.PHONE.icone(16, Tema.TEXTO_2));
        fone.setIconTextGap(Tema.SP_2);
        c.add(fone);
        c.add(Box.createVerticalStrut(Tema.SP_2));
        String textoEndereco = pedido.formaEntrega() == FormaEntrega.RETIRADA ? "Retirada no balcão"
                : "<html>" + (pedido.endereco() == null ? "Endereço não informado" : pedido.endereco())
                + (pedido.bairro() == null ? "" : "<br>" + pedido.bairro()) + "</html>";
        JLabel endereco = Blocos.texto(textoEndereco, Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_1);
        endereco.setIcon(Icone.MAP_PIN.icone(16, Tema.TEXTO_2));
        endereco.setIconTextGap(Tema.SP_2);
        c.add(endereco);
        alinharEsquerda(c);
        return c;
    }

    private JComponent criarPagamentos() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Blocos.tituloCartao("Pagamentos"));
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linhaValor("Total do pedido", Formatos.moeda(pedido.total()), false));
        if (pedido.taxaDeEntrega().signum() > 0) {
            c.add(Box.createVerticalStrut(Tema.SP_2));
            c.add(Blocos.linhaValor("Taxa de entrega", Formatos.moeda(pedido.taxaDeEntrega()), false));
        }
        if (!pagamentosCarregados) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(Blocos.texto(falha == null ? "Buscando os pagamentos..." : "Pagamentos indisponíveis sem o servidor.",
                    Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
        } else if (pagamentos.isEmpty()) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(Blocos.texto("Nenhum pagamento registrado.", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
        }
        for (PagamentoDTO p : pagamentos) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(Blocos.divisoria());
            c.add(Box.createVerticalStrut(Tema.SP_3));
            JLabel forma = Blocos.texto("<html>" + p.forma().getNomeExibicao() + " · " + p.tipo().getNomeExibicao()
                    + "<br><span style='font-size:9px;color:#64748B'>" + Formatos.dataHora(p.dataHora())
                    + "</span></html>", Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1);
            forma.setIcon(iconeDaForma(p.forma()).icone(18, new Color(0x166534)));
            forma.setIconTextGap(Tema.SP_3);
            c.add(Blocos.esquerdaDireita(forma, Blocos.texto(Formatos.moeda(p.valorPago()), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1)));
        }
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.divisoria());
        c.add(Box.createVerticalStrut(Tema.SP_3));

        if (pedido.status() == StatusPedido.CANCELADO) {
            c.add(Blocos.linhaValor("Total pago", Formatos.moeda(pedido.totalPago()), true));
            c.add(Box.createVerticalStrut(Tema.SP_3));
            c.add(new SeloStatus("Pedido cancelado · sem saldo a receber", SeloStatus.Tom.CINZA, Icone.BAN));
            alinharEsquerda(c);
            return c;
        }

        BigDecimal saldo = pedido.saldoDevedor();
        JLabel valorSaldo = Blocos.texto(Formatos.moeda(saldo), Tema.Peso.SEMINEGRITO, 24f,
                saldo.signum() > 0 ? Tema.TEXTO_1 : new Color(0x166534));
        c.add(Blocos.esquerdaDireita(Blocos.texto("Saldo devedor", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1), valorSaldo));

        if (pedido.sinalMinimo().signum() > 0) {
            c.add(Box.createVerticalStrut(Tema.SP_3));
            boolean sinalOk = pedido.totalPago().compareTo(pedido.sinalMinimo()) >= 0;
            String textoSinal = "Sinal mínimo: " + Formatos.moeda(pedido.sinalMinimo())
                    + (sinalOk ? " · pago" : " · falta " + Formatos.moeda(pedido.sinalMinimo().subtract(pedido.totalPago())));
            c.add(new SeloStatus(textoSinal, sinalOk ? SeloStatus.Tom.VERDE : SeloStatus.Tom.VERMELHO,
                    sinalOk ? Icone.CIRCLE_CHECK : Icone.LOCK));
        }

        if (saldo.signum() > 0 && !pedido.status().isFinal()) {
            c.add(Box.createVerticalStrut(Tema.SP_4));
            Botao registrar = new Botao("Registrar pagamento", Icone.BANKNOTE, Botao.Estilo.SECUNDARIO);
            registrar.setEnabled(!ocupado && pagamentosCarregados);
            registrar.addActionListener(e -> registrarPagamento());
            c.add(registrar);
        }
        alinharEsquerda(c);
        return c;
    }

    private JComponent criarRecebido() {
        BigDecimal taxas = pagamentos.stream().map(PagamentoDTO::taxaAplicada).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal liquido = pagamentos.stream().map(PagamentoDTO::valorLiquido).reduce(BigDecimal.ZERO, BigDecimal::add);

        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(Blocos.tituloCartao("O que a loja recebe"));
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linhaValor("Recebido do cliente", Formatos.moeda(pedido.totalPago()), false));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linhaValor("Taxas das formas de pagamento (RN05)", "− " + Formatos.moeda(taxas), false));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.divisoria());
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.linhaValor("Líquido", Formatos.moeda(liquido), true));
        alinharEsquerda(c);
        return c;
    }

    private void avancar() {
        int id = pedido.id();
        switch (pedido.status()) {
            case AGUARDANDO_PAGAMENTO -> noServidor("Enviar para produção", () -> pedidos.verificarFaltas(id),
                    this::liberarConferindoFaltas);
            case EM_PRODUCAO -> noServidor("Marcar como pronto", () -> {
                pedidos.marcarComoPronto(id, Sessao.idDoUsuario());
                return null;
            }, _ -> recarregar());
            case PRONTO -> {
                if (pedido.formaEntrega() == FormaEntrega.ENTREGA) {
                    noServidor("Saiu para entrega", () -> ConexaoHost.entregas().buscarDoPedido(id), combinada -> {
                        SaidaParaEntregaDTO saida = DialogoSaidaParaEntrega.perguntar(this, id, pedido.cliente(),
                                combinada);
                        if (saida != null) {
                            noServidor("Saiu para entrega", () -> ConexaoHost.entregas().registrarSaida(
                                    Sessao.idDoUsuario(), saida), _ -> recarregar());
                        }
                    });
                } else {
                    concluir();
                }
            }
            case EM_ROTA -> concluir();
            default -> { }
        }
    }

    private void liberarConferindoFaltas(List<FaltaInsumoDTO> faltas) {
        boolean confirmou = false;
        if (!faltas.isEmpty()) {
            int resposta = JOptionPane.showConfirmDialog(this,
                    TelaPedidos.alertaDeFaltas(faltas) + "\n\nEnviar para a cozinha mesmo assim?", "Estoque insuficiente",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (resposta != JOptionPane.YES_OPTION) {
                recarregar();
                return;
            }
            confirmou = true;
        }
        boolean comConfirmacao = confirmou;
        int id = pedido.id();
        noServidor("Enviar para produção", () -> {
            pedidos.liberarParaProducao(id, Sessao.idDoUsuario(), comConfirmacao);
            return null;
        }, _ -> {
            JOptionPane.showMessageDialog(this,
                    "Pedido enviado para a cozinha. O estoque foi baixado pela ficha técnica (RN03).",
                    "Enviado para produção", JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        });
    }

    private void concluir() {
        int id = pedido.id();
        if (pedido.saldoDevedor().signum() == 0) {
            noServidor("Concluir pedido", () -> {
                pedidos.concluir(id, Sessao.idDoUsuario());
                return null;
            }, _ -> recarregar());
            return;
        }
        String falta = Formatos.moeda(pedido.saldoDevedor());
        if (!Sessao.temPapel(Papel.ADMINISTRATIVO)) {
            JOptionPane.showMessageDialog(this, "Ainda falta receber " + falta + ".\n"
                            + "Registre o pagamento antes de concluir (RN04). Só o Administrativo pode concluir "
                            + "com saldo devedor, com justificativa.",
                    "Não dá para concluir", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField campoJustificativa = Digitacao.limitar(
                Campos.estilizar(new JTextField(), "ex.: cliente paga o restante na sexta"), TAMANHO_DA_JUSTIFICATIVA);
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Ainda falta receber " + falta + "."));
        formulario.add(new JLabel("Para concluir com saldo devedor (RN04), escreva a justificativa. Ela vai para o log de auditoria."));
        formulario.add(Campos.rotulo("Justificativa * (até " + TAMANHO_DA_JUSTIFICATIVA + " caracteres)"));
        formulario.add(campoJustificativa);
        int resposta = JOptionPane.showConfirmDialog(this, formulario, "Concluir com exceção",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        String justificativa = campoJustificativa.getText();
        if (resposta != JOptionPane.OK_OPTION || justificativa.isBlank()) {
            return;
        }
        long quemAutoriza = Sessao.idDoUsuario();
        String motivo = justificativa.trim();
        noServidor("Concluir com exceção", () -> {
            pedidos.concluirComExcecao(id, quemAutoriza, motivo);
            return null;
        }, _ -> recarregar());
    }

    private void registrarPagamento() {
        BigDecimal saldo = pedido.saldoDevedor();
        BigDecimal sugerido = TelaPedidos.faltaSinal(pedido)
                ? pedido.sinalMinimo().subtract(pedido.totalPago()) : saldo;
        JTextField campoValor = Digitacao.valor(Campos.estilizar(new JTextField(textoDoValor(sugerido)), "0,00"));
        JComboBox<FormaPagamento> campoForma = new JComboBox<>(FormaPagamento.values());
        campoForma.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean selecionado, boolean focado) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, focado);
                if (valor instanceof FormaPagamento forma) {
                    setText(forma.getNomeExibicao());
                }
                return this;
            }
        });
        campoForma.setSelectedItem(FormaPagamento.PIX);
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Saldo devedor: " + Formatos.moeda(saldo)));
        formulario.add(new JLabel("Valor recebido:"));
        formulario.add(campoValor);
        formulario.add(new JLabel("Forma de pagamento:"));
        formulario.add(campoForma);

        int resposta = JOptionPane.showConfirmDialog(this, formulario, "Registrar pagamento do pedido #" + pedido.id(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resposta != JOptionPane.OK_OPTION) {
            return;
        }
        BigDecimal valor = lerValor(campoValor.getText());
        if (valor == null || valor.signum() <= 0 || valor.compareTo(saldo) > 0) {
            JOptionPane.showMessageDialog(this, "Digite um valor maior que zero e até o saldo devedor, ex.: 240,00.",
                    "Valor inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        FormaPagamento forma = (FormaPagamento) campoForma.getSelectedItem();
        TipoPagamento tipo = tipoDoPagamento(pedido.totalPago(), saldo, valor);
        NovoPagamentoDTO novo = new NovoPagamentoDTO(pedido.id(), valor, forma, tipo, null);
        noServidor("Registrar pagamento", () -> pagamentosRemoto.registrar(novo), registrado -> {
            JOptionPane.showMessageDialog(this, tipo.getNomeExibicao() + " de " + Formatos.moeda(registrado.valorPago())
                            + " registrado (" + registrado.forma().getNomeExibicao() + ").\nTaxa da forma de pagamento: "
                            + Formatos.moeda(registrado.taxaAplicada()) + " · líquido: " + Formatos.moeda(registrado.valorLiquido()) + ".",
                    "Pagamento registrado", JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        });
    }

    private void cancelar() {
        int resposta = JOptionPane.showConfirmDialog(this, "Cancelar o pedido #" + pedido.id() + " de " + pedido.cliente() + "?\n"
                        + "Se ele já entrou em produção, os insumos baixados viram perda (RN08). Não dá para desfazer.",
                "Cancelar pedido", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        int id = pedido.id();
        noServidor("Cancelar pedido", () -> pedidos.cancelar(id, Sessao.idDoUsuario()), perda -> {
            JOptionPane.showMessageDialog(this, perda.signum() > 0
                            ? "Pedido cancelado. Perda de insumos registrada: " + Formatos.moeda(perda) + " (RN08)."
                            : "Pedido cancelado.",
                    "Cancelar pedido", JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        });
    }

    private static Icone iconeDaForma(FormaPagamento forma) {
        return switch (forma) {
            case PIX -> Icone.QR_CODE;
            case DINHEIRO -> Icone.BANKNOTE;
            case CARTAO_CREDITO, CARTAO_DEBITO -> Icone.CREDIT_CARD;
            case BOLETO -> Icone.RECEIPT;
        };
    }

    /**
     * O texto do botão que leva o pedido para a próxima etapa.
     *
     * @param status       a etapa atual
     * @param formaEntrega retirada ou entrega, que decide o que vem depois de "Pronto"
     * @return o texto do botão, ou {@code null} se o pedido já terminou
     */
    static String textoDoAvanco(StatusPedido status, FormaEntrega formaEntrega) {
        return switch (status) {
            case AGUARDANDO_PAGAMENTO -> "Enviar para produção";
            case EM_PRODUCAO -> "Marcar como pronto";
            case PRONTO -> formaEntrega == FormaEntrega.ENTREGA ? "Saiu para entrega" : "Concluir retirada";
            case EM_ROTA -> "Concluir pedido";
            case CONCLUIDO, CANCELADO -> null;
        };
    }

    /**
     * O tipo do pagamento que combina com o valor, como o servidor confere (RN11).
     *
     * @param totalPago o que já foi pago no pedido
     * @param saldo     o saldo devedor antes deste pagamento
     * @param valor     o valor recebido agora
     * @return integral se é o primeiro pagamento e quita o pedido, quitação se quita depois de outro
     *         pagamento, ou sinal se ainda deixa saldo
     */
    static TipoPagamento tipoDoPagamento(BigDecimal totalPago, BigDecimal saldo, BigDecimal valor) {
        if (valor.compareTo(saldo) < 0) {
            return TipoPagamento.SINAL;
        }
        return totalPago.signum() == 0 ? TipoPagamento.INTEGRAL : TipoPagamento.QUITACAO;
    }

    /**
     * Escreve um valor em reais sem o símbolo, como no campo: {@code 1.234,56}.
     *
     * @param valor o valor
     * @return o texto com 2 casas
     */
    static String textoDoValor(BigDecimal valor) {
        NumberFormat f = NumberFormat.getNumberInstance(Locale.of("pt", "BR"));
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(valor);
    }

    /**
     * Descreve a personalização do item para o detalhe do pedido (RN07).
     *
     * @param personalizacoes os ingredientes acrescentados e tirados
     * @return ex.: {@code "com Morango (+ R$ 6,00 cada), sem Ovos"}
     */
    static String textoDaPersonalizacao(List<PersonalizacaoDTO> personalizacoes) {
        List<String> partes = new ArrayList<>();
        for (PersonalizacaoDTO p : personalizacoes) {
            partes.add(p.adiciona() && p.precoAdicional().signum() > 0
                    ? p.descrever() + " (+ " + Formatos.moeda(p.precoAdicional()) + " cada)"
                    : p.descrever());
        }
        return String.join(", ", partes);
    }

    /**
     * Lê um valor digitado no jeito brasileiro, ex.: "1.234,56" ou "240".
     *
     * @param texto o que foi digitado
     * @return o valor, ou {@code null} se o texto não for um número
     */
    static BigDecimal lerValor(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(texto.replaceAll("[^0-9,.-]", "").replace(".", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static JComponent recuo(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(4, 26, 0, 0));
        p.add(c, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    private static void alinharEsquerda(JPanel painel) {
        for (Component comp : painel.getComponents()) {
            if (comp instanceof JComponent j) {
                j.setAlignmentX(LEFT_ALIGNMENT);
                if (j instanceof JPanel) {
                    j.setMaximumSize(new Dimension(Integer.MAX_VALUE, j.getPreferredSize().height));
                }
            }
        }
    }

    /** A linha do tempo com os 5 passos do pedido. */
    private static final class LinhaDoTempo extends JComponent {

        private static final String[] PASSOS = {StatusExibicao.AGUARDANDO_PAGAMENTO.getTexto(),
                StatusExibicao.EM_PRODUCAO.getTexto(), StatusExibicao.PRONTO.getTexto(),
                StatusExibicao.EM_ROTA.getTexto(), StatusExibicao.CONCLUIDO.getTexto()};
        private final int atual;
        private final boolean cancelado;
        private final String registro;

        LinhaDoTempo(StatusPedido status, LocalDateTime dataHora) {
            this.cancelado = status == StatusPedido.CANCELADO;
            this.registro = Formatos.dataHora(dataHora);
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
                if (i < n - 1) {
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
                String legenda = i == 0 ? registro : feito ? "feito" : agora ? "agora" : "—";
                g2.drawString(cortar(legenda, g2.getFontMetrics(), largura - 12), cx - r, cy + r + 44);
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

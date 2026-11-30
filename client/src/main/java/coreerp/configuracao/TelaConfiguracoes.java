package coreerp.configuracao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.parametro.ParametroRemoto;
import coreerp.pagamento.FormaPagamento;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.parametro.TaxaDePagamentoDTO;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.usuario.Papel;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Digitacao;
import coreerp.visual.Cartao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Segmentado;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.rmi.RemoteException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Configurações (Dupla 3 · M12 motor de regras e M01 usuários e papéis), com as abas:
 * <ul>
 *   <li><b>Regras de negócio</b> (RF14): sinal mínimo, o que é grande encomenda e quando o
 *       estoque é baixado. Cada regra mostra um <i>exemplo do efeito</i> que muda na hora;</li>
 *   <li><b>Usuários e papéis</b> (RF17, RN01): quem acessa o sistema e o que cada papel vê.
 *       Fica na {@link AbaUsuarios} e só aparece para o Super Admin;</li>
 *   <li><b>Pagamentos e taxas</b>: a taxa de cada forma de pagamento (usada no lucro real);</li>
 *   <li><b>Loja</b>: dados da empresa.</li>
 * </ul>
 *
 * <p>Só Administrativo e Super Admin alteram as regras (RN01). O sinal mínimo, o valor da grande
 * encomenda e as taxas vêm do servidor ({@link ParametroRemoto}) toda vez que a tela abre;
 * "Salvar regras" e "Editar" gravam o valor novo lá, e quem confere o papel e o valor é o
 * {@code ParametroService}. O momento da baixa de estoque (ao entrar em produção) e os critérios de
 * grande encomenda por quantidade e por tipo ficam fixos: a aba mostra o que o servidor usa.</p>
 */
public class TelaConfiguracoes extends JPanel implements Tela {

    /** Um pedido usado nos exemplos da regra de grande encomenda. */
    private record PedidoExemplo(int numero, String descricao, BigDecimal valor, int unidades, String tipo) { }

    private static final List<PedidoExemplo> EXEMPLOS = List.of(
            new PedidoExemplo(1043, "Bolo de casamento 3 andares", new BigDecimal("1800.00"), 1, "Casamento"),
            new PedidoExemplo(1047, "20× Bolo de pote · Café da Praça", new BigDecimal("280.00"), 20, "Comum"),
            new PedidoExemplo(1052, "Bolo de festa 2 kg + brigadeiro", new BigDecimal("480.00"), 101, "Festa"),
            new PedidoExemplo(1062, "60× Brigadeiro gourmet", new BigDecimal("120.00"), 60, "Comum"));

    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal PASSO_DO_SINAL = new BigDecimal("5");
    private static final Locale BRASIL = Locale.of("pt", "BR");

    private final ParametroRemoto parametros;
    private BigDecimal percentualSinal = new BigDecimal("50");
    private BigDecimal valorGrandeDoServidor;
    private final Tabela tabelaTaxas = new Tabela("Forma de pagamento", "Taxa", "Ações");
    private final JPanel areaAlertaTaxas = new JPanel(new BorderLayout());
    private List<TaxaDePagamentoDTO> taxas = List.of();
    private boolean regrasCarregadas;
    private final Segmentado atalhosSinal = new Segmentado(
            t -> mudarSinal(t.equals("Integral") ? CEM : new BigDecimal(t.replace("%", ""))),
            "30%", "50%", "70%", "Integral");
    private final Botao salvarRegras = new Botao("Salvar regras", Icone.CHECK, Botao.Estilo.PRIMARIO);
    private final JLabel rodapeRegras = Blocos.texto("Carregando as regras do servidor...",
            Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlertaRegras = new JPanel(new BorderLayout());
    private final JCheckBox porValor = new JCheckBox("Valor da encomenda a partir de", true);
    private final JTextField campoValor = Digitacao.valor(Campos.estilizar(new JTextField("0,00"), "0,00"));
    private final JCheckBox porQuantidade = new JCheckBox("Quantidade de unidades acima de", false);
    private final JTextField campoQuantidade = Digitacao.numero(Campos.estilizar(new JTextField("50"), "0"), 5);
    private final JCheckBox porTipo = new JCheckBox("Tipo do pedido", false);
    private final JCheckBox tipoFesta = new JCheckBox("Festa", false);
    private final JCheckBox tipoCasamento = new JCheckBox("Casamento", false);
    private final boolean qualquerCriterio = true;

    private final JLabel valorSinal = Blocos.texto("", Tema.Peso.SEMINEGRITO, Tema.FS_H2, Tema.TEXTO_1);
    private final JPanel exemplosSinal = Blocos.coluna(Tema.SP_3);
    private final JPanel exemplosGrande = Blocos.coluna(Tema.SP_3);

    private final JTabbedPane abas = new JTabbedPane();
    private final AbaUsuarios abaUsuarios;
    private final AbaCopiaDeSeguranca abaCopias;

    /**
     * Monta a tela. As abas de usuários e de cópia de segurança só são criadas para o Super Admin
     * (RN01); para os outros papéis elas nem aparecem. As regras são buscadas no servidor em {@link #aoAbrir()}.
     */
    public TelaConfiguracoes() {
        super(new BorderLayout());
        setOpaque(false);
        parametros = ConexaoHost.parametros();
        abaUsuarios = Sessao.temPapel(Papel.SUPER_ADMIN) ? new AbaUsuarios(ConexaoHost.gestaoDeUsuarios()) : null;
        abaCopias = Sessao.temPapel(Papel.SUPER_ADMIN) ? new AbaCopiaDeSeguranca(ConexaoHost.backup()) : null;
        abas.addTab("Regras de negócio", Icone.SCALE.icone(16), criarRegras());
        if (abaUsuarios != null) {
            abas.addTab("Usuários e papéis", Icone.SHIELD.icone(16), abaUsuarios);
        }
        abas.addTab("Pagamentos e taxas", Icone.CREDIT_CARD.icone(16), criarPagamentos());
        if (abaCopias != null) {
            abas.addTab("Cópia de segurança", Icone.DOWNLOAD.icone(16), abaCopias);
        }
        abas.addTab("Loja", Icone.STORE.icone(16), criarLoja());
        add(abas, BorderLayout.CENTER);
        atualizarExemplos();
    }

    // ------------------------------------------------------------------
    // Aba: regras de negócio (M12)
    // ------------------------------------------------------------------

    private JComponent criarRegras() {
        // Sinal mínimo
        Botao menos = new Botao("", Icone.MINUS, Botao.Estilo.SECUNDARIO).pequeno();
        Botao mais = new Botao("", Icone.PLUS, Botao.Estilo.SECUNDARIO).pequeno();
        menos.addActionListener(e -> mudarSinal(percentualSinal.subtract(PASSO_DO_SINAL)));
        mais.addActionListener(e -> mudarSinal(percentualSinal.add(PASSO_DO_SINAL)));
        atalhosSinal.selecionar(rotuloDoAtalho(percentualSinal));
        JPanel controleSinal = Blocos.linha(Tema.SP_3, menos, valorSinal, mais, atalhosSinal);
        JComponent sinal = secao(Icone.PERCENT, "Sinal mínimo",
                "Quanto a cliente paga antes para a grande encomenda ir para a cozinha (RN02).",
                controleSinal, exemplosSinal);

        // Grande encomenda
        for (JCheckBox c : new JCheckBox[]{porValor, porQuantidade, porTipo, tipoFesta, tipoCasamento}) {
            c.setOpaque(false);
            c.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_CORPO));
            c.addActionListener(e -> atualizarExemplos());
            c.setEnabled(false);
        }
        campoValor.setToolTipText("A encomenda a partir deste valor exige sinal antes de ir para a cozinha.");
        campoValor.setPreferredSize(new Dimension(110, Tema.ALTURA_CONTROLE));
        campoQuantidade.setPreferredSize(new Dimension(80, Tema.ALTURA_CONTROLE));
        campoQuantidade.setEnabled(false);
        campoValor.setEnabled(false);
        for (JTextField f : new JTextField[]{campoValor, campoQuantidade}) {
            f.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { atualizarExemplos(); }
                @Override public void removeUpdate(DocumentEvent e) { atualizarExemplos(); }
                @Override public void changedUpdate(DocumentEvent e) { atualizarExemplos(); }
            });
        }
        JPanel criterios = Blocos.coluna(Tema.SP_3,
                Blocos.linha(Tema.SP_3, porValor, Blocos.texto("R$", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2), campoValor),
                Blocos.linha(Tema.SP_3, porQuantidade, campoQuantidade, Blocos.texto("unidades", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2)),
                Blocos.linha(Tema.SP_3, porTipo, tipoFesta, tipoCasamento),
                Blocos.paragrafo("Vale o valor: a encomenda a partir dele exige sinal, e o pedido de balcão não. "
                        + "Os critérios por quantidade e por tipo ficam fixos, desligados.", 420, Tema.TEXTO_2));
        JComponent grande = secao(Icone.PARTY_POPPER, "O que é grande encomenda",
                "Pedidos que exigem sinal antes da produção. Mude o valor e salve as regras.", criterios, exemplosGrande);

        // Baixa de estoque (RN03)
        JRadioButton aoAprovar = new JRadioButton("Ao aprovar o pedido");
        JRadioButton aoProduzir = new JRadioButton("Ao entrar em \"Em produção\" (recomendado)", true);
        JRadioButton aoConcluir = new JRadioButton("Ao concluir o pedido");
        ButtonGroup grupo = new ButtonGroup();
        for (JRadioButton r : new JRadioButton[]{aoAprovar, aoProduzir, aoConcluir}) {
            r.setOpaque(false);
            r.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_CORPO));
            r.setEnabled(false);
            grupo.add(r);
        }
        JComponent exemploBaixa = exemplo(true, "#1052 · Bolo de festa 2 kg",
                "Ao clicar em \"Aprovar e enviar para produção\", saem 1 caixa de bolo 2 kg, 4 latas de leite condensado e 1 bandeja de morango.");
        JComponent baixa = secao(Icone.PACKAGE, "Quando o estoque é baixado",
                "Em que momento os insumos da ficha técnica saem do estoque (RN03).",
                Blocos.coluna(Tema.SP_2, aoAprovar, aoProduzir, aoConcluir,
                        Blocos.paragrafo("No MVP a baixa é sempre ao entrar em produção; escolher o momento fica "
                                + "como melhoria.", 420, Tema.TEXTO_2)),
                Blocos.coluna(Tema.SP_3, exemploBaixa));

        // Salvar
        salvarRegras.setEnabled(false);
        salvarRegras.addActionListener(e -> salvarRegras());
        JPanel rodape = Blocos.esquerdaDireita(rodapeRegras, salvarRegras);

        areaAlertaRegras.setOpaque(false);
        JPanel conteudo = Blocos.coluna(Tema.SP_5, areaAlertaRegras, sinal, grande, baixa, rodape);
        conteudo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, Tema.SP_5, 0));
        return Blocos.rolavel(conteudo);
    }

    /** Uma regra: à esquerda o controle, à direita o "exemplo do efeito". */
    private JComponent secao(Icone icone, String titulo, String explicacao, JComponent controle, JComponent exemplos) {
        JLabel t = Blocos.texto(titulo, Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1);
        t.setIcon(icone.icone(20, Tema.ACAO_PRIMARIA));
        t.setIconTextGap(Tema.SP_3);
        JPanel esquerda = Blocos.coluna(Tema.SP_3, t,
                Blocos.texto(explicacao, Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2), controle);
        esquerda.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, Tema.SP_5, Tema.SP_5, Tema.SP_5));

        JLabel rotulo = Blocos.rotuloSecao("Exemplo do efeito");
        rotulo.setIcon(Icone.LIGHTBULB.icone(14, Tema.TEXTO_3));
        rotulo.setIconTextGap(6);
        JPanel direita = new JPanel(new BorderLayout(0, Tema.SP_3));
        direita.setBackground(Tema.FUNDO_APP);
        direita.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Tema.BORDA),
                BorderFactory.createEmptyBorder(Tema.SP_5, Tema.SP_5, Tema.SP_5, Tema.SP_5)));
        direita.add(rotulo, BorderLayout.NORTH);
        direita.add(exemplos, BorderLayout.CENTER);

        Cartao c = new Cartao(new GridLayout(1, 2));
        c.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        c.add(esquerda);
        c.add(direita);
        return c;
    }

    private static JComponent exemplo(boolean ok, String titulo, String texto) {
        Cartao c = new Cartao(new BorderLayout(Tema.SP_3, 0));
        c.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel icone = (ok ? Icone.CHECK : Icone.LOCK).rotulo(16, ok ? new Color(0x166534) : new Color(0x8A3B0A));
        icone.setOpaque(true);
        icone.setBackground(ok ? new Color(0xDCFCE7) : new Color(0xFEF3C7));
        icone.setPreferredSize(new Dimension(30, 30));
        JPanel alto = new JPanel(new BorderLayout());
        alto.setOpaque(false);
        alto.add(icone, BorderLayout.NORTH);
        c.add(alto, BorderLayout.WEST);
        c.add(Blocos.coluna(2, Blocos.texto(titulo, Tema.Peso.SEMINEGRITO, Tema.FS_PEQUENO + 0.5f, Tema.TEXTO_1),
                Blocos.paragrafo(texto, 360, Tema.TEXTO_2)), BorderLayout.CENTER);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private void mudarSinal(BigDecimal novo) {
        percentualSinal = limitarPercentual(novo);
        atalhosSinal.selecionar(rotuloDoAtalho(percentualSinal));
        atualizarExemplos();
    }

    /** Busca no servidor o sinal mínimo e o valor da grande encomenda que valem agora. */
    private void recarregarRegras() {
        regrasCarregadas = false;
        salvarRegras.setEnabled(false);
        new SwingWorker<ParametrosDoPedidoDTO, Void>() {
            @Override
            protected ParametrosDoPedidoDTO doInBackground() throws Exception {
                return parametros.buscarParametrosDoPedido();
            }

            @Override
            protected void done() {
                try {
                    mostrarRegras(get());
                } catch (ExecutionException e) {
                    mostrarFalhaDasRegras(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarRegras(ParametrosDoPedidoDTO atuais) {
        regrasCarregadas = true;
        trocarAlertaDasRegras(null);
        valorGrandeDoServidor = atuais.valorMinimoGrandeEncomenda();
        campoValor.setText(textoDoValor(valorGrandeDoServidor));
        mudarSinal(atuais.percentualSinal());
        boolean podeAlterar = Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN);
        salvarRegras.setEnabled(podeAlterar);
        campoValor.setEnabled(podeAlterar);
        rodapeRegras.setText(podeAlterar
                ? "Só Administrativo e Super Admin alteram as regras (RN01). O valor novo vale a partir do "
                + "próximo pedido."
                : "Seu papel não pode alterar as regras (RN01).");
    }

    private void mostrarFalhaDasRegras(Throwable causa) {
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar as regras do servidor",
                mensagemDeFalha(causa), "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregarRegras();
        });
        trocarAlertaDasRegras(alerta);
        rodapeRegras.setText("Sem conexão com o servidor: as regras não podem ser salvas agora.");
    }

    private void trocarAlertaDasRegras(JComponent alerta) {
        trocarAlerta(areaAlertaRegras, alerta);
    }

    private static void trocarAlerta(JPanel area, JComponent alerta) {
        area.removeAll();
        if (alerta != null) {
            area.add(alerta, BorderLayout.CENTER);
        }
        area.revalidate();
        area.repaint();
    }

    private void salvarRegras() {
        if (!regrasCarregadas) {
            return;
        }
        BigDecimal novo = percentualSinal;
        BigDecimal valorGrande = lerValorDigitado(campoValor.getText());
        if (valorGrande == null || valorGrande.signum() < 0) {
            JOptionPane.showMessageDialog(this, "Digite o valor da grande encomenda, por exemplo 300,00 "
                            + "(0,00 faz toda encomenda pedir sinal).",
                    "Salvar regras", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean mudouValor = valorGrandeDoServidor == null || valorGrande.compareTo(valorGrandeDoServidor) != 0;
        long quemPede = Sessao.idDoUsuario();
        salvarRegras.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                parametros.alterarPercentualSinal(quemPede, novo);
                if (mudouValor) {
                    parametros.alterarValorMinimoGrandeEncomenda(quemPede, valorGrande);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(TelaConfiguracoes.this, "Regras salvas no servidor: sinal mínimo de "
                                    + textoDoPercentual(novo) + " para encomendas a partir de "
                                    + Formatos.moeda(valorGrande) + ".\nValem a partir do próximo pedido.",
                            "Regras salvas", JOptionPane.INFORMATION_MESSAGE);
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(TelaConfiguracoes.this, mensagemDeFalha(e.getCause()),
                            "Salvar regras", JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                recarregarRegras();
            }
        }.execute();
    }

    private static String mensagemDeFalha(Throwable causa) {
        if (causa instanceof RegraDeNegocioException) {
            return causa.getMessage();
        }
        if (causa instanceof RemoteException) {
            return "Não foi possível falar com o servidor. Confira se o computador do servidor está ligado, "
                    + "na mesma rede e com o banco conectado.";
        }
        return "Erro inesperado: " + causa.getMessage();
    }

    /**
     * Lê um valor digitado como a loja escreve: {@code 1.500,00}, {@code 300} ou {@code 3,15}.
     *
     * @param texto o texto do campo
     * @return o valor, ou {@code null} se o texto estiver vazio ou não for número
     */
    static BigDecimal lerValorDigitado(String texto) {
        String limpo = texto == null ? "" : texto.replace("R$", "").replace("%", "").trim();
        if (limpo.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(limpo.replace(".", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Mantém o percentual do sinal entre 0 e 100, como os botões de mais e menos precisam.
     *
     * @param percentual o percentual pedido
     * @return o mesmo percentual, ou 0 ou 100 se ele passar dos limites
     */
    static BigDecimal limitarPercentual(BigDecimal percentual) {
        if (percentual.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return percentual.compareTo(CEM) > 0 ? CEM : percentual;
    }

    /**
     * Escreve o percentual como a loja lê, sem casas quando não precisa: {@code 50%}, {@code 40,5%}.
     *
     * @param percentual o percentual, de 0 a 100
     * @return o texto do percentual
     */
    static String textoDoPercentual(BigDecimal percentual) {
        NumberFormat f = NumberFormat.getNumberInstance(BRASIL);
        f.setMinimumFractionDigits(0);
        f.setMaximumFractionDigits(2);
        return f.format(percentual) + "%";
    }

    /**
     * Diz qual atalho do sinal fica marcado para um percentual.
     *
     * @param percentual o percentual atual
     * @return {@code "Integral"} para 100%, ou o texto do percentual (ex.: {@code "30%"}); um
     *         percentual sem atalho não marca nenhum
     */
    static String rotuloDoAtalho(BigDecimal percentual) {
        return percentual.compareTo(CEM) == 0 ? "Integral" : textoDoPercentual(percentual);
    }

    /**
     * Escreve um valor em reais sem o símbolo, como no campo: {@code 1.500,00}.
     *
     * @param valor o valor
     * @return o texto com 2 casas
     */
    static String textoDoValor(BigDecimal valor) {
        NumberFormat f = NumberFormat.getNumberInstance(BRASIL);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(valor);
    }

    private boolean ehGrande(PedidoExemplo p) {
        BigDecimal limite = lerValor(campoValor.getText());
        int unidades = lerInteiro(campoQuantidade.getText());
        boolean tipoMarcado = (p.tipo().equals("Festa") && tipoFesta.isSelected()) || (p.tipo().equals("Casamento") && tipoCasamento.isSelected());
        boolean[] marcados = {porValor.isSelected(), porQuantidade.isSelected(), porTipo.isSelected()};
        boolean[] atende = {p.valor().compareTo(limite) >= 0, p.unidades() > unidades, tipoMarcado};
        boolean algum = false, todos = true, nenhumMarcado = true;
        for (int i = 0; i < 3; i++) {
            if (marcados[i]) {
                nenhumMarcado = false;
                algum |= atende[i];
                todos &= atende[i];
            }
        }
        return !nenhumMarcado && (qualquerCriterio ? algum : todos);
    }

    private void atualizarExemplos() {
        valorSinal.setText(textoDoPercentual(percentualSinal));
        exemplosSinal.removeAll();
        BigDecimal casamento = new BigDecimal("1800.00");
        BigDecimal festa = new BigDecimal("480.00");
        BigDecimal pct = percentualSinal;
        exemplosSinal.add(exemplo(false, "Bolo de casamento de " + Formatos.moeda(casamento),
                "Sinal mínimo de " + Formatos.moeda(porcento(casamento, pct)) + ". Até pagar, o pedido fica Bloqueado."));
        exemplosSinal.add(Box.createVerticalStrut(Tema.SP_3));
        exemplosSinal.add(exemplo(true, "Bolo de festa de " + Formatos.moeda(festa) + " (tipo Festa)",
                "Sinal mínimo de " + Formatos.moeda(porcento(festa, pct)) + "; o saldo de "
                        + Formatos.moeda(festa.subtract(porcento(festa, pct))) + " é cobrado na entrega."));

        exemplosGrande.removeAll();
        for (PedidoExemplo p : EXEMPLOS) {
            boolean grande = ehGrande(p);
            exemplosGrande.add(exemplo(!grande, "#" + p.numero() + " · " + p.descricao(),
                    Formatos.moeda(p.valor()) + " · " + p.unidades() + " un · " + p.tipo() + ". "
                            + (grande ? "Exige sinal de " + textoDoPercentual(percentualSinal) + "." : "Vai direto para aprovação.")));
            exemplosGrande.add(Box.createVerticalStrut(Tema.SP_3));
        }
        for (JPanel p : new JPanel[]{exemplosSinal, exemplosGrande}) {
            for (java.awt.Component c : p.getComponents()) {
                ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
            }
            p.revalidate();
            p.repaint();
        }
    }

    private static BigDecimal porcento(BigDecimal valor, BigDecimal pct) {
        return valor.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal lerValor(String texto) {
        try {
            return new BigDecimal(texto.trim().replace(".", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static int lerInteiro(String texto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------
    // Aba: pagamentos e taxas
    // ------------------------------------------------------------------

    private JComponent criarPagamentos() {
        tabelaTaxas.colunaDireita(1, 2);
        tabelaTaxas.largura(2, 120, true);
        tabelaTaxas.minimo(0, 250);
        tabelaTaxas.aoClicar(2, linha -> editarTaxa(taxas.get(linha)));
        areaAlertaTaxas.setOpaque(false);
        JPanel p = new JPanel(new BorderLayout(0, Tema.SP_5));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(Blocos.coluna(Tema.SP_4, areaAlertaTaxas,
                new Alerta(Alerta.Tipo.INFORMACAO, "A taxa de cada forma é descontada no valor líquido do pagamento.",
                        "A taxa nova vale a partir do próximo pagamento; os já registrados mantêm a da época. "
                                + "O sistema não guarda dados de cartão e não se integra à maquininha.", null)),
                BorderLayout.NORTH);
        p.add(tabelaTaxas.emCartao(null, null), BorderLayout.CENTER);
        return p;
    }

    /** Busca no servidor a taxa de cada forma de pagamento que vale agora. */
    private void recarregarTaxas() {
        new SwingWorker<List<TaxaDePagamentoDTO>, Void>() {
            @Override
            protected List<TaxaDePagamentoDTO> doInBackground() throws Exception {
                return parametros.buscarTaxasDePagamento();
            }

            @Override
            protected void done() {
                try {
                    mostrarTaxas(get());
                } catch (ExecutionException e) {
                    Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar as taxas do servidor",
                            mensagemDeFalha(e.getCause()), "Tentar de novo");
                    alerta.getBotao().addActionListener(clique -> {
                        alerta.getBotao().setEnabled(false);
                        recarregarTaxas();
                    });
                    trocarAlerta(areaAlertaTaxas, alerta);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarTaxas(List<TaxaDePagamentoDTO> atuais) {
        taxas = atuais;
        trocarAlerta(areaAlertaTaxas, null);
        tabelaTaxas.limpar();
        for (TaxaDePagamentoDTO taxa : atuais) {
            JLabel nome = Blocos.texto(taxa.forma().getNomeExibicao(), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1);
            nome.setIcon(iconeDaForma(taxa.forma()).icone(18, Tema.TEXTO_2));
            nome.setIconTextGap(Tema.SP_3);
            tabelaTaxas.linha(nome, Tabela.Texto.valor(textoDoPercentual(taxa.percentual())),
                    new Tabela.Acao("Editar", Icone.PENCIL));
        }
    }

    private void editarTaxa(TaxaDePagamentoDTO taxa) {
        if (!Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)) {
            JOptionPane.showMessageDialog(this, "Seu papel não pode alterar as taxas (RN01).", "Editar taxa",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Object digitado = JOptionPane.showInputDialog(this, "Taxa de " + taxa.forma().getNomeExibicao()
                        + " em %, de 0 a 100 (ex.: 3,15):", "Editar taxa", JOptionPane.QUESTION_MESSAGE, null, null,
                textoDoPercentual(taxa.percentual()).replace("%", ""));
        if (digitado == null) {
            return;
        }
        BigDecimal nova = lerValorDigitado(digitado.toString());
        if (nova == null) {
            JOptionPane.showMessageDialog(this, "Digite a taxa em %, por exemplo 3,15.", "Editar taxa",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        long quemPede = Sessao.idDoUsuario();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                parametros.alterarTaxaDePagamento(quemPede, taxa.forma(), nova);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(TelaConfiguracoes.this, "Taxa de " + taxa.forma().getNomeExibicao()
                                    + " salva no servidor: " + textoDoPercentual(nova) + ".", "Taxa salva",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(TelaConfiguracoes.this, mensagemDeFalha(e.getCause()),
                            "Editar taxa", JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                recarregarTaxas();
            }
        }.execute();
    }

    private static Icone iconeDaForma(FormaPagamento forma) {
        return switch (forma) {
            case PIX -> Icone.QR_CODE;
            case DINHEIRO -> Icone.BANKNOTE;
            case CARTAO_CREDITO, CARTAO_DEBITO -> Icone.CREDIT_CARD;
            case BOLETO -> Icone.FILE_TEXT;
        };
    }

    // ------------------------------------------------------------------
    // Aba: dados da loja
    // ------------------------------------------------------------------

    private JComponent criarLoja() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(BorderFactory.createEmptyBorder(Tema.SP_6, Tema.SP_6, Tema.SP_6, Tema.SP_6));
        JPanel grade = new JPanel(new GridLayout(0, 2, Tema.SP_5, Tema.SP_4));
        grade.setOpaque(false);
        campoDaLoja(grade, "Nome da loja *", Digitacao.limitar(new JTextField("Sabor & Magia Confeitaria"), 120));
        campoDaLoja(grade, "CNPJ *", Digitacao.cnpj(new JTextField("12.345.678/0001-90")));
        campoDaLoja(grade, "Telefone / WhatsApp *", Digitacao.telefone(new JTextField("(11) 98000-1234")));
        campoDaLoja(grade, "Endereço *", Digitacao.limitar(new JTextField("Rua das Flores, 120 · Centro"), 150));
        campoDaLoja(grade, "Regime tributário", Digitacao.limitar(new JTextField("Simples Nacional"), 40));
        campoDaLoja(grade, "Imposto estimado sobre a venda (%)", Digitacao.valor(new JTextField("6")));
        campoDaLoja(grade, "Margem mínima dos produtos (%)", Digitacao.valor(new JTextField("55")));
        campoDaLoja(grade, "Capacidade da cozinha (encomendas por dia)", Digitacao.numero(new JTextField("10"), 3));
        c.add(grade);
        c.add(Box.createVerticalStrut(Tema.SP_5));
        Botao salvar = new Botao("Salvar dados da loja", Icone.CHECK, Botao.Estilo.PRIMARIO);
        salvar.addActionListener(e -> JOptionPane.showMessageDialog(this, "Os dados da loja ainda não são gravados: "
                + "esta aba ainda não usa o servidor.", "Loja", JOptionPane.INFORMATION_MESSAGE));
        c.add(Blocos.esquerdaDireita(null, salvar));
        for (java.awt.Component comp : c.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        JPanel p = Blocos.coluna(Tema.SP_4, Alerta.dadosDeExemplo("Os dados abaixo são fixos e ainda não são gravados "
                + "no servidor."), c);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        return Blocos.rolavel(p);
    }

    private static void campoDaLoja(JPanel grade, String rotulo, JTextField campo) {
        grade.add(Blocos.coluna(6, Campos.rotulo(rotulo), Campos.estilizar(campo, "")));
    }

    /** Botão "Cadastrar usuário" do cabeçalho: vai para a aba de usuários e abre o cadastro. */
    @Override
    public void acaoPrincipal() {
        if (abaUsuarios == null) {
            JOptionPane.showMessageDialog(this, "Só o Super Admin cadastra usuários (RN01).",
                    "Cadastrar usuário", JOptionPane.WARNING_MESSAGE);
            return;
        }
        abas.setSelectedComponent(abaUsuarios);
        abaUsuarios.cadastrar();
    }

    /**
     * O botão "Cadastrar usuário" só aparece para o Super Admin.
     *
     * @return {@code true} se quem entrou é Super Admin
     */
    @Override
    public boolean mostrarAcaoPrincipal() {
        return abaUsuarios != null;
    }

    /** Toda vez que a tela abre, as regras, as taxas e os usuários são buscados de novo no servidor. */
    @Override
    public void aoAbrir() {
        recarregarRegras();
        recarregarTaxas();
        if (abaUsuarios != null) {
            abaUsuarios.recarregar();
        }
        if (abaCopias != null) {
            abaCopias.recarregar();
        }
    }
}

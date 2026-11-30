package coreerp.pedido;

import coreerp.comum.Documentos;
import coreerp.pagamento.FormaPagamento;
import coreerp.parametro.ParametroRemoto;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.principal.ConexaoHost;
import coreerp.produto.ProdutoDTO;
import coreerp.produto.ProdutoRemoto;
import coreerp.visual.Alerta;
import coreerp.visual.Avatar;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Cartao;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Segmentado;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * Novo pedido em 3 passos (prancheta 3 do design): Cliente → Itens → Entrega e pagamento,
 * com o resumo fixo à direita mostrando total, sinal mínimo (RN02) e saldo.
 *
 * <p>O catálogo vem do {@link ProdutoRemoto} e a regra do sinal do {@link ParametroRemoto}, os
 * dois buscados no servidor em {@link #carregar()}, cada vez que o novo pedido abre. A regra é a
 * mesma do servidor: a encomenda com total a partir do valor mínimo exige o percentual de sinal
 * configurado pelo gerente; o pedido de balcão não exige sinal. O total é a soma dos itens, como
 * no servidor (não há taxa de entrega no banco).</p>
 *
 * <p>O passo do cliente ainda usa clientes de exemplo, porque a busca de clientes pela rede
 * (M04) não existe. Por isso "Registrar pedido" ainda não grava: o {@code NovoPedidoDTO} precisa
 * do identificador de um cliente cadastrado.</p>
 */
public class TelaNovoPedido extends JPanel {

    private record Cliente(String nome, String telefone, String detalhe, boolean novo) {
        Cliente(String nome, String telefone, String detalhe) {
            this(nome, telefone, detalhe, false);
        }
    }

    // Dados de exemplo (seção 9 do contexto do design)
    private static final List<Cliente> CLIENTES_RECENTES = List.of(
            new Cliente("Mariana Souza", "(11) 98421-3307", "7 pedidos · último em 28/09"),
            new Cliente("Carlos Henrique Lima", "(11) 97330-1122", "3 pedidos · último em 12/10"),
            new Cliente("Fernanda Rocha", "(11) 99145-7780", "2 pedidos · último em 05/10"));

    private static final BigDecimal CEM = new BigDecimal("100");
    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DO_ENDERECO = 150;
    private static final int TAMANHO_DA_OBSERVACAO = 200;
    private static final int LARGURA_DO_RESUMO = 380;
    private static final int LARGURA_DO_RESUMO_ESTREITO = 300;
    private static final int LARGURA_DA_TELA_ESTREITA = 900;
    private static final String ROTULO_BALCAO = "Balcão";
    private static final String ROTULO_ENCOMENDA = "Encomenda";
    private static final String ROTULO_ENTREGA = "Entrega";
    private static final String ROTULO_RETIRADA = "Retirada no balcão";

    private final Runnable voltar;
    private final ProdutoRemoto produtos;
    private final ParametroRemoto parametros;
    private final List<ProdutoDTO> catalogo = new ArrayList<>();
    private ParametrosDoPedidoDTO regras;
    private boolean carregando;
    private String falhaAoCarregar;
    private final JPanel areaPasso = new JPanel(new BorderLayout());
    private final JPanel resumo = new JPanel();
    private final Passos passos = new Passos();
    private final Botao continuar = new Botao("Continuar para itens", Botao.Estilo.PRIMARIO);

    private int passo = 1;
    private String telefoneDigitado = "";
    private boolean cadastrando;
    private Cliente cliente;
    private final Map<ProdutoDTO, Integer> quantidades = new LinkedHashMap<>();
    private TipoPedido tipoPedido = TipoPedido.BALCAO;
    private boolean entrega = true;
    private BigDecimal sinalRecebido = BigDecimal.ZERO;
    private final JTextField campoEndereco = Digitacao.limitar(
            Campos.estilizar(new JTextField(), "Rua, número e bairro"), TAMANHO_DO_ENDERECO);
    private final JTextField campoSinal = Digitacao.valor(Campos.estilizar(new JTextField(), "0,00"));
    private final JTextField campoObservacao = Digitacao.limitar(
            Campos.estilizar(new JTextField(), "ex.: sem coco, alergia a amendoim"), TAMANHO_DA_OBSERVACAO);
    private JPanel colunaResumo;
    private boolean estreita;

    /**
     * Cria a tela de novo pedido, com o catálogo e a regra do sinal do servidor.
     *
     * @param voltar o que fazer ao fechar ou terminar (volta para a lista)
     */
    public TelaNovoPedido(Runnable voltar) {
        this(voltar, ConexaoHost.produtos(), ConexaoHost.parametros());
    }

    /**
     * Cria a tela de novo pedido com os contratos informados.
     *
     * @param voltar     o que fazer ao fechar ou terminar (volta para a lista)
     * @param produtos   de onde vem o catálogo
     * @param parametros de onde vem a regra do sinal (RN02)
     */
    public TelaNovoPedido(Runnable voltar, ProdutoRemoto produtos, ParametroRemoto parametros) {
        super(new BorderLayout());
        this.voltar = voltar;
        this.produtos = produtos;
        this.parametros = parametros;
        setOpaque(false);

        Cartao moldura = new Cartao(new BorderLayout());
        moldura.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));

        areaPasso.setOpaque(false);
        areaPasso.setBorder(BorderFactory.createEmptyBorder(Tema.SP_8, Tema.SP_8, Tema.SP_8, Tema.SP_8));
        moldura.add(Blocos.rolavel(areaPasso), BorderLayout.CENTER);
        moldura.add(criarColunaResumo(), BorderLayout.EAST);
        add(moldura, BorderLayout.CENTER);
        moldura.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean agoraEstreita = moldura.getWidth() < LARGURA_DA_TELA_ESTREITA;
                if (agoraEstreita != estreita) {
                    estreita = agoraEstreita;
                    colunaResumo.setPreferredSize(new Dimension(
                            estreita ? LARGURA_DO_RESUMO_ESTREITO : LARGURA_DO_RESUMO, 0));
                    if (passo == 2) {
                        irParaPasso(2);
                    }
                    moldura.revalidate();
                }
            }
        });

        continuar.addActionListener(e -> proximoPasso());
        campoSinal.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { lerSinal(); }
            @Override public void removeUpdate(DocumentEvent e) { lerSinal(); }
            @Override public void changedUpdate(DocumentEvent e) { lerSinal(); }
        });
        irParaPasso(1);
    }

    /**
     * Busca no servidor o catálogo e a regra do sinal e redesenha o passo atual. Os itens já
     * escolhidos continuam, com o preço atualizado; os produtos que saíram do catálogo saem do
     * pedido.
     */
    public void carregar() {
        if (carregando) {
            return;
        }
        carregando = true;
        falhaAoCarregar = null;
        irParaPasso(passo);
        new SwingWorker<Carga, Void>() {
            @Override
            protected Carga doInBackground() throws Exception {
                return new Carga(produtos.listarProdutos(), parametros.buscarParametrosDoPedido());
            }

            @Override
            protected void done() {
                carregando = false;
                try {
                    Carga carga = get();
                    catalogo.clear();
                    catalogo.addAll(carga.catalogo());
                    regras = carga.regras();
                    Map<ProdutoDTO, Integer> atualizadas = manterNoCatalogo(quantidades, catalogo);
                    quantidades.clear();
                    quantidades.putAll(atualizadas);
                } catch (ExecutionException e) {
                    falhaAoCarregar = TelaPedidos.mensagemDeFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                irParaPasso(passo);
            }
        }.execute();
    }

    private record Carga(List<ProdutoDTO> catalogo, ParametrosDoPedidoDTO regras) { }

    // ------------------------------------------------------------------
    // Estrutura
    // ------------------------------------------------------------------

    /**
     * O que vai à direita do cabeçalho da página enquanto o novo pedido está aberto:
     * os 3 passos e o botão para descartar. Assim o cabeçalho de cima é o único
     * (sem uma segunda barra de título dentro da tela).
     *
     * @return os passos e o botão "Descartar"
     */
    public JComponent controlesDoCabecalho() {
        Botao descartar = new Botao("Descartar", Icone.X, Botao.Estilo.SECUNDARIO);
        descartar.setToolTipText("Fechar sem registrar o pedido");
        descartar.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this, "Descartar o novo pedido? O que foi preenchido será perdido.",
                    "Descartar novo pedido", JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.YES_OPTION) {
                limpar();
                voltar.run();
            }
        });
        JPanel alinhar = new JPanel(new java.awt.GridBagLayout()); // centraliza os passos na altura do botão
        alinhar.setOpaque(false);
        alinhar.add(passos);
        return Blocos.linha(Tema.SP_5, alinhar, descartar);
    }

    private JComponent criarColunaResumo() {
        resumo.setOpaque(false);
        resumo.setLayout(new BoxLayout(resumo, BoxLayout.Y_AXIS));
        JPanel coluna = new JPanel(new BorderLayout(0, Tema.SP_4));
        colunaResumo = coluna;
        coluna.setBackground(Tema.SUPERFICIE);
        coluna.setPreferredSize(new Dimension(LARGURA_DO_RESUMO, 0));
        coluna.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Tema.BORDA),
                BorderFactory.createEmptyBorder(Tema.SP_6, Tema.SP_6, Tema.SP_6, Tema.SP_6)));
        coluna.add(Blocos.rolavel(resumo), BorderLayout.CENTER);
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.add(continuar, BorderLayout.CENTER);
        coluna.add(rodape, BorderLayout.SOUTH);
        return coluna;
    }

    private void irParaPasso(int novo) {
        passo = novo;
        passos.setAtual(novo);
        areaPasso.removeAll();
        areaPasso.add(switch (novo) {
            case 1 -> passoCliente();
            case 2 -> passoItens();
            default -> passoEntregaPagamento();
        }, BorderLayout.NORTH);
        continuar.setText(switch (novo) {
            case 1 -> "Continuar para itens";
            case 2 -> "Continuar para entrega";
            default -> "Registrar pedido";
        });
        continuar.setIcon((novo < 3 ? Icone.ARROW_RIGHT : Icone.CHECK).icone(16));
        continuar.setHorizontalTextPosition(novo < 3 ? JButton.LEFT : JButton.RIGHT);
        atualizarResumo();
        areaPasso.revalidate();
        areaPasso.repaint();
    }

    private void proximoPasso() {
        if (passo == 1 && cliente == null) {
            return;
        }
        if (passo == 2 && quantidades.isEmpty()) {
            return;
        }
        if (passo < 3) {
            irParaPasso(passo + 1);
            return;
        }
        String situacao = exigeSinal(tipoPedido, total(), regras) && sinalRecebido.compareTo(sinalMinimo()) < 0
                ? "Ele ficaria aguardando pagamento até o sinal mínimo de " + Formatos.moeda(sinalMinimo())
                        + " ser pago (RN02)."
                : "Ele já poderia ir para a cozinha.";
        JOptionPane.showMessageDialog(this, "O pedido ainda não pode ser gravado: o servidor precisa do cliente "
                        + "cadastrado, e a busca de clientes pela rede (M04) ainda não está pronta.\n\n"
                        + "Total conferido: " + Formatos.moeda(total()) + ". " + situacao,
                "Registro ainda não disponível", JOptionPane.INFORMATION_MESSAGE);
    }

    private void limpar() {
        cliente = null;
        telefoneDigitado = "";
        cadastrando = false;
        quantidades.clear();
        tipoPedido = TipoPedido.BALCAO;
        entrega = true;
        campoSinal.setText("");
        campoObservacao.setText("");
        sinalRecebido = BigDecimal.ZERO;
        irParaPasso(1);
    }

    // ------------------------------------------------------------------
    // Passo 1: cliente
    // ------------------------------------------------------------------

    private JComponent passoCliente() {
        JTextField telefone = Digitacao.telefone(Campos.busca("(11) 90000-0000", 300));
        telefone.setText(telefoneDigitado);
        Botao cadastrarNovo = new Botao("Cadastrar cliente novo", Icone.USER_PLUS, Botao.Estilo.SECUNDARIO);
        cadastrarNovo.addActionListener(e -> {
            cadastrando = true;
            irParaPasso(1);
        });

        JPanel lista = Blocos.coluna(Tema.SP_3);
        Runnable mostrarLista = () -> {
            lista.removeAll();
            telefoneDigitado = telefone.getText().trim();
            String digitos = telefoneDigitado.replaceAll("\\D", "");
            boolean achou = false;
            if (cliente != null && cliente.novo()) { // cliente que acabou de ser cadastrado aparece primeiro
                lista.add(cartaoCliente(cliente));
                lista.add(Box.createVerticalStrut(Tema.SP_3));
            }
            boolean naoAchouTelefone = digitos.length() >= 10 && CLIENTES_RECENTES.stream()
                    .noneMatch(c -> c.telefone().replaceAll("\\D", "").contains(digitos));
            if ((cadastrando || naoAchouTelefone) && (cliente == null || !cliente.novo())) {
                lista.add(cartaoCadastro(naoAchouTelefone));
                lista.add(Box.createVerticalStrut(Tema.SP_5));
            }
            lista.add(Blocos.rotuloSecao("Clientes já cadastrados"));
            lista.add(Box.createVerticalStrut(Tema.SP_2));
            for (Cliente c : CLIENTES_RECENTES) {
                if (digitos.isEmpty() || c.telefone().replaceAll("\\D", "").contains(digitos)) {
                    lista.add(cartaoCliente(c));
                    lista.add(Box.createVerticalStrut(Tema.SP_3));
                    achou = true;
                }
            }
            if (!achou) {
                lista.add(Blocos.texto("Nenhum cliente cadastrado com esse telefone.", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3));
            }
            for (java.awt.Component comp : lista.getComponents()) {
                ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
            }
            lista.revalidate();
            lista.repaint();
        };
        telefone.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { mostrarLista.run(); }
            @Override public void removeUpdate(DocumentEvent e) { mostrarLista.run(); }
            @Override public void changedUpdate(DocumentEvent e) { mostrarLista.run(); }
        });
        mostrarLista.run();

        return Blocos.coluna(Tema.SP_2,
                Blocos.texto("Quem é o cliente?", Tema.Peso.SEMINEGRITO, Tema.FS_H1 + 2, Tema.TEXTO_1),
                Blocos.texto("Busque pelo telefone. Cliente que ainda não existe: cadastre só com nome e telefone.",
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2),
                (JComponent) Box.createVerticalStrut(Tema.SP_5),
                Campos.rotulo("Telefone do cliente"),
                Blocos.linha(Tema.SP_3, telefone, cadastrarNovo),
                (JComponent) Box.createVerticalStrut(Tema.SP_5),
                lista);
    }

    private JComponent cartaoCliente(Cliente c) {
        boolean escolhido = c.equals(cliente);
        Cartao cartao = new Cartao(new BorderLayout(Tema.SP_4, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (escolhido) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Tema.ACAO_PRIMARIA);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 22, 22);
                    g2.dispose();
                }
            }
        };
        cartao.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        cartao.add(new Avatar(c.nome(), 40), BorderLayout.WEST);
        cartao.add(Blocos.coluna(2,
                Blocos.texto(c.nome(), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1, Tema.TEXTO_1),
                Blocos.texto(c.telefone() + " · " + c.detalhe(), Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)), BorderLayout.CENTER);
        if (escolhido) {
            JPanel direita = Blocos.linha(Tema.SP_3);
            if (c.novo()) {
                direita.add(new SeloStatus("Cliente novo", SeloStatus.Tom.VERDE, Icone.USER_PLUS));
                direita.add(Box.createHorizontalStrut(Tema.SP_3));
            }
            direita.add(Icone.CIRCLE_CHECK.rotulo(20, Tema.ACAO_PRIMARIA));
            JPanel centralizar = new JPanel(new java.awt.GridBagLayout());
            centralizar.setOpaque(false);
            centralizar.add(direita);
            cartao.add(centralizar, BorderLayout.EAST);
        }
        cartao.setMaximumSize(new Dimension(640, 72));
        cartao.setPreferredSize(new Dimension(560, 72));
        cartao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        cartao.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cliente = c;
                irParaPasso(1);
            }
        });
        return cartao;
    }

    /**
     * Cartão de cadastro de cliente novo: deixa claro que um cadastro está sendo incluído,
     * com nome e telefone (os dois obrigatórios). O cliente entra junto com o pedido (RN09:
     * o telefone identifica o cliente).
     */
    private JComponent cartaoCadastro(boolean telefoneNaoEncontrado) {
        JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(), "Nome do cliente"), TAMANHO_DO_NOME);
        JTextField fone = Digitacao.telefone(Campos.estilizar(new JTextField(telefoneDigitado), "(11) 90000-0000"));
        nome.setPreferredSize(new Dimension(300, Tema.ALTURA_CONTROLE));
        fone.setPreferredSize(new Dimension(200, Tema.ALTURA_CONTROLE));
        JLabel erro = Blocos.texto(" ", Tema.Peso.MEDIO, Tema.FS_PEQUENO, Tema.ACAO_PERIGO);

        Botao salvar = new Botao("Cadastrar e usar neste pedido", Icone.CHECK, Botao.Estilo.PRIMARIO);
        salvar.addActionListener(e -> {
            nome.putClientProperty("JComponent.outline", null);
            fone.putClientProperty("JComponent.outline", null);
            if (nome.getText().isBlank()) {
                nome.putClientProperty("JComponent.outline", "error");
                erro.setText("Preencha o nome do cliente.");
                nome.requestFocusInWindow();
                return;
            }
            String problemaNoFone = Documentos.problemaNoTelefone(fone.getText());
            if (problemaNoFone != null) {
                fone.putClientProperty("JComponent.outline", "error");
                erro.setText(problemaNoFone);
                fone.requestFocusInWindow();
                return;
            }
            cliente = new Cliente(nome.getText().trim(), fone.getText().trim(), "cadastrado agora", true);
            cadastrando = false;
            irParaPasso(1);
        });
        Botao cancelar = new Botao("Cancelar", Botao.Estilo.SECUNDARIO);
        cancelar.addActionListener(e -> {
            cadastrando = false;
            telefoneDigitado = "";
            irParaPasso(1);
        });

        JLabel titulo = Blocos.texto("Cadastrar cliente novo", Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1);
        titulo.setIcon(Icone.USER_PLUS.icone(20, Tema.ACAO_PRIMARIA));
        titulo.setIconTextGap(Tema.SP_2);
        String explicacao = telefoneNaoEncontrado
                ? "Esse telefone ainda não está no sistema. Preencha o nome para incluir o cliente."
                : "Preencha nome e telefone. O cliente fica cadastrado e já entra neste pedido.";

        Cartao c = new Cartao(null) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.VERDE_AGUA_50);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g2.setColor(Tema.ACAO_PRIMARIA);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g2.dispose();
            }
        };
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(titulo);
        c.add(Box.createVerticalStrut(4));
        c.add(Blocos.texto(explicacao, Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
        c.add(Box.createVerticalStrut(Tema.SP_4));
        c.add(Blocos.linha(Tema.SP_3,
                Blocos.coluna(6, Campos.rotulo("Nome *"), nome),
                Blocos.coluna(6, Campos.rotulo("Telefone *"), fone)));
        c.add(Box.createVerticalStrut(6));
        c.add(erro);
        c.add(Box.createVerticalStrut(6));
        c.add(Blocos.linha(Tema.SP_3, salvar, cancelar));
        for (java.awt.Component comp : c.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        c.setMaximumSize(new Dimension(640, c.getPreferredSize().height));
        javax.swing.SwingUtilities.invokeLater(nome::requestFocusInWindow);
        return c;
    }

    // ------------------------------------------------------------------
    // Passo 2: itens
    // ------------------------------------------------------------------

    private JComponent passoItens() {
        JPanel grade = new JPanel(new GridLayout(0, estreita ? 1 : 2, Tema.SP_3, Tema.SP_3));
        grade.setOpaque(false);
        for (ProdutoDTO p : catalogo) {
            grade.add(cartaoProduto(p));
        }
        grade.setMaximumSize(new Dimension(820, grade.getPreferredSize().height));

        Segmentado tipo = new Segmentado(t -> {
            tipoPedido = t.equals(ROTULO_ENCOMENDA) ? TipoPedido.ENCOMENDA : TipoPedido.BALCAO;
            atualizarResumo();
        }, ROTULO_BALCAO, ROTULO_ENCOMENDA);
        tipo.selecionar(tipoPedido == TipoPedido.ENCOMENDA ? ROTULO_ENCOMENDA : ROTULO_BALCAO);

        return Blocos.coluna(Tema.SP_2,
                Blocos.texto("O que vai no pedido?", Tema.Peso.SEMINEGRITO, Tema.FS_H1 + 2, Tema.TEXTO_1),
                Blocos.texto("Toque em + para somar. Adicionais têm preço e consomem insumo; remover ingrediente não muda o preço (RN07).",
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2),
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                Campos.rotulo("Tipo do pedido"), tipo,
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                situacaoDoCatalogo(),
                grade,
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                Campos.rotulo("Ingrediente removido ou restrição alimentar"), limitar(campoObservacao, 520));
    }

    private JComponent situacaoDoCatalogo() {
        if (carregando) {
            return Blocos.texto("Buscando os produtos no servidor...", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2);
        }
        if (falhaAoCarregar != null) {
            Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível buscar os produtos.", falhaAoCarregar,
                    "Tentar de novo");
            alerta.getBotao().addActionListener(e -> carregar());
            return alerta;
        }
        if (catalogo.isEmpty()) {
            return Blocos.texto("Nenhum produto cadastrado no servidor.", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2);
        }
        return (JComponent) Box.createVerticalStrut(0);
    }

    private JComponent cartaoProduto(ProdutoDTO p) {
        int qtd = quantidades.getOrDefault(p, 0);
        JLabel numero = Blocos.texto(String.valueOf(qtd), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1);
        Botao menos = new Botao("", Icone.MINUS, Botao.Estilo.SECUNDARIO).pequeno();
        Botao mais = new Botao("", Icone.PLUS, qtd > 0 ? Botao.Estilo.PRIMARIO : Botao.Estilo.SECUNDARIO).pequeno();
        menos.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        mais.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        menos.setEnabled(qtd > 0);
        menos.addActionListener(e -> mudarQuantidade(p, -1));
        mais.addActionListener(e -> mudarQuantidade(p, +1));

        Cartao c = new Cartao(new BorderLayout(Tema.SP_3, 0));
        c.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 14));
        c.add(Blocos.coluna(2,
                Blocos.texto(p.nome(), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1),
                Blocos.texto(Formatos.moeda(p.precoUnitario()), Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)),
                BorderLayout.CENTER);
        JPanel controle = Blocos.linha(Tema.SP_2, menos, numero, mais);
        JPanel centralizar = new JPanel(new java.awt.GridBagLayout());
        centralizar.setOpaque(false);
        centralizar.add(controle);
        c.add(centralizar, BorderLayout.EAST);
        return c;
    }

    private void mudarQuantidade(ProdutoDTO p, int delta) {
        int nova = quantidades.getOrDefault(p, 0) + delta;
        if (nova <= 0) {
            quantidades.remove(p);
        } else {
            quantidades.put(p, nova);
        }
        irParaPasso(2);
    }

    // ------------------------------------------------------------------
    // Passo 3: entrega e pagamento
    // ------------------------------------------------------------------

    private JComponent passoEntregaPagamento() {
        Segmentado comoEntrega = new Segmentado(t -> {
            entrega = t.equals(ROTULO_ENTREGA);
            campoEndereco.setEnabled(entrega);
            atualizarResumo();
        }, ROTULO_ENTREGA, ROTULO_RETIRADA);
        comoEntrega.selecionar(entrega ? ROTULO_ENTREGA : ROTULO_RETIRADA);
        campoEndereco.setEnabled(entrega);

        JComboBox<String> forma = new JComboBox<>(Arrays.stream(FormaPagamento.values())
                .map(FormaPagamento::getNomeExibicao).toArray(String[]::new));
        forma.setPreferredSize(new Dimension(240, Tema.ALTURA_CONTROLE));
        forma.setMaximumSize(new Dimension(240, Tema.ALTURA_CONTROLE));

        return Blocos.coluna(Tema.SP_2,
                Blocos.texto("Entrega e pagamento", Tema.Peso.SEMINEGRITO, Tema.FS_H1 + 2, Tema.TEXTO_1),
                Blocos.texto("O sinal mínimo aparece no resumo, pela regra configurada no servidor.",
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2),
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                comoEntrega,
                (JComponent) Box.createVerticalStrut(Tema.SP_3),
                Campos.rotulo("Endereço de entrega"), limitar(campoEndereco, 520),
                (JComponent) Box.createVerticalStrut(Tema.SP_5),
                Blocos.rotuloSecao("Pagamento"),
                (JComponent) Box.createVerticalStrut(Tema.SP_2),
                Blocos.linha(Tema.SP_3,
                        Blocos.coluna(6, Campos.rotulo("Forma"), forma),
                        Blocos.coluna(6, Campos.rotulo("Sinal recebido agora (R$)"), limitar(campoSinal, 200))));
    }

    private void lerSinal() {
        try {
            String t = campoSinal.getText().trim().replace(".", "").replace(',', '.');
            sinalRecebido = t.isEmpty() ? BigDecimal.ZERO : new BigDecimal(t);
        } catch (NumberFormatException e) {
            sinalRecebido = BigDecimal.ZERO;
        }
        atualizarResumo();
    }

    // ------------------------------------------------------------------
    // Resumo (coluna da direita)
    // ------------------------------------------------------------------

    private BigDecimal total() {
        return total(quantidades);
    }

    private BigDecimal sinalMinimo() {
        return sinalMinimo(tipoPedido, total(), regras);
    }

    /**
     * Soma os itens escolhidos, como o servidor calcula o total do pedido.
     *
     * @param quantidades quantas unidades de cada produto
     * @return a soma de preço × quantidade
     */
    static BigDecimal total(Map<ProdutoDTO, Integer> quantidades) {
        BigDecimal soma = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Map.Entry<ProdutoDTO, Integer> e : quantidades.entrySet()) {
            soma = soma.add(e.getKey().precoUnitario().multiply(BigDecimal.valueOf(e.getValue())));
        }
        return soma;
    }

    /**
     * Diz se o pedido precisa de sinal antes da cozinha (RN02), pela mesma regra do servidor: é
     * encomenda e o total chega ao valor mínimo da grande encomenda.
     *
     * @param tipo   balcão ou encomenda
     * @param total  o total do pedido
     * @param regras os parâmetros do servidor, ou {@code null} se ainda não chegaram
     * @return {@code true} se exige sinal; {@code false} também enquanto a regra não chegou
     */
    static boolean exigeSinal(TipoPedido tipo, BigDecimal total, ParametrosDoPedidoDTO regras) {
        return regras != null && tipo == TipoPedido.ENCOMENDA
                && total.compareTo(regras.valorMinimoGrandeEncomenda()) >= 0;
    }

    /**
     * Calcula o sinal mínimo do pedido, com 2 casas, como o servidor.
     *
     * @param tipo   balcão ou encomenda
     * @param total  o total do pedido
     * @param regras os parâmetros do servidor, ou {@code null} se ainda não chegaram
     * @return o percentual do sinal sobre o total, ou zero se o pedido não exige sinal
     */
    static BigDecimal sinalMinimo(TipoPedido tipo, BigDecimal total, ParametrosDoPedidoDTO regras) {
        if (!exigeSinal(tipo, total, regras)) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return total.multiply(regras.percentualSinal()).divide(CEM, 2, RoundingMode.HALF_UP);
    }

    /**
     * A frase da regra do sinal que aparece no resumo, abaixo do sinal mínimo.
     *
     * @param tipo   balcão ou encomenda
     * @param total  o total do pedido
     * @param regras os parâmetros do servidor, ou {@code null} se ainda não chegaram
     * @return a regra que vale para este pedido
     */
    static String textoDaRegra(TipoPedido tipo, BigDecimal total, ParametrosDoPedidoDTO regras) {
        if (regras == null) {
            return "Regra do sinal ainda não carregada do servidor";
        }
        if (exigeSinal(tipo, total, regras)) {
            return "Encomenda: exige " + regras.percentualSinal().stripTrailingZeros().toPlainString().replace('.', ',')
                    + "% antes da cozinha (RN02)";
        }
        if (tipo == TipoPedido.BALCAO) {
            return "Pedido de balcão não exige sinal";
        }
        return "Encomenda a partir de " + Formatos.moeda(regras.valorMinimoGrandeEncomenda()) + " exige sinal";
    }

    /**
     * Refaz os itens escolhidos com o catálogo novo do servidor: cada produto que continua no
     * catálogo fica com a mesma quantidade e o preço novo; os que saíram são tirados.
     *
     * @param escolhidas as quantidades escolhidas até agora
     * @param catalogo   os produtos que o servidor devolveu
     * @return as quantidades sobre os produtos do catálogo novo, na mesma ordem
     */
    static Map<ProdutoDTO, Integer> manterNoCatalogo(Map<ProdutoDTO, Integer> escolhidas, List<ProdutoDTO> catalogo) {
        Map<Integer, ProdutoDTO> porId = new HashMap<>();
        for (ProdutoDTO p : catalogo) {
            porId.put(p.id(), p);
        }
        Map<ProdutoDTO, Integer> atualizadas = new LinkedHashMap<>();
        for (Map.Entry<ProdutoDTO, Integer> e : escolhidas.entrySet()) {
            ProdutoDTO atual = porId.get(e.getKey().id());
            if (atual != null) {
                atualizadas.put(atual, e.getValue());
            }
        }
        return atualizadas;
    }

    private void atualizarResumo() {
        resumo.removeAll();
        resumo.add(Blocos.texto("Resumo do pedido", Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1));
        resumo.add(Box.createVerticalStrut(Tema.SP_5));
        resumo.add(Blocos.rotuloSecao("Cliente"));
        resumo.add(Box.createVerticalStrut(4));
        resumo.add(Blocos.texto(cliente == null ? "Nenhum cliente" : cliente.nome(), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1,
                cliente == null ? Tema.TEXTO_3 : Tema.TEXTO_1));
        if (cliente != null && cliente.novo()) {
            resumo.add(Box.createVerticalStrut(4));
            resumo.add(Blocos.linha(0, new SeloStatus("Cliente novo · " + cliente.telefone(), SeloStatus.Tom.VERDE, Icone.USER_PLUS)));
        }
        resumo.add(Box.createVerticalStrut(Tema.SP_4));
        resumo.add(Blocos.rotuloSecao("Itens"));
        resumo.add(Box.createVerticalStrut(4));
        if (quantidades.isEmpty()) {
            resumo.add(Blocos.texto("Nenhum item ainda", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3));
        }
        for (Map.Entry<ProdutoDTO, Integer> e : quantidades.entrySet()) {
            resumo.add(Blocos.linhaValor(e.getValue() + "× " + e.getKey().nome(),
                    Formatos.moeda(e.getKey().precoUnitario().multiply(BigDecimal.valueOf(e.getValue()))), false));
        }
        resumo.add(Box.createVerticalStrut(Tema.SP_4));
        resumo.add(Blocos.rotuloSecao("Entrega"));
        resumo.add(Box.createVerticalStrut(4));
        resumo.add(Blocos.texto(passo < 3 ? "A definir" : entrega ? ROTULO_ENTREGA : ROTULO_RETIRADA,
                Tema.Peso.REGULAR, Tema.FS_CORPO, passo < 3 ? Tema.TEXTO_3 : Tema.TEXTO_1));
        resumo.add(Box.createVerticalStrut(Tema.SP_5));
        resumo.add(Blocos.divisoria());
        resumo.add(Box.createVerticalStrut(Tema.SP_4));
        resumo.add(Blocos.esquerdaDireita(Blocos.texto("Total", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1),
                Blocos.texto(Formatos.moeda(total()), Tema.Peso.SEMINEGRITO, 24f, Tema.TEXTO_1)));
        resumo.add(Box.createVerticalStrut(Tema.SP_4));
        resumo.add(caixaSinal());

        for (java.awt.Component c : resumo.getComponents()) {
            if (c instanceof JComponent j) {
                j.setAlignmentX(LEFT_ALIGNMENT);
                if (j instanceof JPanel) {
                    j.setMaximumSize(new Dimension(Integer.MAX_VALUE, j.getPreferredSize().height));
                }
            }
        }
        boolean pode = switch (passo) {
            case 1 -> cliente != null;
            case 2 -> !quantidades.isEmpty() && regras != null;
            default -> true;
        };
        continuar.setEnabled(pode);
        resumo.revalidate();
        resumo.repaint();
    }

    private JComponent caixaSinal() {
        boolean grande = exigeSinal(tipoPedido, total(), regras);
        Cartao caixa = new Cartao(null);
        caixa.setLayout(new BoxLayout(caixa, BoxLayout.Y_AXIS));
        caixa.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel regra = Blocos.texto(textoDaRegra(tipoPedido, total(), regras), Tema.Peso.REGULAR, Tema.FS_LEGENDA,
                Tema.TEXTO_3);
        caixa.add(Blocos.linhaValor("Sinal mínimo exigido", grande ? Formatos.moeda(sinalMinimo()) : "Não exige", false));
        caixa.add(regra);
        caixa.add(Box.createVerticalStrut(Tema.SP_2));
        caixa.add(Blocos.linhaValor("Sinal recebido", Formatos.moeda(sinalRecebido), false));
        caixa.add(Box.createVerticalStrut(Tema.SP_2));
        caixa.add(Blocos.divisoria());
        caixa.add(Box.createVerticalStrut(Tema.SP_2));
        caixa.add(Blocos.linhaValor("Saldo devedor", Formatos.moeda(total().subtract(sinalRecebido).max(BigDecimal.ZERO)), true));
        if (grande && passo == 3 && sinalRecebido.compareTo(sinalMinimo()) < 0) {
            caixa.add(Box.createVerticalStrut(Tema.SP_2));
            caixa.add(Blocos.texto("Sem o sinal, o pedido não vai para a cozinha", Tema.Peso.MEDIO, Tema.FS_LEGENDA,
                    Tema.ACAO_PERIGO));
        }
        for (java.awt.Component c : caixa.getComponents()) {
            if (c instanceof JComponent j) {
                j.setAlignmentX(LEFT_ALIGNMENT);
            }
        }
        return caixa;
    }

    private static JComponent limitar(JComponent campo, int largura) {
        campo.setPreferredSize(new Dimension(largura, Tema.ALTURA_CONTROLE));
        campo.setMaximumSize(new Dimension(largura, Tema.ALTURA_CONTROLE));
        return campo;
    }

    // ------------------------------------------------------------------

    /** Os 3 passos no topo: o atual fica azul-marinho. */
    private static final class Passos extends JComponent {

        private static final String[] NOMES = {"Cliente", "Itens", "Entrega e pagamento"};
        private int atual = 1;

        Passos() {
            setPreferredSize(new Dimension(440, 36));
        }

        void setAtual(int atual) {
            this.atual = atual;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int x = 0;
            int h = getHeight();
            for (int i = 0; i < NOMES.length; i++) {
                int n = i + 1;
                boolean ativo = n == atual;
                boolean feito = n < atual;
                g2.setFont(Tema.fonte(ativo ? Tema.Peso.SEMINEGRITO : Tema.Peso.MEDIO, Tema.FS_CORPO));
                FontMetrics fm = g2.getFontMetrics();
                int largura = 8 + 22 + 8 + fm.stringWidth(NOMES[i]) + 14;
                if (ativo) {
                    g2.setColor(Tema.AZUL_MARINHO_900);
                    g2.fillRoundRect(x, 0, largura, h, h, h);
                }
                g2.setColor(ativo ? Color.WHITE : feito ? new Color(0xDCFCE7) : Tema.SUPERFICIE_SUAVE);
                g2.fillOval(x + 8, (h - 22) / 2, 22, 22);
                g2.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_LEGENDA));
                FontMetrics fmn = g2.getFontMetrics();
                if (feito) {
                    Icone.CHECK.icone(14, new Color(0x166534)).paintIcon(this, g2, x + 8 + 4, (h - 14) / 2);
                } else {
                    g2.setColor(ativo ? Tema.AZUL_MARINHO_900 : Tema.TEXTO_2);
                    String num = String.valueOf(n);
                    g2.drawString(num, x + 8 + (22 - fmn.stringWidth(num)) / 2, (h - fmn.getHeight()) / 2 + fmn.getAscent());
                }
                g2.setFont(Tema.fonte(ativo ? Tema.Peso.SEMINEGRITO : Tema.Peso.MEDIO, Tema.FS_CORPO));
                g2.setColor(ativo ? Color.WHITE : Tema.TEXTO_2);
                g2.drawString(NOMES[i], x + 38, (h - fm.getHeight()) / 2 + fm.getAscent());
                x += largura;
                if (i < NOMES.length - 1) {
                    Icone.CHEVRON_RIGHT.icone(14, Tema.TEXTO_3).paintIcon(this, g2, x + 4, (h - 14) / 2);
                    x += 22;
                }
            }
            g2.dispose();
        }
    }
}

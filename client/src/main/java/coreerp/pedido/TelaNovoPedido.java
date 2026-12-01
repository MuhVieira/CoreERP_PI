package coreerp.pedido;

import coreerp.cliente.ClienteDTO;
import coreerp.cliente.ClienteRemoto;
import coreerp.cliente.EnderecoDTO;
import coreerp.cliente.NovoClienteDTO;
import coreerp.cliente.NovoEnderecoDTO;
import coreerp.comum.Documentos;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.NovoPagamentoDTO;
import coreerp.pagamento.PagamentoRemoto;
import coreerp.pagamento.TipoPagamento;
import coreerp.parametro.ParametroRemoto;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.principal.ConexaoHost;
import coreerp.configuracao.AbaAdicionais;
import coreerp.produto.AdicionalDTO;
import coreerp.produto.ItemDaFichaDTO;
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
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;

/**
 * Novo pedido em 3 passos (prancheta 3 do design): Cliente → Itens → Entrega e pagamento,
 * com o resumo fixo à direita mostrando total, sinal mínimo (RN02) e saldo.
 *
 * <p>O catálogo vem do {@link ProdutoRemoto}, a regra do sinal do {@link ParametroRemoto} e os
 * clientes do {@link ClienteRemoto}, os três buscados no servidor em {@link #carregar()}, cada vez
 * que o novo pedido abre. A regra do sinal é a mesma do servidor: a encomenda com total a partir
 * do valor mínimo exige o percentual configurado pelo gerente; o pedido de balcão não exige sinal.
 * O total é a soma dos itens, como no servidor (não há taxa de entrega no banco).</p>
 *
 * <p>O cliente é identificado pelo telefone (RF11, RN09). O cliente que ainda não existe é
 * cadastrado na hora, com nome, CPF ou CNPJ e telefone, e na entrega o endereço é escolhido entre
 * os do cliente ou adicionado. "Registrar pedido" grava o pedido pelo {@link PedidoRemoto} e, se
 * houve sinal, o pagamento pelo {@link PagamentoRemoto}.</p>
 */
public class TelaNovoPedido extends JPanel {

    private static final BigDecimal CEM = new BigDecimal("100");
    private static final int CLIENTES_SEM_BUSCA = 5;
    private static final int CLIENTES_NA_BUSCA = 20;
    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DA_RUA = 120;
    private static final int TAMANHO_DO_NUMERO = 10;
    private static final int TAMANHO_DO_COMPLEMENTO = 80;
    private static final int TAMANHO_DO_BAIRRO = 80;
    private static final int TAMANHO_DA_CIDADE = 80;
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
    private final ClienteRemoto clientes;
    private final PedidoRemoto pedidos;
    private final PagamentoRemoto pagamentos;
    private final List<ProdutoDTO> catalogo = new ArrayList<>();
    private final List<ClienteDTO> cadastrados = new ArrayList<>();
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
    private ClienteDTO cliente;
    private int idClienteNovo;
    private final Map<ProdutoDTO, Integer> quantidades = new LinkedHashMap<>();
    private final List<AdicionalDTO> cardapio = new ArrayList<>();
    private final Map<Integer, Set<Integer>> adicionaisDoItem = new HashMap<>();
    private final Map<Integer, Map<Integer, String>> removidosDoItem = new HashMap<>();
    private TipoPedido tipoPedido = TipoPedido.BALCAO;
    private boolean entrega = true;
    private EnderecoDTO enderecoEscolhido;
    private boolean adicionandoEndereco;
    private FormaPagamento formaPagamento = FormaPagamento.PIX;
    private boolean gravando;
    private BigDecimal sinalRecebido = BigDecimal.ZERO;
    private final JTextField campoSinal = Digitacao.valor(Campos.estilizar(new JTextField(), "0,00"));
    private final JTextField campoDataEntrega = Digitacao.data(Campos.estilizar(new JTextField(), "dd/mm/aaaa"));
    private final JTextField campoHoraEntrega = Digitacao.hora(Campos.estilizar(new JTextField(), "hh:mm"));
    private final JTextField campoObservacao = Digitacao.limitar(
            Campos.estilizar(new JTextField(), "ex.: sem coco, alergia a amendoim"), TAMANHO_DA_OBSERVACAO);
    private JPanel colunaResumo;
    private boolean estreita;

    /**
     * Cria a tela de novo pedido, com o catálogo, a regra do sinal e os clientes do servidor.
     *
     * @param voltar o que fazer ao fechar ou terminar (volta para a lista)
     */
    public TelaNovoPedido(Runnable voltar) {
        this(voltar, ConexaoHost.produtos(), ConexaoHost.parametros(), ConexaoHost.clientes(),
                ConexaoHost.pedidos(), ConexaoHost.pagamentos());
    }

    /**
     * Cria a tela de novo pedido com os contratos informados.
     *
     * @param voltar     o que fazer ao fechar ou terminar (volta para a lista)
     * @param produtos   de onde vem o catálogo
     * @param parametros de onde vem a regra do sinal (RN02)
     * @param clientes   de onde vêm os clientes, o cadastro rápido e o endereço novo
     * @param pedidos    onde o pedido é registrado
     * @param pagamentos onde o sinal recebido é registrado
     */
    public TelaNovoPedido(Runnable voltar, ProdutoRemoto produtos, ParametroRemoto parametros, ClienteRemoto clientes,
                          PedidoRemoto pedidos, PagamentoRemoto pagamentos) {
        super(new BorderLayout());
        this.voltar = voltar;
        this.produtos = produtos;
        this.parametros = parametros;
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.pagamentos = pagamentos;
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
        DocumentListener aoDigitarAData = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { atualizarResumo(); }
            @Override public void removeUpdate(DocumentEvent e) { atualizarResumo(); }
            @Override public void changedUpdate(DocumentEvent e) { atualizarResumo(); }
        };
        campoDataEntrega.getDocument().addDocumentListener(aoDigitarAData);
        campoHoraEntrega.getDocument().addDocumentListener(aoDigitarAData);
        irParaPasso(1);
    }

    /**
     * Busca no servidor o catálogo, a regra do sinal e os clientes e redesenha o passo atual. Os
     * itens já escolhidos continuam, com o preço atualizado; os produtos que saíram do catálogo
     * saem do pedido. O cliente escolhido continua, com os dados atualizados.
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
                return new Carga(produtos.listarProdutos(), parametros.buscarParametrosDoPedido(),
                        clientes.listarClientes(), produtos.listarAdicionais());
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
                    cardapio.clear();
                    cardapio.addAll(carga.adicionais());
                    manterPersonalizacoes();
                    cadastrados.clear();
                    cadastrados.addAll(carga.clientes());
                    if (cliente != null) {
                        escolherCliente(cadastrados.stream().filter(c -> c.id() == cliente.id()).findFirst().orElse(null));
                    }
                } catch (ExecutionException e) {
                    falhaAoCarregar = TelaPedidos.mensagemDeFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                irParaPasso(passo);
            }
        }.execute();
    }

    private record Carga(List<ProdutoDTO> catalogo, ParametrosDoPedidoDTO regras, List<ClienteDTO> clientes,
                         List<AdicionalDTO> adicionais) { }

    private record Registro(PedidoDTO pedido, String falhaNoPagamento) { }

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
        registrar();
    }

    /**
     * Grava o pedido no servidor e, se houve sinal, o pagamento. Se o pedido for recusado, a tela
     * continua como está para corrigir; se o pedido entrar e o pagamento não, o aviso diz para
     * registrar o pagamento pelo detalhe do pedido.
     */
    private void registrar() {
        if (gravando || cliente == null) {
            return;
        }
        List<NovoItemDTO> itens = new ArrayList<>();
        for (Map.Entry<ProdutoDTO, Integer> e : quantidades.entrySet()) {
            int id = e.getKey().id();
            itens.add(new NovoItemDTO(id, e.getValue(), null, List.copyOf(adicionaisDoItem.getOrDefault(id, Set.of())),
                    List.copyOf(removidosDoItem.getOrDefault(id, Map.of()).keySet())));
        }
        String observacao = campoObservacao.getText().isBlank() ? null : campoObservacao.getText().trim();
        NovoPedidoDTO novo = new NovoPedidoDTO(cliente.id(), tipoPedido,
                entrega ? FormaEntrega.ENTREGA : FormaEntrega.RETIRADA,
                entrega && enderecoEscolhido != null ? enderecoEscolhido.id() : 0,
                tipoPedido == TipoPedido.ENCOMENDA ? dataHoraCombinada() : null, observacao, itens);
        BigDecimal sinal = sinalRecebido;
        FormaPagamento forma = formaPagamento;
        boolean ficaSemSinal = exigeSinal(tipoPedido, total(), regras) && sinal.compareTo(sinalMinimo()) < 0;
        BigDecimal minimo = sinalMinimo();
        gravando = true;
        atualizarResumo();
        new SwingWorker<Registro, Void>() {
            @Override
            protected Registro doInBackground() throws Exception {
                PedidoDTO pedido = pedidos.registrar(novo);
                if (sinal.signum() <= 0) {
                    return new Registro(pedido, null);
                }
                try {
                    pagamentos.registrar(new NovoPagamentoDTO(pedido.id(), sinal, forma,
                            tipoDoPagamento(sinal, pedido.total()), null));
                    return new Registro(pedido, null);
                } catch (Exception e) {
                    return new Registro(pedido, TelaPedidos.mensagemDeFalha(e));
                }
            }

            @Override
            protected void done() {
                gravando = false;
                try {
                    Registro registro = get();
                    mostrarRegistrado(registro, sinal, ficaSemSinal, minimo);
                    limpar();
                    voltar.run();
                } catch (ExecutionException e) {
                    atualizarResumo();
                    JOptionPane.showMessageDialog(TelaNovoPedido.this, TelaPedidos.mensagemDeFalha(e.getCause()),
                            "Pedido não registrado", JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarRegistrado(Registro registro, BigDecimal sinal, boolean ficaSemSinal, BigDecimal minimo) {
        PedidoDTO pedido = registro.pedido();
        StringBuilder texto = new StringBuilder("Pedido #").append(pedido.id()).append(" de ").append(pedido.cliente())
                .append(" registrado: ").append(Formatos.moeda(pedido.total())).append('.');
        if (registro.falhaNoPagamento() != null) {
            texto.append("\n\nO pagamento de ").append(Formatos.moeda(sinal)).append(" não foi registrado: ")
                    .append(registro.falhaNoPagamento()).append("\nRegistre o pagamento pelo detalhe do pedido.");
            JOptionPane.showMessageDialog(this, texto.toString(), "Pedido registrado sem o pagamento",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (sinal.signum() > 0) {
            texto.append(" Pagamento de ").append(Formatos.moeda(sinal)).append(" registrado.");
        }
        texto.append(ficaSemSinal
                ? "\n\nEle fica aguardando pagamento até o sinal mínimo de " + Formatos.moeda(minimo) + " ser pago (RN02)."
                : "\n\nEle já pode ser liberado para a cozinha.");
        JOptionPane.showMessageDialog(this, texto.toString(), "Pedido registrado", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * O tipo do pagamento feito no registro do pedido, pela regra do servidor: quem paga o total
     * de uma vez paga integral; quem paga só uma parte paga sinal.
     *
     * @param valor o valor recebido agora
     * @param total o total do pedido
     * @return {@link TipoPagamento#INTEGRAL} se o valor cobre o total; senão {@link TipoPagamento#SINAL}
     */
    static TipoPagamento tipoDoPagamento(BigDecimal valor, BigDecimal total) {
        return valor.compareTo(total) >= 0 ? TipoPagamento.INTEGRAL : TipoPagamento.SINAL;
    }

    private void escolherCliente(ClienteDTO escolhido) {
        boolean outro = escolhido == null || cliente == null || escolhido.id() != cliente.id();
        cliente = escolhido;
        if (escolhido == null) {
            enderecoEscolhido = null;
            return;
        }
        if (outro || enderecoEscolhido == null || !escolhido.enderecos().contains(enderecoEscolhido)) {
            enderecoEscolhido = escolhido.enderecos().isEmpty() ? null : escolhido.enderecos().get(0);
        }
        if (outro) {
            adicionandoEndereco = false;
        }
    }

    private void limpar() {
        cliente = null;
        idClienteNovo = 0;
        enderecoEscolhido = null;
        adicionandoEndereco = false;
        telefoneDigitado = "";
        cadastrando = false;
        quantidades.clear();
        adicionaisDoItem.clear();
        removidosDoItem.clear();
        tipoPedido = TipoPedido.BALCAO;
        entrega = true;
        formaPagamento = FormaPagamento.PIX;
        campoSinal.setText("");
        campoDataEntrega.setText("");
        campoHoraEntrega.setText("");
        campoObservacao.setText("");
        sinalRecebido = BigDecimal.ZERO;
        irParaPasso(1);
    }

    // ------------------------------------------------------------------
    // Passo 1: cliente
    // ------------------------------------------------------------------

    private JComponent passoCliente() {
        JTextField telefone = Digitacao.telefone(Campos.busca("(19) 90000-0000", 300));
        telefone.setText(telefoneDigitado);
        Botao cadastrarNovo = new Botao("Cadastrar cliente novo", Icone.USER_PLUS, Botao.Estilo.SECUNDARIO);
        cadastrarNovo.setEnabled(!carregando && falhaAoCarregar == null);
        cadastrarNovo.addActionListener(e -> {
            cadastrando = true;
            irParaPasso(1);
        });

        JPanel lista = Blocos.coluna(Tema.SP_3);
        Runnable mostrarLista = () -> {
            lista.removeAll();
            telefoneDigitado = telefone.getText().trim();
            preencherListaDeClientes(lista);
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
                Blocos.texto("Busque pelo telefone. Cliente novo: cadastre com nome, CPF ou CNPJ e telefone.",
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2),
                (JComponent) Box.createVerticalStrut(Tema.SP_5),
                Campos.rotulo("Telefone do cliente"),
                Blocos.linha(Tema.SP_3, telefone, cadastrarNovo),
                (JComponent) Box.createVerticalStrut(Tema.SP_5),
                lista);
    }

    private void preencherListaDeClientes(JPanel lista) {
        if (carregando) {
            lista.add(Blocos.texto("Buscando os clientes no servidor...", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2));
            return;
        }
        if (falhaAoCarregar != null) {
            Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível buscar os clientes.", falhaAoCarregar,
                    "Tentar de novo");
            alerta.getBotao().addActionListener(e -> carregar());
            lista.add(alerta);
            return;
        }
        String digitos = Documentos.digitos(telefoneDigitado);
        boolean novoEscolhido = cliente != null && cliente.id() == idClienteNovo;
        if (novoEscolhido) {
            lista.add(cartaoCliente(cliente, digitos));
            lista.add(Box.createVerticalStrut(Tema.SP_3));
        }
        List<ClienteDTO> achados = clientesPeloTelefone(cadastrados, digitos);
        boolean telefoneSemCliente = achados.isEmpty() && Documentos.problemaNoTelefone(telefoneDigitado) == null;
        if ((cadastrando || telefoneSemCliente) && !novoEscolhido) {
            lista.add(cartaoCadastro(telefoneSemCliente));
            lista.add(Box.createVerticalStrut(Tema.SP_5));
        }
        lista.add(Blocos.rotuloSecao(digitos.isEmpty() ? "Pedidos mais recentes" : "Clientes com esse telefone"));
        lista.add(Box.createVerticalStrut(Tema.SP_2));
        boolean algum = false;
        for (ClienteDTO c : achados) {
            if (novoEscolhido && c.id() == idClienteNovo) {
                continue;
            }
            lista.add(cartaoCliente(c, digitos));
            lista.add(Box.createVerticalStrut(Tema.SP_3));
            algum = true;
        }
        if (!algum) {
            lista.add(Blocos.texto(cadastrados.isEmpty() ? "Nenhum cliente cadastrado ainda."
                    : "Nenhum cliente cadastrado com esse telefone.", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3));
        }
    }

    /**
     * Os clientes que aparecem na busca pelo telefone (RN09: qualquer um dos telefones do cliente),
     * dos que pediram por último para os que nunca pediram. Sem nada digitado, só os
     * {@value #CLIENTES_SEM_BUSCA} primeiros.
     *
     * @param clientes os clientes cadastrados
     * @param digitos  os algarismos digitados na busca
     * @return os clientes com algum telefone que contém os algarismos
     */
    static List<ClienteDTO> clientesPeloTelefone(List<ClienteDTO> clientes, String digitos) {
        return clientes.stream()
                .filter(c -> digitos.isEmpty() || c.telefones().stream().anyMatch(t -> t.contains(digitos)))
                .sorted(Comparator.comparing(ClienteDTO::ultimoPedido, Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()))
                        .thenComparing(ClienteDTO::nome))
                .limit(digitos.isEmpty() ? CLIENTES_SEM_BUSCA : CLIENTES_NA_BUSCA)
                .toList();
    }

    /**
     * A linha embaixo do nome do cliente: o telefone que bateu com a busca e o resumo dos pedidos.
     *
     * @param c       o cliente
     * @param digitos os algarismos digitados na busca
     * @return ex.: {@code "(19) 99123-4567 · 3 pedidos · último em 28/11/2026"}
     */
    static String detalheDoCliente(ClienteDTO c, String digitos) {
        String telefone = c.telefones().stream().filter(t -> !digitos.isEmpty() && t.contains(digitos)).findFirst()
                .orElse(c.telefones().isEmpty() ? null : c.telefones().get(0));
        String pedidosDoCliente = c.pedidos() == 0 ? "nenhum pedido ainda"
                : c.pedidos() + (c.pedidos() == 1 ? " pedido" : " pedidos") + " · último em "
                        + Formatos.data(c.ultimoPedido().toLocalDate());
        return (telefone == null ? "Sem telefone" : Documentos.telefoneFormatado(telefone)) + " · " + pedidosDoCliente;
    }

    private JComponent cartaoCliente(ClienteDTO c, String digitos) {
        boolean escolhido = cliente != null && c.id() == cliente.id();
        boolean novo = c.id() == idClienteNovo;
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
                Blocos.texto(novo ? Documentos.telefoneFormatado(c.telefones().get(0)) + " · cadastrado agora"
                        : detalheDoCliente(c, digitos), Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2)), BorderLayout.CENTER);
        if (escolhido) {
            JPanel direita = Blocos.linha(Tema.SP_3);
            if (novo) {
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
                escolherCliente(c);
                irParaPasso(1);
            }
        });
        return cartao;
    }

    /**
     * Cartão de cadastro de cliente novo: deixa claro que um cadastro está sendo incluído, com
     * nome, CPF ou CNPJ e telefone (os três obrigatórios, porque o banco exige o documento). O
     * cliente é gravado no servidor na hora e já fica escolhido para este pedido (RN09: o telefone
     * identifica o cliente).
     */
    private JComponent cartaoCadastro(boolean telefoneNaoEncontrado) {
        JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(), "Nome do cliente"), TAMANHO_DO_NOME);
        JTextField documento = Digitacao.cpfOuCnpj(Campos.estilizar(new JTextField(), "000.000.000-00"));
        JTextField fone = Digitacao.telefone(Campos.estilizar(new JTextField(telefoneDigitado), "(19) 90000-0000"));
        nome.setPreferredSize(new Dimension(372, Tema.ALTURA_CONTROLE));
        documento.setPreferredSize(new Dimension(200, Tema.ALTURA_CONTROLE));
        fone.setPreferredSize(new Dimension(160, Tema.ALTURA_CONTROLE));
        JLabel erro = Blocos.texto(" ", Tema.Peso.MEDIO, Tema.FS_PEQUENO, Tema.ACAO_PERIGO);

        Botao salvar = new Botao("Cadastrar e usar neste pedido", Icone.CHECK, Botao.Estilo.PRIMARIO);
        salvar.addActionListener(e -> {
            Digitacao.limparErros(nome, documento, fone);
            JTextField errado = null;
            String problema = null;
            if (nome.getText().isBlank()) {
                errado = nome;
                problema = "Preencha o nome do cliente.";
            } else if (Documentos.problemaNoCpfOuCnpj(documento.getText()) != null) {
                errado = documento;
                problema = Documentos.problemaNoCpfOuCnpj(documento.getText());
            } else if (Documentos.problemaNoTelefone(fone.getText()) != null) {
                errado = fone;
                problema = Documentos.problemaNoTelefone(fone.getText());
            }
            if (errado != null) {
                Digitacao.marcarErro(errado);
                erro.setText(problema);
                errado.requestFocusInWindow();
                return;
            }
            cadastrar(new NovoClienteDTO(nome.getText().trim(), documento.getText().trim(), fone.getText().trim()),
                    salvar, erro);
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
                ? "Esse telefone ainda não está no sistema. Preencha o nome e o CPF ou CNPJ."
                : "O cliente fica cadastrado e já entra neste pedido.";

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
        c.add(Blocos.linha(Tema.SP_3, Blocos.coluna(6, Campos.rotulo("Nome *"), nome)));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linha(Tema.SP_3,
                Blocos.coluna(6, Campos.rotulo("CPF ou CNPJ *"), documento),
                Blocos.coluna(6, Campos.rotulo("Telefone *"), fone)));
        c.add(Box.createVerticalStrut(6));
        c.add(erro);
        c.add(Box.createVerticalStrut(6));
        c.add(Blocos.linha(Tema.SP_3, salvar, cancelar));
        for (java.awt.Component comp : c.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        c.setMaximumSize(new Dimension(680, c.getPreferredSize().height));
        javax.swing.SwingUtilities.invokeLater(nome::requestFocusInWindow);
        return c;
    }

    private void cadastrar(NovoClienteDTO novo, Botao salvar, JLabel erro) {
        salvar.setEnabled(false);
        salvar.setText("Cadastrando...");
        erro.setText(" ");
        new SwingWorker<ClienteDTO, Void>() {
            @Override
            protected ClienteDTO doInBackground() throws Exception {
                return clientes.cadastrar(novo);
            }

            @Override
            protected void done() {
                try {
                    ClienteDTO cadastrado = get();
                    cadastrados.add(cadastrado);
                    idClienteNovo = cadastrado.id();
                    escolherCliente(cadastrado);
                    cadastrando = false;
                    irParaPasso(1);
                } catch (ExecutionException e) {
                    salvar.setEnabled(true);
                    salvar.setText("Cadastrar e usar neste pedido");
                    erro.setText(TelaPedidos.mensagemDeFalha(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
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
                Blocos.texto("Toque em + para somar e em Personalizar para acrescentar um adicional do cardápio "
                                + "ou tirar um ingrediente da ficha. Adicional tem preço; tirar não muda o preço (RN07).",
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2),
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                Campos.rotulo("Tipo do pedido"), tipo,
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                situacaoDoCatalogo(),
                grade,
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                Campos.rotulo("Restrição alimentar ou observação do pedido"), limitar(campoObservacao, 520));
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
        BigDecimal extra = extraPorUnidade(adicionaisDoItem.getOrDefault(p.id(), Set.of()), cardapio);
        List<JComponent> textos = new ArrayList<>(List.of(
                Blocos.texto(p.nome(), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, Tema.TEXTO_1),
                Blocos.texto(Formatos.moeda(p.precoUnitario()) + (extra.signum() > 0
                        ? " + " + Formatos.moeda(extra) + " de adicionais" : ""), Tema.Peso.REGULAR, Tema.FS_PEQUENO,
                        Tema.TEXTO_2)));
        if (qtd > 0) {
            String personalizacao = textoDaPersonalizacao(p.id());
            if (personalizacao != null) {
                textos.add(Blocos.texto(personalizacao, Tema.Peso.MEDIO, Tema.FS_PEQUENO, Tema.TEXTO_1));
            }
            textos.add(Blocos.link(personalizacao == null ? "Personalizar" : "Alterar personalização",
                    Icone.SLIDERS_HORIZONTAL, () -> personalizar(p)));
        }
        c.add(Blocos.coluna(2, textos.toArray(JComponent[]::new)), BorderLayout.CENTER);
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
            adicionaisDoItem.remove(p.id());
            removidosDoItem.remove(p.id());
        } else {
            quantidades.put(p, nova);
        }
        irParaPasso(2);
    }

    /**
     * Abre a personalização do item (RN07): os adicionais do cardápio, que somam ao preço de cada
     * unidade, e os ingredientes da ficha técnica do produto, que podem ser tirados sem custo.
     *
     * @param p o produto do item
     */
    private void personalizar(ProdutoDTO p) {
        List<ItemDaFichaDTO> ficha;
        try {
            ficha = produtos.fichaTecnica(p.id());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Personalizar " + p.nome(),
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Set<Integer> escolhidos = adicionaisDoItem.getOrDefault(p.id(), Set.of());
        Map<Integer, String> tirados = removidosDoItem.getOrDefault(p.id(), Map.of());
        JPanel painel = new JPanel();
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.add(Blocos.texto("Acrescentar (soma ao preço de cada unidade)", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO,
                Tema.TEXTO_1));
        Map<AdicionalDTO, JCheckBox> marcasDosAdicionais = new LinkedHashMap<>();
        for (AdicionalDTO a : cardapio) {
            JCheckBox marca = new JCheckBox(a.insumo() + " · " + AbaAdicionais.porcao(a.quantidade(), a.unidade())
                    + " · + " + Formatos.moeda(a.preco()), escolhidos.contains(a.id()));
            marcasDosAdicionais.put(a, marca);
            painel.add(marca);
        }
        if (cardapio.isEmpty()) {
            painel.add(Blocos.texto("Nenhum adicional no cardápio (Configurações › Adicionais).", Tema.Peso.REGULAR,
                    Tema.FS_PEQUENO, Tema.TEXTO_2));
        }
        painel.add(Box.createVerticalStrut(Tema.SP_4));
        painel.add(Blocos.texto("Tirar da ficha técnica (sem custo)", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO,
                Tema.TEXTO_1));
        Map<ItemDaFichaDTO, JCheckBox> marcasDaFicha = new LinkedHashMap<>();
        for (ItemDaFichaDTO item : ficha.stream().sorted(Comparator.comparing(ItemDaFichaDTO::insumo)).toList()) {
            JCheckBox marca = new JCheckBox(item.insumo(), tirados.containsKey(item.idInsumo()));
            marcasDaFicha.put(item, marca);
            painel.add(marca);
        }
        if (ficha.isEmpty()) {
            painel.add(Blocos.texto("Este produto não tem ficha técnica.", Tema.Peso.REGULAR, Tema.FS_PEQUENO,
                    Tema.TEXTO_2));
        }
        int resposta = JOptionPane.showConfirmDialog(this, painel, "Personalizar " + p.nome(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resposta != JOptionPane.OK_OPTION) {
            return;
        }
        Set<Integer> novosAdicionais = new LinkedHashSet<>();
        Set<Integer> insumosAcrescentados = new LinkedHashSet<>();
        marcasDosAdicionais.forEach((a, marca) -> {
            if (marca.isSelected()) {
                novosAdicionais.add(a.id());
                insumosAcrescentados.add(a.idInsumo());
            }
        });
        Map<Integer, String> novosTirados = new LinkedHashMap<>();
        marcasDaFicha.forEach((item, marca) -> {
            if (marca.isSelected()) {
                novosTirados.put(item.idInsumo(), item.insumo());
            }
        });
        for (Map.Entry<Integer, String> tirado : novosTirados.entrySet()) {
            if (insumosAcrescentados.contains(tirado.getKey())) {
                JOptionPane.showMessageDialog(this, tirado.getValue() + " não pode ser acrescentado e tirado ao mesmo "
                        + "tempo.", "Personalizar " + p.nome(), JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        if (novosAdicionais.isEmpty()) {
            adicionaisDoItem.remove(p.id());
        } else {
            adicionaisDoItem.put(p.id(), novosAdicionais);
        }
        if (novosTirados.isEmpty()) {
            removidosDoItem.remove(p.id());
        } else {
            removidosDoItem.put(p.id(), novosTirados);
        }
        irParaPasso(2);
    }

    private String textoDaPersonalizacao(int idProduto) {
        return textoDaPersonalizacao(adicionaisDoItem.getOrDefault(idProduto, Set.of()),
                removidosDoItem.getOrDefault(idProduto, Map.of()).values(), cardapio);
    }

    /**
     * Descreve a personalização escolhida para um item, como a cozinha vai ler.
     *
     * @param adicionais os adicionais escolhidos, pelo identificador
     * @param tirados    os nomes dos ingredientes tirados da ficha
     * @param cardapio   o cardápio de adicionais do servidor
     * @return ex.: {@code "com Morango, sem Ovos"}, ou {@code null} sem personalização
     */
    static String textoDaPersonalizacao(Set<Integer> adicionais, Collection<String> tirados, List<AdicionalDTO> cardapio) {
        List<String> partes = new ArrayList<>();
        for (AdicionalDTO a : cardapio) {
            if (adicionais.contains(a.id())) {
                partes.add("com " + a.insumo());
            }
        }
        for (String tirado : tirados) {
            partes.add("sem " + tirado);
        }
        return partes.isEmpty() ? null : String.join(", ", partes);
    }

    /**
     * Soma o preço dos adicionais escolhidos para uma unidade do produto.
     *
     * @param adicionais os adicionais escolhidos, pelo identificador
     * @param cardapio   o cardápio de adicionais do servidor
     * @return quanto os adicionais somam ao preço de cada unidade
     */
    static BigDecimal extraPorUnidade(Set<Integer> adicionais, List<AdicionalDTO> cardapio) {
        BigDecimal extra = BigDecimal.ZERO;
        for (AdicionalDTO a : cardapio) {
            if (adicionais.contains(a.id())) {
                extra = extra.add(a.preco());
            }
        }
        return extra;
    }

    private void manterPersonalizacoes() {
        Set<Integer> noPedido = new LinkedHashSet<>();
        for (ProdutoDTO p : quantidades.keySet()) {
            noPedido.add(p.id());
        }
        adicionaisDoItem.keySet().retainAll(noPedido);
        removidosDoItem.keySet().retainAll(noPedido);
        for (Set<Integer> escolhidos : adicionaisDoItem.values()) {
            escolhidos.removeIf(id -> cardapio.stream().noneMatch(a -> a.id() == id));
        }
        adicionaisDoItem.values().removeIf(Set::isEmpty);
    }

    private BigDecimal precoComAdicionais(ProdutoDTO p) {
        return p.precoUnitario().add(extraPorUnidade(adicionaisDoItem.getOrDefault(p.id(), Set.of()), cardapio));
    }

    // ------------------------------------------------------------------
    // Passo 3: entrega e pagamento
    // ------------------------------------------------------------------

    private JComponent passoEntregaPagamento() {
        Segmentado comoEntrega = new Segmentado(t -> {
            entrega = t.equals(ROTULO_ENTREGA);
            irParaPasso(3);
        }, ROTULO_ENTREGA, ROTULO_RETIRADA);
        comoEntrega.selecionar(entrega ? ROTULO_ENTREGA : ROTULO_RETIRADA);

        JComboBox<String> forma = new JComboBox<>(Arrays.stream(FormaPagamento.values())
                .map(FormaPagamento::getNomeExibicao).toArray(String[]::new));
        forma.setSelectedIndex(formaPagamento.ordinal());
        forma.addActionListener(e -> formaPagamento = FormaPagamento.values()[forma.getSelectedIndex()]);
        forma.setPreferredSize(new Dimension(240, Tema.ALTURA_CONTROLE));
        forma.setMaximumSize(new Dimension(240, Tema.ALTURA_CONTROLE));

        return Blocos.coluna(Tema.SP_2,
                Blocos.texto("Entrega e pagamento", Tema.Peso.SEMINEGRITO, Tema.FS_H1 + 2, Tema.TEXTO_1),
                Blocos.texto("O sinal mínimo aparece no resumo, pela regra configurada no servidor.",
                        Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2),
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                comoEntrega,
                (JComponent) Box.createVerticalStrut(Tema.SP_3),
                entrega ? escolhaDoEndereco() : (JComponent) Box.createVerticalStrut(0),
                (JComponent) Box.createVerticalStrut(Tema.SP_4),
                quandoEntregar(),
                (JComponent) Box.createVerticalStrut(Tema.SP_5),
                Blocos.rotuloSecao("Pagamento"),
                (JComponent) Box.createVerticalStrut(Tema.SP_2),
                Blocos.linha(Tema.SP_3,
                        Blocos.coluna(6, Campos.rotulo("Forma"), forma),
                        Blocos.coluna(6, Campos.rotulo("Sinal recebido agora (R$)"), limitar(campoSinal, 200))));
    }

    private JComponent quandoEntregar() {
        String oQue = entrega ? "entrega" : "retirada";
        if (tipoPedido != TipoPedido.ENCOMENDA) {
            return Blocos.texto("Balcão: a " + oQue + " é agora, na hora do registro.",
                    Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2);
        }
        campoDataEntrega.setPreferredSize(new Dimension(140, Tema.ALTURA_CONTROLE));
        campoHoraEntrega.setPreferredSize(new Dimension(90, Tema.ALTURA_CONTROLE));
        return Blocos.linha(Tema.SP_3,
                Blocos.coluna(6, Campos.rotulo("Data da " + oQue + " *"), campoDataEntrega),
                Blocos.coluna(6, Campos.rotulo("Hora *"), campoHoraEntrega));
    }

    private LocalDateTime dataHoraCombinada() {
        return dataHoraCombinada(campoDataEntrega.getText(), campoHoraEntrega.getText());
    }

    /**
     * Junta a data e a hora digitadas na data e hora combinadas da entrega ou da retirada (RF01).
     *
     * @param data a data como {@code dd/mm/aaaa}
     * @param hora a hora como {@code hh:mm}
     * @return a data e a hora, ou {@code null} se uma delas estiver incompleta ou não existir (ex.: 31/02, 25:00)
     */
    static LocalDateTime dataHoraCombinada(String data, String hora) {
        String dia = Digitacao.digitos(data);
        String horario = Digitacao.digitos(hora);
        if (dia.length() != 8 || horario.length() != 4) {
            return null;
        }
        try {
            return LocalDateTime.of(LocalDate.of(Integer.parseInt(dia.substring(4)),
                            Integer.parseInt(dia.substring(2, 4)), Integer.parseInt(dia.substring(0, 2))),
                    LocalTime.of(Integer.parseInt(horario.substring(0, 2)), Integer.parseInt(horario.substring(2))));
        } catch (DateTimeException invalida) {
            return null;
        }
    }

    private JComponent escolhaDoEndereco() {
        JPanel coluna = Blocos.coluna(Tema.SP_2, Campos.rotulo("Endereço de entrega"));
        Botao adicionar = new Botao("Adicionar endereço", Icone.MAP_PIN, Botao.Estilo.SECUNDARIO);
        adicionar.setEnabled(!adicionandoEndereco);
        adicionar.addActionListener(e -> {
            adicionandoEndereco = true;
            irParaPasso(3);
        });
        if (cliente.enderecos().isEmpty()) {
            coluna.add(Blocos.linha(Tema.SP_3, Blocos.texto("O cliente ainda não tem endereço cadastrado.",
                    Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2), adicionar));
        } else {
            JComboBox<EnderecoDTO> enderecos = new JComboBox<>(cliente.enderecos().toArray(EnderecoDTO[]::new));
            enderecos.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object valor, int indice, boolean escolhido,
                                                              boolean foco) {
                    Object texto = valor instanceof EnderecoDTO e ? e.porExtenso() : valor;
                    return super.getListCellRendererComponent(list, texto, indice, escolhido, foco);
                }
            });
            enderecos.setSelectedItem(enderecoEscolhido);
            enderecos.addActionListener(e -> {
                enderecoEscolhido = (EnderecoDTO) enderecos.getSelectedItem();
                atualizarResumo();
            });
            coluna.add(Blocos.linha(Tema.SP_3, limitar(enderecos, 520), adicionar));
        }
        if (adicionandoEndereco) {
            coluna.add(Box.createVerticalStrut(Tema.SP_3));
            coluna.add(cartaoEndereco());
        }
        for (java.awt.Component comp : coluna.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        return coluna;
    }

    /**
     * Cartão do endereço novo da entrega, com os campos que o banco exige. O endereço é gravado
     * no cliente pelo servidor e já fica escolhido para este pedido.
     */
    private JComponent cartaoEndereco() {
        JTextField cep = Digitacao.cep(Campos.estilizar(new JTextField(), "00000-000"));
        JTextField rua = Digitacao.limitar(Campos.estilizar(new JTextField(), "Rua ou avenida"), TAMANHO_DA_RUA);
        JTextField numero = Digitacao.limitar(Campos.estilizar(new JTextField(), "S/N"), TAMANHO_DO_NUMERO);
        JTextField complemento = Digitacao.limitar(Campos.estilizar(new JTextField(), "Apto, bloco, fundos"),
                TAMANHO_DO_COMPLEMENTO);
        JTextField bairro = Digitacao.limitar(Campos.estilizar(new JTextField(), "Bairro"), TAMANHO_DO_BAIRRO);
        JTextField cidade = Digitacao.limitar(Campos.estilizar(new JTextField(), "Cidade"), TAMANHO_DA_CIDADE);
        JTextField uf = Digitacao.uf(Campos.estilizar(new JTextField(), "SP"));
        cep.setPreferredSize(new Dimension(120, Tema.ALTURA_CONTROLE));
        rua.setPreferredSize(new Dimension(300, Tema.ALTURA_CONTROLE));
        numero.setPreferredSize(new Dimension(90, Tema.ALTURA_CONTROLE));
        complemento.setPreferredSize(new Dimension(180, Tema.ALTURA_CONTROLE));
        bairro.setPreferredSize(new Dimension(200, Tema.ALTURA_CONTROLE));
        cidade.setPreferredSize(new Dimension(200, Tema.ALTURA_CONTROLE));
        uf.setPreferredSize(new Dimension(60, Tema.ALTURA_CONTROLE));
        JLabel erro = Blocos.texto(" ", Tema.Peso.MEDIO, Tema.FS_PEQUENO, Tema.ACAO_PERIGO);

        Botao salvar = new Botao("Salvar e usar nesta entrega", Icone.CHECK, Botao.Estilo.PRIMARIO);
        salvar.addActionListener(e -> {
            JTextField[] obrigatorios = {cep, rua, numero, bairro, cidade, uf};
            String[] nomes = {"o CEP", "a rua", "o número", "o bairro", "a cidade", "a UF"};
            Digitacao.limparErros(obrigatorios);
            for (int i = 0; i < obrigatorios.length; i++) {
                boolean incompleto = obrigatorios[i] == cep ? Digitacao.digitos(cep.getText()).length() != 8
                        : obrigatorios[i] == uf ? uf.getText().trim().length() != 2 : obrigatorios[i].getText().isBlank();
                if (incompleto) {
                    Digitacao.marcarErro(obrigatorios[i]);
                    erro.setText("Preencha " + nomes[i] + (obrigatorios[i] == cep ? " com 8 dígitos." : "."));
                    obrigatorios[i].requestFocusInWindow();
                    return;
                }
            }
            adicionarEndereco(new NovoEnderecoDTO(cep.getText(), rua.getText().trim(), numero.getText().trim(),
                    complemento.getText().isBlank() ? null : complemento.getText().trim(), bairro.getText().trim(),
                    cidade.getText().trim(), uf.getText().trim()), salvar, erro);
        });
        Botao cancelar = new Botao("Cancelar", Botao.Estilo.SECUNDARIO);
        cancelar.addActionListener(e -> {
            adicionandoEndereco = false;
            irParaPasso(3);
        });

        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(BorderFactory.createEmptyBorder(Tema.SP_4, Tema.SP_4, Tema.SP_4, Tema.SP_4));
        c.add(Blocos.texto("Endereço novo de " + cliente.nome(), Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1, Tema.TEXTO_1));
        c.add(Box.createVerticalStrut(Tema.SP_3));
        c.add(Blocos.linha(Tema.SP_3,
                Blocos.coluna(6, Campos.rotulo("CEP *"), cep),
                Blocos.coluna(6, Campos.rotulo("Rua *"), rua),
                Blocos.coluna(6, Campos.rotulo("Número *"), numero)));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linha(Tema.SP_3,
                Blocos.coluna(6, Campos.rotulo("Complemento"), complemento),
                Blocos.coluna(6, Campos.rotulo("Bairro *"), bairro)));
        c.add(Box.createVerticalStrut(Tema.SP_2));
        c.add(Blocos.linha(Tema.SP_3,
                Blocos.coluna(6, Campos.rotulo("Cidade *"), cidade),
                Blocos.coluna(6, Campos.rotulo("UF *"), uf)));
        c.add(Box.createVerticalStrut(6));
        c.add(erro);
        c.add(Box.createVerticalStrut(6));
        c.add(Blocos.linha(Tema.SP_3, salvar, cancelar));
        for (java.awt.Component comp : c.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        c.setMaximumSize(new Dimension(680, c.getPreferredSize().height));
        javax.swing.SwingUtilities.invokeLater(cep::requestFocusInWindow);
        return c;
    }

    private void adicionarEndereco(NovoEnderecoDTO novo, Botao salvar, JLabel erro) {
        int idCliente = cliente.id();
        salvar.setEnabled(false);
        salvar.setText("Salvando...");
        erro.setText(" ");
        new SwingWorker<EnderecoDTO, Void>() {
            @Override
            protected EnderecoDTO doInBackground() throws Exception {
                return clientes.adicionarEndereco(idCliente, novo);
            }

            @Override
            protected void done() {
                try {
                    EnderecoDTO gravado = get();
                    ClienteDTO atualizado = comEndereco(cliente, gravado);
                    cadastrados.replaceAll(c -> c.id() == atualizado.id() ? atualizado : c);
                    cliente = atualizado;
                    enderecoEscolhido = gravado;
                    adicionandoEndereco = false;
                    irParaPasso(3);
                } catch (ExecutionException e) {
                    salvar.setEnabled(true);
                    salvar.setText("Salvar e usar nesta entrega");
                    erro.setText(TelaPedidos.mensagemDeFalha(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * O mesmo cliente com um endereço a mais no fim da lista, para a tela não precisar buscar
     * tudo de novo depois de gravar o endereço.
     *
     * @param c        o cliente
     * @param endereco o endereço que o servidor acabou de gravar
     * @return o cliente com o endereço novo
     */
    static ClienteDTO comEndereco(ClienteDTO c, EnderecoDTO endereco) {
        List<EnderecoDTO> enderecos = new ArrayList<>(c.enderecos());
        enderecos.add(endereco);
        return new ClienteDTO(c.id(), c.nome(), c.cpfCnpj(), c.telefones(), enderecos, c.pedidos(),
                c.pedidosNosUltimos12Meses(), c.ultimoPedido(), c.totalGasto());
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
        BigDecimal soma = total(quantidades);
        for (Map.Entry<ProdutoDTO, Integer> e : quantidades.entrySet()) {
            soma = soma.add(extraPorUnidade(adicionaisDoItem.getOrDefault(e.getKey().id(), Set.of()), cardapio)
                    .multiply(BigDecimal.valueOf(e.getValue())));
        }
        return soma;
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
        if (cliente != null && cliente.id() == idClienteNovo) {
            resumo.add(Box.createVerticalStrut(4));
            resumo.add(Blocos.linha(0, new SeloStatus("Cliente novo · " + Documentos.telefoneFormatado(cliente.telefones().get(0)),
                    SeloStatus.Tom.VERDE, Icone.USER_PLUS)));
        }
        resumo.add(Box.createVerticalStrut(Tema.SP_4));
        resumo.add(Blocos.rotuloSecao("Itens"));
        resumo.add(Box.createVerticalStrut(4));
        if (quantidades.isEmpty()) {
            resumo.add(Blocos.texto("Nenhum item ainda", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3));
        }
        for (Map.Entry<ProdutoDTO, Integer> e : quantidades.entrySet()) {
            resumo.add(Blocos.linhaValor(e.getValue() + "× " + e.getKey().nome(),
                    Formatos.moeda(precoComAdicionais(e.getKey()).multiply(BigDecimal.valueOf(e.getValue()))), false));
            String personalizacao = textoDaPersonalizacao(e.getKey().id());
            if (personalizacao != null) {
                resumo.add(Blocos.texto("   " + personalizacao, Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
            }
        }
        resumo.add(Box.createVerticalStrut(Tema.SP_4));
        resumo.add(Blocos.rotuloSecao("Entrega"));
        resumo.add(Box.createVerticalStrut(4));
        resumo.add(Blocos.texto(textoDaEntrega(), Tema.Peso.REGULAR, Tema.FS_CORPO, passo < 3 ? Tema.TEXTO_3 : Tema.TEXTO_1));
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
            default -> !gravando && !adicionandoEndereco && (!entrega || enderecoEscolhido != null)
                    && (tipoPedido != TipoPedido.ENCOMENDA || dataHoraCombinada() != null)
                    && sinalRecebido.compareTo(total()) <= 0;
        };
        continuar.setEnabled(pode);
        if (passo == 3) {
            continuar.setText(gravando ? "Registrando..." : "Registrar pedido");
        }
        resumo.revalidate();
        resumo.repaint();
    }

    private String textoDaEntrega() {
        if (passo < 3) {
            return "A definir";
        }
        String quando = "";
        if (tipoPedido == TipoPedido.ENCOMENDA) {
            LocalDateTime combinada = dataHoraCombinada();
            quando = combinada == null ? " · informe a data" : " · " + Formatos.dataHora(combinada);
        }
        if (!entrega) {
            return ROTULO_RETIRADA + quando;
        }
        return (enderecoEscolhido == null ? "Entrega · escolha o endereço" : "Entrega · " + enderecoEscolhido.bairro()) + quando;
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
        if (sinalRecebido.compareTo(total()) > 0) {
            caixa.add(Box.createVerticalStrut(Tema.SP_2));
            caixa.add(Blocos.texto("O sinal passa do total do pedido", Tema.Peso.MEDIO, Tema.FS_LEGENDA, Tema.ACAO_PERIGO));
        } else if (grande && passo == 3 && sinalRecebido.compareTo(sinalMinimo()) < 0) {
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

package coreerp.configuracao;

import coreerp.estoque.TelaEstoque;
import coreerp.insumo.InsumoDTO;
import coreerp.insumo.InsumoRemoto;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.Sessao;
import coreerp.produto.AdicionalDTO;
import coreerp.produto.ProdutoRemoto;
import coreerp.usuario.Papel;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Aba "Adicionais" das Configurações: o cardápio de adicionais da personalização do pedido (RN07).
 *
 * <p>Cada linha é um insumo que o atendente pode acrescentar a um produto no novo pedido, com a
 * porção que sai do estoque e o preço somado a cada unidade do produto. Tirar um ingrediente da
 * ficha não passa por aqui: é sempre sem custo. Todos os papéis veem o cardápio; só Administrativo e
 * Super Admin incluem, alteram ou tiram um adicional (RN01), e quem confere é o servidor.</p>
 */
public class AbaAdicionais extends JPanel {

    private static final String TITULO = "Cardápio de adicionais";

    private final ProdutoRemoto produtos;
    private final InsumoRemoto estoque;
    private final Tabela tabela = new Tabela("Insumo", "Porção por unidade", "Preço por unidade", "Ações");
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final Botao incluir = new Botao("Incluir adicional", Icone.PLUS, Botao.Estilo.PRIMARIO);
    private final JLabel rodape = Blocos.texto("Carregando o cardápio do servidor...", Tema.Peso.REGULAR,
            Tema.FS_PEQUENO, Tema.TEXTO_2);
    private List<AdicionalDTO> adicionais = List.of();

    /**
     * Monta a aba. O cardápio é buscado em {@link #recarregar()}.
     *
     * @param produtos o contrato dos produtos, onde fica o cardápio
     * @param estoque  o contrato do estoque, para escolher o insumo
     */
    public AbaAdicionais(ProdutoRemoto produtos, InsumoRemoto estoque) {
        super(new BorderLayout());
        this.produtos = produtos;
        this.estoque = estoque;
        setOpaque(false);
        areaAlerta.setOpaque(false);
        tabela.colunaDireita(1, 2, 3);
        tabela.largura(3, 120, true);
        tabela.minimo(0, 250);
        tabela.aoClicar(3, linha -> alterarOuTirar(adicionais.get(linha)));
        incluir.addActionListener(e -> incluir());
        incluir.setVisible(podeAlterar());
        JPanel p = new JPanel(new BorderLayout(0, Tema.SP_5));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(Blocos.coluna(Tema.SP_4, areaAlerta,
                new Alerta(Alerta.Tipo.INFORMACAO, "O que o cliente pode acrescentar ao produto (RN07)",
                        "No novo pedido, cada item pode receber estes adicionais: o preço soma ao preço de cada "
                                + "unidade e a porção sai do estoque junto com a ficha técnica. Tirar um "
                                + "ingrediente da ficha é sempre sem custo e não precisa estar aqui.", null)),
                BorderLayout.NORTH);
        p.add(tabela.emCartao(null, Blocos.esquerdaDireita(rodape, incluir)), BorderLayout.CENTER);
        add(p, BorderLayout.CENTER);
    }

    /** Busca o cardápio de novo no servidor. */
    public void recarregar() {
        new SwingWorker<List<AdicionalDTO>, Void>() {
            @Override
            protected List<AdicionalDTO> doInBackground() throws Exception {
                return produtos.listarAdicionais();
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (ExecutionException e) {
                    Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar o cardápio do servidor",
                            TelaPedidos.mensagemDeFalha(e.getCause()), "Tentar de novo");
                    alerta.getBotao().addActionListener(clique -> {
                        alerta.getBotao().setEnabled(false);
                        recarregar();
                    });
                    trocarAlerta(alerta);
                    rodape.setText("Sem conexão com o servidor.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrar(List<AdicionalDTO> atuais) {
        adicionais = atuais;
        trocarAlerta(null);
        tabela.limpar();
        for (AdicionalDTO a : atuais) {
            tabela.linha(Blocos.texto(a.insumo(), Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1),
                    Tabela.Texto.valor(porcao(a.quantidade(), a.unidade())),
                    Tabela.Texto.valor("+ " + Formatos.moeda(a.preco())),
                    podeAlterar() ? new Tabela.Acao("Alterar", Icone.PENCIL) : Tabela.Texto.suave("Só a gestão altera"));
        }
        rodape.setText(atuais.isEmpty() ? "Nenhum adicional no cardápio: o novo pedido só oferece tirar ingredientes."
                : atuais.size() + (atuais.size() == 1 ? " adicional" : " adicionais") + " no cardápio.");
    }

    /**
     * A porção como a loja escreve: {@code 100 g}, {@code 0,5 kg}.
     *
     * @param quantidade a porção
     * @param unidade    a unidade do insumo
     * @return o texto da porção
     */
    public static String porcao(BigDecimal quantidade, String unidade) {
        return quantidade.stripTrailingZeros().toPlainString().replace('.', ',') + " " + unidade;
    }

    private static boolean podeAlterar() {
        return Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN);
    }

    private void incluir() {
        incluir.setEnabled(false);
        new SwingWorker<List<InsumoDTO>, Void>() {
            @Override
            protected List<InsumoDTO> doInBackground() throws Exception {
                return estoque.listarInsumos();
            }

            @Override
            protected void done() {
                incluir.setEnabled(true);
                try {
                    List<InsumoDTO> livres = get().stream()
                            .filter(i -> adicionais.stream().noneMatch(a -> a.idInsumo() == i.idInsumo()))
                            .sorted(Comparator.comparing(InsumoDTO::nome, Collator.getInstance(Locale.of("pt", "BR"))))
                            .toList();
                    if (livres.isEmpty()) {
                        JOptionPane.showMessageDialog(AbaAdicionais.this, "Todos os insumos já estão no cardápio.",
                                TITULO, JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    formulario(null, livres);
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(AbaAdicionais.this, TelaPedidos.mensagemDeFalha(e.getCause()),
                            TITULO, JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void alterarOuTirar(AdicionalDTO adicional) {
        if (!podeAlterar()) {
            return;
        }
        String[] opcoes = {"Fechar", "Alterar", "Tirar do cardápio"};
        int escolha = JOptionPane.showOptionDialog(this, adicional.insumo() + ": "
                        + porcao(adicional.quantidade(), adicional.unidade()) + " por " + Formatos.moeda(adicional.preco())
                        + " em cada unidade do produto.", TITULO, JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[1]);
        switch (escolha) {
            case 1 -> formulario(adicional, List.of());
            case 2 -> tirar(adicional);
            default -> { }
        }
    }

    /**
     * Abre o formulário do adicional.
     *
     * @param atual  o adicional que está sendo alterado, ou {@code null} para incluir
     * @param livres os insumos que ainda não estão no cardápio, para escolher ao incluir
     */
    private void formulario(AdicionalDTO atual, List<InsumoDTO> livres) {
        JComboBox<String> insumo = new JComboBox<>(atual == null
                ? livres.stream().map(i -> i.nome() + " (" + i.unidade() + ")").toArray(String[]::new)
                : new String[]{atual.insumo() + " (" + atual.unidade() + ")"});
        insumo.setEnabled(atual == null);
        JTextField quantidade = Digitacao.limitar(Campos.estilizar(new JTextField(atual == null ? ""
                : porcao(atual.quantidade(), "").trim()), "100"), 12);
        JTextField preco = Digitacao.valor(Campos.estilizar(new JTextField(atual == null ? ""
                : Formatos.moeda(atual.preco()).replace("R$", "").trim()), "0,00"));
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        campos.add(new JLabel("Insumo acrescentado"));
        campos.add(insumo);
        campos.add(new JLabel("Porção por unidade do produto, na unidade do insumo"));
        campos.add(quantidade);
        campos.add(new JLabel("Preço por unidade do produto (R$)"));
        campos.add(preco);
        int resposta = JOptionPane.showConfirmDialog(this, campos, atual == null ? "Incluir adicional" : "Alterar adicional",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resposta != JOptionPane.OK_OPTION) {
            return;
        }
        BigDecimal porcao = TelaEstoque.lerNumero(quantidade.getText());
        BigDecimal valor = TelaConfiguracoes.lerValorDigitado(preco.getText());
        if (porcao == null || valor == null) {
            JOptionPane.showMessageDialog(this, "Informe a porção (maior que zero, ex.: 100) e o preço (ex.: 6,00 ou 0 "
                    + "para cortesia).", TITULO, JOptionPane.WARNING_MESSAGE);
            return;
        }
        int idInsumo = atual == null ? livres.get(insumo.getSelectedIndex()).idInsumo() : atual.idInsumo();
        try {
            AdicionalDTO gravado = produtos.salvarAdicional(Sessao.idDoUsuario(), idInsumo, porcao, valor);
            JOptionPane.showMessageDialog(this, gravado.insumo() + " salvo no cardápio: "
                    + porcao(gravado.quantidade(), gravado.unidade()) + " por " + Formatos.moeda(gravado.preco()) + ".",
                    TITULO, JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), TITULO, JOptionPane.WARNING_MESSAGE);
        }
        recarregar();
    }

    private void tirar(AdicionalDTO adicional) {
        int confirmacao = JOptionPane.showConfirmDialog(this, "Tirar " + adicional.insumo() + " do cardápio?\n\n"
                        + "Os pedidos já feitos continuam com o adicional e o preço cobrado.", TITULO,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacao != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            produtos.excluirAdicional(Sessao.idDoUsuario(), adicional.id());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), TITULO, JOptionPane.WARNING_MESSAGE);
        }
        recarregar();
    }

    private void trocarAlerta(JComponent alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }
}

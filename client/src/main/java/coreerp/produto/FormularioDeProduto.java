package coreerp.produto;

import coreerp.estoque.TelaEstoque;
import coreerp.insumo.InsumoDTO;
import coreerp.visual.Campos;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Formulário do produto com a ficha técnica (M03, RF02): nome, preço e os insumos que uma unidade
 * do produto usa. Mostra o custo pela ficha e a margem enquanto a ficha é montada.
 */
class FormularioDeProduto extends JPanel {

    private static final int TAMANHO_DO_NOME = 120;

    private final JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(), "Bolo de pote"), TAMANHO_DO_NOME);
    private final JTextField preco = Digitacao.valor(Campos.estilizar(new JTextField(), "0,00"));
    private final JComboBox<InsumoDTO> insumo = new JComboBox<>();
    private final JTextField quantidade = Campos.estilizar(new JTextField(8), "0");
    private final List<Linha> linhas = new ArrayList<>();
    private final DefaultTableModel modelo = new DefaultTableModel(new Object[]{"Insumo", "Quantidade", "Custo"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable ficha = new JTable(modelo);
    private final JLabel resumo = new JLabel(" ");

    /**
     * Monta o formulário, vazio para um produto novo ou preenchido para alterar.
     *
     * @param insumos    os insumos cadastrados, para escolher na ficha
     * @param produto    o produto a alterar, ou {@code null} para um novo
     * @param fichaAtual a ficha atual do produto, ou uma lista vazia
     */
    FormularioDeProduto(List<InsumoDTO> insumos, ProdutoDTO produto, List<ItemDaFichaDTO> fichaAtual) {
        super(new BorderLayout(0, Tema.SP_3));
        insumos.stream().sorted(Comparator.comparing(InsumoDTO::nome, String.CASE_INSENSITIVE_ORDER))
                .forEach(insumo::addItem);
        insumo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean escolhido,
                                                          boolean foco) {
                Object texto = valor instanceof InsumoDTO i ? i.nome() + " (" + i.unidade() + ")" : valor;
                return super.getListCellRendererComponent(lista, texto, indice, escolhido, foco);
            }
        });
        if (produto != null) {
            nome.setText(produto.nome());
            preco.setText(produto.precoUnitario().setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ','));
            for (ItemDaFichaDTO item : fichaAtual) {
                insumos.stream().filter(i -> i.idInsumo() == item.idInsumo()).findFirst()
                        .ifPresent(i -> linhas.add(new Linha(i, item.quantidade())));
            }
        }
        JPanel dados = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        dados.add(new JLabel("Nome do produto:"));
        dados.add(nome);
        dados.add(new JLabel("Preço de venda (R$):"));
        dados.add(preco);
        add(dados, BorderLayout.NORTH);

        ficha.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ficha.setRowHeight(28);
        JScrollPane rolagem = new JScrollPane(ficha);
        rolagem.setPreferredSize(new Dimension(560, 200));
        JButton adicionar = new JButton("Adicionar à ficha");
        adicionar.addActionListener(e -> adicionar());
        JButton remover = new JButton("Remover da ficha");
        remover.addActionListener(e -> remover());
        JPanel escolha = new JPanel(new FlowLayout(FlowLayout.LEFT, Tema.SP_2, 0));
        escolha.add(new JLabel("Insumo:"));
        escolha.add(insumo);
        escolha.add(new JLabel("Quantidade:"));
        escolha.add(quantidade);
        escolha.add(adicionar);
        escolha.add(remover);
        JPanel meio = new JPanel(new BorderLayout(0, Tema.SP_2));
        meio.setBorder(BorderFactory.createTitledBorder("Ficha técnica (o que uma unidade usa)"));
        meio.add(escolha, BorderLayout.NORTH);
        meio.add(rolagem, BorderLayout.CENTER);
        add(meio, BorderLayout.CENTER);
        add(resumo, BorderLayout.SOUTH);
        preco.addCaretListener(e -> atualizarResumo());
        atualizarTabela();
    }

    private void adicionar() {
        InsumoDTO escolhido = (InsumoDTO) insumo.getSelectedItem();
        BigDecimal qtd = TelaEstoque.lerNumero(quantidade.getText());
        if (escolhido == null || qtd == null) {
            resumo.setText("Escolha o insumo e digite a quantidade, maior que zero (ex.: 300 ou 2,5).");
            return;
        }
        linhas.removeIf(l -> l.insumo().idInsumo() == escolhido.idInsumo());
        linhas.add(new Linha(escolhido, qtd));
        quantidade.setText("");
        atualizarTabela();
    }

    private void remover() {
        int linha = ficha.getSelectedRow();
        if (linha < 0) {
            resumo.setText("Escolha na tabela o insumo que sai da ficha.");
            return;
        }
        linhas.remove(linha);
        atualizarTabela();
    }

    private void atualizarTabela() {
        modelo.setRowCount(0);
        for (Linha l : linhas) {
            modelo.addRow(new Object[]{l.insumo().nome(),
                    Formatos.quantidade(l.quantidade()) + " " + l.insumo().unidade(), Formatos.moeda(l.custo())});
        }
        atualizarResumo();
    }

    private void atualizarResumo() {
        BigDecimal custo = custo(linhas);
        BigDecimal valor = TelaEstoque.lerNumero(preco.getText());
        String margem = valor == null ? "—" : Formatos.percentual(valor.subtract(custo).multiply(new BigDecimal("100"))
                .divide(valor, 1, RoundingMode.HALF_UP));
        resumo.setText("Custo pela ficha " + Formatos.moeda(custo) + "  ·  margem " + margem);
    }

    /**
     * Confere o formulário e monta o que vai ao servidor.
     *
     * @return o produto ou o aviso do que corrigir
     */
    Leitura ler() {
        return ler(nome.getText(), preco.getText(), linhas);
    }

    /**
     * Confere o que foi digitado antes de mandar ao servidor, que confere de novo.
     *
     * @param nome   o nome do produto
     * @param preco  o preço como digitado (ex.: {@code "14,00"})
     * @param linhas os insumos da ficha
     * @return o produto para mandar ou o aviso do que corrigir
     */
    static Leitura ler(String nome, String preco, List<Linha> linhas) {
        if (nome == null || nome.isBlank()) {
            return new Leitura(null, "Preencha o nome do produto.");
        }
        BigDecimal valor = TelaEstoque.lerNumero(preco);
        if (valor == null) {
            return new Leitura(null, "Digite o preço de venda, maior que zero (ex.: 14,00).");
        }
        List<ItemDaReceitaDTO> itens = linhas.stream()
                .map(l -> new ItemDaReceitaDTO(l.insumo().idInsumo(), l.quantidade())).toList();
        return new Leitura(new NovoProdutoDTO(nome.trim(), valor.setScale(2, RoundingMode.HALF_UP), itens), null);
    }

    /**
     * O custo da ficha pelo custo de hoje de cada insumo.
     *
     * @param linhas os insumos da ficha
     * @return a soma de quantidade × custo unitário, com 2 casas
     */
    static BigDecimal custo(List<Linha> linhas) {
        BigDecimal total = BigDecimal.ZERO;
        for (Linha l : linhas) {
            total = total.add(l.quantidade().multiply(l.insumo().custoUnitario()));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Um insumo na ficha que está sendo montada.
     *
     * @param insumo     o insumo
     * @param quantidade quanto uma unidade do produto usa
     */
    record Linha(InsumoDTO insumo, BigDecimal quantidade) {

        /**
         * Quanto o insumo pesa no custo do produto.
         *
         * @return quantidade × custo unitário, com 2 casas
         */
        BigDecimal custo() {
            return quantidade.multiply(insumo.custoUnitario()).setScale(2, RoundingMode.HALF_UP);
        }
    }

    /**
     * O resultado da conferência do formulário.
     *
     * @param produto o produto para mandar ao servidor, ou {@code null}
     * @param erro    o aviso do que corrigir, ou {@code null}
     */
    record Leitura(NovoProdutoDTO produto, String erro) {
    }
}

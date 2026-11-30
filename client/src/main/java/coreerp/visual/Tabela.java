package coreerp.visual;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.ToolTipManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Tabela no padrão das listagens do design (produtos, estoque, clientes, financeiro...).
 *
 * <p>Cada célula pode receber um texto simples ou um dos "tipos de célula" abaixo,
 * e a tabela desenha do jeito certo:</p>
 * <ul>
 *   <li>{@link Duas}: título e uma linha menor embaixo ("Bolo de festa 2 kg" / "13 itens na ficha");</li>
 *   <li>{@link Texto}: texto com cor e peso escolhidos (valores em R$, números em vermelho);</li>
 *   <li>{@link Selo}: selo de status ("Pago", "Atrasado");</li>
 *   <li>{@link Pessoa}: inicial em círculo, nome, selos e uma linha menor;</li>
 *   <li>{@link Acao}: botão ("Editar", "Marcar pago"); ligue o clique com {@link #aoClicar}.</li>
 * </ul>
 *
 * <pre>{@code
 * Tabela t = new Tabela("Produto", "Preço", "Status");
 * t.colunaDireita(1);
 * t.linha(new Tabela.Duas("Bolo de pote", "8 itens na ficha"), Tabela.Texto.valor("R$ 14,00"),
 *         new Tabela.Selo("Visível", SeloStatus.Tom.VERDE));
 * painel.add(t.emCartao(barraDeFiltros, null));
 * }</pre>
 */
public class Tabela extends JTable {

    /**
     * Título e uma linha menor embaixo.
     *
     * @param titulo     texto principal
     * @param detalhe    texto menor (pode ser {@code null})
     * @param corTitulo  cor do título ({@code null} = cor padrão)
     */
    public record Duas(String titulo, String detalhe, Color corTitulo) {
        /**
         * Título e detalhe com a cor padrão.
         *
         * @param titulo  texto principal
         * @param detalhe texto menor
         */
        public Duas(String titulo, String detalhe) {
            this(titulo, detalhe, null);
        }
    }

    /**
     * Texto com cor e peso.
     *
     * @param texto o texto
     * @param cor   a cor
     * @param peso  o peso da fonte
     */
    public record Texto(String texto, Color cor, Tema.Peso peso) {
        /**
         * Valor em destaque (seminegrito, cor do texto principal), ex.: "R$ 260,00".
         *
         * @param texto o valor formatado
         * @return a célula
         */
        public static Texto valor(String texto) {
            return new Texto(texto, Tema.TEXTO_1, Tema.Peso.SEMINEGRITO);
        }

        /**
         * Texto discreto (cinza), ex.: "R$ 86,96" de custo.
         *
         * @param texto o texto
         * @return a célula
         */
        public static Texto suave(String texto) {
            return new Texto(texto, Tema.TEXTO_2, Tema.Peso.REGULAR);
        }
    }

    /**
     * Selo de status dentro da célula.
     *
     * @param texto o status
     * @param tom   a cor
     * @param icone ícone no lugar do ponto, ou {@code null}
     */
    public record Selo(String texto, SeloStatus.Tom tom, Icone icone) {
        /**
         * Selo com ponto.
         *
         * @param texto o status
         * @param tom   a cor
         */
        public Selo(String texto, SeloStatus.Tom tom) {
            this(texto, tom, null);
        }

        JComponent criar() {
            return icone == null ? new SeloStatus(texto, tom) : new SeloStatus(texto, tom, icone);
        }
    }

    /**
     * Pessoa: inicial em círculo, nome, selos ao lado do nome e uma linha menor.
     *
     * @param nome    o nome
     * @param detalhe linha menor, ex.: "Cliente desde 2025"
     * @param selos   selos ao lado do nome (pode ser vazio)
     */
    public record Pessoa(String nome, String detalhe, List<Selo> selos) {
    }

    /**
     * Botão dentro da célula.
     *
     * @param texto  o texto do botão
     * @param icone  ícone, ou {@code null}
     * @param estilo o estilo do botão
     */
    public record Acao(String texto, Icone icone, Botao.Estilo estilo) {
        /**
         * Botão secundário com ícone (o mais comum: "Editar").
         *
         * @param texto o texto
         * @param icone o ícone
         */
        public Acao(String texto, Icone icone) {
            this(texto, icone, Botao.Estilo.SECUNDARIO);
        }
    }

    private final DefaultTableModel modelo;
    private final Set<Integer> colunasDireita = new HashSet<>();
    private final Map<Integer, Color> fundoDaLinha = new HashMap<>();
    private final Map<Integer, IntConsumer> cliquesPorColuna = new HashMap<>();
    private IntConsumer cliqueNaLinha;
    private int linhaSobMouse = -1;

    /**
     * Cria a tabela com os títulos das colunas.
     *
     * @param colunas os títulos, ex.: "Produto", "Preço"
     */
    public Tabela(String... colunas) {
        modelo = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false; // ninguém edita direto na tabela
            }
        };
        setModel(modelo);
        setRowHeight(56);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(Tema.BORDA);
        setIntercellSpacing(new Dimension(0, 1));
        setFillsViewportHeight(true);
        setBackground(Tema.SUPERFICIE);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFocusable(false);
        ToolTipManager.sharedInstance().registerComponent(this);
        setDefaultRenderer(Object.class, new Celula());

        JTableHeader cabecalho = getTableHeader();
        cabecalho.setReorderingAllowed(false);
        cabecalho.setDefaultRenderer(new CelulaCabecalho());
        cabecalho.setPreferredSize(new Dimension(0, 40));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int linha = rowAtPoint(e.getPoint());
                if (linha != linhaSobMouse) {
                    linhaSobMouse = linha;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                linhaSobMouse = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int linha = rowAtPoint(e.getPoint());
                int coluna = columnAtPoint(e.getPoint());
                if (linha < 0) {
                    return;
                }
                IntConsumer acao = cliquesPorColuna.get(coluna);
                if (acao != null) {
                    acao.accept(linha);
                } else if (cliqueNaLinha != null) {
                    cliqueNaLinha.accept(linha);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /**
     * Acrescenta uma linha.
     *
     * @param valores um valor para cada coluna (texto ou um dos tipos de célula)
     */
    public void linha(Object... valores) {
        modelo.addRow(valores);
    }

    /** Apaga todas as linhas (antes de recarregar os dados). */
    public void limpar() {
        modelo.setRowCount(0);
        fundoDaLinha.clear();
    }

    /**
     * Alinha colunas à direita (valores e números).
     *
     * @param colunas os índices das colunas, começando em 0
     * @return esta tabela, para encadear
     */
    public Tabela colunaDireita(int... colunas) {
        for (int c : colunas) {
            colunasDireita.add(c);
        }
        return this;
    }

    /**
     * Define a largura mínima de uma coluna: numa janela estreita, as outras colunas encolhem
     * primeiro (use nas colunas de valor e de status, que não podem aparecer cortadas).
     *
     * @param coluna  o índice da coluna
     * @param largura a largura mínima em pixels
     * @return esta tabela, para encadear
     */
    public Tabela minimo(int coluna, int largura) {
        var col = getColumnModel().getColumn(coluna);
        col.setMinWidth(largura);
        col.setPreferredWidth(Math.max(col.getPreferredWidth(), largura));
        return this;
    }

    /**
     * O texto inteiro da célula sob o mouse, para quando ele aparece cortado com reticências.
     *
     * @param evento a posição do mouse
     * @return o texto da célula, ou {@code null} se ela não tem texto
     */
    @Override
    public String getToolTipText(MouseEvent evento) {
        int linha = rowAtPoint(evento.getPoint());
        int coluna = columnAtPoint(evento.getPoint());
        if (linha < 0 || coluna < 0) {
            return null;
        }
        Object valor = getValueAt(linha, coluna);
        if (valor instanceof Duas d) {
            return d.detalhe() == null || d.detalhe().isEmpty() ? d.titulo() : d.titulo() + " · " + d.detalhe();
        }
        if (valor instanceof Texto t) {
            return t.texto();
        }
        if (valor instanceof Pessoa p) {
            return p.detalhe() == null || p.detalhe().isEmpty() ? p.nome() : p.nome() + " · " + p.detalhe();
        }
        return valor instanceof String texto && !texto.isEmpty() ? texto : null;
    }

    /**
     * Define a largura de uma coluna.
     *
     * @param coluna  o índice da coluna
     * @param largura a largura preferida em pixels
     * @param fixa    {@code true} para não esticar nem encolher
     * @return esta tabela, para encadear
     */
    public Tabela largura(int coluna, int largura, boolean fixa) {
        var col = getColumnModel().getColumn(coluna);
        col.setPreferredWidth(largura);
        if (fixa) {
            col.setMinWidth(largura);
            col.setMaxWidth(largura);
        }
        return this;
    }

    /**
     * Pinta o fundo de uma linha (ex.: vermelho bem claro para "Atrasado").
     *
     * @param linha a linha
     * @param fundo a cor
     */
    public void destacarLinha(int linha, Color fundo) {
        fundoDaLinha.put(linha, fundo);
    }

    /**
     * O que fazer quando clicarem numa coluna (ex.: o botão "Editar").
     *
     * @param coluna a coluna
     * @param acao   recebe o número da linha clicada
     */
    public void aoClicar(int coluna, IntConsumer acao) {
        cliquesPorColuna.put(coluna, acao);
    }

    /**
     * O que fazer quando clicarem em qualquer lugar da linha.
     *
     * @param acao recebe o número da linha clicada
     */
    public void aoClicarNaLinha(IntConsumer acao) {
        this.cliqueNaLinha = acao;
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    /**
     * Coloca a tabela dentro de um card, com uma barra em cima (busca e filtros)
     * e um rodapé opcional, como nas listagens do design.
     *
     * @param barra  barra de cima, ou {@code null}
     * @param rodape texto do rodapé, ou {@code null}
     * @return o card pronto
     */
    public Cartao emCartao(JComponent barra, JComponent rodape) {
        Cartao cartao = new Cartao(new BorderLayout());
        cartao.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        if (barra != null) {
            barra.setOpaque(false);
            barra.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
            cartao.add(barra, BorderLayout.NORTH);
        }
        JScrollPane rolagem = new JScrollPane(this);
        rolagem.setBorder(BorderFactory.createMatteBorder(barra != null ? 1 : 0, 0, 0, 0, Tema.BORDA));
        rolagem.getViewport().setBackground(Tema.SUPERFICIE);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        cartao.add(rolagem, BorderLayout.CENTER);
        if (rodape != null) {
            rodape.setOpaque(false);
            rodape.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.BORDA),
                    BorderFactory.createEmptyBorder(12, 20, 12, 20)));
            cartao.add(rodape, BorderLayout.SOUTH);
        }
        return cartao;
    }

    // ------------------------------------------------------------------
    // Desenho das células
    // ------------------------------------------------------------------

    private int margemEsquerda(int coluna) {
        return coluna == 0 ? 20 : 10;
    }

    private int margemDireita(int coluna) {
        return coluna == getColumnCount() - 1 ? 20 : 10;
    }

    /** Desenha cada célula conforme o tipo do valor. */
    private final class Celula implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            boolean direita = colunasDireita.contains(coluna);
            JComponent conteudo = criarConteudo(valor, direita);

            JPanel celula = new JPanel(new BorderLayout());
            Color fundo = fundoDaLinha.getOrDefault(linha, Tema.SUPERFICIE);
            if (selecionada) {
                fundo = Tema.AZUL_50;
            } else if (linha == linhaSobMouse) {
                fundo = Tema.FUNDO_APP;
            }
            celula.setBackground(fundo);
            celula.setBorder(BorderFactory.createEmptyBorder(0, margemEsquerda(coluna), 0, margemDireita(coluna)));

            // a "cola" do lado oposto alinha à esquerda ou à direita, e o texto que não cabe
            // encolhe com reticências; o BoxLayout com "cola" em cima e embaixo centraliza na altura
            JPanel horizontal = new JPanel() {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            horizontal.setOpaque(false);
            horizontal.setLayout(new BoxLayout(horizontal, BoxLayout.X_AXIS));
            if (direita) {
                horizontal.add(Box.createHorizontalGlue());
            }
            horizontal.add(conteudo);
            if (!direita) {
                horizontal.add(Box.createHorizontalGlue());
            }
            JPanel vertical = new JPanel();
            vertical.setOpaque(false);
            vertical.setLayout(new BoxLayout(vertical, BoxLayout.Y_AXIS));
            vertical.add(Box.createVerticalGlue());
            vertical.add(horizontal);
            vertical.add(Box.createVerticalGlue());
            celula.add(vertical, BorderLayout.CENTER);
            return celula;
        }

        private JComponent criarConteudo(Object valor, boolean direita) {
            if (valor instanceof Duas d) {
                return duasLinhas(d.titulo(), d.detalhe(), d.corTitulo(), direita, null);
            }
            if (valor instanceof Texto t) {
                return rotulo(t.texto(), t.peso(), Tema.FS_CORPO, t.cor());
            }
            if (valor instanceof Selo s) {
                return s.criar();
            }
            if (valor instanceof Pessoa p) {
                JPanel linhaPessoa = new JPanel();
                linhaPessoa.setOpaque(false);
                linhaPessoa.setLayout(new BoxLayout(linhaPessoa, BoxLayout.X_AXIS));
                linhaPessoa.add(new Avatar(p.nome(), 32));
                linhaPessoa.add(Box.createHorizontalStrut(Tema.SP_3));
                linhaPessoa.add(duasLinhas(p.nome(), p.detalhe(), null, false, p.selos()));
                return linhaPessoa;
            }
            if (valor instanceof Acao a) {
                Botao b = a.icone() != null ? new Botao(a.texto(), a.icone(), a.estilo()) : new Botao(a.texto(), a.estilo());
                return b.pequeno();
            }
            if (valor instanceof JComponent c) {
                return c;
            }
            return rotulo(valor == null ? "" : valor.toString(), Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_1);
        }

        private JComponent duasLinhas(String titulo, String detalhe, Color cor, boolean direita, List<Selo> selos) {
            JPanel p = new JPanel();
            p.setOpaque(false);
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            float alinhamento = direita ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT;

            JPanel linha1 = new JPanel();
            linha1.setOpaque(false);
            linha1.setLayout(new BoxLayout(linha1, BoxLayout.X_AXIS));
            if (direita) {
                linha1.add(Box.createHorizontalGlue());
            }
            linha1.add(rotulo(titulo, Tema.Peso.MEDIO, Tema.FS_CORPO, cor != null ? cor : Tema.TEXTO_1));
            if (selos != null) {
                for (Selo s : selos) {
                    linha1.add(Box.createHorizontalStrut(Tema.SP_2));
                    linha1.add(s.criar());
                }
            }
            linha1.setAlignmentX(alinhamento);
            p.add(linha1);
            if (detalhe != null && !detalhe.isEmpty()) {
                JLabel l2 = rotulo(detalhe, Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3);
                l2.setAlignmentX(alinhamento);
                p.add(Box.createVerticalStrut(2));
                p.add(l2);
            }
            return p;
        }

        private JLabel rotulo(String texto, Tema.Peso peso, float tamanho, Color cor) {
            JLabel l = new JLabel(texto);
            l.setFont(Tema.fonte(peso, tamanho));
            l.setForeground(cor);
            l.setMinimumSize(new Dimension(0, l.getPreferredSize().height));
            return l;
        }
    }

    /** Títulos das colunas: texto pequeno e cinza, fundo claro. */
    private final class CelulaCabecalho implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            JLabel l = new JLabel(valor == null ? "" : valor.toString());
            l.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_LEGENDA));
            l.setForeground(Tema.TEXTO_2);
            l.setOpaque(true);
            l.setBackground(Tema.FUNDO_APP);
            l.setHorizontalAlignment(colunasDireita.contains(coluna) ? SwingConstants.RIGHT : SwingConstants.LEFT);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.BORDA),
                    BorderFactory.createEmptyBorder(0, margemEsquerda(coluna), 0, margemDireita(coluna))));
            return l;
        }
    }
}

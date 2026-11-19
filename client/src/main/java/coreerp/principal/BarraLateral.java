package coreerp.principal;

import coreerp.usuario.UsuarioDTO;
import coreerp.visual.Botao;
import coreerp.visual.Icone;
import coreerp.visual.Logo;
import coreerp.visual.PainelGradiente;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * O menu lateral (sidebar) do backoffice, igual ao protótipo.
 *
 * <ul>
 *   <li>topo: a logo do CoreERP e o nome da loja;</li>
 *   <li>meio: os módulos, separados nos grupos Operação, Gestão e Sistema.
 *       Só aparecem os módulos que o papel do usuário pode ver (RN01);
 *       grupo sem nenhum item some;</li>
 *   <li>rodapé: inicial, nome e papel do usuário, e o botão "Sair".</li>
 * </ul>
 */
public class BarraLateral extends PainelGradiente {

    private final Map<Modulo, ItemMenu> itens = new EnumMap<>(Modulo.class);

    /**
     * Monta o menu para o usuário logado.
     *
     * @param usuario   quem está logado (define o que aparece)
     * @param aoEscolher chamado quando o usuário clica num módulo
     * @param aoSair    chamado quando o usuário clica em "Sair"
     */
    public BarraLateral(UsuarioDTO usuario, Consumer<Modulo> aoEscolher, Runnable aoSair) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(Tema.LARGURA_SIDEBAR, 0));

        add(criarMarca(), BorderLayout.NORTH);
        add(criarNavegacao(usuario, aoEscolher), BorderLayout.CENTER);
        add(criarRodape(usuario, aoSair), BorderLayout.SOUTH);
    }

    /**
     * Destaca no menu o módulo que está aberto.
     *
     * @param modulo o módulo aberto
     */
    public void marcarAtivo(Modulo modulo) {
        itens.forEach((m, item) -> item.setAtivo(m == modulo));
    }

    /**
     * Os módulos que aparecem no menu, na ordem.
     *
     * @return a lista de módulos visíveis
     */
    public List<Modulo> modulosVisiveis() {
        return List.copyOf(itens.keySet());
    }

    // ------------------------------------------------------------------

    private JComponent criarMarca() {
        JPanel marca = transparente(new JPanel());
        marca.setLayout(new BoxLayout(marca, BoxLayout.Y_AXIS));
        marca.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 14));

        JComponent logo = Logo.criar(30);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel loja = new JLabel("Sabor & Magia Confeitaria");
        loja.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_LEGENDA));
        loja.setForeground(Tema.MARCA_TEXTO_SUAVE);
        loja.setAlignmentX(Component.LEFT_ALIGNMENT);

        marca.add(logo);
        marca.add(Box.createVerticalStrut(4));
        marca.add(loja);
        return marca;
    }

    private JComponent criarNavegacao(UsuarioDTO usuario, Consumer<Modulo> aoEscolher) {
        JPanel nav = transparente(new JPanel());
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(BorderFactory.createEmptyBorder(8, 12, 16, 12));

        for (Modulo.Grupo grupo : Modulo.Grupo.values()) {
            boolean grupoTemItem = false;
            for (Modulo modulo : Modulo.values()) {
                if (modulo.getGrupo() != grupo || !modulo.visivelPara(usuario.papel())) {
                    continue;
                }
                if (!grupoTemItem) { // primeiro item do grupo: coloca o rótulo antes
                    if (nav.getComponentCount() > 0) {
                        nav.add(Box.createVerticalStrut(18));
                    }
                    nav.add(rotuloGrupo(grupo.getRotulo()));
                    grupoTemItem = true;
                }
                ItemMenu item = new ItemMenu(modulo.getRotulo());
                item.setIcon(modulo.getIcone().icone(18)); // o ícone pega a cor do texto do item
                item.addActionListener(e -> aoEscolher.accept(modulo));
                itens.put(modulo, item);
                nav.add(item);
                nav.add(Box.createVerticalStrut(2));
            }
        }

        JScrollPane rolagem = new JScrollPane(nav);
        rolagem.setOpaque(false);
        rolagem.getViewport().setOpaque(false);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return rolagem;
    }

    private JComponent rotuloGrupo(String texto) {
        JLabel rotulo = new JLabel(texto.toUpperCase());
        rotulo.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_ROTULO_GRUPO));
        rotulo.setForeground(Tema.MARCA_TEXTO_GRUPO);
        rotulo.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 0));
        rotulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        return rotulo;
    }

    private JComponent criarRodape(UsuarioDTO usuario, Runnable aoSair) {
        JPanel rodape = transparente(new JPanel(new BorderLayout(Tema.SP_3, 0)));
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 36)),
                BorderFactory.createEmptyBorder(16, 14, 16, 14)));

        JPanel textos = transparente(new JPanel());
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        JLabel nome = new JLabel(usuario.nome());
        nome.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_CORPO));
        nome.setForeground(Color.WHITE);
        JLabel papel = new JLabel(usuario.papel().getNomeExibicao());
        papel.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_LEGENDA));
        papel.setForeground(Tema.MARCA_TEXTO_SUAVE);
        textos.add(Box.createVerticalGlue());
        textos.add(nome);
        textos.add(Box.createVerticalStrut(2));
        textos.add(papel);
        textos.add(Box.createVerticalGlue());

        Botao sair = new Botao("Sair", Icone.LOG_OUT, Botao.Estilo.SOBRE_MARCA);
        sair.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
        sair.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        sair.addActionListener(e -> aoSair.run());
        JPanel centralizarSair = transparente(new JPanel(new java.awt.GridBagLayout()));
        centralizarSair.add(sair);

        rodape.add(new Avatar(usuario.nome()), BorderLayout.WEST);
        rodape.add(textos, BorderLayout.CENTER);
        rodape.add(centralizarSair, BorderLayout.EAST);
        return rodape;
    }

    private static <T extends JComponent> T transparente(T componente) {
        componente.setOpaque(false);
        return componente;
    }

    // ------------------------------------------------------------------

    /** Um item do menu: 40px de altura, cantos de 8px, fundo claro quando ativo. */
    private static class ItemMenu extends JButton {

        private boolean ativo;

        ItemMenu(String texto) {
            super(texto);
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(Tema.SP_3);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            // Quando o mouse entra ou sai do item, atualiza a cor do texto
            getModel().addChangeListener(e -> atualizarCorDoTexto());
            setAtivo(false);
        }

        void setAtivo(boolean ativo) {
            this.ativo = ativo;
            setFont(Tema.fonte(ativo ? Tema.Peso.SEMINEGRITO : Tema.Peso.MEDIO, Tema.FS_CORPO));
            atualizarCorDoTexto();
            repaint();
        }

        private void atualizarCorDoTexto() {
            setForeground(ativo || getModel().isRollover() ? Color.WHITE : Tema.MARCA_TEXTO_ITEM);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 40);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(super.getPreferredSize().width, 40);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fundo = null;
            if (ativo) {
                fundo = new Color(255, 255, 255, 46);        // rgba(255,255,255,.18)
            } else if (getModel().isRollover()) {
                fundo = new Color(255, 255, 255, 31);        // rgba(255,255,255,.12)
            }
            if (fundo != null) {
                g2.setColor(fundo);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Tema.RAIO_MEDIO * 2, Tema.RAIO_MEDIO * 2);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Círculo com a inicial do usuário. */
    private static class Avatar extends JComponent {

        private final String inicial;

        Avatar(String nome) {
            this.inicial = nome.isBlank() ? "?" : nome.substring(0, 1).toUpperCase();
            setPreferredSize(new Dimension(36, 36));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int y = (getHeight() - 36) / 2;
            g2.setColor(new Color(255, 255, 255, 46));
            g2.fillOval(0, y, 36, 36);
            g2.setColor(Color.WHITE);
            g2.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_CORPO));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(inicial, (36 - fm.stringWidth(inicial)) / 2, y + (36 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}

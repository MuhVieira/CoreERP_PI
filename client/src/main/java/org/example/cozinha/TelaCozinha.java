package org.example.cozinha;

import org.example.principal.Tela;
import org.example.visual.Blocos;
import org.example.visual.Botao;
import org.example.visual.Icone;
import org.example.visual.SeloStatus;
import org.example.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Cozinha (prancheta 4 do design): quadro de produção com as colunas
 * A produzir → Em produção → Pronto.
 *
 * <p>Cada coluna é ordenada pela hora de entrega e as atrasadas ficam em vermelho no topo.
 * Restrições alimentares aparecem em faixa forte (vermelho, caixa alta, ícone), como manda
 * o RN07. Os botões movem as comandas entre as colunas (dados de exemplo); no sistema final
 * eles mudam o status do pedido pelo {@code PedidoService} (Dupla 1).</p>
 *
 * <p>O design original é para tablet (botões grandes). Esta versão é a de desktop,
 * com os mesmos elementos.</p>
 */
public class TelaCozinha extends JPanel implements Tela {

    private enum Etapa { A_PRODUZIR, EM_PRODUCAO, PRONTO }

    /** Uma comanda no quadro. */
    private static final class Comanda {
        final int numero;
        final boolean entrega;
        final String hora;
        final String quando;
        final boolean atrasada;
        final String cliente;
        final String item;
        final List<String> restricoes;   // ex.: "SEM LACTOSE" (vermelho) ou "-SEM COCO" (ingrediente removido)
        final String observacao;
        final int ordem;
        Etapa etapa;

        Comanda(int numero, boolean entrega, String hora, String quando, boolean atrasada, String cliente,
                String item, List<String> restricoes, String observacao, Etapa etapa) {
            this.numero = numero;
            this.entrega = entrega;
            this.hora = hora;
            this.quando = quando;
            this.atrasada = atrasada;
            this.cliente = cliente;
            this.item = item;
            this.restricoes = restricoes;
            this.observacao = observacao;
            this.etapa = etapa;
            this.ordem = Integer.parseInt(hora.replace(":", ""));
        }
    }

    private final List<Comanda> comandas = comandasDeExemplo();
    private final JPanel quadro = new JPanel(new GridLayout(1, 3, Tema.SP_4, 0));
    private final JLabel resumoTopo = new JLabel();

    /** Monta o quadro. */
    public TelaCozinha() {
        super(new BorderLayout(0, Tema.SP_4));
        setOpaque(false);
        quadro.setOpaque(false);

        SeloStatus data = new SeloStatus("Segunda, 12/10", SeloStatus.Tom.CINZA, Icone.CALENDAR);
        resumoTopo.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_CORPO));
        resumoTopo.setForeground(Tema.TEXTO_2);
        add(Blocos.linha(Tema.SP_3, data, resumoTopo), BorderLayout.NORTH);
        add(quadro, BorderLayout.CENTER);
        montar();
    }

    private void montar() {
        quadro.removeAll();
        quadro.add(coluna("A produzir", Etapa.A_PRODUZIR, new Color(0xFFF8EB), new Color(0x8A3B0A), new Color(0xD97706)));
        quadro.add(coluna("Em produção", Etapa.EM_PRODUCAO, new Color(0xEEF4FF), new Color(0x1E3F9E), new Color(0x2563EB)));
        quadro.add(coluna("Pronto", Etapa.PRONTO, new Color(0xF4F0FF), new Color(0x5B21B6), new Color(0x7C3AED)));
        long atrasadas = comandas.stream().filter(c -> c.atrasada && c.etapa != Etapa.PRONTO).count();
        resumoTopo.setText(comandas.size() + " comandas hoje  ·  " + atrasadas + " atrasadas");
        quadro.revalidate();
        quadro.repaint();
    }

    private JComponent coluna(String titulo, Etapa etapa, Color fundo, Color corTitulo, Color ponto) {
        List<Comanda> daColuna = new ArrayList<>(comandas.stream().filter(c -> c.etapa == etapa).toList());
        daColuna.sort(Comparator.comparing((Comanda c) -> !c.atrasada).thenComparingInt(c -> c.ordem));

        JPanel lista = new JPanel();
        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        for (Comanda c : daColuna) {
            JComponent cartao = new CartaoComanda(c);
            cartao.setAlignmentX(Component.LEFT_ALIGNMENT);
            lista.add(cartao);
            lista.add(Box.createVerticalStrut(Tema.SP_3));
        }
        if (daColuna.isEmpty()) {
            lista.add(Blocos.texto("Nada aqui agora", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_3));
        }

        JLabel nome = Blocos.texto(titulo, Tema.Peso.SEMINEGRITO, Tema.FS_H2 + 2, corTitulo);
        nome.setIcon(new PontoIcone(ponto));
        nome.setIconTextGap(Tema.SP_2);
        JLabel contador = Blocos.texto(" " + daColuna.size() + " ", Tema.Peso.SEMINEGRITO, Tema.FS_CORPO, corTitulo);
        contador.setOpaque(true);
        contador.setBackground(Color.WHITE);
        contador.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

        JPanel coluna = new JPanel(new BorderLayout(0, Tema.SP_3)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fundo);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        coluna.setOpaque(false);
        coluna.setBorder(BorderFactory.createEmptyBorder(16, 12, 12, 12));
        coluna.add(Blocos.linha(Tema.SP_2, nome, contador), BorderLayout.NORTH);
        coluna.add(Blocos.rolavel(lista), BorderLayout.CENTER);
        return coluna;
    }

    private void mover(Comanda c, Etapa destino) {
        c.etapa = destino;
        montar();
    }

    private void tirarDoQuadro(Comanda c) {
        comandas.remove(c);
        montar();
    }

    // ------------------------------------------------------------------

    /** O cartão de uma comanda: cabeçalho (número, tipo, hora) e corpo (cliente, item, restrições, botões). */
    private final class CartaoComanda extends JPanel {

        private static final int ALTURA_CABECALHO = 68;
        private final Comanda c;

        CartaoComanda(Comanda c) {
            super(new BorderLayout());
            this.c = c;
            setOpaque(false);
            add(criarCabecalho(), BorderLayout.NORTH);
            add(criarCorpo(), BorderLayout.CENTER);
        }

        private JComponent criarCabecalho() {
            Color texto = c.atrasada ? Color.WHITE : Tema.TEXTO_1;
            JLabel numero = new JLabel("#" + c.numero);
            numero.setFont(Tema.fonteMono(17f).deriveFont(java.awt.Font.BOLD));
            numero.setForeground(texto);
            JLabel tipo = Blocos.texto(c.entrega ? "Entrega" : "Retirada", Tema.Peso.MEDIO, Tema.FS_PEQUENO, texto);
            tipo.setIcon((c.entrega ? Icone.BIKE : Icone.STORE).icone(14, texto));
            tipo.setIconTextGap(4);
            JLabel hora = Blocos.texto(c.hora, Tema.Peso.SEMINEGRITO, 22f, texto);
            hora.setHorizontalAlignment(JLabel.RIGHT);
            JLabel quando = Blocos.texto(c.quando, Tema.Peso.MEDIO, Tema.FS_LEGENDA, texto);
            JPanel direita = Blocos.coluna(0, hora, quando);
            hora.setAlignmentX(Component.RIGHT_ALIGNMENT);
            quando.setAlignmentX(Component.RIGHT_ALIGNMENT);
            JPanel p = Blocos.esquerdaDireita(Blocos.linha(Tema.SP_3, numero, tipo), direita);
            p.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            p.setPreferredSize(new Dimension(10, ALTURA_CABECALHO));
            return p;
        }

        private JComponent criarCorpo() {
            JPanel corpo = new JPanel();
            corpo.setOpaque(false);
            corpo.setLayout(new BoxLayout(corpo, BoxLayout.Y_AXIS));
            corpo.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
            corpo.add(Blocos.texto(c.cliente, Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2));
            corpo.add(Box.createVerticalStrut(6));
            corpo.add(Blocos.texto(c.item, Tema.Peso.SEMINEGRITO, 19f, Tema.TEXTO_1));
            for (String r : c.restricoes) {
                corpo.add(Box.createVerticalStrut(Tema.SP_2));
                corpo.add(new FaixaRestricao(r));
            }
            if (c.observacao != null) {
                corpo.add(Box.createVerticalStrut(Tema.SP_2));
                JLabel obs = Blocos.texto(c.observacao, Tema.Peso.MEDIO, Tema.FS_CORPO, new Color(0x8A3B0A));
                obs.setIcon(Icone.MESSAGE_SQUARE_TEXT.icone(16, new Color(0x8A3B0A)));
                obs.setIconTextGap(Tema.SP_2);
                obs.setOpaque(true);
                obs.setBackground(new Color(0xFEF3C7));
                obs.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                corpo.add(obs);
            }
            corpo.add(Box.createVerticalStrut(Tema.SP_3));
            corpo.add(criarBotoes());
            for (Component comp : corpo.getComponents()) {
                ((JComponent) comp).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
            return corpo;
        }

        private JComponent criarBotoes() {
            JButton principal;
            JButton voltar = null;
            switch (c.etapa) {
                case A_PRODUZIR -> {
                    principal = new BotaoCozinha("Iniciar produção", Icone.PLAY, new Color(0x1E40AF), Color.WHITE);
                    principal.addActionListener(e -> mover(c, Etapa.EM_PRODUCAO));
                }
                case EM_PRODUCAO -> {
                    principal = new BotaoCozinha("Marcar pronto", Icone.CHECK, new Color(0x5B21B6), Color.WHITE);
                    principal.addActionListener(e -> mover(c, Etapa.PRONTO));
                    voltar = botaoVoltar(Etapa.A_PRODUZIR);
                }
                default -> {
                    principal = new BotaoCozinha(c.entrega ? "Saiu para entrega" : "Levar ao balcão",
                            Icone.CIRCLE_CHECK, new Color(0xEDE9FE), new Color(0x5B21B6));
                    principal.addActionListener(e -> tirarDoQuadro(c));
                    voltar = botaoVoltar(Etapa.EM_PRODUCAO);
                }
            }
            JButton imprimir = new Botao("", Icone.PRINTER, Botao.Estilo.SECUNDARIO);
            imprimir.setToolTipText("Imprimir comanda");
            imprimir.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            imprimir.addActionListener(e -> JOptionPane.showMessageDialog(this,
                    "Comanda #" + c.numero + " em tela/PDF (impressão térmica 80 mm fica como melhoria).",
                    "Imprimir comanda", JOptionPane.INFORMATION_MESSAGE));

            JPanel linha = new JPanel(new BorderLayout(Tema.SP_2, 0));
            linha.setOpaque(false);
            linha.add(principal, BorderLayout.CENTER);
            JPanel extras = new JPanel(new FlowLayout(FlowLayout.RIGHT, Tema.SP_2, 0));
            extras.setOpaque(false);
            if (voltar != null) {
                extras.add(voltar);
            }
            extras.add(imprimir);
            linha.add(extras, BorderLayout.EAST);
            linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            return linha;
        }

        private JButton botaoVoltar(Etapa destino) {
            JButton b = new Botao("", Icone.UNDO_2, Botao.Estilo.SECUNDARIO);
            b.setToolTipText("Voltar uma etapa");
            b.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            b.addActionListener(e -> mover(c, destino));
            return b;
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape forma = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 22, 22);
            g2.setClip(forma);
            g2.setColor(Tema.SUPERFICIE);
            g2.fill(forma);
            g2.setColor(c.atrasada ? new Color(0xDC2626) : Tema.SUPERFICIE_SUAVE);
            g2.fillRect(0, 0, getWidth(), ALTURA_CABECALHO);
            g2.setClip(null);
            g2.setColor(c.atrasada ? new Color(0xDC2626) : Tema.BORDA);
            g2.setStroke(new BasicStroke(c.atrasada ? 2f : 1f));
            g2.draw(forma);
            g2.dispose();
        }
    }

    /** Faixa forte de restrição: vermelha para alergia/intolerância, azul-marinho para ingrediente removido. */
    private static final class FaixaRestricao extends JLabel {

        FaixaRestricao(String texto) {
            boolean removido = texto.startsWith("-");
            String t = removido ? texto.substring(1) : texto;
            setText(t);
            setFont(Tema.fonte(Tema.Peso.NEGRITO, Tema.FS_CORPO + 1));
            setForeground(Color.WHITE);
            setIcon((removido ? Icone.BAN : Icone.TRIANGLE_ALERT).icone(16, Color.WHITE));
            setIconTextGap(Tema.SP_2);
            setOpaque(true);
            setBackground(removido ? Tema.AZUL_MARINHO_900 : new Color(0xB91C1C));
            setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        }

        @Override
        public Dimension getMaximumSize() {
            Dimension d = getPreferredSize();
            boolean removido = getBackground().equals(Tema.AZUL_MARINHO_900);
            return removido ? d : new Dimension(Integer.MAX_VALUE, d.height);
        }
    }

    /** Botão grande colorido da cozinha. */
    private static final class BotaoCozinha extends JButton {

        private final Color fundo;

        BotaoCozinha(String texto, Icone icone, Color fundo, Color textoCor) {
            super(texto, icone.icone(18, textoCor));
            this.fundo = fundo;
            setForeground(textoCor);
            setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_CORPO + 1));
            setIconTextGap(6);
            setMargin(new java.awt.Insets(0, 8, 0, 8));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(10, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? fundo.darker() : fundo);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Pontinho colorido antes do nome da coluna. */
    private record PontoIcone(Color cor) implements javax.swing.Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(cor);
            g2.fillOval(x, y + 1, 10, 10);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (do design)
    // ------------------------------------------------------------------

    private static List<Comanda> comandasDeExemplo() {
        return new ArrayList<>(List.of(
                new Comanda(1050, true, "13:30", "Atrasado 40 min", true, "João Pedro Alves", "1×  Torta de limão",
                        List.of(), null, Etapa.A_PRODUZIR),
                new Comanda(1047, true, "15:00", "Hoje · em 50 min", false, "Café da Praça ME", "20×  Bolo de pote",
                        List.of("-SEM COCO"), "Embalar em 2 caixas de 10", Etapa.A_PRODUZIR),
                new Comanda(1053, false, "16:00", "Hoje · em 1h50", false, "Fernanda Rocha", "1×  Naked cake 1,5 kg",
                        List.of("SEM LACTOSE"), null, Etapa.A_PRODUZIR),
                new Comanda(1051, false, "14:00", "Atrasado 10 min", true, "Beatriz Santos", "6×  Bolo de pote",
                        List.of("SEM LACTOSE"), null, Etapa.EM_PRODUCAO),
                new Comanda(1042, false, "16:30", "Hoje · em 2h20", false, "Carlos Henrique Lima", "2×  Brigadeiro gourmet · cento",
                        List.of("-SEM GRANULADO", "ALERGIA A AMENDOIM"), null, Etapa.EM_PRODUCAO),
                new Comanda(1045, true, "14:30", "Hoje · em 20 min", false, "Lívia Castro", "1×  Torta de limão",
                        List.of(), null, Etapa.PRONTO),
                new Comanda(1041, false, "17:00", "Hoje · em 2h50", false, "Mariana Souza", "1×  Bolo de festa 2 kg",
                        List.of(), null, Etapa.PRONTO)
        ));
    }
}

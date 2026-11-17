package org.example.principal;

import org.example.usuario.UsuarioDTO;
import org.example.visual.Botao;
import org.example.visual.CabecalhoPagina;
import org.example.visual.Icone;
import org.example.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.EnumMap;
import java.util.Map;

/**
 * O que aparece depois do login: menu lateral à esquerda e, à direita,
 * o cabeçalho da página e a tela do módulo escolhido.
 *
 * <p>As telas ficam empilhadas num {@link CardLayout}: só uma aparece por vez,
 * e trocar de módulo só muda qual está por cima. Cada tela é criada uma vez só,
 * na primeira vez que o módulo é aberto.</p>
 */
public class AreaLogada extends JPanel {

    private final BarraLateral barraLateral;
    private final CabecalhoPagina cabecalho = new CabecalhoPagina();
    private final CardLayout pilha = new CardLayout();
    private final JPanel conteudo = new JPanel(pilha);
    private final Map<Modulo, JComponent> telasCriadas = new EnumMap<>(Modulo.class);
    private Modulo moduloAberto;

    /**
     * Monta a área para o usuário logado e abre o primeiro módulo que ele pode ver.
     *
     * @param usuario quem entrou
     * @param aoSair  o que fazer quando ele clicar em "Sair"
     */
    public AreaLogada(UsuarioDTO usuario, Runnable aoSair) {
        super(new BorderLayout());
        barraLateral = new BarraLateral(usuario, this::abrir, aoSair);

        conteudo.setOpaque(false);
        JPanel corpo = new JPanel(new BorderLayout());
        corpo.setBackground(Tema.FUNDO_APP);
        corpo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_6, Tema.SP_10, Tema.SP_10, Tema.SP_10));
        corpo.add(conteudo, BorderLayout.CENTER);

        JPanel principal = new JPanel(new BorderLayout());
        principal.add(cabecalho, BorderLayout.NORTH);
        principal.add(corpo, BorderLayout.CENTER);

        add(barraLateral, BorderLayout.WEST);
        add(principal, BorderLayout.CENTER);

        // Administrativo começa no Dashboard; Operacional, no primeiro módulo dele (Pedidos)
        if (!barraLateral.modulosVisiveis().isEmpty()) {
            abrir(barraLateral.modulosVisiveis().get(0));
        }
    }

    /**
     * Abre um módulo: atualiza o cabeçalho, destaca o item do menu e mostra a tela.
     *
     * @param modulo o módulo escolhido no menu
     */
    public void abrir(Modulo modulo) {
        JComponent tela = telasCriadas.computeIfAbsent(modulo, m -> {
            JComponent nova = RegistroDeTelas.criar(m);
            conteudo.add(nova, m.name());
            if (nova instanceof Tela t) {
                // a tela avisa quando muda de parte (ex.: lista → novo pedido)
                t.conectarCabecalho(() -> {
                    if (moduloAberto == m) {
                        atualizarCabecalho(m, nova);
                    }
                });
            }
            return nova;
        });
        moduloAberto = modulo;
        barraLateral.marcarAtivo(modulo);
        pilha.show(conteudo, modulo.name());

        if (tela instanceof Tela t) {
            t.aoAbrir();
        }
        atualizarCabecalho(modulo, tela);
    }

    /** Monta o cabeçalho com o que a tela aberta pede (título, caminho, botão ou passos). */
    private void atualizarCabecalho(Modulo modulo, JComponent tela) {
        Tela t = tela instanceof Tela comoTela ? comoTela : null;

        String caminho = modulo.getGrupo().getRotulo() + "  ›  " + modulo.getRotulo();
        if (t != null && t.caminho() != null) {
            caminho += "  ›  " + t.caminho();
        }
        String titulo = t != null && t.titulo() != null ? t.titulo() : modulo.getRotulo();
        String subtitulo = t != null && t.subtitulo() != null ? t.subtitulo() : modulo.getDescricao();

        JComponent direita = t != null ? t.direitaDoCabecalho() : null;
        if (direita == null && modulo.getAcaoPrincipal() != null && (t == null || t.mostrarAcaoPrincipal())) {
            Botao acao = new Botao(modulo.getAcaoPrincipal(), Icone.PLUS, Botao.Estilo.PRIMARIO);
            if (t != null) {
                acao.addActionListener(e -> t.acaoPrincipal());
            }
            direita = acao;
        }
        cabecalho.mostrar(caminho, titulo, subtitulo, direita);
    }
}

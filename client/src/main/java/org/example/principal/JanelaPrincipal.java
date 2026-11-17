package org.example.principal;

import org.example.login.TelaLogin;
import org.example.usuario.UsuarioDTO;

import javax.swing.JFrame;
import java.awt.Dimension;

/**
 * A única janela do CoreERP na estação.
 *
 * <p>Ela alterna entre duas telas: o {@link TelaLogin login} e a {@link AreaLogada área logada}
 * (menu + módulos). Ao clicar em "Sair", volta para o login.</p>
 */
public class JanelaPrincipal extends JFrame {

    /** Cria a janela já mostrando o login. */
    public JanelaPrincipal() {
        super("CoreERP · Sabor & Magia Confeitaria");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        setSize(1440, 900);           // tamanho das pranchetas do design
        setLocationRelativeTo(null);  // centraliza na tela
        mostrarLogin();
    }

    /** Mostra a tela de login. */
    public void mostrarLogin() {
        Sessao.encerrar();
        trocarConteudo(new TelaLogin(ConexaoHost.usuarios(), this::entrar));
    }

    /**
     * Chamado pela tela de login quando o usuário e a senha estão certos.
     *
     * @param usuario quem entrou
     */
    private void entrar(UsuarioDTO usuario) {
        Sessao.iniciar(usuario);
        trocarConteudo(new AreaLogada(usuario, this::mostrarLogin));
    }

    private void trocarConteudo(java.awt.Container novo) {
        setContentPane(novo);
        revalidate();
        repaint();
    }
}

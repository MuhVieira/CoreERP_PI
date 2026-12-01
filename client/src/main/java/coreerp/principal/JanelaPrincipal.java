package coreerp.principal;

import coreerp.login.TelaLogin;
import coreerp.usuario.UsuarioDTO;

import javax.swing.JFrame;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * A única janela do CoreERP na estação.
 *
 * <p>Ela alterna entre duas telas: o {@link TelaLogin login} e a {@link AreaLogada área logada}
 * (menu + módulos). Ao clicar em "Sair", volta para o login.</p>
 */
public class JanelaPrincipal extends JFrame {

    private AreaLogada areaLogada;

    /**
     * Cria a janela já mostrando o login, no tamanho das pranchetas do design (1440 × 900) e
     * centralizada na tela do usuário. Numa tela menor que isso, a janela abre maximizada.
     */
    public JanelaPrincipal() {
        super("CoreERP · Sabor & Magia Confeitaria");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Rectangle area = EscalaDaTela.areaLivre(EscalaDaTela.telaDoUsuario());
        Dimension tamanho = EscalaDaTela.tamanhoDaJanela(area.width, area.height);
        setMinimumSize(new Dimension(Math.min(1100, area.width), Math.min(680, area.height)));
        setSize(tamanho);
        setLocation(area.x + (area.width - tamanho.width) / 2, area.y + (area.height - tamanho.height) / 2);
        if (tamanho.width < EscalaDaTela.LARGURA_DO_DESIGN || tamanho.height < EscalaDaTela.ALTURA_DO_DESIGN) {
            setExtendedState(MAXIMIZED_BOTH);
        }
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                encerrarAreaLogada();
            }
        });
        mostrarLogin();
    }

    /** Mostra a tela de login. */
    public void mostrarLogin() {
        encerrarAreaLogada();
        Sessao.encerrar();
        trocarConteudo(new TelaLogin(ConexaoHost.usuarios(), this::entrar));
    }

    /**
     * Chamado pela tela de login quando o usuário e a senha estão certos.
     *
     * @param usuario quem entrou
     */
    private void entrar(UsuarioDTO usuario) {
        encerrarAreaLogada();
        Sessao.iniciar(usuario);
        areaLogada = new AreaLogada(usuario, this::mostrarLogin);
        trocarConteudo(areaLogada);
    }

    private void encerrarAreaLogada() {
        if (areaLogada != null) {
            areaLogada.encerrar();
            areaLogada = null;
        }
    }

    private void trocarConteudo(java.awt.Container novo) {
        setContentPane(novo);
        revalidate();
        repaint();
    }
}

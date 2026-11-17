package org.example.login;

import org.example.comum.RegraDeNegocioException;
import org.example.usuario.UsuarioDTO;
import org.example.usuario.UsuarioService;
import org.example.visual.Botao;
import org.example.visual.Campos;
import org.example.visual.PainelGradiente;
import org.example.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Tela de login (M01, RF17).
 *
 * <p>À esquerda, o painel com o gradiente da marca; à direita, o formulário.
 * O protótipo não tinha esta tela, então ela segue o design system: cores, fontes,
 * campos de 38px, botão primário com verbo e erro que diz o que fazer.</p>
 *
 * <p>A conferência da senha é feita pelo {@link UsuarioService}, dentro de um
 * {@link SwingWorker}: assim a tela não congela enquanto espera a resposta do Host.</p>
 */
public class TelaLogin extends JPanel {

    private final UsuarioService usuarioService;
    private final Consumer<UsuarioDTO> aoEntrar;

    private final JTextField campoUsuario = Campos.estilizar(new JTextField(), "ex.: lucas");
    private final JPasswordField campoSenha = Campos.estilizar(new JPasswordField(), "Sua senha");
    private final JLabel mensagemErro = new JLabel(" ");
    private final Botao botaoEntrar = new Botao("Entrar", Botao.Estilo.PRIMARIO);

    /**
     * Cria a tela de login.
     *
     * @param usuarioService quem confere o usuário e a senha
     * @param aoEntrar       o que fazer depois que o login der certo (recebe o usuário)
     */
    public TelaLogin(UsuarioService usuarioService, Consumer<UsuarioDTO> aoEntrar) {
        super(new BorderLayout());
        this.usuarioService = usuarioService;
        this.aoEntrar = aoEntrar;

        add(criarPainelMarca(), BorderLayout.WEST);
        add(criarPainelFormulario(), BorderLayout.CENTER);

        // Enter em qualquer campo também entra
        campoUsuario.addActionListener(e -> campoSenha.requestFocusInWindow());
        campoSenha.addActionListener(e -> entrar());
        botaoEntrar.addActionListener(e -> entrar());

        // Cursor já no campo de usuário quando a tela aparece
        SwingUtilities.invokeLater(campoUsuario::requestFocusInWindow);
    }

    // ------------------------------------------------------------------
    // Montagem da tela
    // ------------------------------------------------------------------

    private JComponent criarPainelMarca() {
        PainelGradiente painel = new PainelGradiente(new BorderLayout());
        painel.setPreferredSize(new Dimension(520, 0));
        painel.setBorder(BorderFactory.createEmptyBorder(56, 56, 48, 56));

        JPanel topo = new JPanel();
        topo.setOpaque(false);
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));

        JLabel marca = new JLabel("CoreERP");
        marca.setFont(Tema.fonte(Tema.Peso.NEGRITO, 34f));
        marca.setForeground(Color.WHITE);

        JLabel loja = new JLabel("Sabor & Magia Confeitaria");
        loja.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_H3));
        loja.setForeground(Tema.MARCA_TEXTO_SUAVE);

        topo.add(marca);
        topo.add(Box.createVerticalStrut(Tema.SP_1));
        topo.add(loja);

        JLabel frase = new JLabel("<html>Pedidos, estoque e financeiro<br>da loja num lugar só.</html>");
        frase.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, 24f));
        frase.setForeground(Color.WHITE);

        JLabel apoio = new JLabel("<html>Do pedido no WhatsApp ao lucro real de cada encomenda.</html>");
        apoio.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_CORPO));
        apoio.setForeground(Tema.MARCA_TEXTO_SUAVE);

        JPanel base = new JPanel();
        base.setOpaque(false);
        base.setLayout(new BoxLayout(base, BoxLayout.Y_AXIS));
        base.add(frase);
        base.add(Box.createVerticalStrut(Tema.SP_3));
        base.add(apoio);

        painel.add(topo, BorderLayout.NORTH);
        painel.add(base, BorderLayout.SOUTH);
        return painel;
    }

    private JComponent criarPainelFormulario() {
        JPanel formulario = new JPanel();
        formulario.setOpaque(false);
        formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));
        formulario.setPreferredSize(new Dimension(360, 380));
        formulario.setMaximumSize(new Dimension(360, 380));

        JLabel titulo = new JLabel("Entrar");
        titulo.setFont(Tema.fonte(Tema.Peso.SEMINEGRITO, Tema.FS_TITULO_PAGINA));
        titulo.setForeground(Tema.TEXTO_1);

        JLabel subtitulo = new JLabel("<html>Use o usuário e a senha que o administrador cadastrou para você.</html>");
        subtitulo.setFont(Tema.fonte(Tema.Peso.REGULAR, Tema.FS_CORPO));
        subtitulo.setForeground(Tema.TEXTO_2);

        mensagemErro.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
        mensagemErro.setForeground(Tema.ACAO_PERIGO);

        JComponent[] linhas = {
                titulo, espaco(6), subtitulo, espaco(Tema.SP_8),
                Campos.rotulo("Usuário"), espaco(6), campoUsuario, espaco(Tema.SP_4),
                Campos.rotulo("Senha"), espaco(6), campoSenha, espaco(Tema.SP_3),
                mensagemErro, espaco(Tema.SP_3),
                botaoEntrar
        };
        for (JComponent c : linhas) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            formulario.add(c);
        }

        // GridBagLayout sem regras centraliza o formulário no espaço que sobrar
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setBackground(Tema.SUPERFICIE);
        centro.add(formulario);
        return centro;
    }

    private static JComponent espaco(int altura) {
        return (JComponent) Box.createVerticalStrut(altura);
    }

    // ------------------------------------------------------------------
    // Ação de entrar
    // ------------------------------------------------------------------

    private void entrar() {
        String login = campoUsuario.getText().trim();
        char[] senha = campoSenha.getPassword();

        if (login.isEmpty() || senha.length == 0) {
            mostrarErro("Preencha o usuário e a senha.", login.isEmpty() ? campoUsuario : campoSenha);
            return;
        }

        aguardando(true);

        // doInBackground roda FORA da EDT (pode esperar a rede sem congelar a tela).
        // done roda DE VOLTA na EDT (pode mexer na tela).
        new SwingWorker<UsuarioDTO, Void>() {
            @Override
            protected UsuarioDTO doInBackground() throws Exception {
                try {
                    return usuarioService.entrar(login, senha);
                } finally {
                    Arrays.fill(senha, '\0'); // apaga a senha da memória
                }
            }

            @Override
            protected void done() {
                aguardando(false);
                try {
                    aoEntrar.accept(get());
                } catch (ExecutionException e) {
                    tratarErro(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void tratarErro(Throwable causa) {
        if (causa instanceof RegraDeNegocioException) {
            campoSenha.setText("");
            mostrarErro(causa.getMessage(), campoSenha);
        } else if (causa instanceof RemoteException) {
            mostrarErro("<html>Não foi possível falar com o servidor. Confira se o computador "
                    + "do servidor está ligado e na mesma rede.</html>", null);
        } else {
            mostrarErro("Erro inesperado: " + causa.getMessage(), null);
        }
    }

    private void mostrarErro(String texto, JComponent campoComErro) {
        mensagemErro.setText(texto);
        campoUsuario.putClientProperty("JComponent.outline", null);
        campoSenha.putClientProperty("JComponent.outline", null);
        if (campoComErro != null) {
            campoComErro.putClientProperty("JComponent.outline", "error"); // borda vermelha (FlatLaf)
            campoComErro.requestFocusInWindow();
        }
    }

    private void aguardando(boolean sim) {
        botaoEntrar.setEnabled(!sim);
        botaoEntrar.setText(sim ? "Entrando..." : "Entrar");
        campoUsuario.setEnabled(!sim);
        campoSenha.setEnabled(!sim);
        if (sim) {
            mensagemErro.setText(" ");
        }
    }
}

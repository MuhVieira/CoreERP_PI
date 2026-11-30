package coreerp.login;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.UsuarioRemoto;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Versao;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Cartao;
import coreerp.visual.Digitacao;
import coreerp.visual.Icone;
import coreerp.visual.Logo;
import coreerp.visual.PainelGradiente;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Tela de login (M01, RF17).
 *
 * <p>À esquerda, o painel com o gradiente da marca: logo, a frase "Tudo no controle." e
 * para qual servidor a estação manda o login. À direita, o formulário dentro de um cartão,
 * com a versão do sistema embaixo. Segue o design do grupo (export "M01 · Login").</p>
 *
 * <p>A conferência da senha é feita pelo {@link UsuarioRemoto}, dentro de um
 * {@link SwingWorker}: assim a tela não congela enquanto espera a resposta do servidor.</p>
 */
public class TelaLogin extends JPanel {

    private final UsuarioRemoto usuarioRemoto;
    private final Consumer<UsuarioDTO> aoEntrar;

    private final JTextField campoUsuario = Digitacao.limitar(Campos.estilizar(new JTextField(), "ex.: lucas"), 50);
    private final JPasswordField campoSenha = Digitacao.limitar(Campos.estilizar(new JPasswordField(), "Sua senha"),
            Digitacao.TAMANHO_DA_SENHA);
    private final JLabel mensagemErro = new JLabel(" ");
    private final Botao botaoEntrar = new Botao("Entrar", Botao.Estilo.PRIMARIO);

    /**
     * Cria a tela de login.
     *
     * @param usuarioRemoto  quem confere o usuário e a senha
     * @param aoEntrar       o que fazer depois que o login der certo (recebe o usuário)
     */
    public TelaLogin(UsuarioRemoto usuarioRemoto, Consumer<UsuarioDTO> aoEntrar) {
        super(new BorderLayout());
        this.usuarioRemoto = usuarioRemoto;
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
        painel.setPreferredSize(new Dimension(600, 0));
        painel.setBorder(BorderFactory.createEmptyBorder(56, 56, 40, 56));

        // Topo: logo e nome da loja
        JPanel topo = coluna();
        topo.add(alinhado(Logo.criar(58)));
        topo.add(Box.createVerticalStrut(Tema.SP_3));
        topo.add(alinhado(texto("Sabor & Magia Confeitaria", Tema.Peso.REGULAR, Tema.FS_H3, Tema.MARCA_TEXTO_SUAVE)));

        // Meio: a frase e o que o sistema resolve
        JPanel meio = coluna();
        meio.add(alinhado(texto("Tudo no controle.", Tema.Peso.SEMINEGRITO, 36f, Color.WHITE)));
        meio.add(Box.createVerticalStrut(Tema.SP_4));
        meio.add(alinhado(texto("<html>CoreERP: do pedido no WhatsApp ao lucro no fim do mês.</html>",
                Tema.Peso.REGULAR, 16f, Tema.MARCA_TEXTO_ITEM)));
        meio.add(Box.createVerticalStrut(Tema.SP_6));
        for (String item : new String[]{"Pedidos organizados", "Estoque sempre em dia", "Lucro real de cada venda"}) {
            JLabel linha = texto(item, Tema.Peso.MEDIO, Tema.FS_H3, Color.WHITE);
            linha.setIcon(Icone.CHECK.icone(16, new Color(0x5EEAD4)));
            linha.setIconTextGap(Tema.SP_3);
            meio.add(alinhado(linha));
            meio.add(Box.createVerticalStrut(Tema.SP_3));
        }
        JPanel centralizarMeio = new JPanel(new GridBagLayout());
        centralizarMeio.setOpaque(false);
        GridBagConstraints esquerda = new GridBagConstraints();
        esquerda.anchor = GridBagConstraints.WEST;
        esquerda.weightx = 1;
        esquerda.fill = GridBagConstraints.HORIZONTAL;
        centralizarMeio.add(meio, esquerda);

        // Rodapé: para qual servidor esta estação vai mandar o login
        JLabel servidor = texto("Servidor da loja: " + ConexaoHost.enderecoDoServidor() + " · rede local",
                Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.MARCA_TEXTO_GRUPO);

        painel.add(topo, BorderLayout.NORTH);
        painel.add(centralizarMeio, BorderLayout.CENTER);
        painel.add(servidor, BorderLayout.SOUTH);
        return painel;
    }

    private JComponent criarPainelFormulario() {
        Cartao cartao = new Cartao();
        cartao.setLayout(new BoxLayout(cartao, BoxLayout.Y_AXIS));
        cartao.setBorder(BorderFactory.createEmptyBorder(36, 34, 30, 34));
        cartao.setPreferredSize(new Dimension(400, 440));
        cartao.setMaximumSize(new Dimension(400, 440));

        JLabel titulo = texto("Entrar", Tema.Peso.SEMINEGRITO, Tema.FS_TITULO_PAGINA, Tema.TEXTO_1);
        JLabel subtitulo = texto("<html>Use o usuário e a senha que o administrador cadastrou para você.</html>",
                Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2);

        mensagemErro.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_PEQUENO));
        mensagemErro.setForeground(Tema.ACAO_PERIGO);

        botaoEntrar.setIcon(Icone.ARROW_RIGHT.icone(16));
        botaoEntrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JLabel primeiroAcesso = texto("<html><div style='text-align:center'>Primeiro acesso? Peça ao administrador "
                + "para criar seu usuário.</div></html>", Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.TEXTO_3);
        primeiroAcesso.setHorizontalAlignment(SwingConstants.CENTER);
        primeiroAcesso.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JComponent[] linhas = {
                titulo, espaco(Tema.SP_3), subtitulo, espaco(Tema.SP_6),
                Campos.rotulo("Usuário"), espaco(6), campoUsuario, espaco(Tema.SP_4),
                Campos.rotulo("Senha"), espaco(6), campoSenha, espaco(Tema.SP_2),
                mensagemErro, espaco(Tema.SP_2),
                botaoEntrar, espaco(Tema.SP_4), primeiroAcesso
        };
        for (JComponent c : linhas) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            cartao.add(c);
        }

        JPanel coluna = coluna();
        coluna.add(alinhadoAoCentro(cartao));
        String versao = Versao.atual();
        if (versao != null) {
            coluna.add(Box.createVerticalStrut(Tema.SP_4));
            JLabel rotuloVersao = texto("CoreERP " + versao, Tema.Peso.REGULAR, Tema.FS_LEGENDA, Tema.CINZA_400);
            coluna.add(alinhadoAoCentro(rotuloVersao));
        }

        // GridBagLayout sem regras centraliza o cartão no espaço que sobrar
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setBackground(Tema.FUNDO_APP);
        centro.add(coluna);
        return centro;
    }

    private static JPanel coluna() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private static JLabel texto(String texto, Tema.Peso peso, float tamanho, Color cor) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.fonte(peso, tamanho));
        l.setForeground(cor);
        return l;
    }

    private static <T extends JComponent> T alinhado(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static <T extends JComponent> T alinhadoAoCentro(T c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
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
                    return usuarioRemoto.entrar(login, senha);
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

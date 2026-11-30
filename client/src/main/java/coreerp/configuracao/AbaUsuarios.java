package coreerp.configuracao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.principal.Sessao;
import coreerp.rh.CadastroDeFuncionario;
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioCadastradoDTO;
import coreerp.usuario.UsuarioDTO;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Campos;
import coreerp.visual.Digitacao;
import coreerp.visual.Cartao;
import coreerp.visual.Icone;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Aba "Usuários e papéis" das Configurações (M01: UC03 Gerenciar usuários e UC04 Atribuir papel).
 *
 * <p>Antes a aba tinha uma tabela fixa com quatro pessoas. Agora a lista vem do servidor, da
 * tabela {@code funcionario}, e o Super Admin consegue:</p>
 * <ul>
 *   <li>cadastrar um funcionário novo, que também é usuário: os dados que o banco exige (nome,
 *       CPF, e-mail, datas, setor e cargo), os dependentes e os telefones (RF20), o login, o papel
 *       e a senha inicial. O formulário é o mesmo da tela do RH ({@link CadastroDeFuncionario});</li>
 *   <li>trocar o papel de alguém, inclusive dos funcionários que vieram do banco com um papel
 *       antigo e aparecem como "Sem papel válido";</li>
 *   <li>redefinir a senha de quem esqueceu.</li>
 * </ul>
 *
 * <p>Quem decide se pode é o servidor (RN01): a aba só aparece para o Super Admin, mas a
 * conferência de verdade acontece no {@code UsuarioService}. Cada mudança vai para o log de
 * auditoria (UC05).</p>
 *
 * <p>A conversa com o servidor roda num {@link SwingWorker}, igual ao Financeiro, para a tela
 * não travar esperando a rede.</p>
 */
public class AbaUsuarios extends JPanel {

    private static final int ALTURA_LINHA = 60;
    private static final int COLUNA_TROCAR_PAPEL = 3;
    private static final int COLUNA_REDEFINIR_SENHA = 4;

    /** O que a aba busca no servidor de uma vez: os usuários e as opções do formulário. */
    private record Dados(List<UsuarioCadastradoDTO> usuarios, List<OpcaoDTO> setores, List<OpcaoDTO> cargos) {
    }

    /** Uma chamada ao servidor que muda algum usuário (trocar papel, redefinir senha). */
    @FunctionalInterface
    private interface Acao {
        void executar() throws RemoteException;
    }

    private final GestaoDeUsuariosRemoto gestao;
    private final Tabela tabela = new Tabela("Usuário", "Login", "Papel", "", "");
    private final JLabel rodape = Blocos.texto("Carregando os usuários...", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final Cartao cartaoUsuarios;
    private List<UsuarioCadastradoDTO> usuarios = List.of();
    private List<OpcaoDTO> setores = List.of();
    private List<OpcaoDTO> cargos = List.of();
    private final CadastroDeFuncionario cadastro;

    /**
     * Monta a aba. A lista só é buscada em {@link #recarregar()}, chamado quando a tela abre.
     *
     * @param gestao o contrato da gestão de usuários no servidor
     */
    public AbaUsuarios(GestaoDeUsuariosRemoto gestao) {
        super(new BorderLayout());
        this.gestao = gestao;
        this.cadastro = new CadastroDeFuncionario(this, gestao, this::recarregar);
        setOpaque(false);

        tabela.setRowHeight(ALTURA_LINHA);
        tabela.colunaDireita(COLUNA_TROCAR_PAPEL, COLUNA_REDEFINIR_SENHA);
        tabela.largura(0, 320, false).largura(COLUNA_TROCAR_PAPEL, 150, true).largura(COLUNA_REDEFINIR_SENHA, 170, true);
        tabela.aoClicar(COLUNA_TROCAR_PAPEL, linha -> trocarPapel(usuarios.get(linha)));
        tabela.aoClicar(COLUNA_REDEFINIR_SENHA, linha -> redefinirSenha(usuarios.get(linha)));
        cartaoUsuarios = tabela.emCartao(null, rodape);

        areaAlerta.setOpaque(false);
        JPanel conteudo = Blocos.coluna(Tema.SP_5,
                areaAlerta,
                cartaoUsuarios,
                Blocos.tituloCartao("O que cada papel pode fazer (RN01)"),
                matrizDePapeis(),
                new Alerta(Alerta.Tipo.INFORMACAO, "Permissões configuráveis por papel ficam como melhoria; no MVP os 3 papéis são fixos.", null, null));
        conteudo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, Tema.SP_5, 0));
        add(Blocos.rolavel(conteudo), BorderLayout.CENTER);
        ajustarAltura();
    }

    /**
     * A matriz de permissões que já existia na aba. Ela continua só informativa: quem barra de
     * verdade é o menu (pelo papel) e o servidor.
     */
    private static JComponent matrizDePapeis() {
        Tabela matriz = new Tabela("Área", "Operacional", "Administrativo", "Super Admin");
        matriz.setRowHeight(44);
        matriz.largura(0, 380, false);
        String[][] linhas = {
                {"Pedidos, cozinha e clientes", "s", "s", "s"},
                {"Estoque (baixa, entrada, perda)", "s", "s", "s"},
                {"Valores em R$ (financeiro, lucro, dashboard)", "n", "s", "s"},
                {"Exceção de saldo devedor (RN04)", "n", "s", "s"},
                {"Regras de negócio (M12)", "n", "s", "s"},
                {"Usuários, papéis e funcionários (RH)", "n", "n", "s"}};
        for (String[] l : linhas) {
            Object[] linha = new Object[4];
            linha[0] = l[0];
            for (int i = 1; i < 4; i++) {
                linha[i] = l[i].equals("s") ? new Tabela.Selo("Pode", SeloStatus.Tom.VERDE, Icone.CHECK)
                        : new Tabela.Selo("Não vê", SeloStatus.Tom.CINZA, Icone.BAN);
            }
            matriz.linha(linha);
        }
        Cartao cartao = matriz.emCartao(null, null);
        cartao.setPreferredSize(new Dimension(800, 44 * linhas.length + 44));
        return cartao;
    }

    /** Busca no servidor os usuários, os setores e os cargos, e redesenha a lista. */
    public void recarregar() {
        long quemPede = idDeQuemPede();
        new SwingWorker<Dados, Void>() {
            @Override
            protected Dados doInBackground() throws Exception {
                return new Dados(gestao.listarUsuarios(quemPede), gestao.listarSetores(), gestao.listarCargos());
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrar(Dados dados) {
        usuarios = new ArrayList<>(dados.usuarios());
        setores = dados.setores();
        cargos = dados.cargos();
        tabela.limpar();
        long semPapel = 0;
        for (UsuarioCadastradoDTO u : usuarios) {
            if (u.papel() == null) {
                semPapel++;
            }
            tabela.linha(new Tabela.Pessoa(u.nome(), u.cargo() + " · " + u.setor(), List.of()),
                    Tabela.Texto.suave(u.login()), seloDoPapel(u.papel()),
                    new Tabela.Acao("Trocar papel", Icone.SHIELD),
                    new Tabela.Acao("Redefinir senha", Icone.KEY_ROUND));
        }
        trocarAlerta(semPapel == 0 ? null : new Alerta(Alerta.Tipo.ATENCAO,
                semPapel == 1 ? "1 usuário está sem um papel válido e não consegue entrar."
                        : semPapel + " usuários estão sem um papel válido e não conseguem entrar.",
                "Eles vieram do banco com um papel antigo (ex.: PRODUCAO, GERENTE). Use \"Trocar papel\" "
                        + "para escolher Operacional, Administrativo ou Super Admin (RN01).", null));
        rodape.setText((usuarios.size() == 1 ? "1 usuário" : usuarios.size() + " usuários")
                + " · senha guardada só como hash no servidor; ninguém vê a senha (RNF09).");
        ajustarAltura();
    }

    private void mostrarFalha(Throwable causa) {
        String detalhe = causa instanceof RegraDeNegocioException ? causa.getMessage()
                : causa instanceof RemoteException
                ? "Confira se o computador do servidor está ligado, na mesma rede e com o banco conectado."
                : causa.getMessage();
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os usuários", detalhe, "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocarAlerta(alerta);
        rodape.setText("Sem conexão com o servidor");
    }

    private void trocarAlerta(JComponent alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    private void ajustarAltura() {
        int linhas = Math.max(usuarios.size(), 1);
        cartaoUsuarios.setPreferredSize(new Dimension(800, ALTURA_LINHA * linhas + 44 + 48));
        revalidate();
    }

    /**
     * O selo de cada papel, com a mesma cor que a tabela antiga usava.
     *
     * @param papel o papel, ou {@code null} quando o banco tem um valor antigo
     * @return o selo para a coluna "Papel"
     */
    static Tabela.Selo seloDoPapel(Papel papel) {
        if (papel == null) {
            return new Tabela.Selo("Sem papel válido", SeloStatus.Tom.AMBAR, Icone.TRIANGLE_ALERT);
        }
        return switch (papel) {
            case OPERACIONAL -> new Tabela.Selo(papel.getNomeExibicao(), SeloStatus.Tom.CINZA);
            case ADMINISTRATIVO -> new Tabela.Selo(papel.getNomeExibicao(), SeloStatus.Tom.AZUL);
            case SUPER_ADMIN -> new Tabela.Selo(papel.getNomeExibicao(), SeloStatus.Tom.ROXO);
        };
    }

    /**
     * Abre o cadastro de funcionário novo (botão "Cadastrar usuário" do cabeçalho), o mesmo da
     * tela do RH. Se os setores e os cargos ainda não chegaram, busca de novo.
     */
    public void cadastrar() {
        if (setores.isEmpty() || cargos.isEmpty()) {
            recarregar();
        }
        cadastro.cadastrar(setores, cargos);
    }

    private void trocarPapel(UsuarioCadastradoDTO usuario) {
        JComboBox<String> papel = new JComboBox<>(nomesDosPapeis());
        if (usuario.papel() != null) {
            papel.setSelectedIndex(usuario.papel().ordinal());
        }
        String atual = usuario.papel() == null ? "sem papel válido" : usuario.papel().getNomeExibicao();
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 4));
        campos.add(Blocos.paragrafo(usuario.nome() + " (" + usuario.login() + ") hoje está como " + atual + ".",
                360, Tema.TEXTO_2));
        campos.add(Campos.rotulo("Novo papel"));
        campos.add(papel);
        if (!confirmar(campos, "Trocar papel", "Trocar papel")) {
            return;
        }
        Papel novo = Papel.values()[papel.getSelectedIndex()];
        if (ehQuemEstaLogado(usuario) && novo != Papel.SUPER_ADMIN && JOptionPane.showConfirmDialog(this,
                "Você está tirando o seu próprio papel de Super Admin. Depois disso, não vai mais conseguir "
                        + "gerenciar usuários. Continuar?", "Trocar papel", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        long quemPede = idDeQuemPede();
        executar("Trocar papel", () -> gestao.atribuirPapel(quemPede, usuario.id(), novo), () -> { }, () -> { });
    }

    private void redefinirSenha(UsuarioCadastradoDTO usuario) {
        JPasswordField senha = Digitacao.limitar(Campos.estilizar(new JPasswordField(), "pelo menos 8 caracteres"),
                Digitacao.TAMANHO_DA_SENHA);
        JPasswordField confirmacao = Digitacao.limitar(Campos.estilizar(new JPasswordField(), "digite a senha de novo"),
                Digitacao.TAMANHO_DA_SENHA);
        JPanel campos = new JPanel(new GridLayout(0, 1, 0, 4));
        campos.setPreferredSize(new Dimension(360, 200));
        campos.add(Blocos.paragrafo("Senha nova de " + usuario.nome() + " (" + usuario.login()
                + "). Passe para a pessoa e peça para ela não contar para ninguém.", 360, Tema.TEXTO_2));
        campos.add(Campos.rotulo("Senha nova *"));
        campos.add(senha);
        campos.add(Campos.rotulo("Confirme a senha *"));
        campos.add(confirmacao);
        while (true) {
            if (!confirmar(campos, "Redefinir senha", "Redefinir")) {
                return;
            }
            char[] nova = senha.getPassword();
            char[] repetida = confirmacao.getPassword();
            boolean iguais = Arrays.equals(nova, repetida);
            boolean curta = nova.length < Digitacao.MINIMO_DA_SENHA;
            Arrays.fill(repetida, '\0');
            Digitacao.limparErros(senha, confirmacao);
            if (curta) {
                Arrays.fill(nova, '\0');
                Digitacao.marcarErro(senha);
                JOptionPane.showMessageDialog(this, "A senha precisa ter pelo menos " + Digitacao.MINIMO_DA_SENHA
                        + " caracteres.", "Redefinir senha", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            if (iguais) {
                long quemPede = idDeQuemPede();
                executar("Redefinir senha", () -> {
                    try {
                        gestao.redefinirSenha(quemPede, usuario.id(), nova);
                    } finally {
                        Arrays.fill(nova, '\0');
                    }
                }, () -> JOptionPane.showMessageDialog(this, "Senha de " + usuario.login() + " redefinida.",
                        "Redefinir senha", JOptionPane.INFORMATION_MESSAGE), () -> { });
                return;
            }
            Arrays.fill(nova, '\0');
            Digitacao.marcarErro(confirmacao);
            JOptionPane.showMessageDialog(this, "A senha e a confirmação estão diferentes. Digite de novo.",
                    "Redefinir senha", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Executa a ação no servidor fora da tela. Se der certo, roda {@code depoisDeDarCerto} e
     * recarrega a lista; se o servidor recusar uma regra, mostra a mensagem e roda
     * {@code depoisDeRecusar}.
     */
    private void executar(String titulo, Acao acao, Runnable depoisDeDarCerto, Runnable depoisDeRecusar) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                acao.executar();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    depoisDeDarCerto.run();
                    recarregar();
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String mensagem = causa instanceof RegraDeNegocioException ? causa.getMessage()
                            : causa instanceof RemoteException ? "Não foi possível falar com o servidor. "
                            + "Confira se o computador do servidor está ligado e na mesma rede."
                            : "Erro inesperado: " + causa.getMessage();
                    JOptionPane.showMessageDialog(AbaUsuarios.this, mensagem, titulo, JOptionPane.WARNING_MESSAGE);
                    if (causa instanceof RegraDeNegocioException) {
                        depoisDeRecusar.run();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** Mostra o formulário com os botões em português; devolve {@code true} se confirmou. */
    private boolean confirmar(JComponent campos, String titulo, String textoConfirmar) {
        Object[] botoes = {textoConfirmar, "Voltar"};
        return JOptionPane.showOptionDialog(this, campos, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, botoes, botoes[0]) == 0;
    }

    private static long idDeQuemPede() {
        UsuarioDTO logado = Sessao.usuario();
        return logado == null ? 0 : logado.id();
    }

    private static boolean ehQuemEstaLogado(UsuarioCadastradoDTO usuario) {
        UsuarioDTO logado = Sessao.usuario();
        return logado != null && logado.id() == usuario.id();
    }

    private static String[] nomesDosPapeis() {
        return Arrays.stream(Papel.values()).map(Papel::getNomeExibicao).toArray(String[]::new);
    }
}

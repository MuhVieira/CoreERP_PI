package coreerp.rh;

import coreerp.comum.RegraDeNegocioException;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.usuario.FuncionarioDTO;
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Tela do RH (M10): os funcionários da loja, com o cadastro e a edição dos dados pessoais e
 * trabalhistas (RF20: setor, cargo, dependentes e telefones).
 *
 * <p>Só o Super Admin vê esta tela (RN01): o item "RH" nem aparece no menu dos outros papéis, e o
 * servidor recusa a lista, o cadastro e a edição de quem não for Super Admin. Todo funcionário é
 * também usuário do sistema, por isso o cadastro já pede o login, o papel e a senha inicial. Para
 * trocar o papel ou a senha depois, use Configurações › Usuários e papéis.</p>
 */
public class TelaFuncionarios extends JPanel implements Tela {

    private static final int ALTURA_LINHA = 64;
    private static final int COLUNA_EDITAR = 5;

    /** O que a tela busca no servidor de uma vez: os funcionários e as opções do formulário. */
    private record Dados(List<FuncionarioDTO> funcionarios, List<OpcaoDTO> setores, List<OpcaoDTO> cargos) {
    }

    private final GestaoDeUsuariosRemoto gestao;
    private final CadastroDeFuncionario cadastro;
    private final Tabela tabela = new Tabela("Funcionário", "Contato", "Admissão", "Dependentes", "Acesso", "");
    private final JLabel rodape = Blocos.texto("Carregando os funcionários...", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private List<FuncionarioDTO> funcionarios = List.of();
    private List<OpcaoDTO> setores = List.of();
    private List<OpcaoDTO> cargos = List.of();

    /** Monta a tela. A lista só é buscada em {@link #aoAbrir()}. */
    public TelaFuncionarios() {
        this(ConexaoHost.gestaoDeUsuarios());
    }

    /**
     * Monta a tela com o contrato do servidor.
     *
     * @param gestao o contrato da gestão de usuários e funcionários
     */
    TelaFuncionarios(GestaoDeUsuariosRemoto gestao) {
        super(new BorderLayout(0, Tema.SP_5));
        this.gestao = gestao;
        this.cadastro = new CadastroDeFuncionario(this, gestao, this::recarregar);
        setOpaque(false);

        tabela.setRowHeight(ALTURA_LINHA);
        tabela.colunaDireita(COLUNA_EDITAR);
        tabela.largura(0, 280, false).largura(1, 280, false).largura(2, 110, false)
                .largura(3, 110, false).largura(4, 200, false).largura(COLUNA_EDITAR, 120, true);
        tabela.aoClicar(COLUNA_EDITAR, linha -> cadastro.editar(funcionarios.get(linha), setores, cargos));

        areaAlerta.setOpaque(false);
        trocarAlerta(alertaDoRh());
        add(areaAlerta, BorderLayout.NORTH);
        add(tabela.emCartao(null, rodape), BorderLayout.CENTER);
    }

    /** Toda vez que a tela abre, os funcionários, os setores e os cargos são buscados de novo. */
    @Override
    public void aoAbrir() {
        recarregar();
    }

    /** Botão "Cadastrar funcionário" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        if (setores.isEmpty() || cargos.isEmpty()) {
            recarregar();
        }
        cadastro.cadastrar(setores, cargos);
    }

    /**
     * O botão "Cadastrar funcionário" só aparece para o Super Admin.
     *
     * @return {@code true} se quem entrou é Super Admin
     */
    @Override
    public boolean mostrarAcaoPrincipal() {
        return Sessao.temPapel(Papel.SUPER_ADMIN);
    }

    private void recarregar() {
        if (!Sessao.temPapel(Papel.SUPER_ADMIN)) {
            trocarAlerta(new Alerta(Alerta.Tipo.PERIGO, "Só o Super Admin vê os funcionários (RN01).", null, null));
            rodape.setText("");
            return;
        }
        long quemPede = idDeQuemPede();
        new SwingWorker<Dados, Void>() {
            @Override
            protected Dados doInBackground() throws Exception {
                return new Dados(gestao.listarFuncionarios(quemPede), gestao.listarSetores(), gestao.listarCargos());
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
        funcionarios = new ArrayList<>(dados.funcionarios());
        setores = dados.setores();
        cargos = dados.cargos();
        trocarAlerta(alertaDoRh());
        tabela.limpar();
        for (FuncionarioDTO f : funcionarios) {
            tabela.linha(new Tabela.Pessoa(f.nome(), f.cargo() + " · " + f.setor(), List.of()),
                    new Tabela.Duas(f.email(), textoDosTelefones(f.telefones())),
                    Tabela.Texto.suave(Formatos.data(f.dataAdmissao())),
                    Tabela.Texto.suave(f.dependentes() == null ? "—" : String.valueOf(f.dependentes())),
                    new Tabela.Duas(f.papel() == null ? "Sem papel válido" : f.papel().getNomeExibicao(), f.login()),
                    new Tabela.Acao("Editar", Icone.PENCIL));
        }
        rodape.setText((funcionarios.size() == 1 ? "1 funcionário" : funcionarios.size() + " funcionários")
                + " · cada um entra no sistema com o próprio login (RF17)");
        tabela.repaint();
    }

    private void mostrarFalha(Throwable causa) {
        String detalhe = causa instanceof RegraDeNegocioException ? causa.getMessage()
                : causa instanceof RemoteException
                ? "Confira se o computador do servidor está ligado, na mesma rede e com o banco conectado."
                : causa.getMessage();
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os funcionários", detalhe, "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocarAlerta(alerta);
        rodape.setText("Sem conexão com o servidor");
    }

    private static Alerta alertaDoRh() {
        return new Alerta(Alerta.Tipo.INFORMACAO, "Só o Super Admin vê e altera os funcionários (RN01).",
                "Todo funcionário entra no sistema com login e senha. Papel e senha mudam em Configurações › Usuários e papéis.",
                null);
    }

    private void trocarAlerta(JComponent alerta) {
        areaAlerta.removeAll();
        areaAlerta.add(alerta, BorderLayout.CENTER);
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    /**
     * Os telefones na linha de contato da lista.
     *
     * @param telefones os números só com os dígitos
     * @return os números formatados, separados por " · ", ou "Sem telefone"
     */
    static String textoDosTelefones(List<String> telefones) {
        if (telefones.isEmpty()) {
            return "Sem telefone";
        }
        return String.join(" · ", telefones.stream().map(FormularioDeFuncionario::telefoneFormatado).toList());
    }

    private static long idDeQuemPede() {
        UsuarioDTO logado = Sessao.usuario();
        return logado == null ? 0 : logado.id();
    }
}

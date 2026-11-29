package coreerp.rh;

import coreerp.comum.RegraDeNegocioException;
import coreerp.principal.Sessao;
import coreerp.usuario.FuncionarioDTO;
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.NovoFuncionarioDTO;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.UsuarioDTO;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Abre o cadastro e a edição de funcionário (RF20) e manda para o servidor, fora da tela.
 *
 * <p>Quem decide se pode é o servidor: só o Super Admin cadastra e edita (RN01). Se o servidor
 * recusar uma regra (ex.: CPF repetido), a mensagem aparece e o formulário abre de novo com o que
 * já foi digitado, para a pessoa só corrigir o campo que deu problema.</p>
 */
public final class CadastroDeFuncionario {

    /** Uma chamada ao servidor que grava o funcionário. */
    @FunctionalInterface
    private interface Envio {
        FuncionarioDTO enviar() throws RemoteException;
    }

    private final Component pai;
    private final GestaoDeUsuariosRemoto gestao;
    private final Runnable depoisDeGravar;
    private FormularioDeFuncionario cadastroEmAndamento;

    /**
     * Prepara o cadastro.
     *
     * @param pai            a tela sobre a qual as janelas abrem
     * @param gestao         o contrato da gestão de usuários no servidor
     * @param depoisDeGravar o que fazer quando o servidor gravar (ex.: recarregar a lista)
     */
    public CadastroDeFuncionario(Component pai, GestaoDeUsuariosRemoto gestao, Runnable depoisDeGravar) {
        this.pai = pai;
        this.gestao = gestao;
        this.depoisDeGravar = depoisDeGravar;
    }

    /**
     * Abre o formulário de funcionário novo, com o acesso ao sistema (login, papel e senha inicial).
     *
     * @param setores os setores que vieram do servidor
     * @param cargos  os cargos que vieram do servidor
     */
    public void cadastrar(List<OpcaoDTO> setores, List<OpcaoDTO> cargos) {
        if (faltamOpcoes(setores, cargos, "Cadastrar funcionário")) {
            return;
        }
        if (cadastroEmAndamento == null) {
            cadastroEmAndamento = new FormularioDeFuncionario(null);
        }
        cadastroEmAndamento.atualizarOpcoes(setores, cargos);
        abrir(cadastroEmAndamento, "Cadastrar funcionário", "Cadastrar");
    }

    /**
     * Abre o formulário com os dados de um funcionário para editar. O login, o papel e a senha não
     * aparecem: mudam pelos botões da aba "Usuários e papéis".
     *
     * @param funcionario o funcionário escolhido na lista
     * @param setores     os setores que vieram do servidor
     * @param cargos      os cargos que vieram do servidor
     */
    public void editar(FuncionarioDTO funcionario, List<OpcaoDTO> setores, List<OpcaoDTO> cargos) {
        if (faltamOpcoes(setores, cargos, "Editar funcionário")) {
            return;
        }
        FormularioDeFuncionario formulario = new FormularioDeFuncionario(funcionario);
        formulario.atualizarOpcoes(setores, cargos);
        abrir(formulario, "Editar " + funcionario.nome(), "Salvar");
    }

    private boolean faltamOpcoes(List<OpcaoDTO> setores, List<OpcaoDTO> cargos, String titulo) {
        if (setores.isEmpty() || cargos.isEmpty()) {
            JOptionPane.showMessageDialog(pai, "Ainda não chegaram os setores e os cargos do servidor. "
                    + "Espere a lista carregar e tente de novo.", titulo, JOptionPane.WARNING_MESSAGE);
            return true;
        }
        return false;
    }

    private void abrir(FormularioDeFuncionario formulario, String titulo, String textoConfirmar) {
        while (true) {
            Object[] botoes = {textoConfirmar, "Voltar"};
            if (JOptionPane.showOptionDialog(pai, formulario.painel(), titulo, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, botoes, botoes[0]) != 0) {
                return;
            }
            String erro = formulario.conferir();
            if (erro == null) {
                enviar(formulario, titulo);
                return;
            }
            JOptionPane.showMessageDialog(pai, erro, titulo, JOptionPane.WARNING_MESSAGE);
        }
    }

    private void enviar(FormularioDeFuncionario formulario, String titulo) {
        long quemPede = idDeQuemPede();
        if (formulario.ehCadastro()) {
            NovoFuncionarioDTO novo = formulario.montarNovo();
            executar(titulo, () -> {
                try {
                    return gestao.cadastrarFuncionario(quemPede, novo);
                } finally {
                    Arrays.fill(novo.senha(), '\0');
                }
            }, gravado -> {
                cadastroEmAndamento = null;
                JOptionPane.showMessageDialog(pai, gravado.nome() + " cadastrado. Já pode entrar com o login "
                        + gravado.login().toLowerCase(Locale.ROOT) + " e a senha inicial.", titulo,
                        JOptionPane.INFORMATION_MESSAGE);
            }, () -> abrir(formulario, titulo, "Cadastrar"));
        } else {
            long id = formulario.idEmEdicao();
            executar(titulo, () -> gestao.atualizarFuncionario(quemPede, id, formulario.montarDados()),
                    gravado -> JOptionPane.showMessageDialog(pai, "Dados de " + gravado.nome() + " salvos.", titulo,
                            JOptionPane.INFORMATION_MESSAGE),
                    () -> abrir(formulario, titulo, "Salvar"));
        }
    }

    private void executar(String titulo, Envio envio, Consumer<FuncionarioDTO> depoisDeDarCerto,
                          Runnable depoisDeRecusar) {
        new SwingWorker<FuncionarioDTO, Void>() {
            @Override
            protected FuncionarioDTO doInBackground() throws Exception {
                return envio.enviar();
            }

            @Override
            protected void done() {
                try {
                    depoisDeDarCerto.accept(get());
                    depoisDeGravar.run();
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    JOptionPane.showMessageDialog(pai, mensagemDaFalha(causa), titulo, JOptionPane.WARNING_MESSAGE);
                    if (causa instanceof RegraDeNegocioException) {
                        depoisDeRecusar.run();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * O texto que aparece quando o servidor não gravou.
     *
     * @param causa o erro que veio da chamada
     * @return a regra recusada, ou o aviso de rede
     */
    static String mensagemDaFalha(Throwable causa) {
        if (causa instanceof RegraDeNegocioException) {
            return causa.getMessage();
        }
        if (causa instanceof RemoteException) {
            return "Não foi possível falar com o servidor. Confira se o computador do servidor está ligado e na mesma rede.";
        }
        return "Erro inesperado: " + causa.getMessage();
    }

    private static long idDeQuemPede() {
        UsuarioDTO logado = Sessao.usuario();
        return logado == null ? 0 : logado.id();
    }
}

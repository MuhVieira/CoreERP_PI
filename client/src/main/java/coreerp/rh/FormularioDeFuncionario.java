package coreerp.rh;

import coreerp.usuario.DadosDoFuncionarioDTO;
import coreerp.usuario.FuncionarioDTO;
import coreerp.usuario.NovoFuncionarioDTO;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.Papel;
import coreerp.visual.Campos;
import coreerp.visual.Tema;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Os campos do cadastro de funcionário (RF20), usados pela tela do RH e pela aba "Usuários e
 * papéis" das Configurações.
 *
 * <p>Tem dois modos. No cadastro, além dos dados pessoais e trabalhistas, pede o acesso ao sistema
 * (login, papel e senha inicial), porque o banco não tem funcionário sem login. Na edição, só os
 * dados pessoais e trabalhistas aparecem: o papel e a senha mudam pelos botões próprios da aba de
 * usuários.</p>
 *
 * <p>O formulário fica guardado enquanto a pessoa não termina, para não perder o que já foi digitado
 * quando o servidor recusa alguma coisa.</p>
 */
public final class FormularioDeFuncionario {

    private static final DateTimeFormatter DATA_DIGITADA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final boolean cadastro;
    private final long idEmEdicao;
    private final JTextField nome = Campos.estilizar(new JTextField(), "ex.: Leonor Martins");
    private final JTextField cpf = Campos.estilizar(new JTextField(), "só números ou 000.000.000-00");
    private final JTextField email = Campos.estilizar(new JTextField(), "ex.: leonor@saboremagia.com.br");
    private final JTextField nascimento = Campos.estilizar(new JTextField(), "dd/mm/aaaa");
    private final JTextField admissao = Campos.estilizar(new JTextField(), "dd/mm/aaaa");
    private final JTextField dependentes = Campos.estilizar(new JTextField(), "ex.: 2 (deixe vazio se não souber)");
    private final JTextField telefones = Campos.estilizar(new JTextField(), "com DDD; separe com vírgula");
    private final JComboBox<OpcaoDTO> setor = new JComboBox<>();
    private final JComboBox<OpcaoDTO> cargo = new JComboBox<>();
    private final JTextField login = Campos.estilizar(new JTextField(), "ex.: leonor (minúsculas, sem espaço)");
    private final JComboBox<String> papel = new JComboBox<>(nomesDosPapeis());
    private final JPasswordField senha = Campos.estilizar(new JPasswordField(), "pelo menos 8 caracteres");
    private final JPasswordField confirmacao = Campos.estilizar(new JPasswordField(), "digite a senha de novo");
    private final JPanel painel = new JPanel(new GridLayout(0, 2, Tema.SP_4, 4));

    /**
     * Monta o formulário.
     *
     * @param existente o funcionário que vai ser editado, ou {@code null} para cadastrar um novo
     */
    public FormularioDeFuncionario(FuncionarioDTO existente) {
        cadastro = existente == null;
        idEmEdicao = cadastro ? 0 : existente.id();
        adicionar("Nome completo *", nome, "CPF *", cpf);
        adicionar("E-mail *", email, "Telefones", telefones);
        adicionar("Data de nascimento *", nascimento, "Data de admissão *", admissao);
        adicionar("Setor *", setor, "Cargo *", cargo);
        if (cadastro) {
            admissao.setText(LocalDate.now().format(DATA_DIGITADA));
            adicionar("Dependentes", dependentes, "Login *", login);
            adicionar("Papel de acesso (RN01) *", papel, "", new JLabel());
            adicionar("Senha inicial *", senha, "Confirme a senha *", confirmacao);
            painel.setPreferredSize(new Dimension(640, 470));
        } else {
            adicionar("Dependentes", dependentes, "", new JLabel());
            preencher(existente);
            painel.setPreferredSize(new Dimension(640, 330));
        }
    }

    private void adicionar(String rotuloEsquerda, JComponent esquerda, String rotuloDireita, JComponent direita) {
        painel.add(Campos.rotulo(rotuloEsquerda));
        painel.add(Campos.rotulo(rotuloDireita));
        painel.add(esquerda);
        painel.add(direita);
    }

    private void preencher(FuncionarioDTO f) {
        nome.setText(f.nome());
        cpf.setText(f.cpf());
        email.setText(f.email());
        nascimento.setText(f.dataNascimento() == null ? "" : f.dataNascimento().format(DATA_DIGITADA));
        admissao.setText(f.dataAdmissao() == null ? "" : f.dataAdmissao().format(DATA_DIGITADA));
        dependentes.setText(f.dependentes() == null ? "" : String.valueOf(f.dependentes()));
        telefones.setText(String.join(", ", f.telefones().stream().map(FormularioDeFuncionario::telefoneFormatado).toList()));
        setor.addItem(new OpcaoDTO(f.idSetor(), f.setor()));
        cargo.addItem(new OpcaoDTO(f.idCargo(), f.cargo()));
    }

    /**
     * O painel com os campos, para colocar na janela de diálogo.
     *
     * @return o painel
     */
    public JComponent painel() {
        return painel;
    }

    /**
     * Diz se o formulário é de cadastro (com login, papel e senha) ou de edição.
     *
     * @return {@code true} no cadastro
     */
    public boolean ehCadastro() {
        return cadastro;
    }

    /**
     * O funcionário que está sendo editado.
     *
     * @return o identificador dele, ou 0 no cadastro
     */
    public long idEmEdicao() {
        return idEmEdicao;
    }

    /**
     * Troca as opções de setor e cargo pelas que vieram do servidor, mantendo a escolha atual.
     *
     * @param setores os setores
     * @param cargos  os cargos
     */
    public void atualizarOpcoes(List<OpcaoDTO> setores, List<OpcaoDTO> cargos) {
        trocarOpcoes(setor, setores);
        trocarOpcoes(cargo, cargos);
    }

    private static void trocarOpcoes(JComboBox<OpcaoDTO> combo, List<OpcaoDTO> opcoes) {
        Object escolhido = combo.getSelectedItem();
        combo.removeAllItems();
        for (OpcaoDTO o : opcoes) {
            combo.addItem(o);
        }
        if (escolhido instanceof OpcaoDTO e) {
            opcoes.stream().filter(o -> o.id() == e.id()).findFirst().ifPresent(combo::setSelectedItem);
        }
    }

    /**
     * Confere na estação só o que o servidor não tem como ver: o formato das datas e dos
     * dependentes e se a senha bate com a confirmação. O resto (CPF, e-mail, telefone, login
     * repetido...) o servidor confere.
     *
     * @return a mensagem do problema, ou {@code null} se dá para enviar
     */
    public String conferir() {
        if (lerData(nascimento.getText()) == null) {
            return "Digite a data de nascimento no formato dd/mm/aaaa, por exemplo 15/08/1998.";
        }
        if (lerData(admissao.getText()) == null) {
            return "Digite a data de admissão no formato dd/mm/aaaa, por exemplo "
                    + LocalDate.now().format(DATA_DIGITADA) + ".";
        }
        if (!dependentes.getText().isBlank() && lerDependentes(dependentes.getText()) == null) {
            return "Digite o número de dependentes só com algarismos, por exemplo 2, ou deixe vazio.";
        }
        if (!cadastro) {
            return null;
        }
        char[] a = senha.getPassword();
        char[] b = confirmacao.getPassword();
        try {
            return Arrays.equals(a, b) ? null : "A senha e a confirmação estão diferentes. Digite de novo.";
        } finally {
            Arrays.fill(a, '\0');
            Arrays.fill(b, '\0');
        }
    }

    /**
     * Monta os dados pessoais e trabalhistas digitados.
     *
     * @return os dados, para cadastrar ou editar
     */
    public DadosDoFuncionarioDTO montarDados() {
        OpcaoDTO s = (OpcaoDTO) setor.getSelectedItem();
        OpcaoDTO c = (OpcaoDTO) cargo.getSelectedItem();
        return new DadosDoFuncionarioDTO(nome.getText(), cpf.getText(), email.getText(),
                lerData(nascimento.getText()), lerData(admissao.getText()), lerDependentes(dependentes.getText()),
                separarTelefones(telefones.getText()), s == null ? 0 : s.id(), c == null ? 0 : c.id());
    }

    /**
     * Monta o cadastro completo, com o acesso ao sistema. A senha sai num array novo, que quem
     * envia apaga depois.
     *
     * @return o funcionário novo
     */
    public NovoFuncionarioDTO montarNovo() {
        return new NovoFuncionarioDTO(montarDados(), login.getText(), senha.getPassword(),
                Papel.values()[papel.getSelectedIndex()]);
    }

    /**
     * Lê uma data digitada como dd/mm/aaaa. O modo estrito recusa datas que não existem, como
     * 31/02 (sem ele, o Java trocava sozinho por 28/02).
     *
     * @param texto o que foi digitado
     * @return a data, ou {@code null} se não estiver no formato
     */
    static LocalDate lerData(String texto) {
        try {
            return texto == null ? null : LocalDate.parse(texto.trim(), DATA_DIGITADA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Lê o número de dependentes. Vazio quer dizer "não informado".
     *
     * @param texto o que foi digitado
     * @return o número, ou {@code null} se estiver vazio ou não for um número inteiro
     */
    static Integer lerDependentes(String texto) {
        String limpo = texto == null ? "" : texto.trim();
        if (!limpo.matches("\\d{1,4}")) {
            return null;
        }
        return Integer.valueOf(limpo);
    }

    /**
     * Separa os telefones digitados num campo só, por vírgula ou ponto e vírgula.
     *
     * @param texto o que foi digitado, ex.: "(19) 98111-0003, (19) 3887-0001"
     * @return cada telefone, sem os vazios
     */
    static List<String> separarTelefones(String texto) {
        List<String> numeros = new ArrayList<>();
        for (String parte : (texto == null ? "" : texto).split("[,;]")) {
            if (!parte.isBlank()) {
                numeros.add(parte.trim());
            }
        }
        return numeros;
    }

    /**
     * Mostra o telefone guardado só com dígitos no formato de costume.
     *
     * @param digitos o número, ex.: "19981110003"
     * @return o número formatado, ex.: "(19) 98111-0003", ou o próprio texto se não tiver 10 ou 11 dígitos
     */
    public static String telefoneFormatado(String digitos) {
        if (digitos == null || !digitos.matches("\\d{10,11}")) {
            return digitos;
        }
        int meio = digitos.length() - 4;
        return "(" + digitos.substring(0, 2) + ") " + digitos.substring(2, meio) + "-" + digitos.substring(meio);
    }

    private static String[] nomesDosPapeis() {
        return Arrays.stream(Papel.values()).map(Papel::getNomeExibicao).toArray(String[]::new);
    }
}

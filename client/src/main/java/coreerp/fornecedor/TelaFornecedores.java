package coreerp.fornecedor;

import coreerp.comum.Documentos;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.principal.Tela;
import coreerp.usuario.Papel;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Campos;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Fornecedores (Dupla 2): quem vende os insumos e as embalagens da loja, com o que já foi comprado
 * de cada um. As compras vêm das entradas registradas no Estoque, que guardam o fornecedor e o custo
 * pago. Na ficha, o Administrativo e o Super Admin alteram o cadastro e excluem o fornecedor que ainda
 * não tem compra; o servidor confere o papel e grava no log de auditoria.
 */
public class TelaFornecedores extends JPanel implements Tela {

    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DO_EMAIL = 150;

    private final FornecedorRemoto remoto;
    private final List<FornecedorDTO> todos = new ArrayList<>();
    private final List<FornecedorDTO> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Fornecedor", "Contato", "O que fornece", "Compras no mês", "Última compra");
    private final JTextField busca = Campos.busca("Buscar fornecedor ou insumo", 320);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());

    /** Monta a tela. A lista só é buscada em {@link #aoAbrir()}. */
    public TelaFornecedores() {
        this(ConexaoHost.fornecedores());
    }

    /**
     * Monta a tela com o contrato do servidor.
     *
     * @param remoto de onde vêm os fornecedores
     */
    TelaFornecedores(FornecedorRemoto remoto) {
        super(new BorderLayout(0, Tema.SP_5));
        this.remoto = remoto;
        setOpaque(false);
        areaAlerta.setOpaque(false);

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.setRowHeight(64);
        tabela.colunaDireita(3, 4);
        tabela.largura(0, 280, false).largura(1, 220, false).largura(2, 320, false)
                .largura(3, 140, false).largura(4, 130, false);
        tabela.minimo(1, 140).minimo(3, 115).minimo(4, 110);
        tabela.aoClicarNaLinha(linha -> mostrarFicha(mostrados.get(linha)));

        add(areaAlerta, BorderLayout.NORTH);
        add(tabela.emCartao(busca, rodape), BorderLayout.CENTER);
        rodape.setText("Buscando os fornecedores no servidor...");
    }

    /** Toda vez que a tela abre, os fornecedores são buscados de novo. */
    @Override
    public void aoAbrir() {
        recarregar();
    }

    private void recarregar() {
        new SwingWorker<List<FornecedorDTO>, Void>() {
            @Override
            protected List<FornecedorDTO> doInBackground() throws Exception {
                return remoto.listarFornecedores();
            }

            @Override
            protected void done() {
                try {
                    todos.clear();
                    todos.addAll(get());
                    trocarAlerta(null);
                    filtrar();
                } catch (ExecutionException e) {
                    mostrarFalha(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrarFalha(Throwable causa) {
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os fornecedores",
                TelaPedidos.mensagemDeFalha(causa), "Tentar de novo");
        alerta.getBotao().addActionListener(e -> {
            alerta.getBotao().setEnabled(false);
            recarregar();
        });
        trocarAlerta(alerta);
        rodape.setText("Sem conexão com o servidor");
    }

    private void trocarAlerta(Alerta alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        mostrados.clear();
        tabela.limpar();
        for (FornecedorDTO f : todos) {
            if (passaNaBusca(f, termo)) {
                mostrados.add(f);
            }
        }
        LocalDate hoje = LocalDate.now();
        for (FornecedorDTO f : mostrados) {
            String telefone = f.telefones().isEmpty() ? "sem telefone" : Documentos.telefoneFormatado(f.telefones().getFirst());
            tabela.linha(
                    new Tabela.Duas(f.nome(), documentoFormatado(f.cpfCnpj())),
                    new Tabela.Duas(telefone, f.email() == null ? "sem e-mail" : f.email()),
                    Tabela.Texto.suave(f.insumos().isEmpty() ? "nenhuma compra registrada" : String.join(", ", f.insumos())),
                    Tabela.Texto.valor(Formatos.moeda(f.comprasNoMes())),
                    Tabela.Texto.suave(ultimaCompra(f.ultimaCompra(), hoje)));
        }
        rodape.setText(mostrados.size() + " de " + todos.size()
                + " fornecedores  ·  as compras vêm das entradas registradas no Estoque");
        tabela.repaint();
    }

    /**
     * Diz se o fornecedor aparece na busca: pelo nome, pelo documento ou por um insumo que ele forneceu.
     *
     * @param f     o fornecedor
     * @param termo o texto da busca, em minúsculas
     * @return {@code true} se aparece
     */
    static boolean passaNaBusca(FornecedorDTO f, String termo) {
        if (termo.isEmpty() || f.nome().toLowerCase(Locale.ROOT).contains(termo)) {
            return true;
        }
        String digitos = Documentos.digitos(termo);
        if (!digitos.isEmpty() && f.cpfCnpj().contains(digitos)) {
            return true;
        }
        return f.insumos().stream().anyMatch(i -> i.toLowerCase(Locale.ROOT).contains(termo));
    }

    /**
     * O CPF ou o CNPJ com a pontuação.
     *
     * @param digitos o documento só com os algarismos
     * @return ex.: {@code "CNPJ 11.222.333/0001-81"}
     */
    static String documentoFormatado(String digitos) {
        String d = digitos == null ? "" : digitos;
        if (d.length() == Documentos.DIGITOS_DO_CNPJ) {
            return "CNPJ " + d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/"
                    + d.substring(8, 12) + "-" + d.substring(12);
        }
        if (d.length() == Documentos.DIGITOS_DO_CPF) {
            return "CPF " + d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
        }
        return d;
    }

    /**
     * Quando foi a última compra, para a coluna.
     *
     * @param quando a última entrada de compra, ou {@code null}
     * @param hoje   o dia de hoje
     * @return ex.: {@code "hoje"}, {@code "há 3 dias"} ou {@code "—"}
     */
    static String ultimaCompra(LocalDateTime quando, LocalDate hoje) {
        if (quando == null) {
            return "—";
        }
        long dias = ChronoUnit.DAYS.between(quando.toLocalDate(), hoje);
        if (dias <= 0) {
            return "hoje";
        }
        if (dias == 1) {
            return "ontem";
        }
        return dias < 60 ? "há " + dias + " dias" : Formatos.data(quando.toLocalDate());
    }

    private void mostrarFicha(FornecedorDTO f) {
        StringBuilder texto = new StringBuilder();
        texto.append(documentoFormatado(f.cpfCnpj())).append('\n');
        texto.append("E-mail: ").append(f.email() == null ? "não informado" : f.email()).append('\n');
        texto.append("Telefones: ").append(f.telefones().isEmpty() ? "não informados"
                : String.join(", ", f.telefones().stream().map(Documentos::telefoneFormatado).toList())).append("\n\n");
        texto.append("Insumos já comprados: ").append(f.insumos().isEmpty() ? "nenhum" : String.join(", ", f.insumos()))
                .append('\n');
        texto.append("Compras no mês: ").append(Formatos.moeda(f.comprasNoMes())).append('\n');
        texto.append("Última compra: ").append(f.ultimaCompra() == null ? "nenhuma" : Formatos.dataHora(f.ultimaCompra()));
        if (!Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)) {
            JOptionPane.showMessageDialog(this, texto.toString(), f.nome(), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String[] opcoes = {"Fechar", "Alterar", "Excluir"};
        int escolha = JOptionPane.showOptionDialog(this, texto.toString(), f.nome(), JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE, null, opcoes, opcoes[0]);
        switch (escolha) {
            case 1 -> editar(f);
            case 2 -> excluir(f);
            default -> { }
        }
    }

    private void excluir(FornecedorDTO f) {
        if (f.ultimaCompra() != null) {
            JOptionPane.showMessageDialog(this, f.nome() + " tem compras registradas no estoque e não pode ser "
                    + "excluído:\no histórico das compras aponta para ele.", "Excluir fornecedor",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmacao = JOptionPane.showConfirmDialog(this, "Excluir " + f.nome() + "?\n\nO cadastro e os "
                        + "telefones são apagados. Não dá para desfazer, e a ação fica no log de auditoria.",
                "Excluir fornecedor", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacao != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            remoto.excluirFornecedor(Sessao.idDoUsuario(), f.idFornecedor());
            JOptionPane.showMessageDialog(this, f.nome() + " excluído.", "Excluir fornecedor",
                    JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Excluir fornecedor",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Botão "Cadastrar fornecedor" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        editar(null);
    }

    /**
     * Abre o formulário do fornecedor e manda ao servidor até gravar ou desistir.
     *
     * @param atual o fornecedor a alterar, ou {@code null} para cadastrar um novo
     */
    private void editar(FornecedorDTO atual) {
        JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(), "Razão social ou nome"), TAMANHO_DO_NOME);
        JTextField documento = Digitacao.cpfOuCnpj(Campos.estilizar(new JTextField(), "00.000.000/0000-00"));
        JTextField email = Digitacao.limitar(Campos.estilizar(new JTextField(), "vendas@fornecedor.com.br"), TAMANHO_DO_EMAIL);
        JTextField telefones = Digitacao.telefones(Campos.estilizar(new JTextField(), "(19) 3333-4444, (19) 98888-7777"));
        if (atual != null) {
            nome.setText(atual.nome());
            documento.setText(atual.cpfCnpj());
            email.setText(atual.email() == null ? "" : atual.email());
            telefones.setText(String.join(", ", atual.telefones().stream().map(Documentos::telefoneFormatado).toList()));
        }
        String titulo = atual == null ? "Cadastrar fornecedor" : "Alterar · " + atual.nome();
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Nome:"));
        formulario.add(nome);
        formulario.add(new JLabel("CPF ou CNPJ:"));
        formulario.add(documento);
        formulario.add(new JLabel("E-mail (opcional):"));
        formulario.add(email);
        formulario.add(new JLabel("Telefones (opcional, separados por vírgula):"));
        formulario.add(telefones);
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(this, formulario, titulo,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return;
            }
            Leitura leitura = ler(nome.getText(), documento.getText(), email.getText(), telefones.getText());
            if (leitura.erro() != null) {
                JOptionPane.showMessageDialog(this, leitura.erro(), "Confira o fornecedor", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                FornecedorDTO gravado = atual == null
                        ? remoto.cadastrarFornecedor(Sessao.idDoUsuario(), leitura.novo())
                        : remoto.alterarFornecedor(Sessao.idDoUsuario(), atual.idFornecedor(), leitura.novo());
                JOptionPane.showMessageDialog(this, gravado.nome() + (atual == null ? " cadastrado." : " alterado."),
                        titulo, JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), titulo,
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Confere o que foi digitado antes de mandar ao servidor.
     *
     * @param nome      o nome
     * @param documento o CPF ou o CNPJ
     * @param email     o e-mail, ou vazio
     * @param telefones os telefones separados por vírgula, ou vazio
     * @return o fornecedor novo ou o aviso do que corrigir
     */
    static Leitura ler(String nome, String documento, String email, String telefones) {
        String nomeLimpo = nome == null ? "" : nome.trim();
        if (nomeLimpo.isEmpty()) {
            return new Leitura(null, "Preencha o nome do fornecedor.");
        }
        String problema = Documentos.problemaNoCpfOuCnpj(documento);
        if (problema != null) {
            return new Leitura(null, problema);
        }
        String emailLimpo = email == null ? "" : email.trim();
        if (!emailLimpo.isEmpty() && !emailLimpo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return new Leitura(null, "O e-mail \"" + emailLimpo + "\" não é válido.");
        }
        List<String> lista = new ArrayList<>();
        for (String parte : (telefones == null ? "" : telefones).split("[,;]")) {
            if (parte.isBlank()) {
                continue;
            }
            String problemaNoTelefone = Documentos.problemaNoTelefone(parte);
            if (problemaNoTelefone != null) {
                return new Leitura(null, problemaNoTelefone);
            }
            lista.add(parte.trim());
        }
        return new Leitura(new NovoFornecedorDTO(nomeLimpo, documento.trim(), emailLimpo, lista), null);
    }

    /**
     * O resultado da conferência do formulário.
     *
     * @param novo o fornecedor para mandar ao servidor, ou {@code null}
     * @param erro o aviso do que corrigir, ou {@code null}
     */
    record Leitura(NovoFornecedorDTO novo, String erro) {
    }
}

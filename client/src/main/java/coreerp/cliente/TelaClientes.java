package coreerp.cliente;

import coreerp.comum.Documentos;
import coreerp.visual.Digitacao;
import coreerp.lgpd.ClienteAnonimizadoDTO;
import coreerp.lgpd.LgpdRemoto;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.ConexaoHost;
import coreerp.principal.Sessao;
import coreerp.visual.Alerta;
import coreerp.principal.Tela;
import coreerp.usuario.Papel;
import coreerp.visual.Blocos;
import coreerp.visual.Campos;
import coreerp.visual.Chips;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.SeloStatus;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Clientes (M04, Dupla 1): lista com recorrência, buscada no servidor pelo {@link ClienteRemoto}.
 *
 * <p>Cliente recorrente = 3 ou mais pedidos nos últimos 12 meses, identificado pelo telefone
 * (RN09). Cada cliente é <b>pessoa física</b> ou <b>empresa</b>, conforme o documento: CPF tem 11
 * dígitos (aparece mascarado) e CNPJ tem 14. Os pedidos, o último pedido e o total gasto vêm do
 * servidor, sem contar os pedidos cancelados. "Cadastrar cliente" faz o mesmo cadastro rápido do novo
 * pedido (nome, CPF ou CNPJ e telefone). Na ficha, qualquer papel altera o nome, o documento e os
 * telefones e tira endereços que nenhum pedido usou; o Administrativo e o Super Admin também excluem o
 * cliente sem pedidos e anonimizam o cliente pela LGPD (RNF03), com os pedidos mantidos. Tudo vai para
 * a auditoria.</p>
 */
public class TelaClientes extends JPanel implements Tela {

    private static final String TODOS = "Todos";
    private static final String RECORRENTES = "Recorrentes";
    private static final String EMPRESAS = "Empresas";
    private static final int TAMANHO_DO_NOME = 120;

    private final ClienteRemoto remoto;
    private final LgpdRemoto lgpd;
    private final List<ClienteDTO> todos = new ArrayList<>();
    private final List<ClienteDTO> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Cliente", "Telefone", "Pedidos", "Último pedido", "Total gasto", "");
    private final JTextField busca = Campos.busca("Buscar por nome, telefone, CPF ou CNPJ", 340);
    private final JComboBox<String> ordenar = new JComboBox<>(new String[]{"Último pedido", "Nome", "Total gasto"});
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaChips = new JPanel(new BorderLayout());
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private String filtro = TODOS;

    /** Monta a tela. A lista só é buscada em {@link #aoAbrir()}. */
    public TelaClientes() {
        this(ConexaoHost.clientes(), ConexaoHost.lgpd());
    }

    /**
     * Monta a tela com os contratos do servidor.
     *
     * @param remoto de onde vêm os clientes
     * @param lgpd   para onde vai a anonimização
     */
    TelaClientes(ClienteRemoto remoto, LgpdRemoto lgpd) {
        super(new BorderLayout(0, Tema.SP_5));
        this.remoto = remoto;
        this.lgpd = lgpd;
        setOpaque(false);

        ordenar.setPreferredSize(new Dimension(170, Tema.ALTURA_CONTROLE));
        ordenar.addActionListener(e -> filtrar());
        JPanel ordenacao = Blocos.linha(Tema.SP_2,
                Blocos.texto("Ordenar por", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2), ordenar);

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.setRowHeight(64);
        tabela.colunaDireita(2, 4);
        tabela.largura(0, 450, false).largura(1, 150, false).largura(2, 70, false)
                .largura(3, 140, false).largura(4, 130, false).largura(5, 50, true);
        tabela.minimo(1, 130).minimo(3, 110).minimo(4, 115);
        tabela.aoClicarNaLinha(linha -> abrirFicha(mostrados.get(linha)));

        areaChips.setOpaque(false);
        areaAlerta.setOpaque(false);
        montarChips();
        JPanel barra = Blocos.coluna(Tema.SP_3, Blocos.esquerdaDireita(busca, ordenacao), areaChips);
        JLabel regra = Blocos.texto("Recorrente: 3 ou mais pedidos nos últimos 12 meses", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
        add(areaAlerta, BorderLayout.NORTH);
        add(tabela.emCartao(barra, Blocos.esquerdaDireita(rodape, regra)), BorderLayout.CENTER);
        rodape.setText("Buscando os clientes no servidor...");
    }

    /** Toda vez que a tela abre, os clientes são buscados de novo. */
    @Override
    public void aoAbrir() {
        recarregar();
    }

    private void recarregar() {
        new SwingWorker<List<ClienteDTO>, Void>() {
            @Override
            protected List<ClienteDTO> doInBackground() throws Exception {
                return remoto.listarClientes();
            }

            @Override
            protected void done() {
                try {
                    todos.clear();
                    todos.addAll(get());
                    trocarAlerta(null);
                    montarChips();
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
        Alerta alerta = new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os clientes",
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

    private void montarChips() {
        String escolhido = filtro;
        Chips chips = new Chips(t -> {
            filtro = t;
            filtrar();
        });
        chips.adicionar(TODOS, todos.size(), null);
        chips.adicionar(RECORRENTES, (int) todos.stream().filter(ClienteDTO::recorrente).count(), null);
        chips.adicionar(EMPRESAS, (int) todos.stream().filter(ClienteDTO::empresa).count(), null);
        areaChips.removeAll();
        areaChips.add(chips, BorderLayout.CENTER);
        filtro = TODOS;
        if (!TODOS.equals(escolhido)) {
            chips.escolher(escolhido);
        }
        areaChips.revalidate();
        areaChips.repaint();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        String digitos = Documentos.digitos(termo);
        mostrados.clear();
        tabela.limpar();
        for (ClienteDTO c : todos) {
            boolean passa = switch (filtro) {
                case RECORRENTES -> c.recorrente();
                case EMPRESAS -> c.empresa();
                default -> true;
            };
            boolean achou = termo.isEmpty() || c.nome().toLowerCase(Locale.ROOT).contains(termo)
                    || (!digitos.isEmpty() && (c.cpfCnpj().contains(digitos)
                    || c.telefones().stream().anyMatch(t -> t.contains(digitos))));
            if (passa && achou) {
                mostrados.add(c);
            }
        }
        mostrados.sort(ordem((String) ordenar.getSelectedItem()));
        LocalDate hoje = LocalDate.now();
        for (ClienteDTO c : mostrados) {
            List<Tabela.Selo> selos = new ArrayList<>();
            if (c.recorrente()) {
                selos.add(new Tabela.Selo("Recorrente", SeloStatus.Tom.VERDE, Icone.REPEAT));
            }
            tabela.linha(
                    new Tabela.Pessoa(c.nome(), detalhe(c), selos),
                    Tabela.Texto.suave(c.telefones().isEmpty() ? "—" : Documentos.telefoneFormatado(c.telefones().get(0))),
                    new Tabela.Texto(String.valueOf(c.pedidos()), Tema.TEXTO_1, Tema.Peso.MEDIO),
                    c.ultimoPedido() == null ? Tabela.Texto.suave("—")
                            : new Tabela.Duas(Formatos.data(c.ultimoPedido().toLocalDate()),
                            haQuanto(c.ultimoPedido().toLocalDate(), hoje)),
                    Tabela.Texto.valor(Formatos.moeda(c.totalGasto())),
                    Icone.CHEVRON_RIGHT.rotulo(16, Tema.TEXTO_3));
        }
        long recorrentes = mostrados.stream().filter(ClienteDTO::recorrente).count();
        long empresas = mostrados.stream().filter(ClienteDTO::empresa).count();
        rodape.setText(mostrados.size() + " de " + todos.size() + " clientes  ·  " + recorrentes + " recorrentes  ·  "
                + empresas + (empresas == 1 ? " empresa" : " empresas"));
        tabela.repaint();
    }

    /**
     * A ordem da lista escolhida em "Ordenar por".
     *
     * @param escolhida "Último pedido", "Nome" ou "Total gasto"
     * @return do pedido mais recente para quem nunca pediu, em ordem alfabética, ou do maior total
     *         gasto para o menor
     */
    static Comparator<ClienteDTO> ordem(String escolhida) {
        Comparator<ClienteDTO> porNome = Comparator.comparing(ClienteDTO::nome);
        if ("Nome".equals(escolhida)) {
            return porNome;
        }
        if ("Total gasto".equals(escolhida)) {
            return Comparator.comparing(ClienteDTO::totalGasto).reversed().thenComparing(porNome);
        }
        return Comparator.comparing(ClienteDTO::ultimoPedido, Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()))
                .thenComparing(porNome);
    }

    /**
     * A linha embaixo do nome: o tipo e o documento (o CPF mascarado).
     *
     * @param c o cliente
     * @return ex.: {@code "Pessoa física · CPF ***.654.987-**"} ou
     *         {@code "Empresa · CNPJ 11.222.333/0001-81"}
     */
    static String detalhe(ClienteDTO c) {
        if (c.anonimizado()) {
            return "Dados pessoais anonimizados (LGPD)";
        }
        String d = c.cpfCnpj();
        if (c.empresa()) {
            return "Empresa · CNPJ " + d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/"
                    + d.substring(8, 12) + "-" + d.substring(12);
        }
        if (d.length() == Documentos.DIGITOS_DO_CPF) {
            return "Pessoa física · CPF ***." + d.substring(3, 6) + "." + d.substring(6, 9) + "-**";
        }
        return "Pessoa física";
    }

    /**
     * Há quanto tempo foi o último pedido, para a segunda linha da coluna.
     *
     * @param data o dia do pedido
     * @param hoje o dia de hoje
     * @return "hoje", "ontem", "há N dias", "há N meses" ou "há mais de 1 ano"
     */
    static String haQuanto(LocalDate data, LocalDate hoje) {
        long dias = ChronoUnit.DAYS.between(data, hoje);
        if (dias <= 0) {
            return "hoje";
        }
        if (dias == 1) {
            return "ontem";
        }
        if (dias < 30) {
            return "há " + dias + " dias";
        }
        long meses = ChronoUnit.MONTHS.between(data, hoje);
        if (meses < 12) {
            return meses <= 1 ? "há 1 mês" : "há " + meses + " meses";
        }
        return "há mais de 1 ano";
    }

    private void abrirFicha(ClienteDTO c) {
        StringBuilder texto = new StringBuilder(c.nome()).append('\n').append(detalhe(c)).append("\n\nTelefones: ");
        texto.append(c.telefones().isEmpty() ? "nenhum"
                : String.join(", ", c.telefones().stream().map(Documentos::telefoneFormatado).toList()));
        texto.append("\nEndereços:");
        if (c.enderecos().isEmpty()) {
            texto.append(" nenhum");
        }
        for (EnderecoDTO e : c.enderecos()) {
            texto.append("\n  • ").append(e.porExtenso());
        }
        texto.append("\n\n").append(c.pedidos()).append(c.pedidos() == 1 ? " pedido · " : " pedidos · ")
                .append(Formatos.moeda(c.totalGasto()));
        if (c.anonimizado()) {
            JOptionPane.showMessageDialog(this, texto.toString(), "Ficha do cliente", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        boolean gestao = Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN);
        String[] opcoes = gestao ? new String[]{"Fechar", "Alterar", "Excluir", "Anonimizar (LGPD)"}
                : new String[]{"Fechar", "Alterar"};
        int escolha = JOptionPane.showOptionDialog(this, texto.toString(), "Ficha do cliente", JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE, null, opcoes, opcoes[0]);
        switch (escolha) {
            case 1 -> alterar(c);
            case 2 -> excluir(c);
            case 3 -> anonimizar(c);
            default -> { }
        }
    }

    private void alterar(ClienteDTO c) {
        JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(c.nome()), "Nome completo"), TAMANHO_DO_NOME);
        JTextField documento = Digitacao.cpfOuCnpj(Campos.estilizar(new JTextField(), "CPF ou CNPJ"));
        documento.setText(c.cpfCnpj());
        JTextField telefones = Digitacao.telefones(Campos.estilizar(new JTextField(String.join(", ",
                c.telefones().stream().map(Documentos::telefoneFormatado).toList())), "(19) 98111-0003"));
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Nome:"));
        formulario.add(nome);
        formulario.add(new JLabel("CPF ou CNPJ:"));
        formulario.add(documento);
        formulario.add(new JLabel("Telefones (separados por vírgula, pelo menos um):"));
        formulario.add(telefones);
        List<JCheckBox> remover = new ArrayList<>();
        if (!c.enderecos().isEmpty()) {
            formulario.add(new JLabel("Marque o endereço que sai do cadastro (o novo entra pelo pedido de entrega):"));
        }
        for (EnderecoDTO e : c.enderecos()) {
            JCheckBox caixa = new JCheckBox("Remover " + e.porExtenso());
            remover.add(caixa);
            formulario.add(caixa);
        }
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(this, formulario, "Alterar · " + c.nome(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return;
            }
            List<Integer> removidos = new ArrayList<>();
            for (int i = 0; i < remover.size(); i++) {
                if (remover.get(i).isSelected()) {
                    removidos.add(c.enderecos().get(i).id());
                }
            }
            LeituraDaAlteracao leitura = lerAlteracao(nome.getText(), documento.getText(), telefones.getText(), removidos);
            if (leitura.erro() != null) {
                JOptionPane.showMessageDialog(this, leitura.erro(), "Confira o cliente", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                ClienteDTO alterado = remoto.alterarCliente(Sessao.idDoUsuario(), c.id(), leitura.alteracao());
                JOptionPane.showMessageDialog(this, alterado.nome() + " alterado.", "Alterar cliente",
                        JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Alterar cliente",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Confere a alteração antes de mandar ao servidor, que confere de novo.
     *
     * @param nome      o nome
     * @param documento o CPF ou o CNPJ
     * @param telefones os telefones separados por vírgula
     * @param removidos os endereços marcados para sair
     * @return a alteração para mandar ou o aviso do que corrigir
     */
    static LeituraDaAlteracao lerAlteracao(String nome, String documento, String telefones, List<Integer> removidos) {
        if (nome == null || nome.isBlank()) {
            return new LeituraDaAlteracao(null, "Preencha o nome do cliente.");
        }
        String problema = Documentos.problemaNoCpfOuCnpj(documento);
        if (problema != null) {
            return new LeituraDaAlteracao(null, problema);
        }
        List<String> lista = new ArrayList<>();
        for (String parte : (telefones == null ? "" : telefones).split("[,;]")) {
            if (parte.isBlank()) {
                continue;
            }
            String problemaNoTelefone = Documentos.problemaNoTelefone(parte);
            if (problemaNoTelefone != null) {
                return new LeituraDaAlteracao(null, problemaNoTelefone);
            }
            lista.add(Documentos.digitos(parte));
        }
        if (lista.isEmpty()) {
            return new LeituraDaAlteracao(null, "Informe pelo menos um telefone: é por ele que o cliente é "
                    + "identificado (RN09).");
        }
        return new LeituraDaAlteracao(new AlteracaoDoClienteDTO(nome.trim(), Documentos.digitos(documento), lista,
                removidos), null);
    }

    /**
     * O resultado da conferência da alteração.
     *
     * @param alteracao a alteração para mandar ao servidor, ou {@code null}
     * @param erro      o aviso do que corrigir, ou {@code null}
     */
    record LeituraDaAlteracao(AlteracaoDoClienteDTO alteracao, String erro) {
    }

    private void excluir(ClienteDTO c) {
        if (c.pedidos() > 0) {
            JOptionPane.showMessageDialog(this, c.nome() + " tem pedidos registrados e não pode ser excluído.\n"
                    + "Para apagar os dados pessoais, use Anonimizar (LGPD).", "Excluir cliente",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirmacao = JOptionPane.showConfirmDialog(this, "Excluir " + c.nome() + "?\n\nO cadastro, os telefones "
                        + "e os endereços são apagados. Não dá para desfazer, e a ação fica no log de auditoria.",
                "Excluir cliente", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacao != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            remoto.excluirCliente(Sessao.idDoUsuario(), c.id());
            JOptionPane.showMessageDialog(this, c.nome() + " excluído.", "Excluir cliente",
                    JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Excluir cliente",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void anonimizar(ClienteDTO c) {
        int confirmacao = JOptionPane.showConfirmDialog(this, "Anonimizar " + c.nome() + "?\n\n"
                        + "O nome, o CPF/CNPJ, a data de nascimento, os telefones e a rua e o número dos endereços são\n"
                        + "trocados por valores anônimos. Os pedidos continuam, para o faturamento e o estoque.\n"
                        + "Não dá para desfazer, e a ação fica no log de auditoria com o seu usuário.",
                "Anonimizar cliente (LGPD)", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacao != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ClienteAnonimizadoDTO r = lgpd.anonimizarCliente(Sessao.idDoUsuario(), c.id());
            JOptionPane.showMessageDialog(this, "Pronto: o cliente agora aparece como \"" + r.nomeNovo() + "\".\n"
                            + r.telefonesRemovidos() + (r.telefonesRemovidos() == 1 ? " telefone apagado, " : " telefones apagados, ")
                            + r.enderecosTrocados() + (r.enderecosTrocados() == 1 ? " endereço anonimizado." : " endereços anonimizados."),
                    "Anonimizar cliente (LGPD)", JOptionPane.INFORMATION_MESSAGE);
            recarregar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Anonimizar cliente (LGPD)",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Botão "Cadastrar cliente" do cabeçalho: o mesmo cadastro rápido do novo pedido (nome, CPF ou
     * CNPJ e telefone). O endereço entra quando o pedido for de entrega.
     */
    @Override
    public void acaoPrincipal() {
        JTextField nome = Digitacao.limitar(Campos.estilizar(new JTextField(), "Nome completo"), TAMANHO_DO_NOME);
        JTextField documento = Digitacao.cpfOuCnpj(Campos.estilizar(new JTextField(), "CPF ou CNPJ"));
        JTextField telefone = Digitacao.telefone(Campos.estilizar(new JTextField(), "(19) 98111-0003"));
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Nome:"));
        formulario.add(nome);
        formulario.add(new JLabel("CPF ou CNPJ:"));
        formulario.add(documento);
        formulario.add(new JLabel("Telefone:"));
        formulario.add(telefone);
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(this, formulario, "Cadastrar cliente",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return;
            }
            String aviso = nome.getText().isBlank() ? "Preencha o nome do cliente."
                    : Documentos.problemaNoCpfOuCnpj(documento.getText()) != null
                    ? Documentos.problemaNoCpfOuCnpj(documento.getText())
                    : Documentos.problemaNoTelefone(telefone.getText());
            if (aviso != null) {
                JOptionPane.showMessageDialog(this, aviso, "Confira o cliente", JOptionPane.WARNING_MESSAGE);
                continue;
            }
            try {
                ClienteDTO novo = remoto.cadastrar(new NovoClienteDTO(nome.getText().trim(),
                        documento.getText().trim(), telefone.getText().trim()));
                JOptionPane.showMessageDialog(this, novo.nome() + " cadastrado. O endereço entra no primeiro pedido "
                        + "de entrega.", "Cadastrar cliente", JOptionPane.INFORMATION_MESSAGE);
                recarregar();
                return;
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, TelaPedidos.mensagemDeFalha(e), "Cadastrar cliente",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}

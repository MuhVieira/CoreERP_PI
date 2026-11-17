package org.example.configuracao;

import org.example.principal.Sessao;
import org.example.principal.Tela;
import org.example.usuario.Papel;
import org.example.visual.Alerta;
import org.example.visual.Blocos;
import org.example.visual.Botao;
import org.example.visual.Campos;
import org.example.visual.Cartao;
import org.example.visual.Formatos;
import org.example.visual.Icone;
import org.example.visual.Segmentado;
import org.example.visual.SeloStatus;
import org.example.visual.Tabela;
import org.example.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Configurações (Dupla 3 · M12 motor de regras e M01 usuários e papéis), com as abas:
 * <ul>
 *   <li><b>Regras de negócio</b> (RF14): sinal mínimo, o que é grande encomenda e quando o
 *       estoque é baixado. Cada regra mostra um <i>exemplo do efeito</i> que muda na hora;</li>
 *   <li><b>Usuários e papéis</b> (RF17, RN01): quem acessa o sistema e o que cada papel vê;</li>
 *   <li><b>Pagamentos e taxas</b>: a taxa de cada forma de pagamento (usada no lucro real);</li>
 *   <li><b>Loja</b>: dados da empresa.</li>
 * </ul>
 *
 * <p>Só Administrativo e Super Admin alteram as regras (RN01). No sistema final, "Salvar"
 * envia os valores ao {@code ParametroService} no Host, que valida (ex.: percentual entre
 * 0 e 100) e grava na tabela de parâmetros.</p>
 */
public class TelaConfiguracoes extends JPanel implements Tela {

    /** Um pedido usado nos exemplos da regra de grande encomenda. */
    private record PedidoExemplo(int numero, String descricao, BigDecimal valor, int unidades, String tipo) { }

    private static final List<PedidoExemplo> EXEMPLOS = List.of(
            new PedidoExemplo(1043, "Bolo de casamento 3 andares", new BigDecimal("1800.00"), 1, "Casamento"),
            new PedidoExemplo(1047, "20× Bolo de pote · Café da Praça", new BigDecimal("280.00"), 20, "Comum"),
            new PedidoExemplo(1052, "Bolo de festa 2 kg + brigadeiro", new BigDecimal("480.00"), 101, "Festa"),
            new PedidoExemplo(1062, "60× Brigadeiro gourmet", new BigDecimal("120.00"), 60, "Comum"));

    // Valores atuais das regras (virão do ParametroService)
    private int percentualSinal = 50;
    private final JCheckBox porValor = new JCheckBox("Valor do pedido acima de", true);
    private final JTextField campoValor = Campos.estilizar(new JTextField("500,00"), "0,00");
    private final JCheckBox porQuantidade = new JCheckBox("Quantidade de unidades acima de", false);
    private final JTextField campoQuantidade = Campos.estilizar(new JTextField("50"), "0");
    private final JCheckBox porTipo = new JCheckBox("Tipo do pedido", true);
    private final JCheckBox tipoFesta = new JCheckBox("Festa", true);
    private final JCheckBox tipoCasamento = new JCheckBox("Casamento", true);
    private boolean qualquerCriterio = true;

    private final JLabel valorSinal = Blocos.texto("", Tema.Peso.SEMINEGRITO, Tema.FS_H2, Tema.TEXTO_1);
    private final JPanel exemplosSinal = Blocos.coluna(Tema.SP_3);
    private final JPanel exemplosGrande = Blocos.coluna(Tema.SP_3);

    /** Monta a tela. */
    public TelaConfiguracoes() {
        super(new BorderLayout());
        setOpaque(false);
        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Regras de negócio", Icone.SCALE.icone(16), criarRegras());
        abas.addTab("Usuários e papéis", Icone.SHIELD.icone(16), criarUsuarios());
        abas.addTab("Pagamentos e taxas", Icone.CREDIT_CARD.icone(16), criarPagamentos());
        abas.addTab("Loja", Icone.STORE.icone(16), criarLoja());
        add(abas, BorderLayout.CENTER);
        atualizarExemplos();
    }

    // ------------------------------------------------------------------
    // Aba: regras de negócio (M12)
    // ------------------------------------------------------------------

    private JComponent criarRegras() {
        // Sinal mínimo
        Botao menos = new Botao("", Icone.MINUS, Botao.Estilo.SECUNDARIO).pequeno();
        Botao mais = new Botao("", Icone.PLUS, Botao.Estilo.SECUNDARIO).pequeno();
        menos.addActionListener(e -> mudarSinal(percentualSinal - 5));
        mais.addActionListener(e -> mudarSinal(percentualSinal + 5));
        Segmentado atalhos = new Segmentado(t -> mudarSinal(t.equals("Integral") ? 100 : Integer.parseInt(t.replace("%", ""))),
                "30%", "50%", "70%", "Integral");
        atalhos.selecionar("50%");
        JPanel controleSinal = Blocos.linha(Tema.SP_3, menos, valorSinal, mais, atalhos);
        JComponent sinal = secao(Icone.PERCENT, "Sinal mínimo",
                "Quanto a cliente paga antes para a grande encomenda ir para a cozinha (RN02).",
                controleSinal, exemplosSinal);

        // Grande encomenda
        for (JCheckBox c : new JCheckBox[]{porValor, porQuantidade, porTipo, tipoFesta, tipoCasamento}) {
            c.setOpaque(false);
            c.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_CORPO));
            c.addActionListener(e -> atualizarExemplos());
        }
        campoValor.setPreferredSize(new Dimension(110, Tema.ALTURA_CONTROLE));
        campoQuantidade.setPreferredSize(new Dimension(80, Tema.ALTURA_CONTROLE));
        for (JTextField f : new JTextField[]{campoValor, campoQuantidade}) {
            f.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { atualizarExemplos(); }
                @Override public void removeUpdate(DocumentEvent e) { atualizarExemplos(); }
                @Override public void changedUpdate(DocumentEvent e) { atualizarExemplos(); }
            });
        }
        Segmentado modo = new Segmentado(t -> {
            qualquerCriterio = t.startsWith("qualquer");
            atualizarExemplos();
        }, "qualquer critério marcado", "todos os critérios marcados");
        JPanel criterios = Blocos.coluna(Tema.SP_3,
                Blocos.linha(Tema.SP_3, porValor, Blocos.texto("R$", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2), campoValor),
                Blocos.linha(Tema.SP_3, porQuantidade, campoQuantidade, Blocos.texto("unidades", Tema.Peso.REGULAR, Tema.FS_CORPO, Tema.TEXTO_2)),
                Blocos.linha(Tema.SP_3, porTipo, tipoFesta, tipoCasamento),
                Blocos.coluna(Tema.SP_2, Blocos.texto("Conta como grande encomenda quando", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2), modo));
        JComponent grande = secao(Icone.PARTY_POPPER, "O que é grande encomenda",
                "Pedidos que exigem sinal antes da produção. Escolha um ou mais critérios.", criterios, exemplosGrande);

        // Baixa de estoque (RN03)
        JRadioButton aoAprovar = new JRadioButton("Ao aprovar o pedido");
        JRadioButton aoProduzir = new JRadioButton("Ao entrar em \"Em produção\" (recomendado)", true);
        JRadioButton aoConcluir = new JRadioButton("Ao concluir o pedido");
        ButtonGroup grupo = new ButtonGroup();
        for (JRadioButton r : new JRadioButton[]{aoAprovar, aoProduzir, aoConcluir}) {
            r.setOpaque(false);
            r.setFont(Tema.fonte(Tema.Peso.MEDIO, Tema.FS_CORPO));
            grupo.add(r);
        }
        JComponent exemploBaixa = exemplo(true, "#1052 · Bolo de festa 2 kg",
                "Ao clicar em \"Aprovar e enviar para produção\", saem 1 caixa de bolo 2 kg, 4 latas de leite condensado e 1 bandeja de morango.");
        JComponent baixa = secao(Icone.PACKAGE, "Quando o estoque é baixado",
                "Em que momento os insumos da ficha técnica saem do estoque (RN03).",
                Blocos.coluna(Tema.SP_2, aoAprovar, aoProduzir, aoConcluir), Blocos.coluna(Tema.SP_3, exemploBaixa));

        // Salvar
        boolean podeAlterar = Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN);
        Botao salvar = new Botao("Salvar regras", Icone.CHECK, Botao.Estilo.PRIMARIO);
        salvar.setEnabled(podeAlterar);
        salvar.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Regras salvas. Sinal mínimo: " + percentualSinal + "%.\nA mudança foi registrada na auditoria.",
                "Regras salvas", JOptionPane.INFORMATION_MESSAGE));
        JPanel rodape = Blocos.esquerdaDireita(Blocos.texto(podeAlterar
                        ? "Só Administrativo e Super Admin alteram as regras (RN01). Toda mudança vai para a auditoria."
                        : "Seu papel não pode alterar as regras (RN01).",
                Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2), salvar);

        JPanel conteudo = Blocos.coluna(Tema.SP_5, sinal, grande, baixa, rodape);
        conteudo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, Tema.SP_5, 0));
        return Blocos.rolavel(conteudo);
    }

    /** Uma regra: à esquerda o controle, à direita o "exemplo do efeito". */
    private JComponent secao(Icone icone, String titulo, String explicacao, JComponent controle, JComponent exemplos) {
        JLabel t = Blocos.texto(titulo, Tema.Peso.SEMINEGRITO, Tema.FS_H3 + 1, Tema.TEXTO_1);
        t.setIcon(icone.icone(20, Tema.ACAO_PRIMARIA));
        t.setIconTextGap(Tema.SP_3);
        JPanel esquerda = Blocos.coluna(Tema.SP_3, t,
                Blocos.texto(explicacao, Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2), controle);
        esquerda.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, Tema.SP_5, Tema.SP_5, Tema.SP_5));

        JLabel rotulo = Blocos.rotuloSecao("Exemplo do efeito");
        rotulo.setIcon(Icone.LIGHTBULB.icone(14, Tema.TEXTO_3));
        rotulo.setIconTextGap(6);
        JPanel direita = new JPanel(new BorderLayout(0, Tema.SP_3));
        direita.setBackground(Tema.FUNDO_APP);
        direita.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Tema.BORDA),
                BorderFactory.createEmptyBorder(Tema.SP_5, Tema.SP_5, Tema.SP_5, Tema.SP_5)));
        direita.add(rotulo, BorderLayout.NORTH);
        direita.add(exemplos, BorderLayout.CENTER);

        Cartao c = new Cartao(new GridLayout(1, 2));
        c.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        c.add(esquerda);
        c.add(direita);
        return c;
    }

    private static JComponent exemplo(boolean ok, String titulo, String texto) {
        Cartao c = new Cartao(new BorderLayout(Tema.SP_3, 0));
        c.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel icone = (ok ? Icone.CHECK : Icone.LOCK).rotulo(16, ok ? new Color(0x166534) : new Color(0x8A3B0A));
        icone.setOpaque(true);
        icone.setBackground(ok ? new Color(0xDCFCE7) : new Color(0xFEF3C7));
        icone.setPreferredSize(new Dimension(30, 30));
        JPanel alto = new JPanel(new BorderLayout());
        alto.setOpaque(false);
        alto.add(icone, BorderLayout.NORTH);
        c.add(alto, BorderLayout.WEST);
        c.add(Blocos.coluna(2, Blocos.texto(titulo, Tema.Peso.SEMINEGRITO, Tema.FS_PEQUENO + 0.5f, Tema.TEXTO_1),
                Blocos.paragrafo(texto, 360, Tema.TEXTO_2)), BorderLayout.CENTER);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private void mudarSinal(int novo) {
        percentualSinal = Math.max(0, Math.min(100, novo));
        atualizarExemplos();
    }

    private boolean ehGrande(PedidoExemplo p) {
        BigDecimal limite = lerValor(campoValor.getText());
        int unidades = lerInteiro(campoQuantidade.getText());
        boolean tipoMarcado = (p.tipo().equals("Festa") && tipoFesta.isSelected()) || (p.tipo().equals("Casamento") && tipoCasamento.isSelected());
        boolean[] marcados = {porValor.isSelected(), porQuantidade.isSelected(), porTipo.isSelected()};
        boolean[] atende = {p.valor().compareTo(limite) > 0, p.unidades() > unidades, tipoMarcado};
        boolean algum = false, todos = true, nenhumMarcado = true;
        for (int i = 0; i < 3; i++) {
            if (marcados[i]) {
                nenhumMarcado = false;
                algum |= atende[i];
                todos &= atende[i];
            }
        }
        return !nenhumMarcado && (qualquerCriterio ? algum : todos);
    }

    private void atualizarExemplos() {
        valorSinal.setText(percentualSinal + "%");
        exemplosSinal.removeAll();
        BigDecimal casamento = new BigDecimal("1800.00");
        BigDecimal festa = new BigDecimal("480.00");
        BigDecimal pct = BigDecimal.valueOf(percentualSinal);
        exemplosSinal.add(exemplo(false, "Bolo de casamento de " + Formatos.moeda(casamento),
                "Sinal mínimo de " + Formatos.moeda(porcento(casamento, pct)) + ". Até pagar, o pedido fica Bloqueado."));
        exemplosSinal.add(Box.createVerticalStrut(Tema.SP_3));
        exemplosSinal.add(exemplo(true, "Bolo de festa de " + Formatos.moeda(festa) + " (tipo Festa)",
                "Sinal mínimo de " + Formatos.moeda(porcento(festa, pct)) + "; o saldo de "
                        + Formatos.moeda(festa.subtract(porcento(festa, pct))) + " é cobrado na entrega."));

        exemplosGrande.removeAll();
        for (PedidoExemplo p : EXEMPLOS) {
            boolean grande = ehGrande(p);
            exemplosGrande.add(exemplo(!grande, "#" + p.numero() + " · " + p.descricao(),
                    Formatos.moeda(p.valor()) + " · " + p.unidades() + " un · " + p.tipo() + ". "
                            + (grande ? "Exige sinal de " + percentualSinal + "%." : "Vai direto para aprovação.")));
            exemplosGrande.add(Box.createVerticalStrut(Tema.SP_3));
        }
        for (JPanel p : new JPanel[]{exemplosSinal, exemplosGrande}) {
            for (java.awt.Component c : p.getComponents()) {
                ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
            }
            p.revalidate();
            p.repaint();
        }
    }

    private static BigDecimal porcento(BigDecimal valor, BigDecimal pct) {
        return valor.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal lerValor(String texto) {
        try {
            return new BigDecimal(texto.trim().replace(".", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static int lerInteiro(String texto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------
    // Aba: usuários e papéis (M01)
    // ------------------------------------------------------------------

    private JComponent criarUsuarios() {
        Tabela usuarios = new Tabela("Usuário", "Login", "Papel", "Último acesso", "Situação", "Ações");
        usuarios.setRowHeight(60);
        usuarios.colunaDireita(5);
        usuarios.largura(0, 300, false).largura(5, 120, true);
        usuarios.linha(new Tabela.Pessoa("Lucas", "Dono", List.of()), Tabela.Texto.suave("lucas"),
                new Tabela.Selo("Administrativo", SeloStatus.Tom.AZUL), new Tabela.Duas("12/10/2026", "07:58"),
                new Tabela.Selo("Ativo", SeloStatus.Tom.VERDE), new Tabela.Acao("Editar", Icone.PENCIL));
        usuarios.linha(new Tabela.Pessoa("Leonor", "Atendimento WhatsApp e Instagram", List.of()), Tabela.Texto.suave("leonor"),
                new Tabela.Selo("Operacional", SeloStatus.Tom.CINZA), new Tabela.Duas("12/10/2026", "08:40"),
                new Tabela.Selo("Ativo", SeloStatus.Tom.VERDE), new Tabela.Acao("Editar", Icone.PENCIL));
        usuarios.linha(new Tabela.Pessoa("José", "Produção e estoque", List.of()), Tabela.Texto.suave("jose"),
                new Tabela.Selo("Operacional", SeloStatus.Tom.CINZA), new Tabela.Duas("12/10/2026", "06:55"),
                new Tabela.Selo("Ativo", SeloStatus.Tom.VERDE), new Tabela.Acao("Editar", Icone.PENCIL));
        usuarios.linha(new Tabela.Pessoa("Administrador", "Suporte do sistema", List.of()), Tabela.Texto.suave("admin"),
                new Tabela.Selo("Super Admin", SeloStatus.Tom.ROXO), new Tabela.Duas("01/10/2026", "19:20"),
                new Tabela.Selo("Ativo", SeloStatus.Tom.VERDE), new Tabela.Acao("Editar", Icone.PENCIL));
        Cartao cartaoUsuarios = usuarios.emCartao(null, Blocos.texto(
                "Senha guardada como hash no Host; ninguém vê a senha. Usuário que sai é inativado, não apagado.",
                Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2));
        cartaoUsuarios.setPreferredSize(new Dimension(800, 60 * 4 + 44 + 48));

        // Matriz de permissões (RN01). No MVP os 3 papéis são fixos.
        Tabela matriz = new Tabela("Área", "Operacional", "Administrativo", "Super Admin");
        matriz.setRowHeight(44);
        matriz.largura(0, 380, false);
        String[][] linhas = {
                {"Pedidos, cozinha e clientes", "s", "s", "s"},
                {"Estoque (baixa, entrada, perda)", "s", "s", "s"},
                {"Valores em R$ (financeiro, lucro, dashboard)", "n", "s", "s"},
                {"Exceção de saldo devedor (RN04)", "n", "s", "s"},
                {"Regras de negócio (M12)", "n", "s", "s"},
                {"Usuários e papéis", "n", "n", "s"}};
        for (String[] l : linhas) {
            Object[] linha = new Object[4];
            linha[0] = l[0];
            for (int i = 1; i < 4; i++) {
                linha[i] = l[i].equals("s") ? new Tabela.Selo("Pode", SeloStatus.Tom.VERDE, Icone.CHECK)
                        : new Tabela.Selo("Não vê", SeloStatus.Tom.CINZA, Icone.BAN);
            }
            matriz.linha(linha);
        }
        Cartao cartaoMatriz = matriz.emCartao(null, null);
        cartaoMatriz.setPreferredSize(new Dimension(800, 44 * 6 + 44));

        JPanel conteudo = Blocos.coluna(Tema.SP_5,
                cartaoUsuarios,
                Blocos.tituloCartao("O que cada papel pode fazer (RN01)"),
                cartaoMatriz,
                new Alerta(Alerta.Tipo.INFORMACAO, "Permissões configuráveis por papel ficam como melhoria; no MVP os 3 papéis são fixos.", null, null));
        conteudo.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, Tema.SP_5, 0));
        return Blocos.rolavel(conteudo);
    }

    // ------------------------------------------------------------------
    // Aba: pagamentos e taxas
    // ------------------------------------------------------------------

    private JComponent criarPagamentos() {
        Tabela t = new Tabela("Forma de pagamento", "Taxa", "Recebimento", "Situação", "Ações");
        t.colunaDireita(1, 4);
        t.largura(4, 120, true);
        Object[][] formas = {
                {Icone.QR_CODE, "Pix", "0,99%", "na hora"},
                {Icone.CREDIT_CARD, "Cartão de débito", "1,37%", "1 dia útil"},
                {Icone.CREDIT_CARD, "Cartão de crédito (maquininha)", "3,15%", "30 dias"},
                {Icone.BANKNOTE, "Dinheiro", "0,00%", "na hora"},
                {Icone.SMARTPHONE, "Link de pagamento", "4,99%", "2 dias úteis"}};
        for (Object[] f : formas) {
            JLabel nome = Blocos.texto((String) f[1], Tema.Peso.MEDIO, Tema.FS_CORPO, Tema.TEXTO_1);
            nome.setIcon(((Icone) f[0]).icone(18, Tema.TEXTO_2));
            nome.setIconTextGap(Tema.SP_3);
            t.linha(nome, Tabela.Texto.valor((String) f[2]), Tabela.Texto.suave((String) f[3]),
                    new Tabela.Selo("Ativa", SeloStatus.Tom.VERDE), new Tabela.Acao("Editar", Icone.PENCIL));
        }
        JPanel p = new JPanel(new BorderLayout(0, Tema.SP_5));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        p.add(new Alerta(Alerta.Tipo.INFORMACAO, "A taxa de cada forma entra no lucro real do pedido (D3).",
                "O sistema não guarda dados de cartão e não se integra à maquininha.", null), BorderLayout.NORTH);
        p.add(t.emCartao(null, null), BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------------
    // Aba: dados da loja
    // ------------------------------------------------------------------

    private JComponent criarLoja() {
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(BorderFactory.createEmptyBorder(Tema.SP_6, Tema.SP_6, Tema.SP_6, Tema.SP_6));
        String[][] campos = {
                {"Nome da loja", "Sabor & Magia Confeitaria"}, {"CNPJ", "12.345.678/0001-90"},
                {"Telefone / WhatsApp", "(11) 98000-1234"}, {"Endereço", "Rua das Flores, 120 · Centro"},
                {"Regime tributário", "Simples Nacional"}, {"Imposto estimado sobre a venda", "6%"},
                {"Margem mínima dos produtos", "55%"}, {"Capacidade da cozinha por dia", "10 encomendas"}};
        JPanel grade = new JPanel(new GridLayout(0, 2, Tema.SP_5, Tema.SP_4));
        grade.setOpaque(false);
        for (String[] campo : campos) {
            JTextField f = Campos.estilizar(new JTextField(campo[1]), "");
            grade.add(Blocos.coluna(6, Campos.rotulo(campo[0]), f));
        }
        c.add(grade);
        c.add(Box.createVerticalStrut(Tema.SP_5));
        Botao salvar = new Botao("Salvar dados da loja", Icone.CHECK, Botao.Estilo.PRIMARIO);
        salvar.addActionListener(e -> JOptionPane.showMessageDialog(this, "Dados da loja salvos.", "Loja", JOptionPane.INFORMATION_MESSAGE));
        c.add(Blocos.esquerdaDireita(null, salvar));
        for (java.awt.Component comp : c.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        JPanel p = Blocos.coluna(0, c);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        return Blocos.rolavel(p);
    }

    /** Botão "Cadastrar usuário" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        if (!Sessao.temPapel(Papel.SUPER_ADMIN)) {
            JOptionPane.showMessageDialog(this, "Só o Super Admin cadastra usuários (RN01).",
                    "Cadastrar usuário", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(this, "Cadastro: nome, login, papel e senha inicial (o usuário troca no primeiro acesso).",
                "Cadastrar usuário", JOptionPane.INFORMATION_MESSAGE);
    }
}

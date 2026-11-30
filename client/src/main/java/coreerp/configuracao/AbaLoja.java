package coreerp.configuracao;

import coreerp.comum.Documentos;
import coreerp.parametro.DadosDaLojaDTO;
import coreerp.parametro.ParametroRemoto;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.Sessao;
import coreerp.usuario.Papel;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Campos;
import coreerp.visual.Cartao;
import coreerp.visual.Digitacao;
import coreerp.visual.Icone;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.concurrent.ExecutionException;

/**
 * Aba "Loja" das Configurações (M12, RF14): os dados da loja gravados no servidor.
 *
 * <p>Todos veem; só o Administrativo e o Super Admin salvam. O imposto estimado entra no resumo
 * fiscal do Financeiro, a margem mínima marca os produtos com margem baixa e a capacidade da cozinha
 * limita as encomendas do mesmo dia (RF12).</p>
 */
public class AbaLoja extends JPanel {

    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DO_ENDERECO = 150;
    private static final int TAMANHO_DO_REGIME = 40;

    private final ParametroRemoto parametros;
    private final JTextField nome = Digitacao.limitar(new JTextField(), TAMANHO_DO_NOME);
    private final JTextField cnpj = Digitacao.cnpj(new JTextField());
    private final JTextField telefone = Digitacao.telefone(new JTextField());
    private final JTextField endereco = Digitacao.limitar(new JTextField(), TAMANHO_DO_ENDERECO);
    private final JTextField regime = Digitacao.limitar(new JTextField(), TAMANHO_DO_REGIME);
    private final JTextField imposto = Digitacao.valor(new JTextField());
    private final JTextField margem = Digitacao.valor(new JTextField());
    private final JTextField capacidade = Digitacao.numero(new JTextField(), 3);
    private final Botao salvar = new Botao("Salvar dados da loja", Icone.CHECK, Botao.Estilo.PRIMARIO);
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());

    /**
     * Monta a aba. Os dados são buscados em {@link #recarregar()}.
     *
     * @param parametros o contrato dos parâmetros no servidor
     */
    public AbaLoja(ParametroRemoto parametros) {
        super(new BorderLayout());
        this.parametros = parametros;
        setOpaque(false);
        areaAlerta.setOpaque(false);
        Cartao c = new Cartao(null);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(BorderFactory.createEmptyBorder(Tema.SP_6, Tema.SP_6, Tema.SP_6, Tema.SP_6));
        JPanel grade = new JPanel(new GridLayout(0, 2, Tema.SP_5, Tema.SP_4));
        grade.setOpaque(false);
        campo(grade, "Nome da loja *", nome, "Sabor & Magia Confeitaria");
        campo(grade, "CNPJ", cnpj, "00.000.000/0000-00");
        campo(grade, "Telefone / WhatsApp", telefone, "(19) 98000-1234");
        campo(grade, "Endereço", endereco, "Rua, número · bairro");
        campo(grade, "Regime tributário", regime, "Simples Nacional");
        campo(grade, "Imposto estimado sobre a venda (%) *", imposto, "6");
        campo(grade, "Margem mínima dos produtos (%) *", margem, "55");
        campo(grade, "Capacidade da cozinha (encomendas por dia, 0 = sem limite) *", capacidade, "10");
        c.add(grade);
        c.add(Box.createVerticalStrut(Tema.SP_5));
        salvar.addActionListener(e -> salvar());
        salvar.setEnabled(false);
        c.add(Blocos.esquerdaDireita(rodape, salvar));
        for (java.awt.Component comp : c.getComponents()) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        JPanel p = Blocos.coluna(Tema.SP_4, new Alerta(Alerta.Tipo.INFORMACAO, "Os dados da loja valem nas outras telas",
                "O imposto estimado entra no resumo fiscal do Financeiro, a margem mínima marca os produtos com margem "
                        + "baixa e a capacidade da cozinha recusa a encomenda num dia que já está cheio (RF12).", null),
                areaAlerta, c);
        p.setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        add(Blocos.rolavel(p), BorderLayout.CENTER);
    }

    private static void campo(JPanel grade, String rotulo, JTextField campo, String exemplo) {
        grade.add(Blocos.coluna(6, Campos.rotulo(rotulo), Campos.estilizar(campo, exemplo)));
    }

    /** Busca no servidor os dados da loja que valem agora. */
    public void recarregar() {
        salvar.setEnabled(false);
        rodape.setText("Buscando os dados da loja no servidor…");
        new SwingWorker<DadosDaLojaDTO, Void>() {
            @Override
            protected DadosDaLojaDTO doInBackground() throws Exception {
                return parametros.buscarDadosDaLoja();
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (ExecutionException e) {
                    trocarAlerta(new Alerta(Alerta.Tipo.PERIGO, "Não foi possível carregar os dados da loja",
                            TelaPedidos.mensagemDeFalha(e.getCause()), null));
                    rodape.setText("Sem conexão com o servidor: os dados não podem ser salvos agora.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrar(DadosDaLojaDTO loja) {
        trocarAlerta(null);
        nome.setText(loja.nome());
        cnpj.setText(cnpjFormatado(loja.cnpj()));
        telefone.setText(Documentos.telefoneFormatado(loja.telefone()));
        endereco.setText(loja.endereco());
        regime.setText(loja.regimeTributario());
        imposto.setText(textoDoNumero(loja.impostoEstimado()));
        margem.setText(textoDoNumero(loja.margemMinima()));
        capacidade.setText(Integer.toString(loja.capacidadeDiaria()));
        boolean podeAlterar = Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN);
        for (JTextField campo : new JTextField[]{nome, cnpj, telefone, endereco, regime, imposto, margem, capacidade}) {
            campo.setEnabled(podeAlterar);
        }
        salvar.setEnabled(podeAlterar);
        rodape.setText(podeAlterar ? "Os dados novos valem a partir do próximo pedido."
                : "Seu papel não pode alterar os dados da loja (RN01).");
    }

    private void salvar() {
        Leitura leitura = ler(nome.getText(), cnpj.getText(), telefone.getText(), endereco.getText(), regime.getText(),
                imposto.getText(), margem.getText(), capacidade.getText());
        if (leitura.erro() != null) {
            JOptionPane.showMessageDialog(this, leitura.erro(), "Confira os dados da loja", JOptionPane.WARNING_MESSAGE);
            return;
        }
        salvar.setEnabled(false);
        long quemPede = Sessao.idDoUsuario();
        new SwingWorker<DadosDaLojaDTO, Void>() {
            @Override
            protected DadosDaLojaDTO doInBackground() throws Exception {
                return parametros.alterarDadosDaLoja(quemPede, leitura.dados());
            }

            @Override
            protected void done() {
                salvar.setEnabled(true);
                try {
                    mostrar(get());
                    trocarAlerta(new Alerta(Alerta.Tipo.INFORMACAO, "Dados da loja salvos no servidor",
                            "Valem a partir do próximo pedido.", null));
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(AbaLoja.this, TelaPedidos.mensagemDeFalha(e.getCause()),
                            "Salvar dados da loja", JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void trocarAlerta(Alerta alerta) {
        areaAlerta.removeAll();
        if (alerta != null) {
            areaAlerta.add(alerta, BorderLayout.CENTER);
        }
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    /**
     * Confere o que foi digitado antes de mandar ao servidor, que confere de novo.
     *
     * @param nome       o nome da loja
     * @param cnpj       o CNPJ, ou vazio
     * @param telefone   o telefone, ou vazio
     * @param endereco   o endereço, ou vazio
     * @param regime     o regime tributário, ou vazio
     * @param imposto    o percentual do imposto, como digitado (ex.: {@code "4,5"})
     * @param margem     a margem mínima, como digitada
     * @param capacidade a capacidade diária, como digitada
     * @return os dados para mandar ou o aviso do que corrigir
     */
    static Leitura ler(String nome, String cnpj, String telefone, String endereco, String regime, String imposto,
                       String margem, String capacidade) {
        if (nome == null || nome.isBlank()) {
            return new Leitura(null, "Preencha o nome da loja.");
        }
        String digitosDoCnpj = Documentos.digitos(cnpj);
        if (!digitosDoCnpj.isEmpty() && (digitosDoCnpj.length() != Documentos.DIGITOS_DO_CNPJ
                || !Documentos.cnpjValido(digitosDoCnpj))) {
            return new Leitura(null, "O CNPJ da loja não é válido: confira os dígitos.");
        }
        if (!Documentos.digitos(telefone).isEmpty()) {
            String problema = Documentos.problemaNoTelefone(telefone);
            if (problema != null) {
                return new Leitura(null, problema);
            }
        }
        BigDecimal pctImposto = TelaConfiguracoes.lerValorDigitado(imposto);
        BigDecimal pctMargem = TelaConfiguracoes.lerValorDigitado(margem);
        if (pctImposto == null || pctImposto.compareTo(new BigDecimal("100")) > 0) {
            return new Leitura(null, "Digite o imposto estimado, de 0 a 100 (por exemplo 6).");
        }
        if (pctMargem == null || pctMargem.compareTo(new BigDecimal("100")) > 0) {
            return new Leitura(null, "Digite a margem mínima dos produtos, de 0 a 100 (por exemplo 55).");
        }
        String digitosDaCapacidade = Documentos.digitos(capacidade);
        if (digitosDaCapacidade.isEmpty()) {
            return new Leitura(null, "Digite a capacidade da cozinha em encomendas por dia (0 é sem limite).");
        }
        return new Leitura(new DadosDaLojaDTO(nome.trim(), digitosDoCnpj, Documentos.digitos(telefone),
                endereco == null ? "" : endereco.trim(), regime == null ? "" : regime.trim(), pctImposto, pctMargem,
                Integer.parseInt(digitosDaCapacidade)), null);
    }

    /**
     * Mostra o CNPJ com a pontuação, ex.: {@code "11222333000181"} vira {@code "11.222.333/0001-81"}.
     *
     * @param cnpj o CNPJ só com os dígitos
     * @return o CNPJ pontuado, ou o texto como veio se não tiver 14 dígitos
     */
    static String cnpjFormatado(String cnpj) {
        String d = Documentos.digitos(cnpj);
        if (d.length() != Documentos.DIGITOS_DO_CNPJ) {
            return cnpj == null ? "" : cnpj;
        }
        return d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/" + d.substring(8, 12)
                + "-" + d.substring(12);
    }

    private static String textoDoNumero(BigDecimal valor) {
        return TelaConfiguracoes.textoDoPercentual(valor).replace("%", "");
    }

    /**
     * O resultado da conferência do formulário.
     *
     * @param dados os dados para mandar ao servidor, ou {@code null}
     * @param erro  o aviso do que corrigir, ou {@code null}
     */
    record Leitura(DadosDaLojaDTO dados, String erro) {
    }
}

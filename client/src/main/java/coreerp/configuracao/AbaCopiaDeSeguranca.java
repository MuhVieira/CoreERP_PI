package coreerp.configuracao;

import coreerp.backup.BackupRemoto;
import coreerp.backup.CopiaDeSegurancaDTO;
import coreerp.pedido.TelaPedidos;
import coreerp.principal.Sessao;
import coreerp.visual.Alerta;
import coreerp.visual.Blocos;
import coreerp.visual.Botao;
import coreerp.visual.Formatos;
import coreerp.visual.Icone;
import coreerp.visual.Tabela;
import coreerp.visual.Tema;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Aba "Cópia de segurança" das Configurações (RNF05), só para o Super Admin.
 *
 * <p>O servidor faz a cópia sozinho todo dia, na hora marcada, e guarda as 7 mais recentes. Aqui o
 * Super Admin vê as cópias guardadas e faz uma na hora (antes de uma mudança grande, por exemplo).
 * Levar a cópia para a mídia externa criptografada e testar a restauração uma vez por mês seguem o
 * passo a passo do README.</p>
 */
public class AbaCopiaDeSeguranca extends JPanel {

    private final BackupRemoto remoto;
    private final Tabela copias = new Tabela("Cópia", "Feita em", "Tamanho");
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private final JPanel areaAlerta = new JPanel(new BorderLayout());
    private final Botao fazerAgora = new Botao("Fazer cópia agora", Icone.DOWNLOAD, Botao.Estilo.PRIMARIO);

    /**
     * Monta a aba. As cópias são buscadas em {@link #recarregar()}.
     *
     * @param remoto o contrato da cópia de segurança no servidor
     */
    public AbaCopiaDeSeguranca(BackupRemoto remoto) {
        super(new BorderLayout(0, Tema.SP_5));
        this.remoto = remoto;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(Tema.SP_5, 0, 0, 0));
        areaAlerta.setOpaque(false);
        copias.colunaDireita(2);
        copias.largura(0, 360, true).largura(1, 160, false).largura(2, 120, false);
        fazerAgora.addActionListener(e -> fazerCopia());
        JPanel topo = Blocos.coluna(Tema.SP_4,
                new Alerta(Alerta.Tipo.INFORMACAO, "O servidor faz a cópia do banco todo dia, sozinho",
                        "Ficam as 7 mais recentes na pasta de cópias do servidor. Leve a mais recente para a mídia "
                                + "externa criptografada e teste a restauração uma vez por mês (README, seção 4).", null),
                Blocos.esquerdaDireita(null, fazerAgora), areaAlerta);
        add(topo, BorderLayout.NORTH);
        add(copias.emCartao(null, rodape), BorderLayout.CENTER);
    }

    /** Busca as cópias guardadas no servidor. */
    public void recarregar() {
        rodape.setText("Buscando as cópias no servidor…");
        new SwingWorker<List<CopiaDeSegurancaDTO>, Void>() {
            @Override
            protected List<CopiaDeSegurancaDTO> doInBackground() throws Exception {
                return remoto.listarCopias(Sessao.idDoUsuario());
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (ExecutionException e) {
                    copias.limpar();
                    rodape.setText(TelaPedidos.mensagemDeFalha(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void mostrar(List<CopiaDeSegurancaDTO> lista) {
        copias.limpar();
        for (CopiaDeSegurancaDTO c : lista) {
            copias.linha(new Tabela.Duas(Path.of(c.arquivo()).getFileName().toString(), c.arquivo()),
                    Formatos.dataHora(c.feitaEm()), Tabela.Texto.suave(tamanho(c.bytes())));
        }
        rodape.setText(lista.isEmpty() ? "Nenhuma cópia ainda: a primeira sai na hora marcada ou pelo botão acima"
                : lista.size() + (lista.size() == 1 ? " cópia guardada" : " cópias guardadas"));
        copias.repaint();
    }

    private void fazerCopia() {
        fazerAgora.setEnabled(false);
        trocarAlerta(new Alerta(Alerta.Tipo.INFORMACAO, "Fazendo a cópia do banco no servidor…", null, null));
        new SwingWorker<CopiaDeSegurancaDTO, Void>() {
            @Override
            protected CopiaDeSegurancaDTO doInBackground() throws Exception {
                return remoto.fazerCopiaAgora(Sessao.idDoUsuario());
            }

            @Override
            protected void done() {
                fazerAgora.setEnabled(true);
                try {
                    CopiaDeSegurancaDTO c = get();
                    trocarAlerta(new Alerta(Alerta.Tipo.INFORMACAO, "Cópia feita: " + c.arquivo(), tamanho(c.bytes())
                            + (c.apagadas().isEmpty() ? "" : " · apagadas as mais antigas: " + String.join(", ", c.apagadas())),
                            null));
                    recarregar();
                } catch (ExecutionException e) {
                    trocarAlerta(new Alerta(Alerta.Tipo.PERIGO, "A cópia de segurança não foi feita",
                            TelaPedidos.mensagemDeFalha(e.getCause()), null));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void trocarAlerta(Alerta alerta) {
        areaAlerta.removeAll();
        areaAlerta.add(alerta, BorderLayout.CENTER);
        areaAlerta.revalidate();
        areaAlerta.repaint();
    }

    /**
     * O tamanho do arquivo para ler: bytes, KB, MB ou GB.
     *
     * @param bytes o tamanho em bytes; negativo se não deu para saber
     * @return ex.: {@code "2,4 MB"}
     */
    static String tamanho(long bytes) {
        if (bytes < 0) {
            return "—";
        }
        if (bytes < 1024) {
            return bytes + " bytes";
        }
        String[] unidades = {"KB", "MB", "GB"};
        double valor = bytes;
        int i = -1;
        while (valor >= 1024 && i < unidades.length - 1) {
            valor /= 1024;
            i++;
        }
        return String.format(Locale.forLanguageTag("pt-BR"), "%.1f %s", valor, unidades[i]);
    }
}

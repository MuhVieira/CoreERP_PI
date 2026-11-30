package coreerp.backup.service;

import coreerp.backup.CopiaDeSegurancaDTO;
import coreerp.comum.RegraDeNegocioException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A cópia de segurança do banco (RNF05) com o {@code pg_dump}.
 *
 * <p>O comando vai sem senha: o {@code pg_dump} lê a senha do {@code ~/.pgpass} do usuário que roda
 * o servidor (o mesmo arquivo do {@code erpcore_user}). O arquivo sai no formato do próprio
 * PostgreSQL ({@code -Fc}), que o {@code pg_restore} volta, com a data e a hora no nome:
 * {@code sabor_magia-2026-11-30_2300.dump}. Ficam só as {@value #COPIAS_GUARDADAS} mais recentes.</p>
 * <p>Quem chama na hora certa (todo dia, de madrugada) é o agendador do servidor ou o cron.</p>
 */
public class BackupService {

    /** Quantas cópias ficam guardadas. */
    public static final int COPIAS_GUARDADAS = 7;

    private static final String EXTENSAO = ".dump";
    private static final DateTimeFormatter NO_NOME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm");

    private final String host;
    private final int porta;
    private final String banco;
    private final String usuario;
    private final PastaDeCopias pasta;
    private final ExecutorDeComando executor;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param host     onde está o PostgreSQL
     * @param porta    a porta do PostgreSQL
     * @param banco    o nome do banco
     * @param usuario  o usuário do banco (a senha vem do {@code ~/.pgpass})
     * @param pasta    onde gravar as cópias
     * @param executor quem roda o {@code pg_dump}
     * @param relogio  de onde vem a data do nome do arquivo
     */
    public BackupService(String host, int porta, String banco, String usuario, PastaDeCopias pasta,
                         ExecutorDeComando executor, Clock relogio) {
        this.host = host;
        this.porta = porta;
        this.banco = banco;
        this.usuario = usuario;
        this.pasta = pasta;
        this.executor = executor;
        this.relogio = relogio;
    }

    /**
     * Faz a cópia agora e apaga as que passarem de {@value #COPIAS_GUARDADAS}.
     *
     * @return o arquivo gerado e as cópias apagadas
     * @throws RegraDeNegocioException se o {@code pg_dump} falhar
     */
    public CopiaDeSegurancaDTO fazerCopia() {
        LocalDateTime agora = LocalDateTime.now(relogio);
        String nome = nomeDoArquivo(agora);
        ExecutorDeComando.Resultado fim = executor.rodar(comando(pasta.caminho(nome)));
        if (fim.codigo() != 0) {
            pasta.apagar(nome);
            throw new RegraDeNegocioException("A cópia de segurança falhou (pg_dump saiu com " + fim.codigo() + "): "
                    + fim.erro().strip());
        }
        return new CopiaDeSegurancaDTO(pasta.caminho(nome), agora, pasta.tamanho(nome), apagarAntigas());
    }

    /**
     * Monta o comando do {@code pg_dump}, sem senha.
     *
     * @param arquivo onde gravar
     * @return o programa e os argumentos
     */
    public List<String> comando(String arquivo) {
        return List.of("pg_dump", "--host=" + host, "--port=" + porta, "--username=" + usuario, "--no-password",
                "--format=custom", "--file=" + arquivo, banco);
    }

    /**
     * O nome do arquivo de uma cópia.
     *
     * @param quando a hora da cópia
     * @return ex.: {@code sabor_magia-2026-11-30_2300.dump}
     */
    public String nomeDoArquivo(LocalDateTime quando) {
        return banco + "-" + quando.format(NO_NOME) + EXTENSAO;
    }

    /**
     * As cópias guardadas na pasta, da mais recente para a mais antiga.
     *
     * @return o caminho, a hora pelo nome do arquivo e o tamanho de cada cópia
     */
    public List<CopiaDeSegurancaDTO> listarCopias() {
        String prefixo = banco + "-";
        List<CopiaDeSegurancaDTO> copias = new ArrayList<>();
        for (String nome : pasta.listar().stream().filter(n -> n.startsWith(prefixo) && n.endsWith(EXTENSAO))
                .sorted(Comparator.reverseOrder()).toList()) {
            try {
                LocalDateTime feitaEm = LocalDateTime.parse(
                        nome.substring(prefixo.length(), nome.length() - EXTENSAO.length()), NO_NOME);
                copias.add(new CopiaDeSegurancaDTO(pasta.caminho(nome), feitaEm, pasta.tamanho(nome), List.of()));
            } catch (DateTimeParseException e) {
                continue;
            }
        }
        return copias;
    }

    private List<String> apagarAntigas() {
        String prefixo = banco + "-";
        List<String> copias = new ArrayList<>(pasta.listar().stream()
                .filter(n -> n.startsWith(prefixo) && n.endsWith(EXTENSAO))
                .sorted()
                .toList());
        List<String> apagadas = new ArrayList<>();
        while (copias.size() > COPIAS_GUARDADAS) {
            String maisAntiga = copias.removeFirst();
            pasta.apagar(maisAntiga);
            apagadas.add(maisAntiga);
        }
        return apagadas;
    }
}

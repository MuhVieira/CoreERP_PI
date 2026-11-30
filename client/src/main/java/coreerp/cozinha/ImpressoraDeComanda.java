package coreerp.cozinha;

import coreerp.pedido.PedidoDTO;

import javax.print.DocFlavor;
import javax.print.DocPrintJob;
import javax.print.PrintException;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.SimpleDoc;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Function;

/**
 * Manda a comanda (RF10) para a impressora térmica da estação ou, se ela não estiver configurada,
 * grava a comanda num arquivo.
 *
 * <p>A impressora é escolhida pelo nome, na propriedade {@value #PROPRIEDADE_IMPRESSORA} (ex.:
 * {@code -Dcoreerp.impressora="ELGIN i9"}), e recebe os bytes ESC/POS crus. Sem impressora, a comanda
 * vai para a pasta da propriedade {@value #PROPRIEDADE_PASTA} (padrão {@code ~/CoreERP/comandas}) em
 * dois arquivos: o {@code .bin} com os bytes ESC/POS, que pode ser mandado à impressora depois, e o
 * {@code .txt} para ler.</p>
 */
public class ImpressoraDeComanda {

    /** A propriedade com o nome da impressora térmica, como o sistema operacional mostra. */
    public static final String PROPRIEDADE_IMPRESSORA = "coreerp.impressora";

    /** A propriedade com a pasta das comandas gravadas quando não há impressora. */
    public static final String PROPRIEDADE_PASTA = "coreerp.comandas";

    private static final DateTimeFormatter NO_NOME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final String nomeDaImpressora;
    private final Path pasta;
    private final Function<String, Optional<PrintService>> procurar;
    private final Clock relogio;

    /**
     * Cria a impressora com o que está configurado na estação.
     *
     * @return a impressora da estação
     */
    public static ImpressoraDeComanda daEstacao() {
        String pasta = System.getProperty(PROPRIEDADE_PASTA);
        return new ImpressoraDeComanda(System.getProperty(PROPRIEDADE_IMPRESSORA),
                pasta == null || pasta.isBlank() ? Path.of(System.getProperty("user.home"), "CoreERP", "comandas")
                        : Path.of(pasta),
                ImpressoraDeComanda::procurarNoSistema, Clock.systemDefaultZone());
    }

    /**
     * Cria a impressora.
     *
     * @param nomeDaImpressora o nome da impressora, ou {@code null} para só gravar em arquivo
     * @param pasta            onde gravar a comanda quando não há impressora
     * @param procurar         como achar a impressora pelo nome
     * @param relogio          de onde vem a hora impressa na comanda
     */
    public ImpressoraDeComanda(String nomeDaImpressora, Path pasta, Function<String, Optional<PrintService>> procurar,
                               Clock relogio) {
        this.nomeDaImpressora = nomeDaImpressora == null || nomeDaImpressora.isBlank() ? null : nomeDaImpressora.trim();
        this.pasta = pasta;
        this.procurar = procurar;
        this.relogio = relogio;
    }

    /**
     * Diz se há uma impressora configurada, para a Cozinha imprimir sozinha ao iniciar a produção.
     *
     * @return {@code true} se a propriedade da impressora tem um nome
     */
    public boolean temImpressora() {
        return nomeDaImpressora != null;
    }

    /**
     * Imprime a comanda do pedido ou, sem impressora, grava em arquivo.
     *
     * @param pedido o pedido
     * @return o que aconteceu, para mostrar ao operador
     * @throws IOException se a impressora configurada não existir, recusar a comanda, ou se o arquivo
     *                     não puder ser gravado
     */
    public String imprimir(PedidoDTO pedido) throws IOException {
        LocalDateTime agora = LocalDateTime.now(relogio);
        byte[] bytes = Comanda.escPos(pedido, agora);
        if (nomeDaImpressora != null) {
            PrintService impressora = procurar.apply(nomeDaImpressora).orElseThrow(() -> new IOException(
                    "A impressora \"" + nomeDaImpressora + "\" não foi encontrada nesta estação. Confira o nome "
                            + "em " + PROPRIEDADE_IMPRESSORA + "."));
            try {
                DocPrintJob trabalho = impressora.createPrintJob();
                trabalho.print(new SimpleDoc(bytes, DocFlavor.BYTE_ARRAY.AUTOSENSE, null), null);
            } catch (PrintException e) {
                throw new IOException("A impressora \"" + nomeDaImpressora + "\" recusou a comanda: " + e.getMessage(), e);
            }
            return "Comanda #" + pedido.id() + " enviada para a impressora " + nomeDaImpressora + ".";
        }
        Files.createDirectories(pasta);
        String nome = "comanda-" + pedido.id() + "-" + agora.format(NO_NOME);
        Path bin = pasta.resolve(nome + ".bin");
        Files.write(bin, bytes);
        Files.writeString(pasta.resolve(nome + ".txt"), Comanda.paraTexto(pedido, agora), StandardCharsets.UTF_8);
        return "Nenhuma impressora configurada nesta estação: a comanda #" + pedido.id() + " foi salva em "
                + bin.toAbsolutePath() + " (e a prévia no .txt ao lado).";
    }

    private static Optional<PrintService> procurarNoSistema(String nome) {
        for (PrintService impressora : PrintServiceLookup.lookupPrintServices(null, null)) {
            if (impressora.getName().equalsIgnoreCase(nome)) {
                return Optional.of(impressora);
            }
        }
        return Optional.empty();
    }
}

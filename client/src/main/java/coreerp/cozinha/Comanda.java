package coreerp.cozinha;

import coreerp.pedido.FormaEntrega;
import coreerp.pedido.ItemPedidoDTO;
import coreerp.pedido.PedidoDTO;
import coreerp.pedido.TipoPedido;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A comanda de produção de um pedido (RF10), para a impressora térmica da cozinha.
 *
 * <p>{@link #linhas(PedidoDTO, LocalDateTime)} monta o texto com a largura do papel de 80 mm
 * ({@value #COLUNAS} colunas); {@link #escPos(PedidoDTO, LocalDateTime)} transforma o texto nos bytes
 * do padrão ESC/POS, que as impressoras térmicas entendem: o número do pedido em letra dupla, as
 * restrições em negrito e o corte do papel no fim. Os acentos vão na página de código 850.</p>
 */
public final class Comanda {

    /** Colunas de texto do papel de 80 mm na fonte normal. */
    public static final int COLUNAS = 48;

    /** A página de código dos acentos, a mesma que o comando {@code ESC t 2} escolhe na impressora. */
    static final Charset PAGINA_DE_CODIGO = Charset.forName("IBM850");

    private static final byte ESC = 0x1B;
    private static final byte GS = 0x1D;
    private static final String MARCA_DE_DESTAQUE = "\u0001";
    private static final DateTimeFormatter DIA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Comanda() {
    }

    /**
     * Monta o texto da comanda, linha a linha, com no máximo {@value #COLUNAS} colunas.
     *
     * <p>As linhas que a impressora mostra em destaque (o número do pedido e as restrições) começam com
     * um caractere de controle que {@link #escPos} troca pelo negrito; {@link #paraTexto} tira ele.</p>
     *
     * @param pedido   o pedido
     * @param impresso quando a comanda é impressa
     * @return as linhas da comanda
     */
    public static List<String> linhas(PedidoDTO pedido, LocalDateTime impresso) {
        List<String> linhas = new ArrayList<>();
        linhas.add(MARCA_DE_DESTAQUE + "COMANDA #" + pedido.id());
        linhas.add(tipo(pedido));
        if (pedido.dataHoraEntrega() != null) {
            String quando = pedido.formaEntrega() == FormaEntrega.ENTREGA ? "Entregar: " : "Retirar: ";
            linhas.add(quando + pedido.dataHoraEntrega().format(DIA_E_HORA));
        }
        linhas.addAll(quebrar("Cliente: " + pedido.cliente()));
        linhas.add("-".repeat(COLUNAS));
        for (ItemPedidoDTO item : pedido.itens()) {
            linhas.addAll(quebrar(item.quantidade() + "x " + item.produto()));
            if (item.personalizacaoEmTexto() != null) {
                for (String parte : quebrar("  >> " + item.personalizacaoEmTexto().toUpperCase(Locale.ROOT))) {
                    linhas.add(MARCA_DE_DESTAQUE + parte);
                }
            }
            if (item.observacao() != null && !item.observacao().isBlank()) {
                for (String parte : quebrar("  >> " + item.observacao().trim().toUpperCase(Locale.ROOT))) {
                    linhas.add(MARCA_DE_DESTAQUE + parte);
                }
            }
        }
        linhas.add("-".repeat(COLUNAS));
        if (pedido.observacoes() != null && !pedido.observacoes().isBlank()) {
            for (String parte : quebrar("OBS: " + pedido.observacoes().trim())) {
                linhas.add(MARCA_DE_DESTAQUE + parte);
            }
        }
        linhas.add("Impressa em " + impresso.format(DIA_E_HORA));
        return linhas;
    }

    /**
     * O texto da comanda sem os comandos da impressora, para a prévia e para o arquivo {@code .txt}.
     *
     * @param pedido   o pedido
     * @param impresso quando a comanda é impressa
     * @return o texto, uma linha por linha da comanda
     */
    public static String paraTexto(PedidoDTO pedido, LocalDateTime impresso) {
        StringBuilder texto = new StringBuilder();
        for (String linha : linhas(pedido, impresso)) {
            texto.append(linha.replace(MARCA_DE_DESTAQUE, "")).append('\n');
        }
        return texto.toString();
    }

    /**
     * Os bytes ESC/POS da comanda: inicia a impressora, escolhe a página de código 850, imprime o
     * título em letra dupla e as restrições em negrito, avança o papel e corta.
     *
     * @param pedido   o pedido
     * @param impresso quando a comanda é impressa
     * @return os bytes para mandar à impressora térmica
     */
    public static byte[] escPos(PedidoDTO pedido, LocalDateTime impresso) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        saida.writeBytes(new byte[]{ESC, '@', ESC, 't', 2});
        boolean titulo = true;
        for (String linha : linhas(pedido, impresso)) {
            boolean destaque = linha.startsWith(MARCA_DE_DESTAQUE);
            String texto = linha.replace(MARCA_DE_DESTAQUE, "");
            if (titulo) {
                saida.writeBytes(new byte[]{ESC, 'a', 1, GS, '!', 0x11});
            } else if (destaque) {
                saida.writeBytes(new byte[]{ESC, 'E', 1});
            }
            saida.writeBytes(texto.getBytes(PAGINA_DE_CODIGO));
            saida.write('\n');
            if (titulo) {
                saida.writeBytes(new byte[]{GS, '!', 0, ESC, 'a', 0});
                titulo = false;
            } else if (destaque) {
                saida.writeBytes(new byte[]{ESC, 'E', 0});
            }
        }
        saida.writeBytes(new byte[]{ESC, 'd', 4, GS, 'V', 66, 0});
        return saida.toByteArray();
    }

    private static String tipo(PedidoDTO pedido) {
        String tipo = pedido.tipo() == TipoPedido.ENCOMENDA ? "Encomenda" : "Balcão";
        String forma = pedido.formaEntrega() == FormaEntrega.ENTREGA ? "entrega" : "retirada";
        return tipo + " · " + forma;
    }

    /**
     * Quebra um texto em linhas de até {@value #COLUNAS} colunas, nos espaços quando dá.
     *
     * @param texto o texto
     * @return as linhas
     */
    static List<String> quebrar(String texto) {
        List<String> linhas = new ArrayList<>();
        String resto = texto.stripTrailing();
        while (resto.length() > COLUNAS) {
            int corte = resto.lastIndexOf(' ', COLUNAS);
            if (corte <= 0) {
                corte = COLUNAS;
            }
            linhas.add(resto.substring(0, corte).stripTrailing());
            resto = "     " + resto.substring(corte).strip();
        }
        linhas.add(resto);
        return linhas;
    }
}

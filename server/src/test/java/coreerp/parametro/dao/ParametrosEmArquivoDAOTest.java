package coreerp.parametro.dao;

import coreerp.comum.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ParametrosEmArquivoDAOTest {

    @TempDir
    Path pasta;

    @Test
    void semArquivoNaoTemPercentualGravado() {
        assertNull(new ParametrosEmArquivoDAO(pasta.resolve("parametros.properties")).buscarPercentualSinal());
    }

    @Test
    void oPercentualGravadoContinuaDepoisDeReiniciar() {
        Path arquivo = pasta.resolve("coreerp").resolve("parametros.properties");
        new ParametrosEmArquivoDAO(arquivo).salvarPercentualSinal(new BigDecimal("30"));

        ParametrosEmArquivoDAO depoisDeReiniciar = new ParametrosEmArquivoDAO(arquivo);

        assertEquals(new BigDecimal("30"), depoisDeReiniciar.buscarPercentualSinal());
    }

    @Test
    void gravarMantemAsOutrasLinhasDoArquivo() throws IOException {
        Path arquivo = pasta.resolve("parametros.properties");
        Files.writeString(arquivo, "pedido.percentualSinal=50\nestoque.gatilho=EM_PRODUCAO\n", StandardCharsets.UTF_8);

        new ParametrosEmArquivoDAO(arquivo).salvarPercentualSinal(new BigDecimal("25.5"));

        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
        assertTrue(conteudo.contains("pedido.percentualSinal=25.5"));
        assertTrue(conteudo.contains("estoque.gatilho=EM_PRODUCAO"));
    }

    @Test
    void valorQueNaoEhNumeroNoArquivoDaErroClaro() throws IOException {
        Path arquivo = pasta.resolve("parametros.properties");
        Files.writeString(arquivo, "pedido.percentualSinal=metade\n", StandardCharsets.UTF_8);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> new ParametrosEmArquivoDAO(arquivo).buscarPercentualSinal());

        assertTrue(erro.getMessage().contains("metade"));
    }

    @Test
    void osTextosDaLojaComAcentoContinuamDepoisDeReiniciarJuntoComOsNumeros() {
        Path arquivo = pasta.resolve("parametros.properties");
        ParametrosEmArquivoDAO dao = new ParametrosEmArquivoDAO(arquivo);
        dao.salvarPercentualSinal(new BigDecimal("40"));
        dao.salvarTextos(Map.of("loja.nome", "Sabor & Magia Confeitaria", "loja.endereco", "Rua São João, 120"));

        ParametrosEmArquivoDAO depoisDeReiniciar = new ParametrosEmArquivoDAO(arquivo);

        assertEquals("Sabor & Magia Confeitaria", depoisDeReiniciar.buscarTexto("loja.nome"));
        assertEquals("Rua São João, 120", depoisDeReiniciar.buscarTexto("loja.endereco"));
        assertNull(depoisDeReiniciar.buscarTexto("loja.cnpj"));
        assertEquals(new BigDecimal("40"), depoisDeReiniciar.buscarPercentualSinal());
    }
}

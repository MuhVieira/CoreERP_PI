package coreerp.servidor;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracaoBancoTest {

    @Test
    void semNadaConfiguradoUsaOBancoDaMaquinaEOArquivoDeSenhas() {
        ConfiguracaoBanco configuracao = ConfiguracaoBanco.ler(_ -> null, _ -> null);

        assertEquals("jdbc:postgresql://localhost:5432/sabor_magia", configuracao.url());
        assertEquals("erpcore_user", configuracao.usuario());
        assertNull(configuracao.senha());
    }

    @Test
    void opcaoDaLinhaDeComandoValeMaisQueAVariavelDeAmbiente() {
        Map<String, String> propriedades = Map.of("coreerp.banco.url", "jdbc:postgresql://10.0.0.5:5432/loja");
        Map<String, String> ambiente = Map.of(
                "COREERP_BANCO_URL", "jdbc:postgresql://outro:5432/outro",
                "COREERP_BANCO_USUARIO", "caixa");

        ConfiguracaoBanco configuracao = ConfiguracaoBanco.ler(propriedades::get, ambiente::get);

        assertEquals("jdbc:postgresql://10.0.0.5:5432/loja", configuracao.url());
        assertEquals("caixa", configuracao.usuario());
    }

    @Test
    void valorEmBrancoContaComoNaoInformado() {
        Map<String, String> propriedades = Map.of("coreerp.banco.usuario", "  ", "coreerp.banco.senha", "");

        ConfiguracaoBanco configuracao = ConfiguracaoBanco.ler(propriedades::get, _ -> null);

        assertEquals("erpcore_user", configuracao.usuario());
        assertNull(configuracao.senha());
    }

    @Test
    void propriedadesJpaSoLevamASenhaQuandoElaFoiConfigurada() {
        Map<String, Object> semSenha = new ConfiguracaoBanco("jdbc:x", "u", null).propriedadesJpa();
        Map<String, Object> comSenha = new ConfiguracaoBanco("jdbc:x", "u", "segredo").propriedadesJpa();

        assertEquals("jdbc:x", semSenha.get("jakarta.persistence.jdbc.url"));
        assertEquals("u", semSenha.get("jakarta.persistence.jdbc.user"));
        assertFalse(semSenha.containsKey("jakarta.persistence.jdbc.password"));
        assertEquals("segredo", comSenha.get("jakarta.persistence.jdbc.password"));
    }

    @Test
    void textoDaConfiguracaoNaoMostraASenha() {
        String texto = new ConfiguracaoBanco("jdbc:x", "u", "segredo").toString();

        assertFalse(texto.contains("segredo"));
        assertTrue(texto.contains("jdbc:x"));
        assertTrue(texto.contains("u"));
    }

    @Test
    void hostPortaEBancoSaemDaUrlParaOPgDump() {
        ConfiguracaoBanco remoto = new ConfiguracaoBanco("jdbc:postgresql://10.0.0.5:5433/loja?ssl=false", "u", null);
        ConfiguracaoBanco semPorta = new ConfiguracaoBanco("jdbc:postgresql://servidor/sabor_magia", "u", null);

        assertEquals(List.of("10.0.0.5", "5433", "loja"),
                List.of(remoto.host(), String.valueOf(remoto.porta()), remoto.nomeDoBanco()));
        assertEquals(5432, semPorta.porta());
        assertEquals("sabor_magia", semPorta.nomeDoBanco());
    }
}

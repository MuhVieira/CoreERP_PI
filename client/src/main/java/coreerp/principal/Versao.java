package coreerp.principal;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * A versão do sistema, para mostrar na tela de login (ex.: "CoreERP 6.0.0").
 *
 * <p>Vem do arquivo {@code resources/versao.properties}, que o Maven preenche com a versão
 * do {@code pom.xml} na hora de compilar. Assim, quando o integrador lança uma versão nova,
 * a tela acompanha sozinha, sem ninguém editar código.</p>
 */
public final class Versao {

    private Versao() {
    }

    /**
     * A versão do sistema.
     *
     * @return a versão (ex.: "6.0.0"), ou {@code null} se o projeto foi compilado
     *         sem o Maven e o arquivo não foi preenchido
     */
    public static String atual() {
        try (InputStream arquivo = Versao.class.getResourceAsStream("/versao.properties")) {
            if (arquivo == null) {
                return null;
            }
            Properties p = new Properties();
            p.load(arquivo);
            String versao = p.getProperty("versao");
            return versao == null || versao.isBlank() || versao.contains("${") ? null : versao.trim();
        } catch (IOException e) {
            return null;
        }
    }
}

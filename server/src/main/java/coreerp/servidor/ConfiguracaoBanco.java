package coreerp.servidor;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Endereço e credenciais do PostgreSQL usados pelo servidor.
 *
 * <p>Nada disso fica no código nem no {@code persistence.xml}. Cada valor é lido, nesta ordem:</p>
 * <ol>
 *   <li>da opção de linha de comando ({@code -Dcoreerp.banco.url}, {@code -Dcoreerp.banco.usuario},
 *       {@code -Dcoreerp.banco.senha});</li>
 *   <li>da variável de ambiente ({@code COREERP_BANCO_URL}, {@code COREERP_BANCO_USUARIO},
 *       {@code COREERP_BANCO_SENHA});</li>
 *   <li>do valor padrão: {@value #URL_PADRAO} com o usuário {@value #USUARIO_PADRAO}.</li>
 * </ol>
 *
 * <p>A senha não tem padrão. Sem senha, o driver do PostgreSQL procura no arquivo de senhas do
 * usuário do sistema ({@code ~/.pgpass} no Linux, {@code %APPDATA%\postgresql\pgpass.conf} no
 * Windows). A senha nunca aparece no {@link #toString()}.</p>
 *
 * @param url a URL JDBC do banco
 * @param usuario o usuário do banco
 * @param senha a senha, ou {@code null} para usar o arquivo de senhas
 */
public record ConfiguracaoBanco(String url, String usuario, String senha) {

    /** Banco usado quando nada é configurado: o PostgreSQL da própria máquina do servidor. */
    public static final String URL_PADRAO = "jdbc:postgresql://localhost:5432/sabor_magia";

    /** Porta do PostgreSQL quando a URL não informa. */
    public static final int PORTA_PADRAO = 5432;

    /** Usuário usado quando nada é configurado. */
    public static final String USUARIO_PADRAO = "erpcore_user";

    /** Opção de linha de comando com a URL JDBC. */
    public static final String PROPRIEDADE_URL = "coreerp.banco.url";

    /** Opção de linha de comando com o usuário. */
    public static final String PROPRIEDADE_USUARIO = "coreerp.banco.usuario";

    /** Opção de linha de comando com a senha. */
    public static final String PROPRIEDADE_SENHA = "coreerp.banco.senha";

    /** Variável de ambiente com a URL JDBC. */
    public static final String AMBIENTE_URL = "COREERP_BANCO_URL";

    /** Variável de ambiente com o usuário. */
    public static final String AMBIENTE_USUARIO = "COREERP_BANCO_USUARIO";

    /** Variável de ambiente com a senha. */
    public static final String AMBIENTE_SENHA = "COREERP_BANCO_SENHA";

    /**
     * Lê a configuração das opções {@code -D} desta execução e das variáveis de ambiente.
     *
     * @return a configuração do banco
     */
    public static ConfiguracaoBanco lerDoAmbiente() {
        return ler(System::getProperty, System::getenv);
    }

    /**
     * Lê a configuração de fontes informadas por quem chama. Valores vazios contam como não informados.
     *
     * @param propriedades devolve o valor de uma opção {@code -D}, ou {@code null}
     * @param ambiente devolve o valor de uma variável de ambiente, ou {@code null}
     * @return a configuração do banco
     */
    static ConfiguracaoBanco ler(UnaryOperator<String> propriedades, UnaryOperator<String> ambiente) {
        return new ConfiguracaoBanco(
                primeiroPreenchido(propriedades.apply(PROPRIEDADE_URL), ambiente.apply(AMBIENTE_URL), URL_PADRAO),
                primeiroPreenchido(propriedades.apply(PROPRIEDADE_USUARIO), ambiente.apply(AMBIENTE_USUARIO), USUARIO_PADRAO),
                primeiroPreenchido(propriedades.apply(PROPRIEDADE_SENHA), ambiente.apply(AMBIENTE_SENHA), null));
    }

    /**
     * Monta as propriedades que completam a unidade de persistência do {@code persistence.xml}.
     *
     * @return URL, usuário e, se houver, senha, com os nomes do Jakarta Persistence
     */
    public Map<String, Object> propriedadesJpa() {
        Map<String, Object> propriedades = new HashMap<>();
        propriedades.put("jakarta.persistence.jdbc.url", url);
        propriedades.put("jakarta.persistence.jdbc.user", usuario);
        if (senha != null) {
            propriedades.put("jakarta.persistence.jdbc.password", senha);
        }
        return propriedades;
    }

    /**
     * O host do PostgreSQL, tirado da URL JDBC (para o {@code pg_dump}).
     *
     * @return ex.: {@code "localhost"}
     */
    public String host() {
        return endereco().getHost();
    }

    /**
     * A porta do PostgreSQL, tirada da URL JDBC; 5432 se a URL não disser.
     *
     * @return ex.: {@code 5432}
     */
    public int porta() {
        int porta = endereco().getPort();
        return porta < 0 ? PORTA_PADRAO : porta;
    }

    /**
     * O nome do banco, tirado da URL JDBC.
     *
     * @return ex.: {@code "sabor_magia"}
     */
    public String nomeDoBanco() {
        return endereco().getPath().substring(1);
    }

    private URI endereco() {
        return URI.create(url.substring("jdbc:".length()));
    }

    /**
     * Descreve a configuração sem mostrar a senha.
     *
     * @return a URL, o usuário e se a senha veio da configuração ou do arquivo de senhas
     */
    @Override
    public String toString() {
        return url + " (usuário " + usuario + ", senha " + (senha == null ? "do arquivo de senhas" : "configurada") + ")";
    }

    private static String primeiroPreenchido(String primeiro, String segundo, String padrao) {
        if (primeiro != null && !primeiro.isBlank()) {
            return primeiro;
        }
        if (segundo != null && !segundo.isBlank()) {
            return segundo;
        }
        return padrao;
    }
}

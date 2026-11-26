package coreerp.usuario.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Gera e confere o hash das senhas, para o banco nunca guardar a senha em texto (RNF09).
 *
 * <p>As senhas novas usam o PBKDF2 com SHA-256, que já vem no JDK: ele mistura a senha com um
 * "sal" aleatório e repete o cálculo muitas vezes. O sal faz duas pessoas com a mesma senha
 * terem hashes diferentes, e as repetições deixam lento quem tentar adivinhar a senha testando
 * milhões de combinações. O texto gravado em {@code funcionario.senha_hash} fica assim:</p>
 *
 * <pre>{@code pbkdf2_sha256$600000$<sal em Base64>$<hash em Base64>}</pre>
 *
 * <p>O número de repetições vai junto no texto, então dá para aumentar no futuro sem invalidar as
 * senhas antigas.</p>
 *
 * <p>O {@code 03_dados.sql} entregue em Banco de Dados I guarda os hashes como SHA-256 simples
 * (64 caracteres hexadecimais, sem sal). Para continuar valendo com o banco como está, o
 * {@link #confere} também aceita esse formato. Senha nova ou redefinida sempre sai no PBKDF2.</p>
 */
public class HashDeSenha {

    /** Repetições do PBKDF2 nas senhas novas. É o valor que a OWASP recomenda para o SHA-256. */
    public static final int ITERACOES_PADRAO = 600_000;

    private static final String PREFIXO = "pbkdf2_sha256";
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int TAMANHO_SAL = 16;
    private static final int TAMANHO_HASH_BITS = 256;
    private static final int TAMANHO_SHA256_HEX = 64;

    private final int iteracoes;
    private final SecureRandom aleatorio = new SecureRandom();

    /**
     * Cria com as repetições recomendadas ({@value #ITERACOES_PADRAO}).
     */
    public HashDeSenha() {
        this(ITERACOES_PADRAO);
    }

    /**
     * Cria com outro número de repetições. Os testes usam um número pequeno para rodar rápido.
     *
     * @param iteracoes quantas vezes o PBKDF2 repete o cálculo
     * @throws IllegalArgumentException se for menor que 1
     */
    public HashDeSenha(int iteracoes) {
        if (iteracoes < 1) {
            throw new IllegalArgumentException("O número de repetições precisa ser pelo menos 1.");
        }
        this.iteracoes = iteracoes;
    }

    /**
     * Gera o hash de uma senha, com um sal novo a cada chamada.
     *
     * @param senha a senha digitada; o array não é alterado
     * @return o texto para gravar em {@code senha_hash}
     */
    public String gerar(char[] senha) {
        byte[] sal = new byte[TAMANHO_SAL];
        aleatorio.nextBytes(sal);
        byte[] hash = pbkdf2(senha, sal, iteracoes);
        Base64.Encoder base64 = Base64.getEncoder();
        return PREFIXO + "$" + iteracoes + "$" + base64.encodeToString(sal) + "$" + base64.encodeToString(hash);
    }

    /**
     * Confere se a senha digitada bate com o hash guardado no banco.
     *
     * @param senha     a senha digitada; o array não é alterado
     * @param guardado  o valor de {@code senha_hash}
     * @return {@code true} se a senha estiver certa; {@code false} se estiver errada ou se o
     *         hash guardado estiver num formato que não conhecemos
     */
    public boolean confere(char[] senha, String guardado) {
        if (senha == null || senha.length == 0 || guardado == null) {
            return false;
        }
        if (guardado.startsWith(PREFIXO + "$")) {
            return conferePbkdf2(senha, guardado);
        }
        if (guardado.length() == TAMANHO_SHA256_HEX && guardado.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
            return confereSha256(senha, guardado);
        }
        return false;
    }

    private boolean conferePbkdf2(char[] senha, String guardado) {
        String[] partes = guardado.split("\\$");
        if (partes.length != 4) {
            return false;
        }
        try {
            int repeticoes = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            return repeticoes > 0 && MessageDigest.isEqual(esperado, pbkdf2(senha, sal, repeticoes));
        } catch (IllegalArgumentException formatoInvalido) {
            return false;
        }
    }

    private static boolean confereSha256(char[] senha, String guardadoHex) {
        ByteBuffer bytes = StandardCharsets.UTF_8.encode(CharBuffer.wrap(senha));
        byte[] texto = new byte[bytes.remaining()];
        bytes.get(texto);
        try {
            byte[] calculado = MessageDigest.getInstance("SHA-256").digest(texto);
            return MessageDigest.isEqual(HexFormat.of().parseHex(guardadoHex.toLowerCase()), calculado);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("O SHA-256 deveria existir em todo JDK.", e);
        } finally {
            Arrays.fill(texto, (byte) 0);
            if (bytes.hasArray()) {
                Arrays.fill(bytes.array(), (byte) 0);
            }
        }
    }

    private static byte[] pbkdf2(char[] senha, byte[] sal, int repeticoes) {
        PBEKeySpec especificacao = new PBEKeySpec(senha, sal, repeticoes, TAMANHO_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacao).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("O PBKDF2 deveria existir em todo JDK.", e);
        } finally {
            especificacao.clearPassword();
        }
    }
}

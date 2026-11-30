package coreerp.comum;

/**
 * Regras do CPF, as mesmas na estação (antes de enviar) e no servidor (antes de gravar).
 *
 * <ul>
 *   <li><b>CPF</b>: 11 dígitos, sem todos iguais, com os 2 dígitos verificadores certos.</li>
 * </ul>
 */
public final class Documentos {

    /** Dígitos do CPF. */
    public static final int DIGITOS_DO_CPF = 11;

    private Documentos() {
    }

    /**
     * Tira tudo o que não é algarismo.
     *
     * @param texto o texto digitado (pode ser {@code null})
     * @return só os algarismos, ex.: {@code "12345678909"}
     */
    public static String digitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    /**
     * Confere o CPF pelos dígitos verificadores.
     *
     * @param cpf o CPF, com ou sem pontos e traço
     * @return {@code true} se tem 11 dígitos, não são todos iguais e os verificadores batem
     */
    public static boolean cpfValido(String cpf) {
        String d = digitos(cpf);
        if (d.length() != DIGITOS_DO_CPF || d.chars().distinct().count() == 1) {
            return false;
        }
        return verificador(d, 9) == d.charAt(9) - '0' && verificador(d, 10) == d.charAt(10) - '0';
    }

    private static int verificador(String d, int quantos) {
        int soma = 0;
        for (int i = 0; i < quantos; i++) {
            soma += (d.charAt(i) - '0') * (quantos + 1 - i);
        }
        return soma * 10 % 11 % 10;
    }
}

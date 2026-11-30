package coreerp.comum;

/**
 * Regras do CPF, do CNPJ e do telefone brasileiro, as mesmas na estação (enquanto a pessoa digita
 * e antes de enviar) e no servidor (antes de gravar).
 *
 * <ul>
 *   <li><b>CPF</b>: 11 dígitos, sem todos iguais, com os 2 dígitos verificadores certos.</li>
 *   <li><b>CNPJ</b>: 14 dígitos, sem todos iguais, com os 2 dígitos verificadores certos.</li>
 *   <li><b>Telefone</b>: DDD de 2 dígitos sem zero (11 a 99). Depois dele, o celular começa com 9
 *       e tem 11 dígitos ao todo, ex.: {@code (19) 98111-0003}; o fixo começa com 2, 3, 4 ou 5 e
 *       tem 10, ex.: {@code (19) 3887-0001}.</li>
 * </ul>
 */
public final class Documentos {

    /** Dígitos do CPF. */
    public static final int DIGITOS_DO_CPF = 11;
    /** Dígitos do CNPJ. */
    public static final int DIGITOS_DO_CNPJ = 14;
    /** Dígitos do celular com o DDD. */
    public static final int DIGITOS_DO_CELULAR = 11;
    /** Dígitos do telefone fixo com o DDD. */
    public static final int DIGITOS_DO_FIXO = 10;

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

    /**
     * Confere o CNPJ pelos dígitos verificadores.
     *
     * @param cnpj o CNPJ, com ou sem pontos, barra e traço
     * @return {@code true} se tem 14 dígitos, não são todos iguais e os verificadores batem
     */
    public static boolean cnpjValido(String cnpj) {
        String d = digitos(cnpj);
        if (d.length() != DIGITOS_DO_CNPJ || d.chars().distinct().count() == 1) {
            return false;
        }
        return verificadorDoCnpj(d, 12) == d.charAt(12) - '0' && verificadorDoCnpj(d, 13) == d.charAt(13) - '0';
    }

    private static int verificadorDoCnpj(String d, int quantos) {
        int soma = 0;
        int peso = quantos - 7;
        for (int i = 0; i < quantos; i++) {
            soma += (d.charAt(i) - '0') * peso;
            peso = peso == 2 ? 9 : peso - 1;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    /**
     * Confere o documento de um cliente, que pode ser pessoa física (CPF) ou empresa (CNPJ), e diz
     * o que está errado.
     *
     * @param documento o CPF ou o CNPJ como foi digitado
     * @return a mensagem para mostrar, ou {@code null} se o documento está certo
     */
    public static String problemaNoCpfOuCnpj(String documento) {
        String texto = documento == null ? "" : documento.trim();
        String d = digitos(texto);
        if (d.length() == DIGITOS_DO_CPF) {
            return cpfValido(d) ? null : "O CPF " + texto + " não é válido: confira os dígitos.";
        }
        if (d.length() == DIGITOS_DO_CNPJ) {
            return cnpjValido(d) ? null : "O CNPJ " + texto + " não é válido: confira os dígitos.";
        }
        return "Informe um CPF (11 dígitos) ou um CNPJ (14 dígitos).";
    }

    /**
     * Diz se os dígitos já digitados ainda podem virar um telefone válido. Serve para a estação
     * recusar na hora o dígito que não cabe: DDD com zero, número que não começa com 9 nem com
     * 2 a 5, o 12º dígito do celular ou o 11º do fixo.
     *
     * @param digitos os algarismos digitados até agora
     * @return {@code true} se dá para continuar digitando (ou se já está completo)
     */
    public static boolean comecoDeTelefone(String digitos) {
        if (digitos.length() >= 1 && digitos.charAt(0) == '0') {
            return false;
        }
        if (digitos.length() >= 2 && digitos.charAt(1) == '0') {
            return false;
        }
        if (digitos.length() < 3) {
            return true;
        }
        int maximo = maximoDoTelefone(digitos);
        return maximo > 0 && digitos.length() <= maximo;
    }

    /**
     * Quantos dígitos o telefone precisa ter, pelo primeiro dígito depois do DDD.
     *
     * @param digitos os algarismos, com o DDD
     * @return 11 (celular), 10 (fixo), ou 0 se ainda não dá para saber ou se o número não existe
     */
    public static int maximoDoTelefone(String digitos) {
        if (digitos.length() < 3) {
            return 0;
        }
        char depoisDoDdd = digitos.charAt(2);
        if (depoisDoDdd == '9') {
            return DIGITOS_DO_CELULAR;
        }
        return depoisDoDdd >= '2' && depoisDoDdd <= '5' ? DIGITOS_DO_FIXO : 0;
    }

    /**
     * Confere o telefone completo e diz o que está errado.
     *
     * @param telefone o telefone como foi digitado, ex.: {@code "(19) 98111-0003"}
     * @return a mensagem para mostrar, ou {@code null} se o telefone está certo
     */
    public static String problemaNoTelefone(String telefone) {
        String texto = telefone == null ? "" : telefone.trim();
        String d = digitos(texto);
        if (d.isEmpty()) {
            return "Digite o telefone com o DDD, por exemplo (19) 98111-0003.";
        }
        if (pareceSemDdd(d)) {
            return "O telefone " + texto + " está sem o DDD: digite os 2 dígitos da cidade antes, por exemplo "
                    + "(19) 98111-0003.";
        }
        if (d.charAt(0) == '0' || (d.length() >= 2 && d.charAt(1) == '0')) {
            return "O telefone " + texto + " tem o DDD errado: o DDD tem 2 dígitos, de 11 a 99, sem zero.";
        }
        if (d.length() < 3) {
            return "O telefone " + texto + " está incompleto: com o DDD, o celular tem 11 dígitos e o fixo 10.";
        }
        int esperado = maximoDoTelefone(d);
        if (esperado == 0) {
            return "O telefone " + texto + " não existe: depois do DDD, o celular começa com 9 e o fixo "
                    + "com 2, 3, 4 ou 5.";
        }
        if (d.length() != esperado) {
            return esperado == DIGITOS_DO_CELULAR
                    ? "O celular " + texto + " precisa ter 11 dígitos com o DDD, por exemplo (19) 98111-0003."
                    : "O telefone fixo " + texto + " precisa ter 10 dígitos com o DDD, por exemplo (19) 3887-0001.";
        }
        return null;
    }

    /**
     * Mostra o telefone com o DDD entre parênteses e o traço, ex.: {@code "19981110003"} vira
     * {@code "(19) 98111-0003"} e {@code "1938870001"} vira {@code "(19) 3887-0001"}.
     *
     * @param telefone o telefone, com ou sem pontuação
     * @return o telefone formatado, ou o texto como veio se não tiver 10 nem 11 dígitos
     */
    public static String telefoneFormatado(String telefone) {
        String d = digitos(telefone);
        if (d.length() != DIGITOS_DO_CELULAR && d.length() != DIGITOS_DO_FIXO) {
            return telefone == null ? "" : telefone.trim();
        }
        int traco = d.length() - 4;
        return "(" + d.substring(0, 2) + ") " + d.substring(2, traco) + "-" + d.substring(traco);
    }

    private static boolean pareceSemDdd(String d) {
        char primeiro = d.charAt(0);
        return (d.length() == DIGITOS_DO_CELULAR - 2 && primeiro == '9')
                || (d.length() == DIGITOS_DO_FIXO - 2 && primeiro >= '2' && primeiro <= '5');
    }
}

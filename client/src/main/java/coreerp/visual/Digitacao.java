package coreerp.visual;

import coreerp.comum.Documentos;

import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import java.util.Locale;
import java.util.function.UnaryOperator;

/**
 * Regras de digitação dos campos: o campo já não aceita o que o servidor ia recusar.
 *
 * <p>O CPF só recebe 11 algarismos e ganha os pontos e o traço sozinho; a data vira
 * {@code dd/mm/aaaa}; o telefone vira {@code (19) 98111-0003}; o valor aceita só algarismos e uma
 * vírgula com 2 casas; os textos param no tamanho da coluna do banco. Quando a tecla é recusada,
 * o campo avisa com o som de erro do sistema e o texto não muda.</p>
 *
 * <pre>{@code
 * JTextField cpf = Digitacao.cpf(Campos.estilizar(new JTextField(), "000.000.000-00"));
 * }</pre>
 *
 * <p>O servidor continua validando tudo: estas regras só evitam que a pessoa descubra o erro
 * depois de clicar em salvar.</p>
 */
public final class Digitacao {

    /** Até quantos algarismos o valor em reais aceita antes da vírgula ({@code NUMERIC(12,2)}). */
    public static final int DIGITOS_DO_VALOR = 10;
    /** Tamanho mínimo da senha, o mesmo do servidor. */
    public static final int MINIMO_DA_SENHA = 8;
    /** Tamanho máximo da senha digitada. */
    public static final int TAMANHO_DA_SENHA = 64;

    private Digitacao() {
    }

    /**
     * Limita o campo a um número de caracteres.
     *
     * @param campo  o campo
     * @param maximo quantos caracteres cabem, ex.: 120 para o nome
     * @param <T>    o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T limitar(T campo, int maximo) {
        return aplicar(campo, false, s -> s.length() <= maximo ? s : null);
    }

    /**
     * Aceita só algarismos, até um limite (ex.: dependentes, quantidade).
     *
     * @param campo  o campo
     * @param maximo quantos algarismos cabem
     * @param <T>    o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T numero(T campo, int maximo) {
        return aplicar(campo, false, s -> s.length() <= maximo && s.chars().allMatch(Character::isDigit) ? s : null);
    }

    /**
     * CPF: 11 algarismos, mostrados como {@code 000.000.000-00}.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T cpf(T campo) {
        return aplicar(campo, true, s -> mascara(s, "###.###.###-##"));
    }

    /**
     * CNPJ: 14 algarismos, mostrados como {@code 00.000.000/0000-00}.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T cnpj(T campo) {
        return aplicar(campo, true, s -> mascara(s, "##.###.###/####-##"));
    }

    /**
     * CPF ou CNPJ no mesmo campo, para o cliente que pode ser pessoa física ou empresa: até 11
     * algarismos mostrados como CPF ({@code 000.000.000-00}); do 12º ao 14º, como CNPJ
     * ({@code 00.000.000/0000-00}).
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T cpfOuCnpj(T campo) {
        return aplicar(campo, true, Digitacao::cpfOuCnpjFormatado);
    }

    /**
     * CEP: 8 algarismos, mostrados como {@code 00000-000}.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T cep(T campo) {
        return aplicar(campo, true, s -> mascara(s, "#####-###"));
    }

    /**
     * UF: 2 letras, que viram maiúsculas.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T uf(T campo) {
        return aplicar(campo, false, s -> {
            String maiusculo = s.toUpperCase(Locale.ROOT);
            return maiusculo.length() <= 2 && maiusculo.matches("[A-Z]*") ? maiusculo : null;
        });
    }

    /**
     * Data: 8 algarismos, mostrados como {@code dd/mm/aaaa}.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T data(T campo) {
        return aplicar(campo, true, s -> mascara(s, "##/##/####"));
    }

    /**
     * Hora: 4 algarismos, mostrados como {@code hh:mm}. A hora válida (até 23:59) é conferida ao usar o valor.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T hora(T campo) {
        return aplicar(campo, true, s -> mascara(s, "##:##"));
    }

    /**
     * Telefone com DDD, mostrado como {@code (19) 3887-0001} (fixo) ou {@code (19) 98111-0003}
     * (celular). Recusa na hora o dígito que não cabe (regras do {@link Documentos}): zero no DDD,
     * número que não começa com 9 (celular) nem com 2 a 5 (fixo), o 12º dígito do celular e o 11º
     * do fixo. O mínimo (telefone incompleto) é conferido ao salvar, com
     * {@link Documentos#problemaNoTelefone}.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T telefone(T campo) {
        return aplicar(campo, true, Digitacao::telefoneFormatado);
    }

    /**
     * Vários telefones separados por vírgula: só algarismos, espaço, parênteses e traço, e cada
     * telefone com as mesmas regras do {@link #telefone} (no máximo 11 dígitos no celular e 10 no
     * fixo).
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T telefones(T campo) {
        return aplicar(campo, false, s -> {
            if (s.length() > 120 || !s.matches("[0-9 ()\\-,;]*")) {
                return null;
            }
            for (String parte : s.split("[,;]", -1)) {
                if (!Documentos.comecoDeTelefone(digitos(parte))) {
                    return null;
                }
            }
            return s;
        });
    }

    /**
     * Valor em reais: algarismos e uma vírgula com até 2 casas. O ponto digitado vira vírgula,
     * e até {@value #DIGITOS_DO_VALOR} algarismos antes dela. Pontos de milhar já preenchidos
     * (ex.: {@code 1.234,50}) continuam valendo.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T valor(T campo) {
        return aplicar(campo, false, Digitacao::valorDigitado);
    }

    /**
     * Login: minúsculas sem acento, números, ponto, hífen e sublinhado, até 50 caracteres (a mesma
     * regra do servidor). As maiúsculas viram minúsculas.
     *
     * @param campo o campo
     * @param <T>   o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T login(T campo) {
        return aplicar(campo, false, s -> {
            String minusculo = s.toLowerCase(Locale.ROOT);
            return minusculo.length() <= 50 && minusculo.matches("[a-z0-9._-]*") ? minusculo : null;
        });
    }

    /**
     * Texto sem espaços (e-mail), até um limite.
     *
     * @param campo  o campo
     * @param maximo quantos caracteres cabem
     * @param <T>    o tipo do campo
     * @return o mesmo campo
     */
    public static <T extends JTextComponent> T semEspacos(T campo, int maximo) {
        return aplicar(campo, false, s -> s.length() <= maximo && s.chars().noneMatch(Character::isWhitespace) ? s : null);
    }

    /**
     * Pinta a borda do campo de vermelho até a pessoa mexer nele de novo.
     *
     * @param campo o campo com problema
     */
    public static void marcarErro(JComponent campo) {
        campo.putClientProperty("JComponent.outline", "error");
    }

    /**
     * Tira a borda vermelha de {@link #marcarErro(JComponent)}.
     *
     * @param campos os campos
     */
    public static void limparErros(JComponent... campos) {
        for (JComponent c : campos) {
            c.putClientProperty("JComponent.outline", null);
        }
    }

    /**
     * Só os algarismos do texto, ex.: {@code "123.456.789-09"} vira {@code "12345678909"}.
     *
     * @param texto o texto digitado
     * @return os algarismos, ou vazio
     */
    public static String digitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    /**
     * Aplica a máscara aos algarismos do texto, ex.: {@code ("12345", "###.###")} vira
     * {@code "123.45"}. O separador só aparece quando vem um algarismo depois dele.
     *
     * @param texto   o texto digitado
     * @param mascara a máscara, com {@code #} no lugar de cada algarismo
     * @return o texto formatado, ou {@code null} se há letras ou algarismos demais
     */
    static String mascara(String texto, String mascara) {
        String literais = mascara.replace("#", "");
        for (char c : texto.toCharArray()) {
            if (!Character.isDigit(c) && literais.indexOf(c) < 0 && c != ' ') {
                return null;
            }
        }
        String digitos = digitos(texto);
        long vagas = mascara.chars().filter(c -> c == '#').count();
        if (digitos.length() > vagas) {
            return null;
        }
        StringBuilder saida = new StringBuilder();
        int usados = 0;
        for (char m : mascara.toCharArray()) {
            if (usados == digitos.length()) {
                break;
            }
            if (m == '#') {
                saida.append(digitos.charAt(usados++));
            } else {
                saida.append(m);
            }
        }
        return saida.toString();
    }

    /**
     * Formata o telefone enquanto ele é digitado: {@code (19}, {@code (19) 98111},
     * {@code (19) 98111-0003} (celular) ou {@code (19) 3887-0001} (fixo).
     *
     * @param texto o texto digitado
     * @return o telefone formatado, ou {@code null} se há letras ou o dígito não cabe
     */
    static String telefoneFormatado(String texto) {
        if (!texto.matches("[0-9 ()\\-]*")) {
            return null;
        }
        String d = digitos(texto);
        if (!Documentos.comecoDeTelefone(d)) {
            return null;
        }
        if (d.isEmpty()) {
            return "";
        }
        if (d.length() <= 2) {
            return "(" + d;
        }
        String ddd = "(" + d.substring(0, 2) + ") ";
        String resto = d.substring(2);
        int prefixo = Documentos.maximoDoTelefone(d) == Documentos.DIGITOS_DO_CELULAR ? 5 : 4;
        if (resto.length() <= prefixo) {
            return ddd + resto;
        }
        return ddd + resto.substring(0, prefixo) + "-" + resto.substring(prefixo);
    }

    /**
     * Formata o CPF ou o CNPJ enquanto ele é digitado, trocando de máscara pela quantidade de
     * algarismos.
     *
     * @param texto o texto digitado
     * @return o documento formatado, ou {@code null} se há letras ou mais de 14 algarismos
     */
    static String cpfOuCnpjFormatado(String texto) {
        if (!texto.matches("[0-9 ./\\-]*")) {
            return null;
        }
        String d = digitos(texto);
        return d.length() <= Documentos.DIGITOS_DO_CPF ? mascara(d, "###.###.###-##") : mascara(d, "##.###.###/####-##");
    }

    /**
     * Confere o valor em reais enquanto ele é digitado.
     *
     * @param texto o texto digitado
     * @return o texto (com o ponto final trocado por vírgula), ou {@code null} se não serve
     */
    static String valorDigitado(String texto) {
        String t = texto;
        if (t.indexOf(',') < 0 && t.endsWith(".")) {
            t = t.substring(0, t.length() - 1) + ",";
        }
        if (!t.matches("[0-9.,]*")) {
            return null;
        }
        int virgula = t.indexOf(',');
        if (virgula != t.lastIndexOf(',')) {
            return null;
        }
        String inteira = virgula < 0 ? t : t.substring(0, virgula);
        String decimal = virgula < 0 ? "" : t.substring(virgula + 1);
        if (decimal.contains(".") || decimal.length() > 2 || digitos(inteira).length() > DIGITOS_DO_VALOR) {
            return null;
        }
        return t;
    }

    private static <T extends JTextComponent> T aplicar(T campo, boolean mascara, UnaryOperator<String> regra) {
        Document documento = campo.getDocument();
        if (documento instanceof AbstractDocument abstrato) {
            String atual = campo.getText();
            String ajustado = regra.apply(atual == null ? "" : atual);
            if (ajustado != null && !ajustado.equals(atual)) {
                campo.setText(ajustado);
            }
            abstrato.setDocumentFilter(new Filtro(campo, mascara, regra));
        }
        return campo;
    }

    /**
     * Filtro do documento: monta o texto como ficaria, passa pela regra e só aceita o que ela
     * devolver. Nas máscaras, o cursor fica depois do mesmo algarismo em que estava.
     */
    private static final class Filtro extends DocumentFilter {

        private final JTextComponent campo;
        private final boolean mascara;
        private final UnaryOperator<String> regra;

        Filtro(JTextComponent campo, boolean mascara, UnaryOperator<String> regra) {
            this.campo = campo;
            this.mascara = mascara;
            this.regra = regra;
        }

        @Override
        public void insertString(FilterBypass fb, int posicao, String texto, AttributeSet atributos)
                throws BadLocationException {
            replace(fb, posicao, 0, texto, atributos);
        }

        @Override
        public void remove(FilterBypass fb, int posicao, int tamanho) throws BadLocationException {
            replace(fb, posicao, tamanho, "", null);
        }

        @Override
        public void replace(FilterBypass fb, int posicao, int tamanho, String texto, AttributeSet atributos)
                throws BadLocationException {
            Document d = fb.getDocument();
            String atual = d.getText(0, d.getLength());
            String inserido = texto == null ? "" : texto;
            String proposto = atual.substring(0, posicao) + inserido + atual.substring(posicao + tamanho);
            String resultado = regra.apply(proposto);
            if (resultado == null && inserido.isEmpty()) {
                super.replace(fb, posicao, tamanho, inserido, atributos);
                return;
            }
            if (resultado == null) {
                UIManager.getLookAndFeel().provideErrorFeedback(campo);
                return;
            }
            if (resultado.equals(proposto)) {
                super.replace(fb, posicao, tamanho, inserido, atributos);
                return;
            }
            if (resultado.equals(atual)) {
                if (inserido.isEmpty() && tamanho > 0 && posicao > 0) {
                    replace(fb, posicao - 1, tamanho + 1, "", atributos);
                }
                return;
            }
            int cursor = mascara
                    ? depoisDosAlgarismos(resultado, digitos(proposto.substring(0, posicao + inserido.length())).length())
                    : Math.min(posicao + inserido.length(), resultado.length());
            super.replace(fb, 0, atual.length(), resultado, atributos);
            campo.setCaretPosition(Math.min(cursor, d.getLength()));
        }

        private static int depoisDosAlgarismos(String texto, int quantos) {
            if (quantos == 0) {
                return 0;
            }
            int vistos = 0;
            for (int i = 0; i < texto.length(); i++) {
                if (Character.isDigit(texto.charAt(i)) && ++vistos == quantos) {
                    return i + 1;
                }
            }
            return texto.length();
        }
    }
}

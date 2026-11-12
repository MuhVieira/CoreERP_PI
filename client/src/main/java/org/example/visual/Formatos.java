package org.example.visual;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatação de dinheiro e datas no padrão do design: {@code R$ 1.234,56} e {@code dd/mm/aaaa}.
 *
 * <p>Dinheiro sempre em {@link BigDecimal}, nunca em {@code double}: {@code double} erra
 * centavos em contas como 0,1 + 0,2.</p>
 */
public final class Formatos {

    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_CURTA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final DateTimeFormatter DIA_DA_SEMANA = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", BRASIL);

    private Formatos() {
    }

    /**
     * Dinheiro: {@code R$ 1.234,56}.
     *
     * @param valor o valor
     * @return o texto formatado
     */
    public static String moeda(BigDecimal valor) {
        NumberFormat f = NumberFormat.getCurrencyInstance(BRASIL);
        return f.format(valor).replace(' ', ' '); // troca o espaço "inquebrável" por espaço comum
    }

    /**
     * Atalho para escrever valores de exemplo: {@code Formatos.moeda("260.00")}.
     *
     * @param valor o valor com ponto decimal, ex.: "1800.00"
     * @return o texto formatado
     */
    public static String moeda(String valor) {
        return moeda(new BigDecimal(valor));
    }

    /**
     * Percentual com uma casa: {@code 66,6%}.
     *
     * @param valor o percentual, ex.: 66.6
     * @return o texto formatado
     */
    public static String percentual(BigDecimal valor) {
        NumberFormat f = NumberFormat.getNumberInstance(BRASIL);
        f.setMinimumFractionDigits(1);
        f.setMaximumFractionDigits(1);
        return f.format(valor) + "%";
    }

    /**
     * Quantidade com até 1 casa decimal: {@code 1,8} ou {@code 26}.
     *
     * @param valor a quantidade
     * @return o texto formatado
     */
    public static String quantidade(BigDecimal valor) {
        NumberFormat f = NumberFormat.getNumberInstance(BRASIL);
        f.setMaximumFractionDigits(1);
        return f.format(valor);
    }

    /**
     * Data: {@code 12/10/2026}.
     *
     * @param data a data
     * @return o texto formatado
     */
    public static String data(LocalDate data) {
        return data.format(DATA);
    }

    /**
     * Data curta: {@code 12/10}.
     *
     * @param data a data
     * @return o texto formatado
     */
    public static String dataCurta(LocalDate data) {
        return data.format(DATA_CURTA);
    }

    /**
     * Data e hora: {@code 12/10/2026 às 08:52}.
     *
     * @param dataHora a data e a hora
     * @return o texto formatado
     */
    public static String dataHora(LocalDateTime dataHora) {
        return dataHora.format(DATA_HORA);
    }

    /**
     * Dia da semana por extenso: {@code Segunda-feira, 12/10/2026}.
     *
     * @param data a data
     * @return o texto com a primeira letra maiúscula
     */
    public static String diaDaSemana(LocalDate data) {
        String s = data.format(DIA_DA_SEMANA);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}

package coreerp.importacao.service;

import coreerp.importacao.ErroDeImportacaoDTO;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Lê e confere o CSV de insumos da carga inicial (RF19), linha a linha.
 *
 * <p>Formato: UTF-8 (com ou sem BOM), separador ponto e vírgula, vírgula decimal (o ponto de
 * milhar é aceito), datas em dd/mm/aaaa e campos entre aspas quando tiverem ponto e vírgula. As
 * linhas em branco são puladas. Os limites são os do banco: nome com até 120 letras, unidade com
 * até 20, estoque mínimo com até 3 casas e custo com até 4, nenhum negativo.</p>
 */
public class LeitorDeCsvDeInsumos {

    /** O cabeçalho esperado na primeira linha. */
    public static final String CABECALHO = "nome;unidade;estoque_minimo;custo_unitario;validade";

    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DA_UNIDADE = 20;
    private static final int COLUNAS = 5;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    /**
     * Lê o arquivo inteiro.
     *
     * @param conteudo o texto do arquivo
     * @return as linhas certas e os erros (nada é gravado aqui)
     */
    public ResultadoDaImportacaoDTO ler(String conteudo) {
        List<LinhaDeInsumoDTO> validas = new ArrayList<>();
        List<ErroDeImportacaoDTO> erros = new ArrayList<>();
        if (conteudo == null || conteudo.isBlank()) {
            erros.add(new ErroDeImportacaoDTO(1, "O arquivo está vazio."));
            return new ResultadoDaImportacaoDTO(validas, erros, 0);
        }
        String[] linhas = conteudo.replace("﻿", "").split("\\r?\\n", -1);
        if (!normalizar(linhas[0]).equals(CABECALHO)) {
            erros.add(new ErroDeImportacaoDTO(1, "A primeira linha precisa ser o cabeçalho: " + CABECALHO));
            return new ResultadoDaImportacaoDTO(validas, erros, 0);
        }
        Set<String> nomes = new HashSet<>();
        for (int i = 1; i < linhas.length; i++) {
            if (linhas[i].isBlank()) {
                continue;
            }
            int numero = i + 1;
            try {
                LinhaDeInsumoDTO linha = lerLinha(numero, linhas[i]);
                if (!nomes.add(linha.nome().toLowerCase(Locale.ROOT))) {
                    erros.add(new ErroDeImportacaoDTO(numero, "O insumo \"" + linha.nome() + "\" aparece mais de uma vez no arquivo."));
                } else {
                    validas.add(linha);
                }
            } catch (IllegalArgumentException e) {
                erros.add(new ErroDeImportacaoDTO(numero, e.getMessage()));
            }
        }
        if (validas.isEmpty() && erros.isEmpty()) {
            erros.add(new ErroDeImportacaoDTO(2, "O arquivo só tem o cabeçalho: não há insumos para importar."));
        }
        return new ResultadoDaImportacaoDTO(validas, erros, 0);
    }

    private static LinhaDeInsumoDTO lerLinha(int numero, String texto) {
        List<String> campos = separar(texto);
        if (campos.size() != COLUNAS) {
            throw new IllegalArgumentException("A linha precisa ter " + COLUNAS + " colunas separadas por ponto e vírgula "
                    + "(tem " + campos.size() + ").");
        }
        String nome = campos.get(0);
        if (nome.isEmpty()) {
            throw new IllegalArgumentException("Falta o nome do insumo.");
        }
        if (nome.length() > TAMANHO_DO_NOME) {
            throw new IllegalArgumentException("O nome pode ter até " + TAMANHO_DO_NOME + " letras.");
        }
        String unidade = campos.get(1);
        if (unidade.isEmpty() || unidade.length() > TAMANHO_DA_UNIDADE) {
            throw new IllegalArgumentException("Informe a unidade (kg, g, l, ml, un...) com até " + TAMANHO_DA_UNIDADE + " letras.");
        }
        BigDecimal minimo = numero(campos.get(2), "estoque mínimo", 3, true);
        BigDecimal custo = numero(campos.get(3), "custo unitário", 4, false);
        LocalDate validade = null;
        if (!campos.get(4).isEmpty()) {
            try {
                validade = LocalDate.parse(campos.get(4), DATA);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("A validade \"" + campos.get(4) + "\" precisa estar no formato dd/mm/aaaa.");
            }
        }
        return new LinhaDeInsumoDTO(numero, nome, unidade, minimo, custo, validade);
    }

    private static BigDecimal numero(String texto, String nome, int casas, boolean vazioValeZero) {
        if (texto.isEmpty()) {
            if (vazioValeZero) {
                return BigDecimal.ZERO.setScale(casas);
            }
            throw new IllegalArgumentException("Falta o " + nome + ".");
        }
        BigDecimal valor;
        try {
            valor = new BigDecimal(texto.replace(".", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Não deu para ler o " + nome + " \"" + texto + "\": use vírgula decimal, ex.: 4,89.");
        }
        if (valor.signum() < 0) {
            throw new IllegalArgumentException("O " + nome + " não pode ser negativo.");
        }
        if (valor.stripTrailingZeros().scale() > casas) {
            throw new IllegalArgumentException("O " + nome + " pode ter até " + casas + " casas depois da vírgula.");
        }
        return valor.setScale(casas);
    }

    private static List<String> separar(String linha) {
        List<String> campos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean entreAspas = false;
        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (c == '"') {
                if (entreAspas && i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                    atual.append('"');
                    i++;
                } else {
                    entreAspas = !entreAspas;
                }
            } else if (c == ';' && !entreAspas) {
                campos.add(atual.toString().trim());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        campos.add(atual.toString().trim());
        return campos;
    }

    private static String normalizar(String cabecalho) {
        return cabecalho.trim().toLowerCase(Locale.ROOT).replace(" ", "");
    }
}

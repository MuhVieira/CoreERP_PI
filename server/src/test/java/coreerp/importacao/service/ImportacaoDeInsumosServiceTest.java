package coreerp.importacao.service;

import coreerp.importacao.ErroDeImportacaoDTO;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportacaoDeInsumosServiceTest {

    private final List<LinhaDeInsumoDTO> gravadas = new ArrayList<>();
    private final ImportacaoDeInsumosService service = new ImportacaoDeInsumosService(new LeitorDeCsvDeInsumos(),
            nome -> nome.equalsIgnoreCase("Açúcar refinado"), gravadas::addAll);

    @Test
    void leOFormatoDoExcelEmPortugues() {
        String csv = "﻿Nome;Unidade;Estoque_Minimo;Custo_Unitario;Validade\r\n"
                + "Farinha de trigo;kg;1.250,5;4,89;\r\n"
                + "\r\n"
                + "\"Chocolate 50%; meio amargo\";kg;;32,1234;31/01/2027\r\n";

        ResultadoDaImportacaoDTO r = service.importar(csv);

        assertTrue(r.erros().isEmpty(), r.erros().toString());
        assertEquals(2, r.gravadas());
        assertEquals(new LinhaDeInsumoDTO(2, "Farinha de trigo", "kg", new BigDecimal("1250.500"),
                new BigDecimal("4.8900"), null), gravadas.get(0));
        assertEquals(new LinhaDeInsumoDTO(4, "Chocolate 50%; meio amargo", "kg", new BigDecimal("0.000"),
                new BigDecimal("32.1234"), LocalDate.of(2027, 1, 31)), gravadas.get(1));
    }

    @Test
    void cadaErroDizALinhaENadaEGravado() {
        String csv = String.join("\n", LeitorDeCsvDeInsumos.CABECALHO,
                "Farinha;kg;5;4,89;",
                ";kg;1;1;",
                "Leite;un;1;-2;",
                "Ovo;dz;1;1,23456;",
                "Manteiga;kg;1;abc;",
                "Fermento;g;1;0,05;31/02/2027",
                "Açúcar refinado;kg;1;3;",
                "farinha;kg;1;1;",
                "Sal;kg;1");

        ResultadoDaImportacaoDTO r = service.importar(csv);

        assertEquals(List.of(
                new ErroDeImportacaoDTO(3, "Falta o nome do insumo."),
                new ErroDeImportacaoDTO(4, "O custo unitário não pode ser negativo."),
                new ErroDeImportacaoDTO(5, "O custo unitário pode ter até 4 casas depois da vírgula."),
                new ErroDeImportacaoDTO(6, "Não deu para ler o custo unitário \"abc\": use vírgula decimal, ex.: 4,89."),
                new ErroDeImportacaoDTO(7, "A validade \"31/02/2027\" precisa estar no formato dd/mm/aaaa."),
                new ErroDeImportacaoDTO(8, "O insumo \"Açúcar refinado\" já está cadastrado."),
                new ErroDeImportacaoDTO(9, "O insumo \"farinha\" aparece mais de uma vez no arquivo."),
                new ErroDeImportacaoDTO(10, "A linha precisa ter 5 colunas separadas por ponto e vírgula (tem 3).")),
                r.erros());
        assertEquals(0, r.gravadas());
        assertTrue(gravadas.isEmpty());
        assertFalse(r.podeGravar());
    }

    @Test
    void cabecalhoErradoOuArquivoVazio() {
        assertEquals("A primeira linha precisa ser o cabeçalho: " + LeitorDeCsvDeInsumos.CABECALHO,
                service.conferir("nome,unidade\nFarinha,kg").erros().get(0).mensagem());
        assertEquals("O arquivo está vazio.", service.conferir("  ").erros().get(0).mensagem());
        assertEquals("O arquivo só tem o cabeçalho: não há insumos para importar.",
                service.conferir(LeitorDeCsvDeInsumos.CABECALHO + "\n").erros().get(0).mensagem());
    }

    @Test
    void conferirNaoGrava() {
        ResultadoDaImportacaoDTO r = service.conferir(LeitorDeCsvDeInsumos.CABECALHO + "\nFarinha;kg;5;4,89;");

        assertTrue(r.podeGravar());
        assertEquals(0, r.gravadas());
        assertTrue(gravadas.isEmpty());
    }
}

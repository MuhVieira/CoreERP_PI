package coreerp.backup.service;

import coreerp.backup.CopiaDeSegurancaDTO;
import coreerp.comum.RegraDeNegocioException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 23, 0);

    private final TreeSet<String> arquivos = new TreeSet<>();
    private final List<List<String>> rodados = new ArrayList<>();
    private int codigo;

    private final PastaDeCopias pasta = new PastaDeCopias() {
        @Override
        public String caminho(String nome) {
            return "/var/backups/coreerp/" + nome;
        }

        @Override
        public List<String> listar() {
            return List.copyOf(arquivos);
        }

        @Override
        public long tamanho(String nome) {
            return arquivos.contains(nome) ? 2048 : -1;
        }

        @Override
        public void apagar(String nome) {
            arquivos.remove(nome);
        }
    };

    private final BackupService service = new BackupService("localhost", 5432, "sabor_magia", "erpcore_user", pasta,
            comando -> {
                rodados.add(comando);
                if (codigo == 0) {
                    arquivos.add(comando.get(6).substring(comando.get(6).lastIndexOf('/') + 1));
                }
                return new ExecutorDeComando.Resultado(codigo, codigo == 0 ? "" : "pg_dump: error: connection failed\n");
            }, Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));

    @Test
    void comandoSemSenhaComADataNoNome() {
        service.fazerCopia();

        assertEquals(List.of("pg_dump", "--host=localhost", "--port=5432", "--username=erpcore_user", "--no-password",
                "--format=custom", "--file=/var/backups/coreerp/sabor_magia-2026-11-30_2300.dump", "sabor_magia"),
                rodados.get(0));
        assertFalse(String.join(" ", rodados.get(0)).toLowerCase().contains("password="));
    }

    @Test
    void guardaSoAsSeteMaisRecentes() {
        for (int dia = 21; dia <= 29; dia++) {
            arquivos.add("sabor_magia-2026-11-" + dia + "_2300.dump");
        }
        arquivos.add("anotacoes.txt");

        CopiaDeSegurancaDTO copia = service.fazerCopia();

        assertEquals("/var/backups/coreerp/sabor_magia-2026-11-30_2300.dump", copia.arquivo());
        assertEquals(2048, copia.bytes());
        assertEquals(AGORA, copia.feitaEm());
        assertEquals(List.of("sabor_magia-2026-11-21_2300.dump", "sabor_magia-2026-11-22_2300.dump",
                "sabor_magia-2026-11-23_2300.dump"), copia.apagadas());
        assertEquals(8, arquivos.size());
        assertTrue(arquivos.contains("anotacoes.txt"));
    }

    @Test
    void listaAsCopiasDaMaisRecenteParaAMaisAntiga() {
        arquivos.add("sabor_magia-2026-11-28_0200.dump");
        arquivos.add("sabor_magia-2026-11-29_0200.dump");
        arquivos.add("outro_banco-2026-11-30_0200.dump");
        arquivos.add("sabor_magia-sem-data.dump");

        List<CopiaDeSegurancaDTO> copias = service.listarCopias();

        assertEquals(List.of("/var/backups/coreerp/sabor_magia-2026-11-29_0200.dump",
                "/var/backups/coreerp/sabor_magia-2026-11-28_0200.dump"),
                copias.stream().map(CopiaDeSegurancaDTO::arquivo).toList());
        assertEquals(LocalDateTime.of(2026, 11, 29, 2, 0), copias.getFirst().feitaEm());
        assertEquals(2048, copias.getFirst().bytes());
    }

    @Test
    void falhaDoPgDumpNaoApagaAsAntigas() {
        arquivos.add("sabor_magia-2026-11-20_2300.dump");
        codigo = 1;

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, service::fazerCopia);

        assertEquals("A cópia de segurança falhou (pg_dump saiu com 1): pg_dump: error: connection failed", erro.getMessage());
        assertEquals(1, arquivos.size());
    }
}

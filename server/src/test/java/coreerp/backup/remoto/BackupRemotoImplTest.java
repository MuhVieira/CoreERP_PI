package coreerp.backup.remoto;

import coreerp.backup.CopiaDeSegurancaDTO;
import coreerp.backup.service.BackupService;
import coreerp.backup.service.ExecutorDeComando;
import coreerp.backup.service.PastaDeCopias;
import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.usuario.service.ConferenciaDePapel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupRemotoImplTest {

    private final TreeSet<String> arquivos = new TreeSet<>();
    private final List<String> auditoria = new ArrayList<>();
    private final CenarioDeUsuarios cenario = new CenarioDeUsuarios();

    private final PastaDeCopias pasta = new PastaDeCopias() {
        @Override
        public String caminho(String nome) {
            return "/copias/" + nome;
        }

        @Override
        public List<String> listar() {
            return List.copyOf(arquivos);
        }

        @Override
        public long tamanho(String nome) {
            return 4096;
        }

        @Override
        public void apagar(String nome) {
            arquivos.remove(nome);
        }
    };

    private final BackupRemotoImpl remoto = new BackupRemotoImpl(
            new BackupService("localhost", 5432, "sabor_magia", "erpcore_user", pasta, comando -> {
                arquivos.add(comando.get(6).substring(comando.get(6).lastIndexOf('/') + 1));
                return new ExecutorDeComando.Resultado(0, "");
            }, CenarioDeUsuarios.RELOGIO),
            new ConferenciaDePapel(cenario.dao), (id, acao) -> auditoria.add(id + ": " + acao));

    @Test
    void superAdminFazACopiaQueVaiParaAAuditoria() {
        CopiaDeSegurancaDTO copia = remoto.fazerCopiaAgora(cenario.lucas.getIdFuncionario());

        assertEquals(List.of(cenario.lucas.getIdFuncionario()
                + ": Fez a cópia de segurança do banco: sabor_magia-2026-11-25_1430.dump"), auditoria);
        assertEquals(List.of(copia.arquivo()), remoto.listarCopias(cenario.lucas.getIdFuncionario()).stream()
                .map(CopiaDeSegurancaDTO::arquivo).toList());
    }

    @Test
    void administrativoNaoFazNemVeAsCopias() {
        int ana = cenario.gravar("Ana", "ana", "senha-da-ana", Papel.ADMINISTRATIVO).getIdFuncionario();

        assertEquals("Só o Super Admin pode fazer e ver as cópias de segurança.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.fazerCopiaAgora(ana)).getMessage());
        assertThrows(RegraDeNegocioException.class, () -> remoto.listarCopias(ana));
        assertTrue(arquivos.isEmpty());
        assertTrue(auditoria.isEmpty());
    }
}

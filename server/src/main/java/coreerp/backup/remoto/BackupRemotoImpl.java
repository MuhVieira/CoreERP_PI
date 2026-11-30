package coreerp.backup.remoto;

import coreerp.backup.BackupRemoto;
import coreerp.backup.CopiaDeSegurancaDTO;
import coreerp.backup.service.BackupService;
import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.ConferenciaDePapel;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * A cópia de segurança pela rede (implementa o {@link BackupRemoto} do {@code shared}). Só o Super
 * Admin faz e vê as cópias (RN01).
 */
public class BackupRemotoImpl implements BackupRemoto {

    private static final String O_QUE = "fazer e ver as cópias de segurança";

    private final BackupService backup;
    private final ConferenciaDePapel papeis;
    private final BiConsumer<Integer, String> auditoria;

    /**
     * Cria a implementação.
     *
     * @param backup    a cópia de segurança
     * @param papeis    a conferência de quem pode
     * @param auditoria registra a cópia: recebe o funcionário e o texto da ação
     */
    public BackupRemotoImpl(BackupService backup, ConferenciaDePapel papeis, BiConsumer<Integer, String> auditoria) {
        this.backup = backup;
        this.papeis = papeis;
        this.auditoria = auditoria;
    }

    @Override
    public CopiaDeSegurancaDTO fazerCopiaAgora(long idQuemFaz) {
        Funcionario quem = papeis.superAdmin(idQuemFaz, O_QUE);
        CopiaDeSegurancaDTO copia;
        try {
            copia = backup.fazerCopia();
        } catch (UncheckedIOException e) {
            throw new RegraDeNegocioException(e.getMessage());
        }
        auditoria.accept(quem.getIdFuncionario(), "Fez a cópia de segurança do banco: "
                + Path.of(copia.arquivo()).getFileName());
        return copia;
    }

    @Override
    public List<CopiaDeSegurancaDTO> listarCopias(long idQuemFaz) {
        papeis.superAdmin(idQuemFaz, O_QUE);
        try {
            return backup.listarCopias();
        } catch (UncheckedIOException e) {
            throw new RegraDeNegocioException(e.getMessage());
        }
    }
}

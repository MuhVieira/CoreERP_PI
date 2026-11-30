package coreerp.backup.remoto;

import coreerp.backup.BackupRemoto;
import coreerp.backup.CopiaDeSegurancaDTO;
import coreerp.backup.service.BackupService;

/**
 * A cópia de segurança pela rede (implementa o {@link BackupRemoto} do {@code shared}).
 */
public class BackupRemotoImpl implements BackupRemoto {

    private final BackupService backup;

    /**
     * Cria a implementação.
     *
     * @param backup a cópia de segurança
     */
    public BackupRemotoImpl(BackupService backup) {
        this.backup = backup;
    }

    @Override
    public CopiaDeSegurancaDTO fazerCopiaAgora() {
        return backup.fazerCopia();
    }
}

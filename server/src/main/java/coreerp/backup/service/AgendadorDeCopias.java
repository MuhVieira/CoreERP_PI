package coreerp.backup.service;

import coreerp.backup.CopiaDeSegurancaDTO;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Faz a cópia de segurança uma vez por dia, na hora marcada (RNF05: perda máxima de 24 horas).
 *
 * <p>Roda numa thread de fundo do servidor. Se a cópia falhar, o aviso sai no console e a próxima
 * tentativa é no dia seguinte; o Super Admin também pode fazer uma cópia na hora pelas Configurações.</p>
 */
public class AgendadorDeCopias implements AutoCloseable {

    private final BackupService backup;
    private final LocalTime hora;
    private final Clock relogio;
    private final ScheduledExecutorService agenda = Executors.newSingleThreadScheduledExecutor(tarefa -> {
        Thread t = new Thread(tarefa, "copia-de-seguranca");
        t.setDaemon(true);
        return t;
    });

    /**
     * Cria o agendador, ainda parado.
     *
     * @param backup  quem faz a cópia
     * @param hora    a hora do dia da cópia
     * @param relogio de onde vem a hora de agora
     */
    public AgendadorDeCopias(BackupService backup, LocalTime hora, Clock relogio) {
        this.backup = backup;
        this.hora = hora;
        this.relogio = relogio;
    }

    /**
     * Começa a agenda: a primeira cópia sai na próxima vez que o relógio passar pela hora marcada.
     *
     * @return quanto falta para a primeira cópia
     */
    public Duration iniciar() {
        Duration espera = ateAProxima(LocalDateTime.now(relogio), hora);
        agenda.scheduleAtFixedRate(this::copiar, espera.toSeconds(), TimeUnit.DAYS.toSeconds(1), TimeUnit.SECONDS);
        return espera;
    }

    private void copiar() {
        try {
            CopiaDeSegurancaDTO copia = backup.fazerCopia();
            System.out.println("Cópia de segurança diária feita: " + copia.arquivo() + " (" + copia.bytes() + " bytes)");
        } catch (RuntimeException e) {
            System.err.println("AVISO: a cópia de segurança diária falhou: " + e.getMessage());
        }
    }

    /**
     * Quanto falta, a partir de agora, para a próxima vez que o relógio passar pela hora.
     *
     * @param agora o momento de agora
     * @param hora  a hora do dia
     * @return de um segundo a 24 horas
     */
    public static Duration ateAProxima(LocalDateTime agora, LocalTime hora) {
        LocalDateTime proxima = agora.toLocalDate().atTime(hora);
        if (!proxima.isAfter(agora)) {
            proxima = proxima.plusDays(1);
        }
        return Duration.between(agora, proxima);
    }

    @Override
    public void close() {
        agenda.shutdownNow();
    }
}

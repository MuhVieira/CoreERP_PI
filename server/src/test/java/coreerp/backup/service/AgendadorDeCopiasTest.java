package coreerp.backup.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AgendadorDeCopiasTest {

    private static final LocalTime DUAS_DA_MANHA = LocalTime.of(2, 0);

    @Test
    void antesDaHoraACopiaSaiNoMesmoDia() {
        assertEquals(Duration.ofMinutes(90),
                AgendadorDeCopias.ateAProxima(LocalDateTime.of(2026, 12, 1, 0, 30), DUAS_DA_MANHA));
    }

    @Test
    void depoisDaHoraACopiaSaiNoDiaSeguinte() {
        assertEquals(Duration.ofHours(5),
                AgendadorDeCopias.ateAProxima(LocalDateTime.of(2026, 11, 30, 21, 0), DUAS_DA_MANHA));
    }

    @Test
    void naHoraExataEsperaUmDia() {
        assertEquals(Duration.ofDays(1),
                AgendadorDeCopias.ateAProxima(LocalDateTime.of(2026, 12, 1, 2, 0), DUAS_DA_MANHA));
    }
}

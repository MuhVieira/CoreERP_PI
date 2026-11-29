package coreerp.rh;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TelaFuncionariosTest {

    @Test
    void mostraOsTelefonesFormatadosNaLinhaDeContato() {
        assertEquals("(19) 98111-0005 · (19) 3887-0001",
                TelaFuncionarios.textoDosTelefones(List.of("19981110005", "1938870001")));
        assertEquals("Sem telefone", TelaFuncionarios.textoDosTelefones(List.of()));
    }
}

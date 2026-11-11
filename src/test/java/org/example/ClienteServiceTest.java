package org.example;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.example.service.ClienteService;
import org.example.dao.ClienteDAO;
import org.example.model.Cliente;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClienteServiceTest {

    @Mock
    private ClienteDAO clienteDAO;

    @InjectMocks
    private ClienteService clienteService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void deveSalvarClienteComSucesso() {
        Cliente cliente = new Cliente();
        cliente.setNome("João Silva");

        clienteService.salvar(cliente);

        verify(clienteDAO, times(1)).salvar(cliente);
    }

    @Test
    void deveLancarExcecaoQuandoNomeEstiverVazio() {
        Cliente cliente = new Cliente();
        cliente.setNome("");

        IllegalArgumentException excecao = assertThrows(IllegalArgumentException.class, () -> {
            clienteService.salvar(cliente);
        });

        assertNotNull(excecao.getMessage());
        verify(clienteDAO, never()).salvar(any());
    }
}
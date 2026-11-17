package org.example.servidor;

/**
 * Ponto de entrada do Host (máquina 2).
 *
 * <p>Próxima etapa da base técnica: aqui vão ficar a criação do registro RMI
 * (porta 1099), a publicação dos services e a fábrica do {@code EntityManager}
 * (Hibernate). Por enquanto só confirma que o módulo compila e roda.</p>
 */
public class AppServidor {

    private AppServidor() {
        // só tem o main
    }

    /**
     * Inicia o Host.
     *
     * @param args não usados
     */
    public static void main(String[] args) {
        System.out.println("Host do CoreERP: servidor RMI será configurado na próxima etapa.");
    }
}

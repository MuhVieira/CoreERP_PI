package coreerp.principal;

import coreerp.comum.Rede;
import coreerp.visual.Tema;

import javax.swing.SwingUtilities;

/**
 * Ponto de entrada da estação (máquina 1). É esta classe que se executa
 * para abrir o CoreERP.
 */
public class AppCliente {

    private AppCliente() {
        // só tem o main
    }

    /**
     * Abre o CoreERP, ampliado conforme a resolução da tela ({@link EscalaDaTela}).
     *
     * @param args não usados
     */
    public static void main(String[] args) {
        if (EscalaDaTela.reabrirAmpliada(AppCliente.class, args)) {
            System.exit(0);
        }
        Rede.prepararEnderecoDestaMaquina();
        Tema.instalar();

        // Toda criação e alteração de tela no Swing acontece na EDT
        // (a thread que desenha a tela). invokeLater coloca a tarefa nessa fila.
        SwingUtilities.invokeLater(() -> new JanelaPrincipal().setVisible(true));
    }
}

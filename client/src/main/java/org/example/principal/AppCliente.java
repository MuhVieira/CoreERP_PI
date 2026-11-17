package org.example.principal;

import org.example.visual.Tema;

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
     * Abre o CoreERP.
     *
     * @param args não usados
     */
    public static void main(String[] args) {
        Tema.instalar();

        // Toda criação e alteração de tela no Swing acontece na EDT
        // (a thread que desenha a tela). invokeLater coloca a tarefa nessa fila.
        SwingUtilities.invokeLater(() -> new JanelaPrincipal().setVisible(true));
    }
}

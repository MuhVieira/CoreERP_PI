package coreerp.principal;

import coreerp.comum.TipoMudanca;

import javax.swing.JComponent;

/**
 * O que toda tela de módulo pode oferecer à janela principal.
 *
 * <p>Uma tela é um {@code JPanel} que implementa esta interface. Quando o usuário
 * clica no botão de ação do cabeçalho (ex.: "Cadastrar"), a janela principal
 * chama {@link #acaoPrincipal()} da tela que está aberta.</p>
 *
 * <pre>{@code
 * public class TelaExemplo extends JPanel implements Tela {
 *     public TelaExemplo() { ... monta a tabela ... }
 *
 *     public void acaoPrincipal() { ... abre o cadastro ... }
 * }
 * }</pre>
 */
public interface Tela {

    /** Executa a ação do botão do cabeçalho. Por padrão, não faz nada. */
    default void acaoPrincipal() {
    }

    /**
     * Frase abaixo do título no cabeçalho. Por padrão, usa a descrição do {@link Modulo};
     * uma tela pode trocar, ex.: o Dashboard mostra "Bom dia, Lucas · domingo, 08/11/2026".
     *
     * @return a frase, ou {@code null} para usar a do módulo
     */
    default String subtitulo() {
        return null;
    }

    /**
     * Título grande do cabeçalho. Por padrão, o nome do módulo; uma tela com partes
     * internas troca (ex.: "Novo pedido" dentro de Pedidos).
     *
     * @return o título, ou {@code null} para usar o nome do módulo
     */
    default String titulo() {
        return null;
    }

    /**
     * Parte a mais no caminho do cabeçalho (ex.: "Novo pedido" vira
     * "Operação › Pedidos › Novo pedido").
     *
     * @return o trecho a mais, ou {@code null} para nenhum
     */
    default String caminho() {
        return null;
    }

    /**
     * O que vai à direita do cabeçalho no lugar do botão de ação (ex.: os passos do
     * novo pedido). Por padrão, o botão de ação do módulo.
     *
     * @return o componente, ou {@code null} para usar o botão de ação
     */
    default JComponent direitaDoCabecalho() {
        return null;
    }

    /**
     * Se o botão de ação do cabeçalho aparece agora (ex.: "Novo pedido" some
     * quando o usuário já está fazendo um novo pedido).
     *
     * @return {@code true} para mostrar o botão
     */
    default boolean mostrarAcaoPrincipal() {
        return true;
    }

    /**
     * A janela principal entrega aqui uma ação que redesenha o cabeçalho. A tela guarda
     * e chama quando muda de parte (lista, novo, detalhe).
     *
     * @param atualizar a ação que redesenha o cabeçalho
     */
    default void conectarCabecalho(Runnable atualizar) {
    }

    /** Chamado sempre que a tela é aberta pelo menu (bom lugar para recarregar os dados). */
    default void aoAbrir() {
    }

    /**
     * Chamado na EDT quando outra estação altera dados ligados a este módulo (callback RMI).
     * Por padrão recarrega a tela com {@link #aoAbrir()}; telas com formulários internos podem
     * sobrescrever para não interromper o que o usuário está digitando.
     *
     * @param tipo a área do sistema que mudou no servidor
     */
    default void aoReceberMudanca(TipoMudanca tipo) {
        aoAbrir();
    }
}

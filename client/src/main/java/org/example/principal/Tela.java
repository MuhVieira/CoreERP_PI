package org.example.principal;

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

    /** Chamado sempre que a tela é aberta pelo menu (bom lugar para recarregar os dados). */
    default void aoAbrir() {
    }
}

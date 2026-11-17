package org.example.comum;

/**
 * Erro de regra de negócio, com uma mensagem pronta para mostrar ao usuário.
 *
 * <p>É lançada pelos services no Host (ex.: "Sinal insuficiente") e viaja pela
 * rede até a estação, onde a tela mostra {@link #getMessage()} num {@code JOptionPane}
 * ou num texto de erro. Por isso a mensagem deve dizer o que aconteceu e o que fazer,
 * em linguagem de loja.</p>
 *
 * <p>Fica no módulo {@code shared} porque os dois lados precisam conhecê-la.</p>
 */
public class RegraDeNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção com a mensagem que o usuário vai ler.
     *
     * @param mensagem o que aconteceu e o que fazer, ex.: "Usuário ou senha inválidos."
     */
    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}

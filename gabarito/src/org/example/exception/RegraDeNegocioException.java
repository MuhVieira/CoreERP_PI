package org.example.exception;

/*
 * EXCEÇÃO PERSONALIZADA — usada quando alguém tenta fazer algo que a regra
 * do negócio não permite (ex.: registrar horas negativas, cadastrar
 * patrimônio repetido).
 *
 * Por que criar uma exceção própria em vez de usar só RuntimeException?
 * Quem chama o código (o Main, ou uma tela no futuro) pode capturar
 * ESPECIFICAMENTE este tipo e mostrar a mensagem ao usuário, sem confundir
 * com erros de programação (NullPointerException, etc.).
 *
 * "extends RuntimeException" = exceção NÃO verificada: o compilador não obriga
 * a colocar try/catch em todo lugar que a lança.
 *
 * Esta classe pode ser reaproveitada por TODOS os módulos do ERP.
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem); // repassa a mensagem para a classe pai (RuntimeException)
    }
}

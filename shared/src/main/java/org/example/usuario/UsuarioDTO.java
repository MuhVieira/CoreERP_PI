package org.example.usuario;

import java.io.Serializable;

/**
 * Dados do usuário que viajam pela rede entre o Host e a estação.
 *
 * <p>É um DTO: só dados, sem regra. <b>Não tem a senha</b>, de propósito: a senha
 * nunca sai do Host.</p>
 *
 * <p>Um {@code record} é uma classe curta só de dados: o Java cria sozinho o
 * construtor, os métodos de leitura ({@code nome()}, {@code papel()}...),
 * o {@code equals} e o {@code toString}.</p>
 *
 * @param id    identificador do usuário no banco
 * @param login nome usado para entrar, ex.: "lucas"
 * @param nome  nome para mostrar na tela, ex.: "Lucas"
 * @param papel o que o usuário pode acessar (RN01)
 */
public record UsuarioDTO(long id, String login, String nome, Papel papel) implements Serializable {
}

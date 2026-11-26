package coreerp.usuario;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * O que a tela manda ao servidor para cadastrar um usuário (UC03).
 *
 * <p>Os campos são os que a tabela {@code funcionario} exige. A senha vai como {@code char[]},
 * do mesmo jeito que no login, para a tela poder apagar a senha da memória depois de enviar.
 * Por ser um array, o {@code toString} do record não mostra o conteúdo da senha.</p>
 *
 * @param nome           nome completo
 * @param cpf            CPF, com ou sem pontos e traço (o servidor deixa só os dígitos)
 * @param email          e-mail, que não pode se repetir
 * @param dataNascimento data de nascimento
 * @param dataAdmissao   data em que a pessoa entrou na loja
 * @param login          nome usado para entrar, que não pode se repetir
 * @param senha          senha inicial
 * @param papel          papel de acesso da RN01
 * @param idSetor        setor escolhido na lista do servidor
 * @param idCargo        cargo escolhido na lista do servidor
 */
public record NovoUsuarioDTO(String nome, String cpf, String email, LocalDate dataNascimento,
                             LocalDate dataAdmissao, String login, char[] senha, Papel papel,
                             int idSetor, int idCargo) implements Serializable {
}

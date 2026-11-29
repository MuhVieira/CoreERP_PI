package coreerp.usuario;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * Os dados pessoais e trabalhistas de um funcionário, como a tela do RH manda ao servidor (RF20).
 *
 * <p>Serve para cadastrar ({@link NovoFuncionarioDTO}) e para editar
 * ({@link GestaoDeUsuariosRemoto#atualizarFuncionario}). O login, a senha e o papel não estão
 * aqui porque são do acesso ao sistema (RN01) e mudam por outros caminhos.</p>
 *
 * @param nome           nome completo
 * @param cpf            CPF, com ou sem pontos e traço (o servidor deixa só os dígitos)
 * @param email          e-mail, que não pode se repetir
 * @param dataNascimento data de nascimento
 * @param dataAdmissao   data em que a pessoa entrou na loja
 * @param dependentes    quantos dependentes, ou {@code null} se não for informado
 * @param telefones      os telefones com DDD, em qualquer formato (o servidor deixa só os dígitos)
 * @param idSetor        setor escolhido na lista do servidor
 * @param idCargo        cargo escolhido na lista do servidor
 */
public record DadosDoFuncionarioDTO(String nome, String cpf, String email, LocalDate dataNascimento,
                                    LocalDate dataAdmissao, Integer dependentes, List<String> telefones,
                                    int idSetor, int idCargo) implements Serializable {

    /**
     * Guarda uma cópia que não muda da lista de telefones ({@code null} vira lista vazia).
     */
    public DadosDoFuncionarioDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
    }
}

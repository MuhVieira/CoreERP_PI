package coreerp.usuario;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * Um funcionário como aparece na tela do RH, com tudo o que a edição precisa (RF20).
 *
 * <p>Igual ao {@link UsuarioCadastradoDTO}, não leva a senha nem o hash dela (RNF09).</p>
 *
 * @param id             identificador no banco ({@code id_funcionario})
 * @param nome           nome completo
 * @param cpf            CPF com os 11 dígitos
 * @param email          e-mail
 * @param dataNascimento data de nascimento
 * @param dataAdmissao   data em que a pessoa entrou na loja
 * @param dependentes    quantos dependentes, ou {@code null} se não foi informado
 * @param telefones      os telefones, só com os dígitos
 * @param idSetor        identificador do setor
 * @param setor          nome do setor, ex.: "Atendimento"
 * @param idCargo        identificador do cargo
 * @param cargo          nome do cargo, ex.: "Atendente"
 * @param login          nome usado para entrar
 * @param papel          papel de acesso da RN01, ou {@code null} se o banco tiver um papel antigo
 */
public record FuncionarioDTO(long id, String nome, String cpf, String email, LocalDate dataNascimento,
                             LocalDate dataAdmissao, Integer dependentes, List<String> telefones,
                             int idSetor, String setor, int idCargo, String cargo, String login, Papel papel)
        implements Serializable {

    /**
     * Guarda uma cópia que não muda da lista de telefones ({@code null} vira lista vazia).
     */
    public FuncionarioDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
    }

    /**
     * Os dados pessoais e trabalhistas, do jeito que a edição manda de volta ao servidor.
     *
     * @return os dados deste funcionário
     */
    public DadosDoFuncionarioDTO dados() {
        return new DadosDoFuncionarioDTO(nome, cpf, email, dataNascimento, dataAdmissao, dependentes, telefones,
                idSetor, idCargo);
    }
}

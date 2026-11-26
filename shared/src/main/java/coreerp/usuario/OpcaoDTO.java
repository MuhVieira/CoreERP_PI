package coreerp.usuario;

import java.io.Serializable;

/**
 * Uma opção de uma lista de escolha da tela, como um setor ou um cargo.
 *
 * <p>Leva só o identificador, que volta para o servidor, e o nome, que aparece na tela.
 * O {@link #toString()} devolve o nome porque é ele que o {@code JComboBox} mostra.</p>
 *
 * @param id   identificador no banco
 * @param nome texto mostrado na lista, ex.: "Atendimento"
 */
public record OpcaoDTO(int id, String nome) implements Serializable {

    /**
     * Devolve o nome, para a opção aparecer certinha no {@code JComboBox}.
     *
     * @return o nome da opção
     */
    @Override
    public String toString() {
        return nome;
    }
}

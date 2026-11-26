package coreerp.usuario.remoto;

import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.UsuarioService;

import java.util.Arrays;

/**
 * O login que as estações chamam pela rede (implementa o {@link UsuarioRemoto} do {@code shared}).
 *
 * <p>Substitui o antigo {@code UsuarioRemotoProvisorio}, que tinha usuários e senhas escritos no
 * código. Agora quem confere é o {@link UsuarioService}, com os funcionários da tabela
 * {@code funcionario} e o hash da senha (UC01, RF17, RNF09).</p>
 *
 * <p>Como as outras classes {@code XxxRemotoImpl}, não tem regra de negócio: passa a chamada para
 * o service e transforma o funcionário num {@link UsuarioDTO}, que não leva a senha.</p>
 */
public class UsuarioRemotoImpl implements UsuarioRemoto {

    private final UsuarioService usuarios;

    /**
     * Cria a implementação com o service do M01.
     *
     * @param usuarios as regras de login e de usuários
     */
    public UsuarioRemotoImpl(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Depois de conferir, a cópia da senha que chegou pela rede é apagada da memória do servidor.</p>
     */
    @Override
    public UsuarioDTO entrar(String login, char[] senha) {
        try {
            Funcionario funcionario = usuarios.autenticar(login, senha);
            return new UsuarioDTO(funcionario.getIdFuncionario(), funcionario.getLogin(),
                    funcionario.getNome(), funcionario.getPapel());
        } finally {
            if (senha != null) {
                Arrays.fill(senha, '\0');
            }
        }
    }
}

package coreerp.usuario.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.NovoUsuarioDTO;
import coreerp.usuario.OpcaoDTO;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioCadastradoDTO;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.UsuarioService;

import java.util.Arrays;
import java.util.List;

/**
 * A gestão de usuários que a aba "Usuários e papéis" chama pela rede
 * (implementa o {@link GestaoDeUsuariosRemoto} do {@code shared}).
 *
 * <p>Não tem regra de negócio: converte os DTOs em entidade e de volta, e passa a chamada para o
 * {@link UsuarioService}, que confere se quem pede é Super Admin, valida os dados e grava o log.</p>
 *
 * <p>Os identificadores chegam como {@code long} (o tipo do {@code UsuarioDTO}) e no banco são
 * {@code INTEGER}; um número fora do {@code int} é tratado como usuário que não existe.</p>
 */
public class GestaoDeUsuariosRemotoImpl implements GestaoDeUsuariosRemoto {

    private final UsuarioService usuarios;

    /**
     * Cria a implementação com o service do M01.
     *
     * @param usuarios as regras de login e de usuários
     */
    public GestaoDeUsuariosRemotoImpl(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public List<UsuarioCadastradoDTO> listarUsuarios(long idQuemPede) {
        return usuarios.listar(paraId(idQuemPede)).stream()
                .map(GestaoDeUsuariosRemotoImpl::paraDTO)
                .toList();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Depois de gravar (ou de recusar), a cópia da senha que chegou pela rede é apagada da
     * memória do servidor.</p>
     */
    @Override
    public UsuarioCadastradoDTO cadastrarUsuario(long idQuemPede, NovoUsuarioDTO novo) {
        if (novo == null) {
            throw new RegraDeNegocioException("Os dados do usuário não foram informados.");
        }
        try {
            Funcionario funcionario = new Funcionario(novo.nome(), novo.cpf(), novo.email(),
                    novo.dataNascimento(), novo.dataAdmissao(), novo.login(), novo.papel());
            return paraDTO(usuarios.cadastrar(paraId(idQuemPede), funcionario, novo.idSetor(),
                    novo.idCargo(), novo.senha()));
        } finally {
            apagar(novo.senha());
        }
    }

    @Override
    public void atribuirPapel(long idQuemPede, long idUsuario, Papel papel) {
        usuarios.atribuirPapel(paraId(idQuemPede), paraId(idUsuario), papel);
    }

    /**
     * {@inheritDoc}
     *
     * <p>A cópia da senha nova que chegou pela rede é apagada da memória do servidor no fim.</p>
     */
    @Override
    public void redefinirSenha(long idQuemPede, long idUsuario, char[] novaSenha) {
        try {
            usuarios.redefinirSenha(paraId(idQuemPede), paraId(idUsuario), novaSenha);
        } finally {
            apagar(novaSenha);
        }
    }

    @Override
    public List<OpcaoDTO> listarSetores() {
        return usuarios.listarSetores().stream()
                .map(s -> new OpcaoDTO(s.getIdSetor(), s.getNome()))
                .toList();
    }

    @Override
    public List<OpcaoDTO> listarCargos() {
        return usuarios.listarCargos().stream()
                .map(c -> new OpcaoDTO(c.getIdCargo(), c.getNome()))
                .toList();
    }

    /**
     * Transforma o funcionário no que a tela mostra, sem a senha.
     *
     * @param f o funcionário lido do banco
     * @return o DTO da lista de usuários
     */
    static UsuarioCadastradoDTO paraDTO(Funcionario f) {
        return new UsuarioCadastradoDTO(f.getIdFuncionario(), f.getNome(), f.getLogin(), f.getEmail(),
                f.getSetor().getNome(), f.getCargo().getNome(), f.getPapel());
    }

    private static int paraId(long id) {
        return id < 0 || id > Integer.MAX_VALUE ? 0 : (int) id;
    }

    private static void apagar(char[] senha) {
        if (senha != null) {
            Arrays.fill(senha, '\0');
        }
    }
}

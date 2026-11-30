package coreerp.lgpd.remoto;

import coreerp.lgpd.ClienteAnonimizadoDTO;
import coreerp.lgpd.LgpdRemoto;
import coreerp.lgpd.service.AnonimizacaoService;

/**
 * A anonimização de clientes pela rede (implementa o {@link LgpdRemoto} do {@code shared}).
 */
public class LgpdRemotoImpl implements LgpdRemoto {

    private final AnonimizacaoService anonimizacao;

    /**
     * Cria a implementação.
     *
     * @param anonimizacao a anonimização
     */
    public LgpdRemotoImpl(AnonimizacaoService anonimizacao) {
        this.anonimizacao = anonimizacao;
    }

    @Override
    public ClienteAnonimizadoDTO anonimizarCliente(int idCliente, int idFuncionario) {
        return anonimizacao.anonimizar(idCliente, idFuncionario);
    }
}

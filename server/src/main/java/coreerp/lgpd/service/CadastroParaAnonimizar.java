package coreerp.lgpd.service;

/**
 * O que a anonimização precisa do cadastro de clientes (M04). O servidor liga ao DAO dos clientes.
 *
 * <p>A gravação não pode passar pelas validações do cadastro: o CPF anônimo não tem dígitos
 * verificadores válidos de propósito, e o cliente fica sem telefone.</p>
 */
public interface CadastroParaAnonimizar {

    /**
     * Lê os dados pessoais de um cliente.
     *
     * @param idCliente o cliente
     * @return os dados, ou {@code null} se o cliente não existir
     */
    DadosPessoais ler(int idCliente);

    /**
     * Troca os dados pessoais de um cliente, numa transação só.
     *
     * @param idCliente o cliente
     * @param anonimos  os dados novos (os endereços pelo mesmo identificador)
     */
    void substituir(int idCliente, DadosPessoais anonimos);
}

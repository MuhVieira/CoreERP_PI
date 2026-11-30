package coreerp.cliente;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos clientes (M04) para as estações, implementado no servidor.
 *
 * <p>A tela de clientes lista por aqui, e o novo pedido identifica o cliente pelo telefone (RF11,
 * RN09), cadastra o cliente novo e adiciona o endereço da entrega. As regras ficam no servidor;
 * quando uma delas impede a chamada, chega uma {@link RegraDeNegocioException} com a mensagem
 * para mostrar ao operador.</p>
 */
public interface ClienteRemoto extends Remote {

    /**
     * Lista os clientes cadastrados, em ordem alfabética, com o resumo dos pedidos de cada um.
     *
     * @return os clientes, ou uma lista vazia
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<ClienteDTO> listarClientes() throws RemoteException;

    /**
     * Cadastra um cliente novo, com um telefone e sem endereço (o endereço entra quando o pedido
     * for de entrega, por {@link #adicionarEndereco}).
     *
     * @param novo o nome, o CPF ou CNPJ e o telefone
     * @return o cliente gravado, já com o identificador
     * @throws RegraDeNegocioException se faltar algum dado, se o CPF/CNPJ ou o telefone não forem
     *                                 válidos, se o CPF/CNPJ já estiver cadastrado ou se o telefone
     *                                 já for de outro cliente (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ClienteDTO cadastrar(NovoClienteDTO novo) throws RemoteException;

    /**
     * Adiciona um endereço a um cliente já cadastrado.
     *
     * @param idCliente o identificador do cliente
     * @param endereco  o endereço novo
     * @return o endereço gravado, já com o identificador, para usar no pedido
     * @throws RegraDeNegocioException se o cliente não existir ou se algum campo do endereço estiver
     *                                 errado ou faltando (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    EnderecoDTO adicionarEndereco(int idCliente, NovoEnderecoDTO endereco) throws RemoteException;

    /**
     * Altera o nome, o documento, os telefones e tira endereços do cadastro do cliente (RF11). Fica no
     * log de auditoria com quem fez.
     *
     * @param idQuemFaz o usuário logado (qualquer papel)
     * @param idCliente o cliente
     * @param dados     o cadastro novo
     * @return o cliente como ficou
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se o
     *                         cliente não existir ou foi anonimizado, se faltar o nome ou os telefones, se
     *                         o documento ou um telefone não forem válidos ou já forem de outro cliente,
     *                         ou se um endereço removido já foi usado em pedido
     */
    ClienteDTO alterarCliente(long idQuemFaz, int idCliente, AlteracaoDoClienteDTO dados) throws RemoteException;

    /**
     * Exclui o cliente que ainda não tem pedido (cadastro feito por engano). Cliente com pedidos não
     * sai: para apagar os dados pessoais, existe a anonimização (LGPD).
     *
     * @param idQuemFaz o usuário logado, que precisa ser Administrativo ou Super Admin
     * @param idCliente o cliente
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException} avisa se
     *                         quem faz não puder, se o cliente não existir ou se ele tiver pedidos
     */
    void excluirCliente(long idQuemFaz, int idCliente) throws RemoteException;
}

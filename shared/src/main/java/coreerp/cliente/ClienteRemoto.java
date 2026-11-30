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
}

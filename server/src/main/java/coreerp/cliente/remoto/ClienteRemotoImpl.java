package coreerp.cliente.remoto;

import coreerp.cliente.ClienteDTO;
import coreerp.cliente.ClienteRemoto;
import coreerp.cliente.EnderecoDTO;
import coreerp.cliente.NovoClienteDTO;
import coreerp.cliente.NovoEnderecoDTO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.cliente.service.ClienteService;
import coreerp.comum.Documentos;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Os clientes que as estações usam pela rede (implementa o {@link ClienteRemoto} do
 * {@code shared}).
 *
 * <p>As regras do cadastro são as do {@link ClienteService} do M04: aqui só se monta a entidade a
 * partir do DTO e se devolve o DTO com o resumo dos pedidos, calculado pelos pedidos gravados
 * (M05), sem contar os cancelados.</p>
 */
public class ClienteRemotoImpl implements ClienteRemoto {

    private static final Comparator<Object> ALFABETICA = Collator.getInstance(Locale.of("pt", "BR"));

    private final ClienteService clientes;
    private final Supplier<List<Pedido>> pedidos;
    private final Clock relogio;

    /**
     * Cria a implementação com o service do M04 e os pedidos para o resumo de cada cliente.
     *
     * @param clientes as regras do cadastro de clientes
     * @param pedidos  de onde vêm os pedidos gravados, lidos a cada listagem
     * @param relogio  de onde vem a data de hoje, para contar os pedidos dos últimos 12 meses
     */
    public ClienteRemotoImpl(ClienteService clientes, Supplier<List<Pedido>> pedidos, Clock relogio) {
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    @Override
    public List<ClienteDTO> listarClientes() {
        Map<Integer, List<Pedido>> porCliente = pedidos.get().stream()
                .filter(p -> p.getStatusPedido() != StatusPedido.CANCELADO)
                .collect(Collectors.groupingBy(p -> p.getCliente().getIdCliente()));
        LocalDateTime umAnoAtras = LocalDateTime.now(relogio).minusMonths(12);
        return clientes.listarTodos().stream()
                .map(c -> paraDTO(c, porCliente.getOrDefault(c.getIdCliente(), List.of()), umAnoAtras))
                .sorted(Comparator.comparing(ClienteDTO::nome, ALFABETICA).thenComparingInt(ClienteDTO::id))
                .toList();
    }

    @Override
    public ClienteDTO cadastrar(NovoClienteDTO novo) {
        if (novo == null) {
            throw new RegraDeNegocioException("O cliente não foi informado.");
        }
        String problemaNoTelefone = Documentos.problemaNoTelefone(novo.telefone());
        if (problemaNoTelefone != null) {
            throw new RegraDeNegocioException(problemaNoTelefone);
        }
        Cliente cliente = new Cliente(novo.nome(), novo.cpfCnpj(), null);
        cliente.adicionarTelefone(new TelefoneCliente(novo.telefone()));
        clientes.salvar(cliente);
        return paraDTO(cliente, List.of(), LocalDateTime.now(relogio));
    }

    @Override
    public EnderecoDTO adicionarEndereco(int idCliente, NovoEnderecoDTO endereco) {
        if (endereco == null) {
            throw new RegraDeNegocioException("O endereço não foi informado.");
        }
        Cliente cliente = buscar(idCliente);
        Set<Integer> jaTinha = new HashSet<>();
        for (Endereco e : cliente.getEnderecos()) {
            jaTinha.add(e.getIdEndereco());
        }
        Endereco novo = new Endereco(endereco.cep(), endereco.rua(), endereco.numero(),
                endereco.complemento(), endereco.bairro(), endereco.cidade(), endereco.uf());
        cliente.adicionarEndereco(novo);
        try {
            clientes.atualizar(cliente);
        } catch (RuntimeException recusado) {
            cliente.removerEndereco(novo);
            throw recusado;
        }
        return buscar(idCliente).getEnderecos().stream()
                .filter(e -> !jaTinha.contains(e.getIdEndereco()))
                .max(Comparator.comparingInt(Endereco::getIdEndereco))
                .map(ClienteRemotoImpl::paraDTO)
                .orElseThrow(() -> new IllegalStateException("O endereço novo não foi gravado."));
    }

    private Cliente buscar(int idCliente) {
        Cliente cliente = clientes.buscarPorId(idCliente);
        if (cliente == null) {
            throw new RegraDeNegocioException("O cliente #" + idCliente + " não foi encontrado.");
        }
        return cliente;
    }

    /**
     * Converte o cliente para o formato da rede, com o resumo dos pedidos dele.
     *
     * @param cliente    o cliente lido do banco, com os endereços e os telefones
     * @param doCliente  os pedidos do cliente, já sem os cancelados
     * @param umAnoAtras a partir de quando um pedido conta como dos últimos 12 meses
     * @return o cliente com os telefones, os endereços e o resumo
     */
    static ClienteDTO paraDTO(Cliente cliente, List<Pedido> doCliente, LocalDateTime umAnoAtras) {
        LocalDateTime ultimo = null;
        int recentes = 0;
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (Pedido pedido : doCliente) {
            LocalDateTime quando = pedido.getDataHoraPedido();
            if (ultimo == null || quando.isAfter(ultimo)) {
                ultimo = quando;
            }
            if (!quando.isBefore(umAnoAtras)) {
                recentes++;
            }
            total = total.add(pedido.calcularTotal());
        }
        return new ClienteDTO(cliente.getIdCliente(), cliente.getNome(), cliente.getCpfCnpj(),
                cliente.getTelefones().stream().map(TelefoneCliente::getTelefone).toList(),
                cliente.getEnderecos().stream().map(ClienteRemotoImpl::paraDTO).toList(),
                doCliente.size(), recentes, ultimo, total);
    }

    private static EnderecoDTO paraDTO(Endereco e) {
        return new EnderecoDTO(e.getIdEndereco(), e.getCep(), e.getRua(), e.getNumero(), e.getComplemento(),
                e.getBairro(), e.getCidade(), e.getUf());
    }
}

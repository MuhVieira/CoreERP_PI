package coreerp.cliente.service;

import coreerp.cliente.dao.ClienteDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.comum.Documentos;
import coreerp.comum.RegraDeNegocioException;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Regras de negócio do cadastro de clientes.
 *
 * Toda alteração de cliente passa por aqui antes de chegar ao {@link ClienteDAO}.
 * O CPF/CNPJ, o CEP e os telefones podem chegar com pontos, traços e parênteses:
 * o service guarda só os dígitos, no formato que o banco exige. Qualquer regra não
 * cumprida gera {@link RegraDeNegocioException}, com uma mensagem pronta para mostrar
 * ao usuário.
 */
public class ClienteService {

    private static final int TAMANHO_MAXIMO_NOME = 120;
    private static final int TAMANHO_MAXIMO_RUA = 120;
    private static final int TAMANHO_MAXIMO_NUMERO = 10;
    private static final int TAMANHO_MAXIMO_COMPLEMENTO = 80;
    private static final int TAMANHO_MAXIMO_BAIRRO = 80;
    private static final int TAMANHO_MAXIMO_CIDADE = 80;

    private final ClienteDAO clienteDAO;

    /**
     * Cria o service usando o DAO informado para guardar e buscar os clientes.
     *
     * @param clienteDAO o DAO de clientes (em memória ou no banco)
     */
    public ClienteService(ClienteDAO clienteDAO) {
        this.clienteDAO = clienteDAO;
    }

    /**
     * Cadastra um cliente novo, depois de validar os dados, os endereços e os telefones.
     *
     * @param cliente o cliente a cadastrar
     * @throws RegraDeNegocioException se os dados forem inválidos, se o CPF/CNPJ já estiver cadastrado
     *                                 ou se algum telefone já for de outro cliente
     */
    public void salvar(Cliente cliente) {
        validar(cliente);
        if (clienteDAO.buscarPorDocumento(cliente.getCpfCnpj()) != null) {
            throw new RegraDeNegocioException("Já existe um cliente cadastrado com este CPF/CNPJ.");
        }
        conferirTelefonesDeOutrosClientes(cliente);
        clienteDAO.salvar(cliente);
    }

    /**
     * Atualiza um cliente já cadastrado, depois de validar os dados, os endereços e os telefones.
     *
     * @param cliente o cliente com os dados novos
     * @throws RegraDeNegocioException se o cliente não existir, se os dados forem inválidos
     *                                 ou se o novo CPF/CNPJ ou algum telefone já for de outro cliente
     */
    public void atualizar(Cliente cliente) {
        validar(cliente);
        if (clienteDAO.buscarPorId(cliente.getIdCliente()) == null) {
            throw new RegraDeNegocioException("Cliente com ID " + cliente.getIdCliente() + " não foi encontrado.");
        }
        Cliente mesmoDocumento = clienteDAO.buscarPorDocumento(cliente.getCpfCnpj());
        if (mesmoDocumento != null && mesmoDocumento.getIdCliente() != cliente.getIdCliente()) {
            throw new RegraDeNegocioException("Já existe outro cliente cadastrado com este CPF/CNPJ.");
        }
        conferirTelefonesDeOutrosClientes(cliente);
        clienteDAO.atualizar(cliente);
    }

    /**
     * Exclui um cliente cadastrado, com os endereços e os telefones dele.
     *
     * @param idCliente o identificador do cliente
     * @throws RegraDeNegocioException se o cliente não existir ou se já tiver pedidos
     */
    public void deletar(int idCliente) {
        if (clienteDAO.buscarPorId(idCliente) == null) {
            throw new RegraDeNegocioException("Cliente com ID " + idCliente + " não foi encontrado.");
        }
        clienteDAO.deletar(idCliente);
    }

    /**
     * Busca um cliente pelo identificador.
     *
     * @param idCliente o identificador do cliente
     * @return o cliente encontrado, ou {@code null} se não existir
     */
    public Cliente buscarPorId(int idCliente) {
        return clienteDAO.buscarPorId(idCliente);
    }

    /**
     * Busca um cliente pelo CPF ou CNPJ, com ou sem pontuação.
     *
     * @param documento o CPF ou CNPJ
     * @return o cliente encontrado, ou {@code null} se não existir ou se o documento estiver vazio
     */
    public Cliente buscarPorDocumento(String documento) {
        String digitos = somenteDigitos(documento);
        return digitos.isEmpty() ? null : clienteDAO.buscarPorDocumento(digitos);
    }

    /**
     * Lista todos os clientes cadastrados.
     *
     * @return os clientes, na ordem em que foram cadastrados
     */
    public List<Cliente> listarTodos() {
        return clienteDAO.listarTodos();
    }

    /**
     * Confere os dados do cliente e deixa o CPF/CNPJ, os endereços e os telefones
     * no formato do banco. O CPF e o CNPJ são conferidos pelos dígitos verificadores
     * ({@link Documentos#problemaNoCpfOuCnpj}).
     *
     * @param cliente o cliente a conferir
     * @throws RegraDeNegocioException na primeira regra que não for cumprida
     */
    private void validar(Cliente cliente) {
        if (cliente == null) {
            throw new RegraDeNegocioException("O cliente não foi informado.");
        }
        cliente.setNome(obrigatorio(cliente.getNome(), "Nome", TAMANHO_MAXIMO_NOME));

        String problemaNoDocumento = Documentos.problemaNoCpfOuCnpj(cliente.getCpfCnpj());
        if (problemaNoDocumento != null) {
            throw new RegraDeNegocioException(problemaNoDocumento);
        }
        cliente.setCpfCnpj(somenteDigitos(cliente.getCpfCnpj()));

        LocalDate nascimento = cliente.getDataNascimento();
        if (nascimento != null && nascimento.isAfter(LocalDate.now())) {
            throw new RegraDeNegocioException("A data de nascimento não pode ser no futuro.");
        }

        for (Endereco endereco : cliente.getEnderecos()) {
            validarEndereco(endereco);
        }
        validarTelefones(cliente);
    }

    /**
     * Confere um endereço: CEP com 8 dígitos, UF com 2 letras e os campos obrigatórios
     * dentro do tamanho do banco. O complemento é opcional: vazio vira {@code null}.
     *
     * @param endereco o endereço a conferir
     * @throws RegraDeNegocioException na primeira regra que não for cumprida
     */
    private void validarEndereco(Endereco endereco) {
        String cep = somenteDigitos(endereco.getCep());
        if (cep.length() != 8) {
            throw new RegraDeNegocioException("O CEP \"" + endereco.getCep() + "\" deve ter 8 dígitos.");
        }
        endereco.setCep(cep);

        endereco.setRua(obrigatorio(endereco.getRua(), "Rua", TAMANHO_MAXIMO_RUA));
        endereco.setNumero(obrigatorio(endereco.getNumero(), "Número", TAMANHO_MAXIMO_NUMERO));
        endereco.setBairro(obrigatorio(endereco.getBairro(), "Bairro", TAMANHO_MAXIMO_BAIRRO));
        endereco.setCidade(obrigatorio(endereco.getCidade(), "Cidade", TAMANHO_MAXIMO_CIDADE));

        String complemento = endereco.getComplemento();
        if (complemento == null || complemento.isBlank()) {
            endereco.setComplemento(null);
        } else {
            endereco.setComplemento(obrigatorio(complemento, "Complemento", TAMANHO_MAXIMO_COMPLEMENTO));
        }

        String uf = endereco.getUf() == null ? "" : endereco.getUf().trim().toUpperCase();
        if (!uf.matches("[A-Z]{2}")) {
            throw new RegraDeNegocioException("A UF \"" + endereco.getUf() + "\" deve ter 2 letras, como SP.");
        }
        endereco.setUf(uf);
    }

    /**
     * Confere cada telefone pelas regras do {@link Documentos} (DDD sem zero, celular com 11
     * dígitos começando com 9, fixo com 10 começando com 2 a 5) e que nenhum se repete.
     *
     * @param cliente o cliente cujos telefones serão conferidos
     * @throws RegraDeNegocioException no primeiro telefone inválido
     */
    private void validarTelefones(Cliente cliente) {
        Set<String> jaUsados = new HashSet<>();
        for (TelefoneCliente telefone : cliente.getTelefones()) {
            String problema = Documentos.problemaNoTelefone(telefone.getTelefone());
            if (problema != null) {
                throw new RegraDeNegocioException(problema);
            }
            String numero = somenteDigitos(telefone.getTelefone());
            if (!jaUsados.add(numero)) {
                throw new RegraDeNegocioException("O telefone \"" + telefone.getTelefone() + "\" aparece mais de uma vez.");
            }
            telefone.setTelefone(numero);
        }
    }

    /**
     * Confere que nenhum telefone do cliente já é de outro cliente: o telefone identifica o
     * cliente recorrente (RN09), então quem liga de um número já cadastrado é aquele cliente, e
     * não um cadastro novo (CT01).
     *
     * @param cliente o cliente, com os telefones já só com os dígitos
     * @throws RegraDeNegocioException no primeiro telefone que já é de outro cliente
     */
    private void conferirTelefonesDeOutrosClientes(Cliente cliente) {
        Set<String> meus = new HashSet<>();
        for (TelefoneCliente telefone : cliente.getTelefones()) {
            meus.add(telefone.getTelefone());
        }
        if (meus.isEmpty()) {
            return;
        }
        for (Cliente outro : clienteDAO.listarTodos()) {
            if (outro.getIdCliente() == cliente.getIdCliente()) {
                continue;
            }
            for (TelefoneCliente telefone : outro.getTelefones()) {
                if (meus.contains(telefone.getTelefone())) {
                    throw new RegraDeNegocioException("O telefone " + Documentos.telefoneFormatado(telefone.getTelefone())
                            + " já é do cliente " + outro.getNome() + ".");
                }
            }
        }
    }

    /**
     * Confere um texto obrigatório: não pode estar vazio nem passar do tamanho do banco.
     *
     * @param valor  o texto informado
     * @param campo  o nome do campo na tela, para a mensagem de erro
     * @param maximo o tamanho máximo da coluna no banco
     * @return o texto sem os espaços das pontas
     * @throws RegraDeNegocioException se o texto estiver vazio ou for longo demais
     */
    private static String obrigatorio(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" é obrigatório.");
        }
        String limpo = valor.trim();
        if (limpo.length() > maximo) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" pode ter no máximo " + maximo + " caracteres.");
        }
        return limpo;
    }

    /**
     * Tira tudo o que não é dígito, como pontos, traços, barras e parênteses.
     *
     * @param texto o texto original, que pode ser {@code null}
     * @return só os dígitos, ou texto vazio
     */
    private static String somenteDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }
}

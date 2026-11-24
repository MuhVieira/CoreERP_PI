package coreerp.fornecedor.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.dao.FornecedorDAO;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.fornecedor.model.TelefoneFornecedor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Regras de negócio do cadastro de fornecedores.
 *
 * Toda alteração de fornecedor passa por aqui antes de chegar ao {@link FornecedorDAO}.
 * O CPF/CNPJ e os telefones podem chegar com pontos, traços e parênteses: o service
 * guarda só os dígitos, no formato que o banco exige. Qualquer regra não cumprida gera
 * {@link RegraDeNegocioException}, com uma mensagem pronta para mostrar ao usuário.
 */
public class FornecedorService {

    private static final int TAMANHO_MAXIMO_NOME = 120;
    private static final int TAMANHO_MAXIMO_EMAIL = 150;

    private final FornecedorDAO fornecedorDAO;

    /**
     * Cria o service usando o DAO informado para guardar e buscar os fornecedores.
     *
     * @param fornecedorDAO o DAO de fornecedores (em memória ou no banco)
     */
    public FornecedorService(FornecedorDAO fornecedorDAO) {
        this.fornecedorDAO = fornecedorDAO;
    }

    /**
     * Cadastra um fornecedor novo, depois de validar os dados e os telefones.
     *
     * @param fornecedor o fornecedor a cadastrar
     * @throws RegraDeNegocioException se os dados forem inválidos ou se o CPF/CNPJ já estiver cadastrado
     */
    public void salvar(Fornecedor fornecedor) {
        validar(fornecedor);
        if (fornecedorDAO.buscarPorDocumento(fornecedor.getCpfCnpj()) != null) {
            throw new RegraDeNegocioException("Já existe um fornecedor cadastrado com este CPF/CNPJ.");
        }
        fornecedorDAO.salvar(fornecedor);
    }

    /**
     * Atualiza um fornecedor já cadastrado, depois de validar os dados e os telefones.
     *
     * @param fornecedor o fornecedor com os dados novos
     * @throws RegraDeNegocioException se o fornecedor não existir, se os dados forem inválidos
     *                                 ou se o novo CPF/CNPJ já for de outro fornecedor
     */
    public void atualizar(Fornecedor fornecedor) {
        validar(fornecedor);
        if (fornecedorDAO.buscarPorId(fornecedor.getIdFornecedor()) == null) {
            throw new RegraDeNegocioException("Fornecedor com ID " + fornecedor.getIdFornecedor() + " não foi encontrado.");
        }
        Fornecedor mesmoDocumento = fornecedorDAO.buscarPorDocumento(fornecedor.getCpfCnpj());
        if (mesmoDocumento != null && mesmoDocumento.getIdFornecedor() != fornecedor.getIdFornecedor()) {
            throw new RegraDeNegocioException("Já existe outro fornecedor cadastrado com este CPF/CNPJ.");
        }
        fornecedorDAO.atualizar(fornecedor);
    }

    /**
     * Exclui um fornecedor cadastrado e os telefones dele.
     *
     * @param idFornecedor o identificador do fornecedor
     * @throws RegraDeNegocioException se o fornecedor não existir
     */
    public void deletar(int idFornecedor) {
        if (fornecedorDAO.buscarPorId(idFornecedor) == null) {
            throw new RegraDeNegocioException("Fornecedor com ID " + idFornecedor + " não foi encontrado.");
        }
        fornecedorDAO.deletar(idFornecedor);
    }

    /**
     * Busca um fornecedor pelo identificador.
     *
     * @param idFornecedor o identificador do fornecedor
     * @return o fornecedor encontrado, ou {@code null} se não existir
     */
    public Fornecedor buscarPorId(int idFornecedor) {
        return fornecedorDAO.buscarPorId(idFornecedor);
    }

    /**
     * Busca um fornecedor pelo CPF ou CNPJ, com ou sem pontuação.
     *
     * @param documento o CPF ou CNPJ
     * @return o fornecedor encontrado, ou {@code null} se não existir ou se o documento estiver vazio
     */
    public Fornecedor buscarPorDocumento(String documento) {
        String digitos = somenteDigitos(documento);
        return digitos.isEmpty() ? null : fornecedorDAO.buscarPorDocumento(digitos);
    }

    /**
     * Lista todos os fornecedores cadastrados.
     *
     * @return os fornecedores, na ordem em que foram cadastrados
     */
    public List<Fornecedor> listarTodos() {
        return fornecedorDAO.listarTodos();
    }

    /**
     * Confere os dados do fornecedor e deixa o CPF/CNPJ, o e-mail e os telefones
     * no formato do banco.
     *
     * @param fornecedor o fornecedor a conferir
     * @throws RegraDeNegocioException na primeira regra que não for cumprida
     */
    private void validar(Fornecedor fornecedor) {
        if (fornecedor == null) {
            throw new RegraDeNegocioException("O fornecedor não foi informado.");
        }
        if (fornecedor.getNome() == null || fornecedor.getNome().isBlank()) {
            throw new RegraDeNegocioException("O nome do fornecedor não pode estar vazio.");
        }
        fornecedor.setNome(fornecedor.getNome().trim());
        if (fornecedor.getNome().length() > TAMANHO_MAXIMO_NOME) {
            throw new RegraDeNegocioException("O nome do fornecedor pode ter no máximo " + TAMANHO_MAXIMO_NOME + " caracteres.");
        }

        String documento = somenteDigitos(fornecedor.getCpfCnpj());
        if (documento.length() != 11 && documento.length() != 14) {
            throw new RegraDeNegocioException("Informe um CPF (11 dígitos) ou um CNPJ (14 dígitos).");
        }
        fornecedor.setCpfCnpj(documento);

        validarEmail(fornecedor);
        validarTelefones(fornecedor);
    }

    /**
     * Confere o e-mail, que é opcional: vazio vira {@code null}.
     *
     * @param fornecedor o fornecedor cujo e-mail será conferido
     * @throws RegraDeNegocioException se o e-mail for inválido ou longo demais
     */
    private void validarEmail(Fornecedor fornecedor) {
        String email = fornecedor.getEmail();
        if (email == null || email.isBlank()) {
            fornecedor.setEmail(null);
            return;
        }
        email = email.trim();
        if (email.length() > TAMANHO_MAXIMO_EMAIL) {
            throw new RegraDeNegocioException("O e-mail do fornecedor pode ter no máximo " + TAMANHO_MAXIMO_EMAIL + " caracteres.");
        }
        int arroba = email.indexOf('@');
        if (arroba <= 0 || arroba == email.length() - 1 || email.contains(" ")) {
            throw new RegraDeNegocioException("O e-mail \"" + email + "\" não é válido.");
        }
        fornecedor.setEmail(email);
    }

    /**
     * Confere cada telefone: 10 ou 11 dígitos com o DDD e nenhum repetido.
     *
     * @param fornecedor o fornecedor cujos telefones serão conferidos
     * @throws RegraDeNegocioException no primeiro telefone inválido
     */
    private void validarTelefones(Fornecedor fornecedor) {
        Set<String> jaUsados = new HashSet<>();
        for (TelefoneFornecedor telefone : fornecedor.getTelefones()) {
            String numero = somenteDigitos(telefone.getTelefone());
            if (numero.length() != 10 && numero.length() != 11) {
                throw new RegraDeNegocioException("O telefone \"" + telefone.getTelefone()
                        + "\" deve ter o DDD e 8 ou 9 dígitos.");
            }
            if (!jaUsados.add(numero)) {
                throw new RegraDeNegocioException("O telefone \"" + telefone.getTelefone() + "\" aparece mais de uma vez.");
            }
            telefone.setTelefone(numero);
        }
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

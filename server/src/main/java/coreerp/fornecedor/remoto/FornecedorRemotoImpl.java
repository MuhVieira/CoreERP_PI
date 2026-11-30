package coreerp.fornecedor.remoto;

import coreerp.comum.Documentos;
import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.FornecedorDTO;
import coreerp.fornecedor.FornecedorRemoto;
import coreerp.fornecedor.NovoFornecedorDTO;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.fornecedor.model.TelefoneFornecedor;
import coreerp.fornecedor.service.FornecedorService;
import coreerp.insumo.enums.TipoMovimentacao;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.ConferenciaDePapel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Os fornecedores pela rede. As compras de cada um vêm das entradas de compra do estoque
 * ({@code movimentacao_estoque} com o tipo {@code ENTRADA_COMPRA}), que guardam o fornecedor e o
 * custo pago. Só a gestão cadastra, altera e exclui; a alteração e a exclusão vão para o log de
 * auditoria, e só sai o fornecedor que ainda não tem compra registrada.
 */
public class FornecedorRemotoImpl implements FornecedorRemoto {

    private static final LocalDateTime DESDE_SEMPRE = LocalDate.of(2000, 1, 1).atStartOfDay();

    private final FornecedorService fornecedores;
    private final Function<LocalDateTime, List<MovimentacaoEstoque>> movimentacoesDesde;
    private final ConferenciaDePapel papeis;
    private final Clock relogio;
    private final BiConsumer<Integer, String> auditoria;

    /**
     * Monta os fornecedores pela rede.
     *
     * @param fornecedores       o cadastro (M03)
     * @param movimentacoesDesde as movimentações do estoque a partir de um momento
     * @param papeis             a conferência de quem pode cadastrar, alterar e excluir
     * @param relogio            de onde vem o mês corrente
     * @param auditoria          grava no log quem fez (identificador do funcionário) e o que fez
     */
    public FornecedorRemotoImpl(FornecedorService fornecedores,
                                Function<LocalDateTime, List<MovimentacaoEstoque>> movimentacoesDesde,
                                ConferenciaDePapel papeis, Clock relogio, BiConsumer<Integer, String> auditoria) {
        this.fornecedores = fornecedores;
        this.movimentacoesDesde = movimentacoesDesde;
        this.papeis = papeis;
        this.relogio = relogio;
        this.auditoria = auditoria;
    }

    @Override
    public List<FornecedorDTO> listarFornecedores() {
        List<MovimentacaoEstoque> compras = compras();
        LocalDateTime inicioDoMes = inicioDoMes();
        return fornecedores.listarTodos().stream()
                .map(f -> paraDTO(f, compras, inicioDoMes))
                .sorted(Comparator.comparing(FornecedorDTO::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public FornecedorDTO cadastrarFornecedor(long idQuemFaz, NovoFornecedorDTO novo) {
        papeis.gestao(idQuemFaz, "cadastrar fornecedores");
        conferir(novo);
        Fornecedor fornecedor = new Fornecedor(nome(novo), Documentos.digitos(novo.cpfCnpj()), email(novo));
        for (String telefone : novo.telefones()) {
            fornecedor.adicionarTelefone(new TelefoneFornecedor(Documentos.digitos(telefone)));
        }
        fornecedores.salvar(fornecedor);
        return paraDTO(fornecedor, List.of(), inicioDoMes());
    }

    @Override
    public FornecedorDTO alterarFornecedor(long idQuemFaz, int idFornecedor, NovoFornecedorDTO dados) {
        Funcionario quem = papeis.gestao(idQuemFaz, "alterar fornecedores");
        Fornecedor fornecedor = buscar(idFornecedor);
        conferir(dados);
        String antes = fornecedor.getNome();
        fornecedor.setNome(nome(dados));
        fornecedor.setCpfCnpj(Documentos.digitos(dados.cpfCnpj()));
        fornecedor.setEmail(email(dados));
        Set<String> ficam = new LinkedHashSet<>();
        for (String telefone : dados.telefones()) {
            ficam.add(Documentos.digitos(telefone));
        }
        Set<String> jaTem = new HashSet<>();
        for (TelefoneFornecedor t : new ArrayList<>(fornecedor.getTelefones())) {
            String numero = Documentos.digitos(t.getTelefone());
            if (ficam.contains(numero)) {
                jaTem.add(numero);
            } else {
                fornecedor.removerTelefone(t);
            }
        }
        for (String numero : ficam) {
            if (!jaTem.contains(numero)) {
                fornecedor.adicionarTelefone(new TelefoneFornecedor(numero));
            }
        }
        fornecedores.atualizar(fornecedor);
        int telefones = fornecedor.getTelefones().size();
        auditoria.accept(quem.getIdFuncionario(), "Alterou o fornecedor " + antes
                + (antes.equals(fornecedor.getNome()) ? "" : " (agora " + fornecedor.getNome() + ")") + ": "
                + telefones + (telefones == 1 ? " telefone" : " telefones")
                + (fornecedor.getEmail() == null ? ", sem e-mail" : ", e-mail " + fornecedor.getEmail()));
        return paraDTO(buscar(idFornecedor), compras(), inicioDoMes());
    }

    @Override
    public void excluirFornecedor(long idQuemFaz, int idFornecedor) {
        Funcionario quem = papeis.gestao(idQuemFaz, "excluir fornecedores");
        Fornecedor fornecedor = buscar(idFornecedor);
        long compras = movimentacoesDesde.apply(DESDE_SEMPRE).stream()
                .filter(m -> m.getIdFornecedor() != null && m.getIdFornecedor() == idFornecedor)
                .count();
        if (compras > 0) {
            throw new RegraDeNegocioException(fornecedor.getNome() + " tem " + compras
                    + (compras == 1 ? " compra registrada" : " compras registradas") + " no estoque e não pode ser "
                    + "excluído: o histórico das compras aponta para ele.");
        }
        fornecedores.deletar(idFornecedor);
        auditoria.accept(quem.getIdFuncionario(), "Excluiu o fornecedor " + fornecedor.getNome() + " (sem compras)");
    }

    private Fornecedor buscar(int idFornecedor) {
        Fornecedor fornecedor = fornecedores.buscarPorId(idFornecedor);
        if (fornecedor == null) {
            throw new RegraDeNegocioException("O fornecedor #" + idFornecedor + " não foi encontrado.");
        }
        return fornecedor;
    }

    private List<MovimentacaoEstoque> compras() {
        return movimentacoesDesde.apply(DESDE_SEMPRE).stream()
                .filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA_COMPRA && m.getIdFornecedor() != null)
                .toList();
    }

    private LocalDateTime inicioDoMes() {
        return LocalDate.now(relogio).withDayOfMonth(1).atStartOfDay();
    }

    /**
     * Confere o que veio da tela: os dados, o CPF ou o CNPJ pelo dígito verificador e cada telefone
     * pelo DDD. O resto (nome, e-mail, documento repetido) o {@link FornecedorService} confere.
     *
     * @param dados o que veio da tela
     * @throws RegraDeNegocioException na primeira coisa errada
     */
    private static void conferir(NovoFornecedorDTO dados) {
        if (dados == null) {
            throw new RegraDeNegocioException("Os dados do fornecedor não foram informados.");
        }
        String problema = Documentos.problemaNoCpfOuCnpj(dados.cpfCnpj());
        if (problema != null) {
            throw new RegraDeNegocioException(problema);
        }
        for (String telefone : dados.telefones()) {
            String problemaNoTelefone = Documentos.problemaNoTelefone(telefone);
            if (problemaNoTelefone != null) {
                throw new RegraDeNegocioException(problemaNoTelefone);
            }
        }
    }

    private static String nome(NovoFornecedorDTO dados) {
        return dados.nome() == null ? null : dados.nome().trim();
    }

    private static String email(NovoFornecedorDTO dados) {
        return dados.email() == null || dados.email().isBlank() ? null : dados.email().trim();
    }

    /**
     * Monta o que a tela mostra de um fornecedor.
     *
     * @param f           o fornecedor do banco
     * @param compras     as entradas de compra de todos os fornecedores
     * @param inicioDoMes o começo do mês corrente
     * @return o fornecedor com os insumos, o total do mês e a última compra
     */
    static FornecedorDTO paraDTO(Fornecedor f, List<MovimentacaoEstoque> compras, LocalDateTime inicioDoMes) {
        TreeSet<String> insumos = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        BigDecimal noMes = BigDecimal.ZERO;
        LocalDateTime ultima = null;
        for (MovimentacaoEstoque m : compras) {
            if (m.getIdFornecedor() != f.getIdFornecedor()) {
                continue;
            }
            insumos.add(m.getInsumo().getNome());
            if (!m.getDataHora().isBefore(inicioDoMes) && m.getCustoUnitario() != null) {
                noMes = noMes.add(m.getQuantidade().multiply(m.getCustoUnitario()));
            }
            if (ultima == null || m.getDataHora().isAfter(ultima)) {
                ultima = m.getDataHora();
            }
        }
        List<String> telefones = new ArrayList<>();
        for (TelefoneFornecedor t : f.getTelefones()) {
            telefones.add(t.getTelefone());
        }
        return new FornecedorDTO(f.getIdFornecedor(), f.getNome(), f.getCpfCnpj(), f.getEmail(), telefones,
                List.copyOf(insumos), noMes.setScale(2, RoundingMode.HALF_UP), ultima);
    }
}

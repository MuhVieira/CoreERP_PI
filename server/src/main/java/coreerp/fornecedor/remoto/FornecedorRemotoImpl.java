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
import coreerp.usuario.service.ConferenciaDePapel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * Os fornecedores pela rede. As compras de cada um vêm das entradas de compra do estoque
 * ({@code movimentacao_estoque} com o tipo {@code ENTRADA_COMPRA}), que guardam o fornecedor e o
 * custo pago.
 */
public class FornecedorRemotoImpl implements FornecedorRemoto {

    private static final LocalDateTime DESDE_SEMPRE = LocalDate.of(2000, 1, 1).atStartOfDay();

    private final FornecedorService fornecedores;
    private final Function<LocalDateTime, List<MovimentacaoEstoque>> movimentacoesDesde;
    private final ConferenciaDePapel papeis;
    private final Clock relogio;

    /**
     * Monta os fornecedores pela rede.
     *
     * @param fornecedores       o cadastro (M03)
     * @param movimentacoesDesde as movimentações do estoque a partir de um momento
     * @param papeis             a conferência de quem pode cadastrar
     * @param relogio            de onde vem o mês corrente
     */
    public FornecedorRemotoImpl(FornecedorService fornecedores,
                                Function<LocalDateTime, List<MovimentacaoEstoque>> movimentacoesDesde,
                                ConferenciaDePapel papeis, Clock relogio) {
        this.fornecedores = fornecedores;
        this.movimentacoesDesde = movimentacoesDesde;
        this.papeis = papeis;
        this.relogio = relogio;
    }

    @Override
    public List<FornecedorDTO> listarFornecedores() {
        List<MovimentacaoEstoque> compras = movimentacoesDesde.apply(DESDE_SEMPRE).stream()
                .filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA_COMPRA && m.getIdFornecedor() != null)
                .toList();
        LocalDateTime inicioDoMes = LocalDate.now(relogio).withDayOfMonth(1).atStartOfDay();
        return fornecedores.listarTodos().stream()
                .map(f -> paraDTO(f, compras, inicioDoMes))
                .sorted(Comparator.comparing(FornecedorDTO::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public FornecedorDTO cadastrarFornecedor(long idQuemFaz, NovoFornecedorDTO novo) {
        papeis.gestao(idQuemFaz, "cadastrar fornecedores");
        if (novo == null) {
            throw new RegraDeNegocioException("Os dados do fornecedor não foram informados.");
        }
        String problema = Documentos.problemaNoCpfOuCnpj(novo.cpfCnpj());
        if (problema != null) {
            throw new RegraDeNegocioException(problema);
        }
        String email = novo.email() == null || novo.email().isBlank() ? null : novo.email().trim();
        Fornecedor fornecedor = new Fornecedor(novo.nome() == null ? null : novo.nome().trim(),
                Documentos.digitos(novo.cpfCnpj()), email);
        for (String telefone : novo.telefones()) {
            String problemaNoTelefone = Documentos.problemaNoTelefone(telefone);
            if (problemaNoTelefone != null) {
                throw new RegraDeNegocioException(problemaNoTelefone);
            }
            fornecedor.adicionarTelefone(new TelefoneFornecedor(Documentos.digitos(telefone)));
        }
        fornecedores.salvar(fornecedor);
        return paraDTO(fornecedor, List.of(), LocalDate.now(relogio).withDayOfMonth(1).atStartOfDay());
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

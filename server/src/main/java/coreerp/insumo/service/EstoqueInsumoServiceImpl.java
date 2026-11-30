package coreerp.insumo.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import coreerp.insumo.dao.InsumoDAO;
import coreerp.insumo.dao.InsumoHibernateDAO;
import coreerp.insumo.dao.MovimentacaoEstoqueDAO;
import coreerp.insumo.dao.MovimentacaoEstoqueHibernateDAO;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.enums.MotivoMovimentacao;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.enums.TipoMovimentacao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Implementação do {@link EstoqueInsumoService} com Hibernate.
 *
 * Cada operação abre o seu próprio {@link EntityManager} e a sua própria transação:
 * a alteração do estoque e o registro da movimentação acontecem juntos, ou nenhum dos dois.
 *
 * <p>Criado com um relógio (como o servidor faz), as entradas de compra, os ajustes e as perdas
 * também gravam no {@code log_auditoria} quem fez e o que fez, na mesma transação (RF18).</p>
 */
public class EstoqueInsumoServiceImpl implements EstoqueInsumoService {

    private static final int CASAS_QUANTIDADE = 3;
    private static final int CASAS_CUSTO = 4;
    private static final int TAMANHO_MAXIMO_MOTIVO = 200;

    private static final String TABELA = "movimentacao_estoque";

    private final EntityManagerFactory entityManagerFactory;
    private final Clock relogio;

    /**
     * Cria o serviço sem o log de auditoria.
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do sistema
     */
    public EstoqueInsumoServiceImpl(EntityManagerFactory entityManagerFactory) {
        this(entityManagerFactory, null);
    }

    /**
     * Cria o serviço com o log de auditoria das movimentações manuais (RF18).
     *
     * @param entityManagerFactory a fábrica de {@link EntityManager} do sistema
     * @param relogio              de onde vem a hora gravada no log, ou {@code null} para não gravar
     */
    public EstoqueInsumoServiceImpl(EntityManagerFactory entityManagerFactory, Clock relogio) {
        this.entityManagerFactory = entityManagerFactory;
        this.relogio = relogio;
    }

    // ------------------------------------------------------------------
    // Contrato com a parte de produtos
    // ------------------------------------------------------------------

    @Override
    public Insumo buscarInsumo(int idInsumo) {
        return consultar(em -> new InsumoHibernateDAO(em).buscarPorId(idInsumo));
    }

    @Override
    public void registrarSaida(int idInsumo, BigDecimal quantidade, MotivoMovimentacao motivo, int idPedido) {
        if (motivo == null) {
            throw new IllegalArgumentException("O motivo da saída é obrigatório.");
        }
        BigDecimal qtd = normalizarQuantidade(quantidade);
        executarEmTransacao(em -> {
            Insumo insumo = buscarParaAtualizar(em, idInsumo);
            MovimentacaoEstoque movimentacao = aplicar(insumo, motivo.getTipo(), qtd);
            movimentacao.setIdPedido(idPedido);
            new MovimentacaoEstoqueHibernateDAO(em).salvar(movimentacao);
        });
    }

    @Override
    public List<MovimentacaoEstoque> listarSaidasDoPedido(int idPedido) {
        return consultar(em -> new MovimentacaoEstoqueHibernateDAO(em).listarSaidasDoPedido(idPedido));
    }

    @Override
    public void reclassificarComoPerda(int idPedido) {
        executarEmTransacao(em -> {
            MovimentacaoEstoqueDAO dao = new MovimentacaoEstoqueHibernateDAO(em);
            for (MovimentacaoEstoque movimentacao : dao.listarSaidasDeProducaoDoPedido(idPedido)) {
                movimentacao.setTipo(TipoMovimentacao.PERDA); // não mexe no estoque (RN08)
            }
        });
    }

    // ------------------------------------------------------------------
    // Cadastro de insumos
    // ------------------------------------------------------------------

    @Override
    public Insumo cadastrarInsumo(Insumo insumo) {
        if (insumo == null) {
            throw new IllegalArgumentException("O insumo é obrigatório.");
        }
        validarDadosCadastrais(insumo);
        insumo.setQuantidadeEstoque(insumo.getQuantidadeEstoque() == null
                ? BigDecimal.ZERO.setScale(CASAS_QUANTIDADE)
                : insumo.getQuantidadeEstoque().setScale(CASAS_QUANTIDADE, RoundingMode.HALF_UP));
        executarEmTransacao(em -> new InsumoHibernateDAO(em).salvar(insumo));
        return insumo;
    }

    @Override
    public void cadastrarInsumos(List<Insumo> insumos, Integer idFuncionario) {
        if (insumos == null || insumos.isEmpty()) {
            throw new IllegalArgumentException("Não há insumos para cadastrar.");
        }
        for (Insumo insumo : insumos) {
            validarDadosCadastrais(insumo);
            insumo.setQuantidadeEstoque(BigDecimal.ZERO.setScale(CASAS_QUANTIDADE));
        }
        executarEmTransacao(em -> {
            InsumoDAO dao = new InsumoHibernateDAO(em);
            for (Insumo insumo : insumos) {
                dao.salvar(insumo);
            }
            List<String> nomes = insumos.stream().map(Insumo::getNome).toList();
            auditar(em, idFuncionario, "Importou " + insumos.size() + (insumos.size() == 1 ? " insumo" : " insumos")
                    + " por CSV: " + String.join(", ", nomes), "insumo");
        });
    }

    @Override
    public void atualizarInsumo(Insumo dadosNovos) {
        if (dadosNovos == null) {
            throw new IllegalArgumentException("O insumo é obrigatório.");
        }
        validarDadosCadastrais(dadosNovos);
        executarEmTransacao(em -> {
            Insumo existente = buscarParaAtualizar(em, dadosNovos.getIdInsumo());
            // a quantidade em estoque fica de fora de propósito: só as movimentações mexem nela
            existente.setNome(dadosNovos.getNome());
            existente.setUnidadeMedida(dadosNovos.getUnidadeMedida());
            existente.setCustoUnitario(dadosNovos.getCustoUnitario());
            existente.setEstoqueMinimo(dadosNovos.getEstoqueMinimo());
            existente.setDataValidade(dadosNovos.getDataValidade());
        });
    }

    @Override
    public Insumo cadastrarInsumo(Insumo insumo, Integer idFuncionario) {
        if (insumo == null) {
            throw new IllegalArgumentException("O insumo é obrigatório.");
        }
        validarDadosCadastrais(insumo);
        insumo.setQuantidadeEstoque(BigDecimal.ZERO.setScale(CASAS_QUANTIDADE));
        executarEmTransacao(em -> {
            conferirNomeLivre(em, insumo.getNome(), 0);
            new InsumoHibernateDAO(em).salvar(insumo);
            auditar(em, idFuncionario, "Cadastrou o insumo " + insumo.getNome() + " (" + insumo.getUnidadeMedida()
                    + ") com estoque mínimo " + texto(insumo.getEstoqueMinimo()) + " e custo "
                    + texto(insumo.getCustoUnitario()) + " por " + insumo.getUnidadeMedida(), "insumo");
        });
        return insumo;
    }

    @Override
    public void atualizarInsumo(Insumo dadosNovos, Integer idFuncionario) {
        if (dadosNovos == null) {
            throw new IllegalArgumentException("O insumo é obrigatório.");
        }
        validarDadosCadastrais(dadosNovos);
        executarEmTransacao(em -> {
            Insumo existente = buscarParaAtualizar(em, dadosNovos.getIdInsumo());
            conferirNomeLivre(em, dadosNovos.getNome(), existente.getIdInsumo());
            String antes = existente.getNome();
            existente.setNome(dadosNovos.getNome());
            existente.setUnidadeMedida(dadosNovos.getUnidadeMedida());
            existente.setCustoUnitario(dadosNovos.getCustoUnitario());
            existente.setEstoqueMinimo(dadosNovos.getEstoqueMinimo());
            existente.setDataValidade(dadosNovos.getDataValidade());
            auditar(em, idFuncionario, "Alterou o cadastro do insumo " + antes
                    + (antes.equals(existente.getNome()) ? "" : " (agora " + existente.getNome() + ")")
                    + ": unidade " + existente.getUnidadeMedida() + ", estoque mínimo "
                    + texto(existente.getEstoqueMinimo()) + ", custo " + texto(existente.getCustoUnitario()), "insumo");
        });
    }

    @Override
    public void excluirInsumo(int idInsumo, Integer idFuncionario) {
        executarEmTransacao(em -> {
            Insumo insumo = buscarParaAtualizar(em, idInsumo);
            long movimentacoes = em.createQuery(
                            "SELECT COUNT(m) FROM MovimentacaoEstoque m WHERE m.insumo.idInsumo = :id", Long.class)
                    .setParameter("id", idInsumo)
                    .getSingleResult();
            if (movimentacoes > 0) {
                throw new IllegalArgumentException(insumo.getNome() + " tem " + movimentacoes
                        + (movimentacoes == 1 ? " movimentação" : " movimentações") + " no estoque e não pode ser "
                        + "excluído: o histórico do estoque aponta para ele.");
            }
            String nome = insumo.getNome();
            em.remove(insumo);
            auditar(em, idFuncionario, "Excluiu o insumo " + nome + " (sem movimentações)", "insumo");
        });
    }

    /**
     * Recusa o nome que outro insumo já usa, sem diferenciar maiúsculas.
     *
     * @param em        o {@link EntityManager} da transação
     * @param nome      o nome pedido
     * @param idProprio o insumo que está sendo alterado, ou {@code 0} no cadastro
     * @throws IllegalArgumentException se outro insumo já tiver o nome
     */
    private static void conferirNomeLivre(EntityManager em, String nome, int idProprio) {
        boolean usado = new InsumoHibernateDAO(em).buscarPorNome(nome).stream()
                .anyMatch(i -> i.getIdInsumo() != idProprio && i.getNome().equalsIgnoreCase(nome));
        if (usado) {
            throw new IllegalArgumentException("Já existe um insumo com o nome \"" + nome + "\".");
        }
    }

    @Override
    public List<Insumo> listarInsumos() {
        return consultar(em -> new InsumoHibernateDAO(em).listarTodos());
    }

    @Override
    public List<Insumo> buscarInsumosPorNome(String trecho) {
        return consultar(em -> new InsumoHibernateDAO(em).buscarPorNome(trecho));
    }

    @Override
    public List<Insumo> listarInsumosAbaixoDoMinimo() {
        return consultar(em -> new InsumoHibernateDAO(em).listarAbaixoDoMinimo());
    }

    // ------------------------------------------------------------------
    // Movimentações manuais
    // ------------------------------------------------------------------

    @Override
    public void registrarEntrada(int idInsumo, int idFornecedor, BigDecimal quantidade,
                                 BigDecimal custoUnitario, Integer idFuncionario) {
        BigDecimal qtd = normalizarQuantidade(quantidade);
        if (custoUnitario == null || custoUnitario.signum() < 0) {
            throw new IllegalArgumentException("O custo unitário da compra não pode ser negativo.");
        }
        BigDecimal custo = custoUnitario.setScale(CASAS_CUSTO, RoundingMode.HALF_UP);
        executarEmTransacao(em -> {
            Insumo insumo = buscarParaAtualizar(em, idInsumo);
            MovimentacaoEstoque movimentacao = aplicar(insumo, TipoMovimentacao.ENTRADA_COMPRA, qtd);
            movimentacao.setIdFornecedor(idFornecedor);
            movimentacao.setCustoUnitario(custo);
            movimentacao.setIdFuncionario(idFuncionario);
            new MovimentacaoEstoqueHibernateDAO(em).salvar(movimentacao);
            if (relogio != null) {
                Fornecedor fornecedor = em.find(Fornecedor.class, idFornecedor);
                if (fornecedor == null) {
                    throw new RegraDeNegocioException("O fornecedor #" + idFornecedor + " não foi encontrado.");
                }
                auditar(em, idFuncionario, "Entrada de compra de " + texto(qtd) + " " + insumo.getUnidadeMedida()
                        + " de " + insumo.getNome() + " (" + fornecedor.getNome() + ", R$ "
                        + custo.stripTrailingZeros().toPlainString().replace('.', ',') + " por "
                        + insumo.getUnidadeMedida() + ")");
            }
        });
    }

    @Override
    public void registrarAjuste(int idInsumo, TipoMovimentacao tipo, BigDecimal quantidade,
                                Integer idFuncionario, String motivo) {
        if (tipo != TipoMovimentacao.AJUSTE_ENTRADA && tipo != TipoMovimentacao.AJUSTE_SAIDA) {
            throw new IllegalArgumentException("O tipo do ajuste deve ser AJUSTE_ENTRADA ou AJUSTE_SAIDA.");
        }
        if (idFuncionario == null) {
            throw new IllegalArgumentException("O ajuste precisa informar quem o fez (auditoria).");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("O ajuste precisa informar o motivo.");
        }
        String motivoLimpo = validarMotivo(motivo);
        BigDecimal qtd = normalizarQuantidade(quantidade);
        executarEmTransacao(em -> {
            Insumo insumo = buscarParaAtualizar(em, idInsumo);
            MovimentacaoEstoque movimentacao = aplicar(insumo, tipo, qtd);
            movimentacao.setIdFuncionario(idFuncionario);
            movimentacao.setMotivo(motivoLimpo);
            new MovimentacaoEstoqueHibernateDAO(em).salvar(movimentacao);
            auditar(em, idFuncionario, "Ajuste de estoque de " + insumo.getNome() + ": "
                    + (tipo == TipoMovimentacao.AJUSTE_ENTRADA ? "+" : "−") + texto(qtd) + " "
                    + insumo.getUnidadeMedida() + " (" + motivoLimpo + ")");
        });
    }

    @Override
    public void registrarPerda(int idInsumo, BigDecimal quantidade, Integer idFuncionario, String motivo) {
        String motivoLimpo = validarMotivo(motivo);
        BigDecimal qtd = normalizarQuantidade(quantidade);
        executarEmTransacao(em -> {
            Insumo insumo = buscarParaAtualizar(em, idInsumo);
            MovimentacaoEstoque movimentacao = aplicar(insumo, TipoMovimentacao.PERDA, qtd);
            movimentacao.setIdFuncionario(idFuncionario);
            movimentacao.setMotivo(motivoLimpo);
            new MovimentacaoEstoqueHibernateDAO(em).salvar(movimentacao);
            auditar(em, idFuncionario, "Perda de " + texto(qtd) + " " + insumo.getUnidadeMedida() + " de "
                    + insumo.getNome() + (motivoLimpo == null ? "" : " (" + motivoLimpo + ")"));
        });
    }

    @Override
    public List<MovimentacaoEstoque> listarMovimentacoes(int idInsumo) {
        return consultar(em -> new MovimentacaoEstoqueHibernateDAO(em).listarPorInsumo(idInsumo));
    }

    @Override
    public List<MovimentacaoEstoque> listarMovimentacoesDesde(LocalDateTime inicio) {
        return consultar(em -> new MovimentacaoEstoqueHibernateDAO(em).listarDesde(inicio));
    }

    // ------------------------------------------------------------------
    // Apoio
    // ------------------------------------------------------------------

    /** Muda o estoque do insumo e devolve a movimentação correspondente (ainda não gravada). */
    private static MovimentacaoEstoque aplicar(Insumo insumo, TipoMovimentacao tipo, BigDecimal quantidade) {
        BigDecimal atual = insumo.getQuantidadeEstoque();
        insumo.setQuantidadeEstoque(tipo.somaNoEstoque() ? atual.add(quantidade) : atual.subtract(quantidade));
        MovimentacaoEstoque movimentacao = new MovimentacaoEstoque();
        movimentacao.setInsumo(insumo);
        movimentacao.setTipo(tipo);
        movimentacao.setQuantidade(quantidade);
        return movimentacao;
    }

    /**
     * Grava no log de auditoria quem fez a movimentação, na mesma transação. Sem relógio, não grava.
     *
     * @param em            o {@link EntityManager} da transação
     * @param idFuncionario quem fez
     * @param acao          o que foi feito, para o log
     * @throws RegraDeNegocioException se o funcionário não estiver cadastrado
     */
    private void auditar(EntityManager em, Integer idFuncionario, String acao) {
        auditar(em, idFuncionario, acao, TABELA);
    }

    /**
     * Grava no log de auditoria quem fez a ação, na tabela informada. Sem relógio, não grava.
     *
     * @param em            o {@link EntityManager} da transação
     * @param idFuncionario quem fez
     * @param acao          o que foi feito, para o log
     * @param tabela        a tabela afetada
     * @throws RegraDeNegocioException se o funcionário não estiver cadastrado
     */
    private void auditar(EntityManager em, Integer idFuncionario, String acao, String tabela) {
        if (relogio == null) {
            return;
        }
        Funcionario quem = idFuncionario == null ? null : em.find(Funcionario.class, idFuncionario);
        if (quem == null) {
            throw new RegraDeNegocioException("O usuário que registrou a movimentação não está cadastrado. "
                    + "Entre de novo no sistema.");
        }
        em.persist(new LogAuditoria(quem, acao, tabela, LocalDateTime.now(relogio)));
    }

    private static String texto(BigDecimal quantidade) {
        return quantidade.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Busca o insumo travando a linha; falha se não existir. */
    private static Insumo buscarParaAtualizar(EntityManager em, int idInsumo) {
        InsumoDAO dao = new InsumoHibernateDAO(em);
        Insumo insumo = dao.buscarPorIdParaAtualizar(idInsumo);
        if (insumo == null) {
            throw new IllegalArgumentException("Insumo com ID " + idInsumo + " não foi encontrado.");
        }
        return insumo;
    }

    /** Arredonda para 3 casas e exige quantidade maior que zero. */
    private static BigDecimal normalizarQuantidade(BigDecimal quantidade) {
        if (quantidade == null) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        BigDecimal arredondada = quantidade.setScale(CASAS_QUANTIDADE, RoundingMode.HALF_UP);
        if (arredondada.signum() <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        return arredondada;
    }

    /** Aceita motivo vazio (vira null) e recusa texto maior que o da coluna. */
    private static String validarMotivo(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            return null;
        }
        String limpo = motivo.trim();
        if (limpo.length() > TAMANHO_MAXIMO_MOTIVO) {
            throw new IllegalArgumentException("O motivo pode ter no máximo " + TAMANHO_MAXIMO_MOTIVO + " caracteres.");
        }
        return limpo;
    }

    /** Confere e limpa nome, unidade, custo e estoque mínimo. */
    private static void validarDadosCadastrais(Insumo insumo) {
        if (insumo.getNome() == null || insumo.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome do insumo é obrigatório.");
        }
        if (insumo.getUnidadeMedida() == null || insumo.getUnidadeMedida().isBlank()) {
            throw new IllegalArgumentException("A unidade de medida é obrigatória.");
        }
        if (insumo.getCustoUnitario() == null || insumo.getCustoUnitario().signum() < 0) {
            throw new IllegalArgumentException("O custo unitário não pode ser negativo.");
        }
        if (insumo.getEstoqueMinimo() == null) {
            insumo.setEstoqueMinimo(BigDecimal.ZERO);
        }
        if (insumo.getEstoqueMinimo().signum() < 0) {
            throw new IllegalArgumentException("O estoque mínimo não pode ser negativo.");
        }
        insumo.setNome(insumo.getNome().trim());
        insumo.setUnidadeMedida(insumo.getUnidadeMedida().trim());
        insumo.setCustoUnitario(insumo.getCustoUnitario().setScale(CASAS_CUSTO, RoundingMode.HALF_UP));
        insumo.setEstoqueMinimo(insumo.getEstoqueMinimo().setScale(CASAS_QUANTIDADE, RoundingMode.HALF_UP));
    }

    /** Roda uma leitura sem transação e fecha o EntityManager no fim. */
    private <T> T consultar(Function<EntityManager, T> leitura) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            return leitura.apply(em);
        } finally {
            em.close();
        }
    }

    /** Roda o trabalho numa transação: confirma se der certo, desfaz se der erro. */
    private void executarEmTransacao(Consumer<EntityManager> trabalho) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            trabalho.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}

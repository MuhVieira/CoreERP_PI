package coreerp.pedido.service;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.dao.PedidoDAO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.Pedido;
import coreerp.producao.model.FaltaInsumo;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioDAO;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Regras do ciclo de vida do pedido (M05): registrar, liberar para a cozinha, avançar até a
 * conclusão e cancelar (fluxo de status da seção 5.5 do escopo).
 *
 * <p>O service não grava pagamentos nem mexe direto no estoque: consulta os pagamentos por
 * {@link PagamentosDoPedido} (M06) e pede a baixa e a perda a {@link ProducaoDoPedido} (M03).
 * As mudanças de status passam pelas regras do próprio {@link Pedido}.</p>
 *
 * <p>Fluxo da tela ao liberar um pedido: chamar {@link #verificarFaltas(int)}; se vier alguma
 * falta, mostrar o alerta (RN10) e, com a confirmação do operador, chamar
 * {@link #liberarParaProducao(int, int, boolean)} com {@code true}.</p>
 */
public class PedidoService {

    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final String TABELA_DO_PEDIDO = "pedido";

    private final PedidoDAO dao;
    private final PagamentosDoPedido pagamentos;
    private final ProducaoDoPedido producao;
    private final Supplier<ParametrosDoPedido> parametros;
    private final IntSupplier capacidadeDiaria;
    private final TaxaDeEntregaDoPedido taxaDeEntrega;
    private final FuncionarioDAO funcionarios;
    private final Clock relogio;

    /**
     * Cria o service de pedidos com parâmetros fixos.
     *
     * @param dao        onde os pedidos são gravados
     * @param pagamentos a consulta dos pagamentos de cada pedido
     * @param producao   a baixa e a perda de estoque dos pedidos
     * @param parametros   o percentual do sinal e o critério de grande encomenda
     * @param funcionarios de onde vem o papel de quem autoriza a exceção de saldo
     * @param relogio      o relógio usado na data e hora do pedido e da exceção de saldo
     */
    public PedidoService(PedidoDAO dao, PagamentosDoPedido pagamentos, ProducaoDoPedido producao,
                         ParametrosDoPedido parametros, FuncionarioDAO funcionarios, Clock relogio) {
        this(dao, pagamentos, producao, () -> parametros, funcionarios, relogio);
    }

    /**
     * Cria o service de pedidos com parâmetros que o usuário Administrativo pode mudar com o
     * servidor no ar (RF14). Os parâmetros são consultados de novo a cada regra.
     *
     * @param dao        onde os pedidos são gravados
     * @param pagamentos a consulta dos pagamentos de cada pedido
     * @param producao   a baixa e a perda de estoque dos pedidos
     * @param parametros   de onde vêm os parâmetros atuais (ex.: {@code parametroService::parametrosDoPedido})
     * @param funcionarios de onde vem o papel de quem autoriza a exceção de saldo
     * @param relogio      o relógio usado na data e hora do pedido e da exceção de saldo
     */
    public PedidoService(PedidoDAO dao, PagamentosDoPedido pagamentos, ProducaoDoPedido producao,
                         Supplier<ParametrosDoPedido> parametros, FuncionarioDAO funcionarios, Clock relogio) {
        this(dao, pagamentos, producao, parametros, () -> 0, funcionarios, relogio);
    }

    /**
     * Cria o service de pedidos com os parâmetros e a capacidade diária da cozinha (RF12), os dois
     * consultados de novo a cada pedido.
     *
     * @param dao              onde os pedidos são gravados
     * @param pagamentos       a consulta dos pagamentos de cada pedido
     * @param producao         a baixa e a perda de estoque dos pedidos
     * @param parametros       de onde vêm os parâmetros atuais
     * @param capacidadeDiaria quantas encomendas a cozinha aceita para o mesmo dia; {@code 0} é sem limite
     * @param funcionarios     de onde vem o papel de quem autoriza a exceção de saldo
     * @param relogio          o relógio usado na data e hora do pedido e da exceção de saldo
     */
    public PedidoService(PedidoDAO dao, PagamentosDoPedido pagamentos, ProducaoDoPedido producao,
                         Supplier<ParametrosDoPedido> parametros, IntSupplier capacidadeDiaria,
                         FuncionarioDAO funcionarios, Clock relogio) {
        this(dao, pagamentos, producao, parametros, capacidadeDiaria, TaxaDeEntregaDoPedido.NENHUMA, funcionarios,
                relogio);
    }

    /**
     * Cria o service de pedidos com os parâmetros, a capacidade diária da cozinha e a taxa de entrega
     * cobrada de cada pedido, que entra no saldo devedor (RN04).
     *
     * @param dao              onde os pedidos são gravados
     * @param pagamentos       a consulta dos pagamentos de cada pedido
     * @param producao         a baixa e a perda de estoque dos pedidos
     * @param parametros       de onde vêm os parâmetros atuais
     * @param capacidadeDiaria quantas encomendas a cozinha aceita para o mesmo dia; {@code 0} é sem limite
     * @param taxaDeEntrega    a taxa de entrega cobrada de cada pedido (M07)
     * @param funcionarios     de onde vem o papel de quem autoriza a exceção de saldo
     * @param relogio          o relógio usado na data e hora do pedido e da exceção de saldo
     */
    public PedidoService(PedidoDAO dao, PagamentosDoPedido pagamentos, ProducaoDoPedido producao,
                         Supplier<ParametrosDoPedido> parametros, IntSupplier capacidadeDiaria,
                         TaxaDeEntregaDoPedido taxaDeEntrega, FuncionarioDAO funcionarios, Clock relogio) {
        this.dao = dao;
        this.pagamentos = pagamentos;
        this.producao = producao;
        this.parametros = parametros;
        this.capacidadeDiaria = capacidadeDiaria;
        this.taxaDeEntrega = taxaDeEntrega;
        this.funcionarios = funcionarios;
        this.relogio = relogio;
    }

    /**
     * Registra um pedido novo (UC27), com a data e a hora atuais e o status
     * {@link StatusPedido#AGUARDANDO_PAGAMENTO}.
     *
     * <p>A encomenda precisa da data e da hora combinadas para a entrega ou a retirada, a partir de
     * agora (RF01). No balcão (pronta entrega), sem data combinada, vale a hora do registro.</p>
     *
     * @param pedido o pedido montado na tela, com o cliente, o tipo, a forma de entrega e os itens
     * @return o mesmo pedido, já com o identificador
     * @throws RegraDeNegocioException se o pedido já foi registrado, se faltar o cliente, o tipo, a
     *         forma de entrega ou os itens, se for de entrega sem endereço ou num endereço que
     *         não é do cliente, se for encomenda sem a data da entrega ou com a data já passada, ou se
     *         o dia da entrega já tiver todas as encomendas que a cozinha aceita (RF12, CT05)
     */
    public Pedido registrar(Pedido pedido) {
        if (pedido == null) {
            throw new RegraDeNegocioException("Informe o pedido.");
        }
        if (pedido.getIdPedido() != 0) {
            throw new RegraDeNegocioException("O pedido #" + pedido.getIdPedido() + " já foi registrado.");
        }
        if (pedido.getCliente() == null) {
            throw new RegraDeNegocioException("Informe o cliente do pedido.");
        }
        if (pedido.getTipoPedido() == null) {
            throw new RegraDeNegocioException("Informe se o pedido é de balcão ou encomenda.");
        }
        if (pedido.getFormaEntrega() == null) {
            throw new RegraDeNegocioException("Informe se o pedido é para retirada ou entrega.");
        }
        if (pedido.getFormaEntrega() == FormaEntrega.ENTREGA) {
            if (pedido.getEndereco() == null) {
                throw new RegraDeNegocioException("Informe o endereço de entrega.");
            }
            if (!enderecoEhDoCliente(pedido.getEndereco(), pedido.getCliente())) {
                throw new RegraDeNegocioException("O endereço de entrega não é um dos endereços do cliente.");
            }
        }
        if (pedido.getItens().isEmpty()) {
            throw new RegraDeNegocioException("O pedido precisa ter pelo menos um item.");
        }
        LocalDateTime agora = LocalDateTime.now(relogio).withSecond(0).withNano(0);
        if (pedido.getDataHoraEntrega() == null) {
            if (pedido.getTipoPedido() == TipoPedido.ENCOMENDA) {
                throw new RegraDeNegocioException("Informe a data e a hora da " + textoDaEntrega(pedido) + ".");
            }
            pedido.setDataHoraEntrega(agora);
        } else if (pedido.getDataHoraEntrega().isBefore(agora)) {
            throw new RegraDeNegocioException("A data da " + textoDaEntrega(pedido) + " já passou. Confira o dia e a hora.");
        }
        if (pedido.getTipoPedido() == TipoPedido.ENCOMENDA) {
            conferirCapacidade(pedido.getDataHoraEntrega().toLocalDate());
        }
        pedido.setDataHoraPedido(LocalDateTime.now(relogio));
        dao.salvar(pedido);
        return pedido;
    }

    /**
     * Recusa a encomenda se o dia já tem todas as encomendas que a cozinha aceita (RF12, CT05). As
     * encomendas canceladas não contam.
     *
     * @param dia o dia da entrega ou da retirada
     * @throws RegraDeNegocioException se o dia estiver sem capacidade
     */
    private void conferirCapacidade(LocalDate dia) {
        int capacidade = capacidadeDiaria.getAsInt();
        if (capacidade <= 0) {
            return;
        }
        long jaMarcadas = dao.listarPedidos().stream()
                .filter(p -> p.getTipoPedido() == TipoPedido.ENCOMENDA && p.getStatusPedido() != StatusPedido.CANCELADO)
                .filter(p -> p.getDataHoraEntrega() != null && p.getDataHoraEntrega().toLocalDate().equals(dia))
                .count();
        if (jaMarcadas >= capacidade) {
            throw new RegraDeNegocioException("O dia " + dia.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + " está sem capacidade: a cozinha já tem " + jaMarcadas
                    + (jaMarcadas == 1 ? " encomenda" : " encomendas") + " para esse dia e o limite é "
                    + capacidade + " (Configurações › Loja). Escolha outra data.");
        }
    }

    /**
     * Busca um pedido gravado.
     *
     * @param idPedido o identificador do pedido
     * @return o pedido encontrado
     * @throws RegraDeNegocioException se o pedido não existir
     */
    public Pedido buscar(int idPedido) {
        Pedido pedido = dao.buscarPorId(idPedido);
        if (pedido == null) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " não foi encontrado.");
        }
        return pedido;
    }

    /**
     * Lista os pedidos que estão num status, como a fila da Cozinha ({@code EM_PRODUCAO}).
     *
     * @param status o status procurado
     * @return os pedidos nesse status, na ordem em que foram registrados
     */
    public List<Pedido> listarPorStatus(StatusPedido status) {
        return dao.listarPorStatus(status);
    }

    /**
     * Lista todos os pedidos, para a tela de pedidos.
     *
     * @return os pedidos, na ordem em que foram registrados
     */
    public List<Pedido> listarTodos() {
        return dao.listarPedidos();
    }

    /**
     * Diz se o pedido é uma grande encomenda (RN02): do tipo {@link TipoPedido#ENCOMENDA} e com
     * total a partir do valor mínimo dos parâmetros.
     *
     * @param pedido o pedido
     * @return {@code true} se o pedido precisa do sinal mínimo para ir à cozinha
     */
    public boolean isGrandeEncomenda(Pedido pedido) {
        return isGrandeEncomenda(pedido, parametros.get());
    }

    /**
     * Calcula o sinal mínimo do pedido (RN02, CT06 e CT07), para a tela mostrar ao registrar.
     *
     * @param pedido o pedido
     * @return o percentual do sinal aplicado ao total, com 2 casas, na grande encomenda; {@code 0.00}
     *         nos demais pedidos e no pedido cancelado, que não vai mais para a cozinha
     */
    public BigDecimal calcularSinalMinimo(Pedido pedido) {
        ParametrosDoPedido atuais = parametros.get();
        if (pedido.getStatusPedido() == StatusPedido.CANCELADO || !isGrandeEncomenda(pedido, atuais)) {
            return ZERO;
        }
        return pedido.calcularTotal()
                .multiply(atuais.percentualSinal())
                .divide(CEM, 2, RoundingMode.HALF_UP);
    }

    /**
     * Calcula o saldo devedor do pedido (RN04, RF07): o total dos itens mais a taxa de entrega
     * cobrada do cliente (RF08), menos os pagamentos registrados.
     *
     * @param idPedido o identificador do pedido
     * @return o saldo, com 2 casas; {@code 0.00} se o pedido estiver quitado ou cancelado (o pedido
     *         cancelado não recebe mais pagamento, e a devolução do sinal fica fora do sistema)
     * @throws RegraDeNegocioException se o pedido não existir
     */
    public BigDecimal calcularSaldoDevedor(int idPedido) {
        return saldoDe(buscar(idPedido));
    }

    /**
     * Calcula o saldo devedor de um pedido que já está em mãos, sem buscar de novo no banco
     * (ex.: para cada pedido de uma lista).
     *
     * @param pedido o pedido
     * @return o saldo, com 2 casas; {@code 0.00} se o pedido estiver quitado ou cancelado
     */
    public BigDecimal calcularSaldoDevedor(Pedido pedido) {
        return saldoDe(pedido);
    }

    /**
     * Devolve a taxa de entrega cobrada do cliente no pedido (RF08), registrada na saída para entrega.
     *
     * @param pedido o pedido
     * @return a taxa, com 2 casas; {@code 0.00} antes da saída e nos pedidos de retirada
     */
    public BigDecimal calcularTaxaDeEntrega(Pedido pedido) {
        BigDecimal taxa = taxaDeEntrega.taxaDe(pedido.getIdPedido());
        return taxa == null ? ZERO : taxa.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Lista os insumos que faltam para produzir o pedido (RN10), sem mexer no estoque.
     *
     * @param idPedido o identificador do pedido
     * @return os insumos que faltam; lista vazia se o estoque for suficiente
     * @throws RegraDeNegocioException se o pedido não existir
     */
    public List<FaltaInsumo> verificarFaltas(int idPedido) {
        return producao.verificarFaltas(buscar(idPedido));
    }

    /**
     * Libera o pedido para a cozinha (UC37): confere o sinal da grande encomenda (RN02), baixa o
     * estoque (RN03) e muda o status para {@link StatusPedido#EM_PRODUCAO}. Se alguma regra
     * impedir, nada é gravado.
     *
     * @param idPedido                 o identificador do pedido
     * @param idQuemFaz                o funcionário logado, que fica no log de auditoria (RF18)
     * @param confirmouFaltaDeEstoque  {@code true} se o operador confirmou o alerta de estoque
     *                                 insuficiente (RN10)
     * @throws RegraDeNegocioException se quem faz não estiver cadastrado, se o pedido não existir,
     *         se não estiver aguardando pagamento, se faltar o sinal ou se faltar estoque sem a
     *         confirmação do operador
     */
    public void liberarParaProducao(int idPedido, int idQuemFaz, boolean confirmouFaltaDeEstoque) {
        Funcionario quemFaz = quemFaz(idQuemFaz);
        Pedido pedido = buscar(idPedido);
        if (pedido.getStatusPedido() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " já saiu de "
                    + StatusPedido.AGUARDANDO_PAGAMENTO + " e está " + pedido.getStatusPedido() + ".");
        }
        BigDecimal sinalMinimo = calcularSinalMinimo(pedido);
        BigDecimal pago = pagamentos.totalPago(idPedido);
        if (pago.compareTo(sinalMinimo) < 0) {
            throw new RegraDeNegocioException("Falta o sinal: a grande encomenda #" + idPedido + " precisa de "
                    + emReais(sinalMinimo) + " pagos antes da produção, e foram pagos " + emReais(pago) + ".");
        }
        List<FaltaInsumo> faltas = producao.verificarFaltas(pedido);
        if (!faltas.isEmpty() && !confirmouFaltaDeEstoque) {
            throw new RegraDeNegocioException("Estoque insuficiente para o pedido #" + idPedido + " ("
                    + nomesDosInsumos(faltas) + "). Confirme para liberar mesmo assim: o saldo do insumo "
                    + "pode ficar negativo até a próxima entrada.");
        }
        producao.baixarEstoque(pedido);
        String acao = faltas.isEmpty() ? "" : " com falta de estoque confirmada (" + nomesDosInsumos(faltas) + ")";
        avancar(pedido, StatusPedido.EM_PRODUCAO, quemFaz, acao);
    }

    /**
     * Marca que a cozinha terminou o pedido ({@link StatusPedido#PRONTO}).
     *
     * @param idPedido  o identificador do pedido
     * @param idQuemFaz o funcionário logado, que fica no log de auditoria (RF18)
     * @throws RegraDeNegocioException se quem faz não estiver cadastrado, se o pedido não existir
     *         ou não estiver em produção
     */
    public void marcarComoPronto(int idPedido, int idQuemFaz) {
        Funcionario quemFaz = quemFaz(idQuemFaz);
        avancar(buscar(idPedido), StatusPedido.PRONTO, quemFaz, "");
    }

    /**
     * Registra que o pedido saiu para entrega ({@link StatusPedido#EM_ROTA}).
     *
     * @param idPedido  o identificador do pedido
     * @param idQuemFaz o funcionário logado, que fica no log de auditoria (RF18)
     * @throws RegraDeNegocioException se quem faz não estiver cadastrado, se o pedido não existir,
     *         for de retirada ou não estiver pronto
     */
    public void sairParaEntrega(int idPedido, int idQuemFaz) {
        Funcionario quemFaz = quemFaz(idQuemFaz);
        Pedido pedido = buscar(idPedido);
        if (pedido.getFormaEntrega() != FormaEntrega.ENTREGA) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " é de retirada e não sai para entrega.");
        }
        avancar(pedido, StatusPedido.EM_ROTA, quemFaz, "");
    }

    /**
     * Conclui o pedido com o saldo quitado (UC33, RN04, CT08). A retirada conclui a partir de
     * {@link StatusPedido#PRONTO}; a entrega, a partir de {@link StatusPedido#EM_ROTA}.
     *
     * @param idPedido  o identificador do pedido
     * @param idQuemFaz o funcionário logado, que fica no log de auditoria (RF18)
     * @throws RegraDeNegocioException se quem faz não estiver cadastrado, se o pedido não existir,
     *         não estiver na etapa de conclusão ou tiver saldo devedor (CT11)
     */
    public void concluir(int idPedido, int idQuemFaz) {
        Funcionario quemFaz = quemFaz(idQuemFaz);
        Pedido pedido = buscar(idPedido);
        garantirQuePodeConcluir(pedido);
        BigDecimal saldo = saldoDe(pedido);
        if (saldo.signum() > 0) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " ainda tem saldo devedor de "
                    + emReais(saldo) + ". Registre o pagamento ou peça a exceção a um usuário Administrativo.");
        }
        avancar(pedido, StatusPedido.CONCLUIDO, quemFaz, "");
    }

    /**
     * Conclui o pedido com saldo devedor, autorizado por um usuário Administrativo com
     * justificativa (RN04, CT10).
     *
     * <p>O papel de quem autoriza é lido do banco pelo identificador do funcionário logado, como no
     * M01: a estação não informa o papel, então não consegue se passar por Administrativo. A
     * exceção é gravada no log de auditoria com o usuário, a data e a hora, junto com o pedido
     * concluído.</p>
     *
     * @param idPedido       o identificador do pedido
     * @param idQuemAutoriza o identificador do funcionário logado, que precisa ser
     *                       {@link Papel#ADMINISTRATIVO} ou {@link Papel#SUPER_ADMIN} no banco
     * @param justificativa  o motivo da exceção
     * @return o registro da exceção, com o saldo, o usuário e a data e hora
     * @throws RegraDeNegocioException se quem autoriza não estiver cadastrado ou não for
     *         Administrativo nem Super Admin, se faltar a justificativa, se o pedido não existir ou
     *         não estiver na etapa de conclusão, ou se o pedido não tiver saldo devedor
     */
    public ExcecaoDeSaldo concluirComExcecao(int idPedido, int idQuemAutoriza, String justificativa) {
        Funcionario quemAutoriza = funcionarios.buscarPorId(idQuemAutoriza);
        if (quemAutoriza == null) {
            throw new RegraDeNegocioException("O usuário que autorizou a exceção de saldo não está cadastrado.");
        }
        Papel papel = quemAutoriza.getPapel();
        if (papel != Papel.ADMINISTRATIVO && papel != Papel.SUPER_ADMIN) {
            throw new RegraDeNegocioException("Só um usuário Administrativo pode concluir um pedido com saldo devedor.");
        }
        if (justificativa == null || justificativa.isBlank()) {
            throw new RegraDeNegocioException("Informe a justificativa da exceção de saldo.");
        }
        Pedido pedido = buscar(idPedido);
        garantirQuePodeConcluir(pedido);
        BigDecimal saldo = saldoDe(pedido);
        if (saldo.signum() == 0) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " não tem saldo devedor: conclua sem exceção.");
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        pedido.avancarPara(StatusPedido.CONCLUIDO);
        dao.atualizar(pedido, new LogAuditoria(quemAutoriza, "Concluiu o pedido #" + idPedido
                + " com saldo devedor de " + emReais(saldo) + ". Justificativa: " + justificativa.trim(),
                TABELA_DO_PEDIDO, agora));
        return new ExcecaoDeSaldo(idPedido, saldo, quemAutoriza.getLogin(), papel, justificativa.trim(), agora);
    }

    /**
     * Cancela o pedido (RN08). Antes da produção, o estoque não é movimentado; depois, os insumos
     * já baixados são registrados como perda. A devolução do sinal segue a política do comerciante
     * e fica fora do sistema. O cancelamento vai para o log de auditoria com quem cancelou (RF18).
     *
     * @param idPedido  o identificador do pedido
     * @param idQuemFaz o funcionário logado, que fica no log de auditoria
     * @return o valor perdido em insumos; {@code 0.00} se o pedido não tinha entrado em produção
     * @throws RegraDeNegocioException se quem cancela não estiver cadastrado, se o pedido não
     *         existir ou já estiver concluído ou cancelado
     */
    public BigDecimal cancelar(int idPedido, int idQuemFaz) {
        Funcionario quemFaz = quemFaz(idQuemFaz);
        Pedido pedido = buscar(idPedido);
        StatusPedido status = pedido.getStatusPedido();
        if (status.isFinal()) {
            throw new RegraDeNegocioException("Não é possível cancelar o pedido #" + idPedido + ", que está " + status + ".");
        }
        BigDecimal perda = ZERO;
        if (status != StatusPedido.AGUARDANDO_PAGAMENTO) {
            perda = producao.registrarPerda(idPedido);
        }
        pedido.cancelar();
        String daPerda = perda.signum() > 0 ? "; perda de insumos de " + emReais(perda) : "";
        dao.atualizar(pedido, new LogAuditoria(quemFaz, "Cancelou o pedido #" + idPedido + " (estava " + status
                + ")" + daPerda, TABELA_DO_PEDIDO, LocalDateTime.now(relogio)));
        return perda;
    }

    private Funcionario quemFaz(int idQuemFaz) {
        Funcionario quem = funcionarios.buscarPorId(idQuemFaz);
        if (quem == null) {
            throw new RegraDeNegocioException("O usuário que fez a mudança no pedido não está cadastrado. "
                    + "Entre de novo no sistema.");
        }
        return quem;
    }

    private void avancar(Pedido pedido, StatusPedido novo, Funcionario quemFaz, String complemento) {
        StatusPedido anterior = pedido.getStatusPedido();
        pedido.avancarPara(novo);
        dao.atualizar(pedido, new LogAuditoria(quemFaz, "Alteração de status do pedido #" + pedido.getIdPedido()
                + ": " + anterior + " para " + novo + complemento, TABELA_DO_PEDIDO, LocalDateTime.now(relogio)));
    }

    private static boolean isGrandeEncomenda(Pedido pedido, ParametrosDoPedido atuais) {
        return pedido.getTipoPedido() == TipoPedido.ENCOMENDA
                && pedido.calcularTotal().compareTo(atuais.valorMinimoGrandeEncomenda()) >= 0;
    }

    private static boolean enderecoEhDoCliente(Endereco endereco, Cliente cliente) {
        for (Endereco doCliente : cliente.getEnderecos()) {
            if (doCliente == endereco
                    || (doCliente.getIdEndereco() != 0 && doCliente.getIdEndereco() == endereco.getIdEndereco())) {
                return true;
            }
        }
        return false;
    }

    private void garantirQuePodeConcluir(Pedido pedido) {
        StatusPedido etapaDeConclusao = pedido.getFormaEntrega() == FormaEntrega.ENTREGA
                ? StatusPedido.EM_ROTA
                : StatusPedido.PRONTO;
        if (pedido.getStatusPedido() != etapaDeConclusao) {
            throw new RegraDeNegocioException("O pedido #" + pedido.getIdPedido() + " só pode ser concluído em "
                    + etapaDeConclusao + ", e está " + pedido.getStatusPedido() + ".");
        }
    }

    private BigDecimal saldoDe(Pedido pedido) {
        if (pedido.getStatusPedido() == StatusPedido.CANCELADO) {
            return ZERO;
        }
        BigDecimal saldo = pedido.calcularTotal()
                .add(calcularTaxaDeEntrega(pedido))
                .subtract(pagamentos.totalPago(pedido.getIdPedido()))
                .setScale(2, RoundingMode.HALF_UP);
        return saldo.signum() > 0 ? saldo : ZERO;
    }

    private static String nomesDosInsumos(List<FaltaInsumo> faltas) {
        List<String> nomes = new ArrayList<>();
        for (FaltaInsumo falta : faltas) {
            nomes.add(falta.nomeInsumo());
        }
        return String.join(", ", nomes);
    }

    private static String emReais(BigDecimal valor) {
        return String.format(BRASIL, "R$ %,.2f", valor);
    }

    private static String textoDaEntrega(Pedido pedido) {
        return pedido.getFormaEntrega() == FormaEntrega.ENTREGA ? "entrega" : "retirada";
    }
}

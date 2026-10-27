package org.example.service;

import org.example.dao.EquipamentoDAO;
import org.example.exception.RegraDeNegocioException;
import org.example.model.Equipamento;
import org.example.model.StatusEquipamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/*
 * CAMADA SERVICE — o "cérebro" do módulo.
 *
 * É a porta de entrada que o resto do sistema usa (Main, telas, outros módulos).
 * Ninguém de fora deveria chamar o DAO diretamente.
 *
 * Responsabilidades:
 *   - Validar os dados ANTES de criar/salvar (nome vazio, valor negativo...).
 *   - Regras que precisam olhar OUTROS registros (ex.: "não pode haver dois
 *     equipamentos com o mesmo patrimônio" — o model sozinho não sabe disso,
 *     porque ele só conhece a si mesmo).
 *   - Coordenar: buscar no DAO -> chamar a regra do model -> salvar no DAO.
 *
 * Divisão das regras:
 *   - Regra sobre UM objeto (horas negativas, status inválido) -> no MODEL.
 *   - Regra que envolve VÁRIOS objetos ou o DAO (duplicidade)  -> no SERVICE.
 */
public class EquipamentoService {

    // O service depende da INTERFACE, não da implementação em memória.
    // Ele nem sabe se os dados estão numa lista ou num banco.
    private final EquipamentoDAO dao;

    // INJEÇÃO DE DEPENDÊNCIA: quem cria o service entrega o DAO pronto.
    // Para trocar de memória para banco de dados, só muda quem cria (o Main).
    public EquipamentoService(EquipamentoDAO dao) {
        this.dao = dao;
    }

    /** Valida os dados, cria o equipamento e salva. Retorna o equipamento já com id. */
    public Equipamento cadastrar(String patrimonio, String nome, BigDecimal valorAquisicao,
                                 LocalDate dataAquisicao, double intervaloManutencaoHoras) {

        // --- Validações dos dados recebidos ---
        // isBlank(): true se a String está vazia ou só tem espaços.
        if (patrimonio == null || patrimonio.isBlank()) {
            throw new RegraDeNegocioException("O patrimônio é obrigatório.");
        }
        if (nome == null || nome.isBlank()) {
            throw new RegraDeNegocioException("O nome é obrigatório.");
        }
        // BigDecimal não usa <, >, ==. Usa compareTo(), que retorna:
        //   negativo se for menor, 0 se for igual, positivo se for maior.
        if (valorAquisicao == null || valorAquisicao.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraDeNegocioException("O valor de aquisição deve ser maior que zero.");
        }
        if (dataAquisicao == null || dataAquisicao.isAfter(LocalDate.now())) {
            throw new RegraDeNegocioException("A data de aquisição não pode estar no futuro.");
        }
        if (intervaloManutencaoHoras <= 0) {
            throw new RegraDeNegocioException("O intervalo de manutenção deve ser maior que zero.");
        }

        // --- Regra que depende de outros registros ---
        if (dao.buscarPorPatrimonio(patrimonio) != null) {
            throw new RegraDeNegocioException("Já existe um equipamento com o patrimônio " + patrimonio + ".");
        }

        // Só cria o objeto depois que tudo foi validado.
        Equipamento equipamento = new Equipamento(patrimonio, nome, valorAquisicao,
                dataAquisicao, intervaloManutencaoHoras);
        dao.salvar(equipamento);
        return equipamento;
    }

    /*
     * Busca e, se não achar, lança exceção em vez de devolver null.
     * Assim quem chama não precisa ficar verificando "if (e != null)" em todo lugar.
     */
    public Equipamento buscarPorId(int id) {
        Equipamento equipamento = dao.buscarPorId(id);
        if (equipamento == null) {
            throw new RegraDeNegocioException("Equipamento com id " + id + " não encontrado.");
        }
        return equipamento;
    }

    public List<Equipamento> listarTodos() {
        return dao.listarTodos();
    }

    /*
     * Padrão que se repete nas operações: BUSCAR -> APLICAR REGRA DO MODEL -> ATUALIZAR.
     *
     * Na lista em memória, o objeto já é alterado direto (a lista guarda a mesma
     * referência), então o dao.atualizar() parece desnecessário. Mas com um banco
     * de dados ele é OBRIGATÓRIO para gravar a mudança. Chamando sempre, o service
     * funciona igual com qualquer DAO.
     */
    public void registrarUso(int id, double horas) {
        Equipamento equipamento = buscarPorId(id);
        equipamento.registrarUso(horas); // a regra (horas > 0, status) está no model
        dao.atualizar(equipamento);
    }

    public void enviarParaManutencao(int id) {
        Equipamento equipamento = buscarPorId(id);
        equipamento.enviarParaManutencao();
        dao.atualizar(equipamento);
    }

    public void concluirManutencao(int id) {
        Equipamento equipamento = buscarPorId(id);
        equipamento.concluirManutencao();
        dao.atualizar(equipamento);
    }

    /*
     * "Exclusão lógica": em vez de apagar do DAO, marcamos como DESATIVADO.
     * O histórico do equipamento continua existindo (útil para relatórios).
     */
    public void desativar(int id) {
        Equipamento equipamento = buscarPorId(id);
        equipamento.desativar();
        dao.atualizar(equipamento);
    }

    /** Exclusão definitiva. Só permitida para equipamentos já desativados. */
    public void excluir(int id) {
        Equipamento equipamento = buscarPorId(id);
        if (equipamento.getStatus() != StatusEquipamento.DESATIVADO) {
            throw new RegraDeNegocioException("Desative o equipamento antes de excluí-lo.");
        }
        dao.deletar(id);
    }

    /*
     * Relatório: junta dados do DAO com uma regra do model.
     * 👉 No seu módulo: "listar insumos abaixo do estoque mínimo" segue este mesmo formato.
     */
    public List<Equipamento> listarQuePrecisamDeManutencao() {
        List<Equipamento> resultado = new ArrayList<>();
        for (Equipamento e : dao.listarTodos()) {
            if (e.precisaDeManutencao()) {
                resultado.add(e);
            }
        }
        return resultado;
    }
}

package org.example.dao;

import org.example.model.Equipamento;
import org.example.model.StatusEquipamento;

import java.util.List;

/*
 * CAMADA DAO (Data Access Object) — INTERFACE.
 *
 * Uma interface é um CONTRATO: ela diz O QUE dá para fazer com os dados,
 * mas não COMO. Qualquer classe que "implements EquipamentoDAO" é obrigada
 * a ter todos estes métodos, com exatamente estes nomes e parâmetros.
 *
 * Por que separar interface e implementação?
 * Hoje os dados ficam numa lista em memória (EquipamentoEmMemoriaDAO).
 * Amanhã podem ir para um banco de dados (EquipamentoMySqlDAO). Como o resto
 * do sistema só conhece a INTERFACE, basta trocar a implementação — nenhuma
 * outra classe muda. Isso é POLIMORFISMO.
 *
 * O DAO só GUARDA e BUSCA. Regras de negócio (validações) ficam no model e no service.
 */
public interface EquipamentoDAO {

    // --- CRUD básico (Create, Read, Update, Delete) ---

    /** Guarda um equipamento novo e atribui um id a ele. */
    void salvar(Equipamento equipamento);

    /** Substitui os dados de um equipamento já salvo (encontrado pelo id). */
    void atualizar(Equipamento equipamento);

    /** Remove o equipamento com este id. */
    void deletar(int id);

    /** Retorna o equipamento com este id, ou null se não existir. */
    Equipamento buscarPorId(int id);

    /** Retorna todos os equipamentos cadastrados. */
    List<Equipamento> listarTodos();

    // --- Buscas específicas deste módulo ---
    // Cada módulo adiciona as buscas que fazem sentido para ele.
    // 👉 No seu módulo: quais buscas um usuário do estoque precisaria fazer?

    /** Busca pelo código de patrimônio, ou null se não existir. */
    Equipamento buscarPorPatrimonio(String patrimonio);

    List<Equipamento> listarPorStatus(StatusEquipamento status);
}

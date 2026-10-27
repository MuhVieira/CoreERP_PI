package org.example.dao;

import org.example.model.Equipamento;
import org.example.model.StatusEquipamento;

import java.util.ArrayList;
import java.util.List;

/*
 * CAMADA DAO — IMPLEMENTAÇÃO EM MEMÓRIA.
 *
 * "implements EquipamentoDAO": esta classe cumpre o contrato da interface.
 * Se faltar qualquer método, ou se um nome estiver diferente (ex.: listartodos
 * em vez de listarTodos), o código NÃO COMPILA.
 *
 * Os dados ficam num ArrayList: quando o programa fecha, tudo se perde.
 * Serve para desenvolver e testar antes de existir um banco de dados.
 */
public class EquipamentoEmMemoriaDAO implements EquipamentoDAO {

    // A "tabela" de equipamentos. "final": a referência para a lista nunca é
    // trocada por outra lista; só adicionamos/removemos itens dentro dela.
    private final List<Equipamento> equipamentos = new ArrayList<>();

    // Contador para gerar ids únicos: 1, 2, 3... (como o auto-incremento de um banco).
    private int proximoId = 1;

    // @Override: avisa o compilador "este método vem da interface".
    // Se você errar o nome, ele acusa o erro na hora.
    @Override
    public void salvar(Equipamento equipamento) {
        equipamento.setId(proximoId); // o DAO decide o id, não quem criou o objeto
        proximoId++;
        equipamentos.add(equipamento);
    }

    @Override
    public void atualizar(Equipamento equipamento) {
        // Percorre a lista pela POSIÇÃO (i) porque precisamos dela para o set().
        for (int i = 0; i < equipamentos.size(); i++) {
            if (equipamentos.get(i).getId() == equipamento.getId()) {
                equipamentos.set(i, equipamento); // troca o antigo pelo novo na mesma posição
                return; // achou e atualizou: não precisa continuar o laço
            }
        }
        // Se chegou aqui, o id não existe na lista. Não fazemos nada —
        // quem verifica se o equipamento existe é o service.
    }

    @Override
    public void deletar(int id) {
        // removeIf remove todos os itens para os quais a condição é verdadeira.
        // "e -> e.getId() == id" é uma LAMBDA: uma função curta escrita na hora.
        // Leia como: "para cada equipamento e, remova se o id de e for igual a id".
        equipamentos.removeIf(e -> e.getId() == id);
    }

    @Override
    public Equipamento buscarPorId(int id) {
        // "for-each": percorre cada item da lista, sem precisar da posição.
        for (Equipamento e : equipamentos) {
            if (e.getId() == id) {
                return e;
            }
        }
        return null; // não encontrou
    }

    @Override
    public Equipamento buscarPorPatrimonio(String patrimonio) {
        for (Equipamento e : equipamentos) {
            // Strings se comparam com equals(), NUNCA com ==.
            // == compara se são o mesmo objeto na memória, não se têm o mesmo texto.
            // equalsIgnoreCase ignora maiúsculas/minúsculas ("pat-1" == "PAT-1").
            if (e.getPatrimonio().equalsIgnoreCase(patrimonio)) {
                return e;
            }
        }
        return null;
    }

    @Override
    public List<Equipamento> listarTodos() {
        // Devolve uma CÓPIA da lista. Se devolvêssemos a lista original,
        // quem chamou poderia fazer listarTodos().clear() e apagar tudo
        // sem passar pelo DAO.
        return new ArrayList<>(equipamentos);
    }

    @Override
    public List<Equipamento> listarPorStatus(StatusEquipamento status) {
        List<Equipamento> resultado = new ArrayList<>();
        for (Equipamento e : equipamentos) {
            // Valores de enum PODEM ser comparados com ==, porque cada valor
            // existe uma única vez na memória.
            if (e.getStatus() == status) {
                resultado.add(e);
            }
        }
        return resultado;
    }
}

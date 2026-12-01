package coreerp.produto.dao;

import coreerp.produto.model.Adicional;

import java.util.List;

/**
 * Acesso ao cardápio de adicionais (RN07).
 */
public interface AdicionalDAO {

    /**
     * Guarda um adicional novo ou atualiza um já guardado (identificador diferente de zero).
     *
     * @param adicional o adicional
     */
    void salvar(Adicional adicional);

    /**
     * Apaga um adicional. Se ele não existir, nada acontece.
     *
     * @param idAdicional o identificador do adicional
     */
    void deletar(int idAdicional);

    /**
     * Busca um adicional pelo identificador.
     *
     * @param idAdicional o identificador
     * @return o adicional, ou {@code null} se não existir
     */
    Adicional buscarPorId(int idAdicional);

    /**
     * Lista o cardápio inteiro.
     *
     * @return os adicionais, pela ordem do identificador
     */
    List<Adicional> listarTodos();

    /**
     * Busca o adicional de um insumo (cada insumo aparece uma vez só no cardápio).
     *
     * @param idInsumo o identificador do insumo
     * @return o adicional, ou {@code null} se o insumo não estiver no cardápio
     */
    default Adicional buscarPorInsumo(int idInsumo) {
        return listarTodos().stream()
                .filter(a -> a.getInsumo().getIdInsumo() == idInsumo)
                .findFirst()
                .orElse(null);
    }
}

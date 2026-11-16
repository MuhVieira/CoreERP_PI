package org.example.insumo.dao;

import org.example.insumo.model.Insumo;

import java.util.List;

/**
 * Acesso ao banco para {@link Insumo}. Os métodos não abrem nem fecham transação:
 * quem controla a transação é o serviço de estoque.
 */
public interface InsumoDAO {

    /**
     * Grava um insumo novo.
     *
     * @param insumo o insumo a gravar
     */
    void salvar(Insumo insumo);

    /**
     * Busca um insumo pelo identificador.
     *
     * @param idInsumo o identificador
     * @return o insumo, ou {@code null} se não existir
     */
    Insumo buscarPorId(int idInsumo);

    /**
     * Busca um insumo e trava a linha no banco até o fim da transação, para que
     * duas estações não mexam no mesmo estoque ao mesmo tempo.
     *
     * @param idInsumo o identificador
     * @return o insumo, ou {@code null} se não existir
     */
    Insumo buscarPorIdParaAtualizar(int idInsumo);

    /**
     * Lista todos os insumos, em ordem alfabética.
     *
     * @return a lista de insumos
     */
    List<Insumo> listarTodos();

    /**
     * Busca insumos cujo nome contém o texto, sem diferenciar maiúsculas.
     *
     * @param trecho parte do nome
     * @return os insumos encontrados, em ordem alfabética
     */
    List<Insumo> buscarPorNome(String trecho);

    /**
     * Lista os insumos com estoque abaixo do mínimo.
     *
     * @return os insumos abaixo do mínimo, em ordem alfabética
     */
    List<Insumo> listarAbaixoDoMinimo();
}

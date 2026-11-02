package org.example.client.model.dao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.example.client.model.Cliente;
import java.util.List;

public class ClienteHibernateDAO implements ClienteDAO {

    private final EntityManager entityManager;

    public ClienteHibernateDAO(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void salvar(Cliente cliente) {
        try {
            entityManager.getTransaction().begin();
            entityManager.persist(cliente);
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao salvar o cliente no banco: " + e.getMessage(), e);
        }

    }

    public void atualizar (Cliente cliente) {
        try {
            entityManager.getTransaction().begin();
            entityManager.merge(cliente);
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao atualizar o cliente no banco: " + e.getMessage(), e);
        }
    }

    /*
     * ---------------------------------------------------------------------
     * [SIMULAÇÃO - Lucas, 02/11/2026] Daqui para baixo foi completado para
     * destravar a compilação do projeto enquanto o Murilo não finaliza o DAO.
     *
     * POR QUÊ: a classe declara "implements ClienteDAO", e uma interface é um
     * contrato: a classe precisa ter TODOS os métodos dela. Faltavam
     * buscarPorId, buscarPorDocumento e listartodos, então o Java recusava
     * compilar, e o Maven não rodava nada do projeto (nem os testes de Pedido).
     *
     * O Murilo pode substituir este trecho pela versão dele. A transação
     * continua dentro do DAO para seguir o padrão dele; pelo combinado no
     * checklist (item 5.4), ela deve ir para o service depois.
     * ---------------------------------------------------------------------
     */

    /**
     * Remove do banco o cliente com o id informado.
     *
     * <p>Antes estava vazio: quem chamava achava que o cliente tinha sido
     * apagado, mas nada acontecia. Agora, se o id não existir, lança um erro,
     * para a falha aparecer em vez de passar em silêncio.</p>
     *
     * @param idCliente id do cliente a remover
     * @throws RuntimeException se o cliente não existir ou se o banco falhar
     */
    @Override
    public void deletar(int idCliente) {
        try {
            entityManager.getTransaction().begin();
            // O remove() só aceita um objeto que o Hibernate está "acompanhando",
            // por isso primeiro buscamos o cliente com find().
            Cliente cliente = entityManager.find(Cliente.class, idCliente);
            if (cliente == null) {
                throw new RuntimeException("Cliente com id " + idCliente + " não encontrado.");
            }
            entityManager.remove(cliente);
            entityManager.getTransaction().commit();
        } catch (Exception e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw new RuntimeException("Erro ao deletar o cliente no banco: " + e.getMessage(), e);
        }
    }

    /**
     * Busca um cliente pela chave primária.
     *
     * <p>Consulta não altera o banco, então não precisa de transação.
     * O find() é o jeito mais direto do Hibernate de buscar pelo id.</p>
     *
     * @param idCliente id do cliente
     * @return o cliente encontrado, ou {@code null} se não existir
     */
    @Override
    public Cliente buscarPorId(int idCliente) {
        return entityManager.find(Cliente.class, idCliente);
    }

    /**
     * Busca um cliente pelo CPF ou CNPJ.
     *
     * <p>Usa JPQL, que é o "SQL do Hibernate": em vez da tabela e das colunas,
     * escrevemos o nome da classe ({@code Cliente}) e dos atributos
     * ({@code cpfCnpj}). O valor entra pelo parâmetro {@code :cpfCnpj}, nunca
     * concatenado no texto, para evitar SQL injection (regra 5.4 do checklist).</p>
     *
     * <p>Usamos getResultList() em vez de getSingleResult() porque este último
     * lança exceção quando não encontra nada; aqui "não encontrado" é um
     * resultado normal e vira {@code null}.</p>
     *
     * @param cpfCnpj CPF ou CNPJ, como está gravado no banco
     * @return o cliente encontrado, ou {@code null} se não existir
     */
    @Override
    public Cliente buscarPorDocumento(String cpfCnpj) {
        TypedQuery<Cliente> consulta = entityManager.createQuery(
                "SELECT c FROM Cliente c WHERE c.cpfCnpj = :cpfCnpj", Cliente.class);
        consulta.setParameter("cpfCnpj", cpfCnpj);
        List<Cliente> resultado = consulta.getResultList();
        // cpfCnpj é único no banco (unique = true), então vem no máximo 1.
        return resultado.isEmpty() ? null : resultado.get(0);
    }

    /**
     * Lista todos os clientes cadastrados, em ordem alfabética de nome.
     *
     * @return lista de clientes; vazia (nunca {@code null}) se não houver nenhum
     */
    @Override
    public List<Cliente> listartodos() {
        return entityManager
                .createQuery("SELECT c FROM Cliente c ORDER BY c.nome", Cliente.class)
                .getResultList();
    }
}

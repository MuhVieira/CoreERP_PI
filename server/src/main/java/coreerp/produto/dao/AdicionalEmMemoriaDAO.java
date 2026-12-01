package coreerp.produto.dao;

import coreerp.produto.model.Adicional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cardápio de adicionais guardado em memória, para os testes e para o servidor sem banco.
 */
public class AdicionalEmMemoriaDAO implements AdicionalDAO {

    private final Map<Integer, Adicional> adicionais = new LinkedHashMap<>();
    private int proximoId = 1;

    /**
     * Cria o DAO vazio.
     */
    public AdicionalEmMemoriaDAO() {
    }

    @Override
    public void salvar(Adicional adicional) {
        if (adicional.getIdAdicional() == 0) {
            adicional.setIdAdicional(proximoId++);
        }
        adicionais.put(adicional.getIdAdicional(), adicional);
    }

    @Override
    public void deletar(int idAdicional) {
        adicionais.remove(idAdicional);
    }

    @Override
    public Adicional buscarPorId(int idAdicional) {
        return adicionais.get(idAdicional);
    }

    @Override
    public List<Adicional> listarTodos() {
        return new ArrayList<>(adicionais.values());
    }
}

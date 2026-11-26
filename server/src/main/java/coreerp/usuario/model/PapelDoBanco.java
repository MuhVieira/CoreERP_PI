package coreerp.usuario.model;

import coreerp.usuario.Papel;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converte o {@link Papel} para o texto da coluna {@code funcionario.papel_acesso} e de volta.
 *
 * <p>Fizemos um conversor, em vez do {@code @Enumerated} direto, por causa dos dados de exemplo
 * do banco: o {@code 03_dados.sql} ainda guarda os papéis antigos (PRODUCAO, ATENDIMENTO, ENTREGA,
 * GERENTE e ESTOQUE), que não existem na RN01. Com o {@code @Enumerated}, o Hibernate dá erro ao
 * ler qualquer um desses funcionários, e a lista de usuários inteira deixa de abrir.</p>
 *
 * <p>Aqui um valor que não é da RN01 vira {@code null}: o funcionário aparece na lista como
 * "sem papel válido", não consegue entrar, e o Super Admin pode atribuir o papel certo (UC04).
 * Esse ajuste dos dados está anotado como o Ponto 4 da revisão do escopo.</p>
 */
@Converter
public class PapelDoBanco implements AttributeConverter<Papel, String> {

    /** Cria o conversor. Quem chama é o Hibernate, por causa do {@code @Convert} no {@link Funcionario}. */
    public PapelDoBanco() {
    }

    /**
     * Transforma o papel no texto gravado no banco.
     *
     * @param papel o papel do funcionário
     * @return o nome do papel, ex.: {@code "SUPER_ADMIN"}, ou {@code null} se não houver papel
     */
    @Override
    public String convertToDatabaseColumn(Papel papel) {
        return papel == null ? null : papel.name();
    }

    /**
     * Lê o texto do banco como um papel da RN01.
     *
     * @param valor o texto da coluna {@code papel_acesso}
     * @return o papel correspondente, ou {@code null} se o texto não for um papel da RN01
     */
    @Override
    public Papel convertToEntityAttribute(String valor) {
        if (valor == null) {
            return null;
        }
        for (Papel papel : Papel.values()) {
            if (papel.name().equals(valor.trim())) {
                return papel;
            }
        }
        return null;
    }
}

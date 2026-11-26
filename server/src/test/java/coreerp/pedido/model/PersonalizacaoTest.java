package coreerp.pedido.model;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.TipoPersonalizacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

//------------------------------------------

class PersonalizacaoTest {

    private static final int ID_CEBOLA = 10;

    @Test
    void adicionarGuardaOsDadosInformados() {
        Personalizacao p = new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.ADICIONAR, new BigDecimal("0.050"), new BigDecimal("2.00"));

        assertEquals(ID_CEBOLA, p.getIdInsumo());
        assertEquals("Cebola", p.getNomeInsumo());
        assertEquals(TipoPersonalizacao.ADICIONAR, p.getTipo());
        assertEquals(new BigDecimal("0.050"), p.getQuantidade());
        assertEquals(new BigDecimal("2.00"), p.getPrecoAdicional());
    }

    @Test
    void removerComPrecoZeroEValido() {
        Personalizacao p = new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.REMOVER, new BigDecimal("1"), BigDecimal.ZERO);

        assertEquals(TipoPersonalizacao.REMOVER, p.getTipo());
        assertEquals(0, p.getPrecoAdicional().signum());
    }

    @Test
    void descreverDizOQueEntraEOQueSai() {
        assertEquals("com Cebola", new Personalizacao(ID_CEBOLA, " Cebola ", TipoPersonalizacao.ADICIONAR,
                new BigDecimal("1"), BigDecimal.ONE).descrever());
        assertEquals("sem Cebola", new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.REMOVER,
                new BigDecimal("1"), BigDecimal.ZERO).descrever());
    }

    @Test
    void nomeDoInsumoVazioDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, null, TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), BigDecimal.ZERO));
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "  ", TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), BigDecimal.ZERO));
    }

    @Test
    void tipoVazioDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "Cebola", null, new BigDecimal("1"), BigDecimal.ZERO));
    }

    @Test
    void quantidadeVaziaOuZeroDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.ADICIONAR, null, BigDecimal.ZERO));
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.ADICIONAR, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void precoAdicionalVazioOuNegativoDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), null));
        assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), new BigDecimal("-1.00")));
    }
}

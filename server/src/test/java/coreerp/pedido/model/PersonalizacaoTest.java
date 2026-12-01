package coreerp.pedido.model;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.TipoPersonalizacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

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
    void tirarUmIngredienteNaoTemCusto() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.REMOVER, new BigDecimal("1"),
                        new BigDecimal("0.50")));

        assertEquals("Tirar um ingrediente não tem custo para o cliente (RN07).", erro.getMessage());
    }

    @Test
    void variacaoSomaOAcrescentadoEDescontaOTirado() {
        Personalizacao maisCebola = new Personalizacao(ID_CEBOLA, "Cebola", TipoPersonalizacao.ADICIONAR,
                new BigDecimal("0.050"), new BigDecimal("2.00"));
        Personalizacao semOvo = new Personalizacao(7, "Ovo", TipoPersonalizacao.REMOVER, new BigDecimal("2"),
                BigDecimal.ZERO);

        assertEquals(new BigDecimal("0.050"), maisCebola.variacaoPorUnidade());
        assertEquals(new BigDecimal("-2"), semOvo.variacaoPorUnidade());
        assertEquals(Map.of(ID_CEBOLA, new BigDecimal("0.050"), 7, new BigDecimal("-2")),
                Personalizacao.variacoesPorUnidade(List.of(maisCebola, semOvo)));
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

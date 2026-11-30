package coreerp.fornecedor.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.FornecedorDTO;
import coreerp.fornecedor.NovoFornecedorDTO;
import coreerp.fornecedor.dao.FornecedorEmMemoriaDAO;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.fornecedor.service.FornecedorService;
import coreerp.insumo.enums.TipoMovimentacao;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.usuario.Papel;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.usuario.service.ConferenciaDePapel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FornecedorRemotoImplTest {

    private final CenarioDeUsuarios cenario = new CenarioDeUsuarios();
    private final FornecedorEmMemoriaDAO dao = new FornecedorEmMemoriaDAO();
    private final List<MovimentacaoEstoque> movimentacoes = new ArrayList<>();
    private FornecedorRemotoImpl remoto;
    private Fornecedor laticinios;

    @BeforeEach
    void preparar() {
        remoto = new FornecedorRemotoImpl(new FornecedorService(dao), inicio -> movimentacoes,
                new ConferenciaDePapel(cenario.dao), CenarioDeUsuarios.RELOGIO);
        laticinios = new Fornecedor("Laticínios Vale Verde", "55666777000181", null);
        dao.salvar(laticinios);
    }

    private void entrada(Fornecedor f, String insumo, String quantidade, String custo, LocalDateTime quando) {
        MovimentacaoEstoque m = new MovimentacaoEstoque();
        m.setInsumo(new Insumo(insumo, "ml", BigDecimal.ZERO, new BigDecimal(custo)));
        m.setTipo(TipoMovimentacao.ENTRADA_COMPRA);
        m.setQuantidade(new BigDecimal(quantidade));
        m.setCustoUnitario(new BigDecimal(custo));
        m.setIdFornecedor(f.getIdFornecedor());
        m.setDataHora(quando);
        movimentacoes.add(m);
    }

    @Test
    void somaAsComprasDoMesEListaOsInsumosEAUltimaCompra() {
        entrada(laticinios, "Leite integral", "10000", "0.0049", LocalDateTime.of(2026, 11, 3, 9, 0));
        entrada(laticinios, "Creme de leite", "2000", "0.0140", LocalDateTime.of(2026, 11, 20, 10, 30));
        entrada(laticinios, "Leite integral", "5000", "0.0050", LocalDateTime.of(2026, 10, 28, 8, 0));

        FornecedorDTO f = remoto.listarFornecedores().getFirst();

        assertEquals(List.of("Creme de leite", "Leite integral"), f.insumos());
        assertEquals(new BigDecimal("77.00"), f.comprasNoMes());
        assertEquals(LocalDateTime.of(2026, 11, 20, 10, 30), f.ultimaCompra());
    }

    @Test
    void fornecedorSemCompraApareceZerado() {
        FornecedorDTO f = remoto.listarFornecedores().getFirst();

        assertEquals(List.of(), f.insumos());
        assertEquals(new BigDecimal("0.00"), f.comprasNoMes());
        assertNull(f.ultimaCompra());
    }

    @Test
    void administrativoCadastraComTelefoneEDocumentoSoComDigitos() {
        FornecedorDTO f = remoto.cadastrarFornecedor(cenario.lucas.getIdFuncionario(), new NovoFornecedorDTO(
                " Granja Ovos do Sol ", "11.222.333/0001-81", "", List.of("(19) 3887-0002")));

        assertEquals("Granja Ovos do Sol", f.nome());
        assertEquals("11222333000181", f.cpfCnpj());
        assertNull(f.email());
        assertEquals(List.of("1938870002"), f.telefones());
        assertEquals(2, remoto.listarFornecedores().size());
    }

    @Test
    void operacionalNaoCadastra() {
        int jose = cenario.gravar("José", "jose", "senha-do-jose", Papel.OPERACIONAL).getIdFuncionario();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.cadastrarFornecedor(
                jose, new NovoFornecedorDTO("Granja", "11222333000181", null, List.of())));

        assertEquals("Só um usuário Administrativo pode cadastrar fornecedores.", erro.getMessage());
    }

    @Test
    void recusaDocumentoInvalidoERepetido() {
        long lucas = cenario.lucas.getIdFuncionario();

        assertEquals("O CNPJ 11.222.333/0001-80 não é válido: confira os dígitos.", assertThrows(
                RegraDeNegocioException.class, () -> remoto.cadastrarFornecedor(lucas,
                        new NovoFornecedorDTO("Granja", "11.222.333/0001-80", null, List.of()))).getMessage());
        assertEquals("Já existe um fornecedor cadastrado com este CPF/CNPJ.", assertThrows(
                RegraDeNegocioException.class, () -> remoto.cadastrarFornecedor(lucas,
                        new NovoFornecedorDTO("Outro", "55666777000181", null, List.of()))).getMessage());
    }
}

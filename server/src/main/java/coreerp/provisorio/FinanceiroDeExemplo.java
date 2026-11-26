package coreerp.provisorio;

import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.dao.ContaPagarDAO;
import coreerp.financeiro.dao.ContaReceberDAO;
import coreerp.financeiro.model.ContaPagar;
import coreerp.financeiro.model.ContaReceber;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * <b>PROVISÓRIO.</b> Contas de exemplo para o Financeiro abrir com dados na apresentação,
 * enquanto o banco não está ligado e os Pedidos ainda não geram as contas a receber.
 *
 * <p>As datas são contadas a partir de hoje, então sempre há contas atrasadas, de hoje e
 * dos próximos dias. Quando o banco estiver ligado, esta classe deve ser apagada junto com
 * a linha que a chama no {@code AppServidor}.</p>
 */
public final class FinanceiroDeExemplo {

    /** Dinheiro no caixa antes da primeira conta de exemplo. */
    public static final BigDecimal SALDO_INICIAL = new BigDecimal("16000.00");

    private FinanceiroDeExemplo() {
    }

    /**
     * Guarda as contas de exemplo nos DAOs.
     *
     * @param contasPagar   onde guardar as contas a pagar
     * @param contasReceber onde guardar as contas a receber
     * @param hoje          a data de hoje
     */
    public static void carregar(ContaPagarDAO contasPagar, ContaReceberDAO contasReceber, LocalDate hoje) {
        // Contas a pagar já pagas
        pagar(contasPagar, "Aluguel da loja", "Imobiliária Central", CategoriaDespesa.ALUGUEL, "2800.00", hoje.minusDays(13), "Boleto", "boleto-aluguel.pdf");
        pagar(contasPagar, "Salários · José e Leonor", "Folha (retorno do contador)", CategoriaDespesa.SALARIOS, "4200.00", hoje.minusDays(13), "Pix", "holerites.pdf");
        pagar(contasPagar, "Pró-labore · Lucas", "Lucas", CategoriaDespesa.PRO_LABORE, "3000.00", hoje.minusDays(13), "Pix", "pix-prolabore.pdf");
        pagar(contasPagar, "Atacadista Doce Ponto · NF 88213", "Atacadista Doce Ponto", CategoriaDespesa.INSUMOS, "1940.00", hoje.minusDays(12), "Pix", "nf-88213.pdf");
        pagar(contasPagar, "Laticínios Vale Verde · NF 5512", "Laticínios Vale Verde", CategoriaDespesa.INSUMOS, "1286.40", hoje.minusDays(9), "Pix", null);
        pagar(contasPagar, "Diárias do Rafael · semana passada", "Rafael (motoboy)", CategoriaDespesa.ENTREGAS, "504.40", hoje.minusDays(8), "Pix", null);

        // Contas a pagar pendentes (a primeira já está atrasada)
        lancar(contasPagar, "Água · mês passado", "Sabesp", CategoriaDespesa.AGUA, "180.00", hoje.minusDays(4));
        lancar(contasPagar, "Embalagens Festa Mais · pedido de hoje", "Embalagens Festa Mais", CategoriaDespesa.SEM_CATEGORIA, "312.00", hoje);
        lancar(contasPagar, "DAS · Simples Nacional", "Guia do contador", CategoriaDespesa.IMPOSTOS, "1105.00", hoje.plusDays(2));
        lancar(contasPagar, "Energia · Enel", "Enel", CategoriaDespesa.SEM_CATEGORIA, "650.00", hoje.plusDays(3));
        lancar(contasPagar, "Gás · 2 botijões P13", "Distribuidora local", CategoriaDespesa.GAS, "240.00", hoje.plusDays(3));
        lancar(contasPagar, "Internet · Vivo Fibra", "Vivo", CategoriaDespesa.INTERNET, "120.00", hoje.plusDays(3));
        lancar(contasPagar, "Diárias do Rafael · esta semana", "Rafael (motoboy)", CategoriaDespesa.ENTREGAS, "540.00", hoje.plusDays(6));
        lancar(contasPagar, "Atacadista Doce Ponto · compra quinzenal", "Atacadista Doce Ponto", CategoriaDespesa.INSUMOS, "2380.00", hoje.plusDays(9));

        // Contas a receber já quitadas (entradas realizadas)
        receber(contasReceber, 1021, "Renata Campos", "Bolo de aniversário 3 kg", "1250.00", hoje.minusDays(16), "1250.00", hoje.minusDays(16));
        receber(contasReceber, 1025, "Buffet Estrela", "Cento de docinhos ×8", "980.00", hoje.minusDays(11), "980.00", hoje.minusDays(11));
        receber(contasReceber, 1033, "Fernanda Rocha", "Naked cake e docinhos", "1420.00", hoje.minusDays(6), "1420.00", hoje.minusDays(6));
        receber(contasReceber, 1050, "João Pedro Alves", "Torta de limão", "107.00", hoje, "107.00", hoje.minusDays(1));

        // Contas a receber com sinal pago (falta o saldo)
        receber(contasReceber, 1052, "Mariana Souza", "Bolo de festa 2 kg + brigadeiro", "480.00", hoje.plusDays(1), "240.00", hoje.minusDays(5));
        receber(contasReceber, 1042, "Carlos Henrique Lima", "2× Brigadeiro gourmet · cento", "380.00", hoje, "190.00", hoje.minusDays(3));

        // Contas a receber sem nada pago (a primeira já está atrasada)
        receber(contasReceber, 1030, "Café da Praça ME", "20× Bolo de pote · faturado", "280.00", hoje.minusDays(10), null, null);
        receber(contasReceber, 1043, "Patrícia Oliveira", "Bolo de casamento 3 andares", "1800.00", hoje.plusDays(4), null, null);
        receber(contasReceber, 1065, "Luana Ferreira", "Bolo de pote ×6", "110.00", hoje.plusDays(2), null, null);
        receber(contasReceber, 1067, "Família Andrade", "Bolo de festa 1,5 kg", "190.00", hoje.plusDays(8), null, null);
        receber(contasReceber, 1047, "Café da Praça ME", "20× Bolo de pote · boleto", "292.00", hoje.plusDays(12), null, null);
    }

    private static ContaPagar lancar(ContaPagarDAO dao, String descricao, String favorecido, CategoriaDespesa categoria,
                                     String valor, LocalDate vencimento) {
        ContaPagar conta = new ContaPagar(descricao, favorecido, categoria, new BigDecimal(valor), vencimento);
        dao.salvar(conta);
        return conta;
    }

    private static void pagar(ContaPagarDAO dao, String descricao, String favorecido, CategoriaDespesa categoria,
                              String valor, LocalDate dia, String forma, String comprovante) {
        ContaPagar conta = lancar(dao, descricao, favorecido, categoria, valor, dia);
        conta.pagar(dia, forma);
        conta.setComprovante(comprovante);
        dao.atualizar(conta);
    }

    private static void receber(ContaReceberDAO dao, int pedido, String cliente, String descricao, String total,
                                LocalDate vencimento, String recebido, LocalDate recebidoEm) {
        ContaReceber conta = new ContaReceber(pedido, cliente, descricao, new BigDecimal(total), vencimento);
        dao.salvar(conta);
        if (recebido != null) {
            conta.receber(new BigDecimal(recebido), recebidoEm, "Pix");
            dao.atualizar(conta);
        }
    }
}

package coreerp.cozinha;

import coreerp.entrega.EntregaDTO;
import coreerp.entrega.SaidaParaEntregaDTO;
import coreerp.visual.Campos;
import coreerp.visual.Digitacao;
import coreerp.visual.Formatos;
import coreerp.visual.Tema;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pergunta ao operador quem leva o pedido, o custo do deslocamento e a taxa cobrada do cliente,
 * quando ele sai para entrega (RF08, UC49).
 *
 * <p>Se a entrega já foi combinada no pedido, o diálogo abre com o entregador e os valores dela.
 * Um dado errado mostra o aviso e reabre o diálogo com o que foi digitado. Quem chama manda o
 * resultado ao servidor pelo {@code EntregaRemoto}.</p>
 */
public final class DialogoSaidaParaEntrega {

    /** O tamanho máximo do nome do entregador, o mesmo do banco. */
    static final int TAMANHO_DO_ENTREGADOR = 120;

    /**
     * O que foi lido do diálogo: a saída pronta para mandar ao servidor, ou o aviso do que corrigir.
     *
     * @param saida a saída, ou {@code null} se algo estiver errado
     * @param erro  o aviso para o operador, ou {@code null} se deu certo
     */
    record Leitura(SaidaParaEntregaDTO saida, String erro) {
    }

    private DialogoSaidaParaEntrega() {
    }

    /**
     * Abre o diálogo e espera o operador confirmar ou cancelar.
     *
     * @param pai       a tela que abre o diálogo
     * @param idPedido  o pedido que está saindo
     * @param cliente   o nome do cliente, para o título
     * @param combinada a entrega já combinada no pedido, ou {@code null}
     * @return a saída para mandar ao servidor, ou {@code null} se o operador cancelar
     */
    public static SaidaParaEntregaDTO perguntar(Component pai, int idPedido, String cliente, EntregaDTO combinada) {
        JTextField entregador = Digitacao.limitar(Campos.estilizar(new JTextField(
                combinada == null ? "" : combinada.entregador()), "Nome do motoboy"), TAMANHO_DO_ENTREGADOR);
        JTextField custo = Digitacao.valor(Campos.estilizar(new JTextField(
                combinada == null ? "" : textoDoValor(combinada.custoEntrega())), "0,00"));
        JTextField taxa = Digitacao.valor(Campos.estilizar(new JTextField(
                combinada == null ? "" : textoDoValor(combinada.taxaCobradaCliente())), "0,00"));
        JPanel formulario = new JPanel(new GridLayout(0, 1, 0, Tema.SP_2));
        formulario.add(new JLabel("Entregador:"));
        formulario.add(entregador);
        formulario.add(new JLabel("Custo do deslocamento para a loja (R$):"));
        formulario.add(custo);
        formulario.add(new JLabel("Taxa de entrega cobrada do cliente (R$):"));
        formulario.add(taxa);
        String titulo = "Saída para entrega do pedido #" + idPedido + (cliente == null ? "" : " · " + cliente);
        while (true) {
            int resposta = JOptionPane.showConfirmDialog(pai, formulario, titulo, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (resposta != JOptionPane.OK_OPTION) {
                return null;
            }
            Leitura leitura = ler(idPedido, entregador.getText(), custo.getText(), taxa.getText());
            if (leitura.erro() == null) {
                return leitura.saida();
            }
            JOptionPane.showMessageDialog(pai, leitura.erro(), "Confira a saída para entrega", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Lê o que foi digitado e confere antes de mandar ao servidor.
     *
     * @param idPedido   o pedido que está saindo
     * @param entregador o nome digitado
     * @param custo      o custo digitado, ex.: "9,00" (vazio vale zero)
     * @param taxa       a taxa digitada, ex.: "14,00" (vazio vale zero)
     * @return a saída ou o aviso do que corrigir
     */
    static Leitura ler(int idPedido, String entregador, String custo, String taxa) {
        String nome = entregador == null ? "" : entregador.trim();
        if (nome.isEmpty()) {
            return new Leitura(null, "Informe quem vai levar o pedido.");
        }
        BigDecimal valorDoCusto = lerValor(custo);
        if (valorDoCusto == null || valorDoCusto.signum() < 0) {
            return new Leitura(null, "Digite o custo do deslocamento em reais, ex.: 9,00 (ou deixe vazio).");
        }
        BigDecimal valorDaTaxa = lerValor(taxa);
        if (valorDaTaxa == null || valorDaTaxa.signum() < 0) {
            return new Leitura(null, "Digite a taxa cobrada do cliente em reais, ex.: 14,00 (ou deixe vazio).");
        }
        return new Leitura(new SaidaParaEntregaDTO(idPedido, nome, valorDoCusto, valorDaTaxa), null);
    }

    /**
     * Lê um valor digitado no jeito brasileiro; vazio vale zero.
     *
     * @param texto o que foi digitado, ex.: "1.234,56"
     * @return o valor com 2 casas, ou {@code null} se o texto não for um número
     */
    static BigDecimal lerValor(String texto) {
        if (texto == null || texto.isBlank()) {
            return BigDecimal.ZERO.setScale(2);
        }
        try {
            return new BigDecimal(texto.trim().replace(".", "").replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String textoDoValor(BigDecimal valor) {
        return valor == null ? "" : Formatos.moeda(valor).replace("R$", "").trim();
    }
}

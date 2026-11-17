package org.example.cliente;

import org.example.principal.Tela;
import org.example.visual.Blocos;
import org.example.visual.Campos;
import org.example.visual.Chips;
import org.example.visual.Formatos;
import org.example.visual.Icone;
import org.example.visual.SeloStatus;
import org.example.visual.Tabela;
import org.example.visual.Tema;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Clientes (M04, Dupla 1): lista com recorrência e restrições alimentares.
 *
 * <p>Cliente recorrente = 3 ou mais pedidos nos últimos 12 meses, identificado pelo
 * telefone (RN09). CPF é opcional e aparece mascarado. A ficha do cliente (histórico,
 * consentimento LGPD, anonimizar) é a próxima tela desta dupla.</p>
 *
 * <p>Quando o {@code ClienteService} do Murilo estiver no Host, {@link #clientesDeExemplo()}
 * vira uma chamada a ele (dentro de um SwingWorker), devolvendo {@code ClienteDTO}.</p>
 */
public class TelaClientes extends JPanel implements Tela {

    /** Um cliente na lista. */
    record Cliente(String nome, String desde, String telefone, int pedidos, String ultimoPedido, String haQuanto,
                   BigDecimal totalGasto, String restricao) {
        boolean recorrente() {
            return pedidos >= 3;
        }
    }

    private final List<Cliente> todos = clientesDeExemplo();
    private final List<Cliente> mostrados = new ArrayList<>();
    private final Tabela tabela = new Tabela("Cliente", "Telefone", "Pedidos", "Último pedido", "Total gasto", "");
    private final JTextField busca = Campos.busca("Buscar por nome ou telefone", 340);
    private final JComboBox<String> ordenar = new JComboBox<>(new String[]{"Último pedido", "Nome", "Total gasto"});
    private final JLabel rodape = Blocos.texto("", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
    private String filtro = "Todos";

    /** Monta a tela. */
    public TelaClientes() {
        super(new BorderLayout());
        setOpaque(false);

        Chips chips = new Chips(t -> {
            filtro = t;
            filtrar();
        });
        chips.adicionar("Todos", todos.size(), null);
        chips.adicionar("Recorrentes", (int) todos.stream().filter(Cliente::recorrente).count(), null);
        chips.adicionar("Com restrição alimentar", (int) todos.stream().filter(c -> c.restricao() != null).count(), null);

        ordenar.setPreferredSize(new Dimension(170, Tema.ALTURA_CONTROLE));
        ordenar.addActionListener(e -> filtrar());
        JPanel ordenacao = Blocos.linha(Tema.SP_2,
                Blocos.texto("Ordenar por", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2), ordenar);

        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabela.setRowHeight(64);
        tabela.colunaDireita(2, 4);
        tabela.largura(0, 450, false).largura(1, 150, false).largura(2, 70, false)
                .largura(3, 140, false).largura(4, 130, false).largura(5, 50, true);
        tabela.aoClicarNaLinha(linha -> abrirFicha(mostrados.get(linha)));

        JPanel barra = Blocos.esquerdaDireita(Blocos.linha(Tema.SP_3, busca, chips), ordenacao);
        JLabel regra = Blocos.texto("Recorrente: 3 ou mais pedidos nos últimos 12 meses", Tema.Peso.REGULAR, Tema.FS_PEQUENO, Tema.TEXTO_2);
        add(tabela.emCartao(barra, Blocos.esquerdaDireita(rodape, regra)), BorderLayout.CENTER);
        filtrar();
    }

    private void filtrar() {
        String termo = busca.getText().trim().toLowerCase(Locale.ROOT);
        String digitos = termo.replaceAll("\\D", "");
        mostrados.clear();
        tabela.limpar();
        for (Cliente c : todos) {
            boolean passa = switch (filtro) {
                case "Recorrentes" -> c.recorrente();
                case "Com restrição alimentar" -> c.restricao() != null;
                default -> true;
            };
            boolean achou = termo.isEmpty() || c.nome().toLowerCase(Locale.ROOT).contains(termo)
                    || (!digitos.isEmpty() && c.telefone().replaceAll("\\D", "").contains(digitos));
            if (passa && achou) {
                mostrados.add(c);
            }
        }
        String ordem = (String) ordenar.getSelectedItem();
        if ("Nome".equals(ordem)) {
            mostrados.sort(Comparator.comparing(Cliente::nome));
        } else if ("Total gasto".equals(ordem)) {
            mostrados.sort(Comparator.comparing(Cliente::totalGasto).reversed());
        }
        for (Cliente c : mostrados) {
            List<Tabela.Selo> selos = new ArrayList<>();
            if (c.recorrente()) {
                selos.add(new Tabela.Selo("Recorrente", SeloStatus.Tom.VERDE, Icone.REPEAT));
            }
            if (c.restricao() != null) {
                selos.add(new Tabela.Selo(c.restricao(), SeloStatus.Tom.VERMELHO, Icone.TRIANGLE_ALERT));
            }
            tabela.linha(
                    new Tabela.Pessoa(c.nome(), c.desde(), selos),
                    Tabela.Texto.suave(c.telefone()),
                    new Tabela.Texto(String.valueOf(c.pedidos()), Tema.TEXTO_1, Tema.Peso.MEDIO),
                    c.ultimoPedido() == null ? Tabela.Texto.suave("—") : new Tabela.Duas(c.ultimoPedido(), c.haQuanto()),
                    Tabela.Texto.valor(Formatos.moeda(c.totalGasto())),
                    Icone.CHEVRON_RIGHT.rotulo(16, Tema.TEXTO_3));
        }
        long recorrentes = mostrados.stream().filter(Cliente::recorrente).count();
        rodape.setText(mostrados.size() + " de " + todos.size() + " clientes  ·  " + recorrentes + " recorrentes");
        tabela.repaint();
    }

    private void abrirFicha(Cliente c) {
        JOptionPane.showMessageDialog(this, c.nome() + "\n" + c.telefone() + " · " + c.pedidos() + " pedidos · "
                        + Formatos.moeda(c.totalGasto()) + "\n\nFicha do cliente (histórico, endereços, consentimento LGPD): em construção.",
                "Ficha do cliente", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Botão "Cadastrar cliente" do cabeçalho. */
    @Override
    public void acaoPrincipal() {
        JOptionPane.showMessageDialog(this, "Cadastro rápido: nome e telefone são obrigatórios; CPF é opcional.",
                "Cadastrar cliente", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Dados de exemplo (seção 9 do contexto do design)
    // ------------------------------------------------------------------

    private static List<Cliente> clientesDeExemplo() {
        return List.of(
                new Cliente("Mariana Souza", "Cliente desde 2025", "(11) 98421-3307", 7, "12/10/2026", "hoje", new BigDecimal("1260.50"), null),
                new Cliente("Carlos Henrique Lima", "Cliente desde 2026", "(11) 97330-1122", 4, "12/10/2026", "hoje", new BigDecimal("424.00"), "Alergia a amendoim"),
                new Cliente("João Pedro Alves", "Cliente desde 2026", "(11) 96655-4433", 3, "12/10/2026", "hoje", new BigDecimal("340.00"), null),
                new Cliente("Beatriz Santos", "Cliente desde 2026", "(11) 95544-3322", 2, "12/10/2026", "hoje", new BigDecimal("168.00"), "Sem lactose"),
                new Cliente("Café da Praça ME", "Pessoa jurídica · desde 2024", "(11) 3214-5566", 11, "08/10/2026", "há 4 dias", new BigDecimal("2520.00"), null),
                new Cliente("Fernanda Rocha", "Cliente desde 2026", "(11) 99145-7780", 2, "05/10/2026", "há 7 dias", new BigDecimal("192.00"), "Sem lactose"),
                new Cliente("Rodrigo Mendes", "Cliente desde 2025", "(11) 94433-2211", 2, "01/03/2025", "há mais de 1 ano", new BigDecimal("242.50"), "Sem glúten"),
                new Cliente("Patrícia Oliveira", "Cliente desde 2026", "(11) 98877-6655", 1, null, null, new BigDecimal("0.00"), "Sem lactose"));
    }
}

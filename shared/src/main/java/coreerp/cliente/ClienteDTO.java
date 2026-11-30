package coreerp.cliente;

import coreerp.lgpd.LgpdRemoto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Um cliente cadastrado (M04), com os telefones, os endereços e o resumo dos pedidos, como a tela
 * de clientes e o novo pedido mostram.
 *
 * <p>O resumo dos pedidos é calculado pelo servidor a cada consulta e não conta os pedidos
 * cancelados.</p>
 *
 * @param id                       o identificador do cliente, o que vai no {@code NovoPedidoDTO}
 * @param nome                     o nome do cliente (ou a razão social, se for empresa)
 * @param cpfCnpj                  o CPF (11 dígitos) ou o CNPJ (14), só com os dígitos
 * @param telefones                os telefones, só com os dígitos, na ordem do cadastro
 * @param enderecos                os endereços, na ordem do cadastro
 * @param pedidos                  quantos pedidos o cliente fez
 * @param pedidosNosUltimos12Meses quantos desses foram feitos nos últimos 12 meses
 * @param ultimoPedido             quando foi o último pedido, ou {@code null} se ainda não fez
 * @param totalGasto               a soma dos totais dos pedidos
 */
public record ClienteDTO(int id, String nome, String cpfCnpj, List<String> telefones, List<EnderecoDTO> enderecos,
                         int pedidos, int pedidosNosUltimos12Meses, LocalDateTime ultimoPedido,
                         BigDecimal totalGasto) implements Serializable {

    /** Quantos pedidos nos últimos 12 meses fazem o cliente ser recorrente. */
    public static final int PEDIDOS_DO_RECORRENTE = 3;

    /**
     * Guarda cópias que não podem ser alteradas das listas.
     */
    public ClienteDTO {
        telefones = telefones == null ? List.of() : List.copyOf(telefones);
        enderecos = enderecos == null ? List.of() : List.copyOf(enderecos);
    }

    /**
     * Diz se o cliente é recorrente: {@value #PEDIDOS_DO_RECORRENTE} ou mais pedidos nos últimos
     * 12 meses.
     *
     * @return {@code true} se é recorrente
     */
    public boolean recorrente() {
        return pedidosNosUltimos12Meses >= PEDIDOS_DO_RECORRENTE;
    }

    /**
     * Diz se o cliente é uma empresa, pelo documento: o CNPJ tem 14 dígitos. Um cliente anonimizado
     * não conta, porque o documento que ficou no lugar também tem 14 dígitos.
     *
     * @return {@code true} se o documento é um CNPJ
     */
    public boolean empresa() {
        return cpfCnpj != null && cpfCnpj.length() == 14 && !anonimizado();
    }

    /**
     * Diz se os dados pessoais do cliente foram anonimizados pela LGPD (RNF03).
     *
     * @return {@code true} se o nome é o que a anonimização deixa no lugar
     */
    public boolean anonimizado() {
        return nome != null && nome.startsWith(LgpdRemoto.NOME_ANONIMO);
    }
}

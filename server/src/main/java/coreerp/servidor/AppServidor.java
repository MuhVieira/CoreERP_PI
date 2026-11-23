package coreerp.servidor;

import coreerp.comum.Rede;
import coreerp.financeiro.FinanceiroRemoto;
import coreerp.financeiro.dao.ContaPagarDAO;
import coreerp.financeiro.dao.ContaPagarEmMemoriaDAO;
import coreerp.financeiro.dao.ContaReceberDAO;
import coreerp.financeiro.dao.ContaReceberEmMemoriaDAO;
import coreerp.financeiro.remoto.FinanceiroRemotoImpl;
import coreerp.financeiro.service.ContaPagarService;
import coreerp.financeiro.service.ContaReceberService;
import coreerp.financeiro.service.FluxoDeCaixaService;
import coreerp.provisorio.FinanceiroDeExemplo;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.remoto.UsuarioRemotoProvisorio;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Ponto de entrada do servidor: a máquina que guarda o PostgreSQL e atende as 2 estações.
 *
 * <p>Ao iniciar, cria o registro RMI na porta {@link Rede#PORTA_SERVIDOR} e publica os
 * módulos. As estações se conectam com {@code -Dcoreerp.servidor=<IP mostrado no console>}.
 * O processo continua rodando até ser fechado (Ctrl+C ou o botão de parar da IDE).</p>
 *
 * <p>Opções de linha de comando:</p>
 * <ul>
 *   <li>{@code -Djava.rmi.server.hostname=192.168.0.10}: força o IP anunciado às estações
 *       (sem ela, o IP da rede local é descoberto sozinho)</li>
 *   <li>{@code -Dcoreerp.porta=1099}: troca a porta</li>
 * </ul>
 */
public class AppServidor {

    /** Saldo mínimo que a loja quer manter no caixa. Depois vem dos parâmetros (M12). */
    private static final BigDecimal RESERVA_MINIMA = new BigDecimal("3000.00");

    private AppServidor() {
    }

    /**
     * Inicia o servidor.
     *
     * @param args não usados
     * @throws RemoteException se a porta já estiver em uso
     */
    public static void main(String[] args) throws RemoteException {
        String ip = Rede.prepararEnderecoDestaMaquina();
        ServidorRmi servidor = ServidorRmi.iniciar(Rede.portaDoServidor());

        publicarModulos(servidor);

        Runtime.getRuntime().addShutdownHook(new Thread(servidor::close));

        System.out.println("Servidor do CoreERP no ar.");
        System.out.println("  IP:     " + ip);
        System.out.println("  Porta:  " + servidor.porta());
        System.out.println("  Módulos: " + String.join(", ", servidor.nomesPublicados()));
        System.out.println("Nas estações: -D" + Rede.PROPRIEDADE_SERVIDOR + "=" + ip);
    }

    /**
     * Publica na rede um objeto para cada contrato do {@code shared}.
     * Cada módulo novo entra aqui com uma linha.
     *
     * @param servidor o registro RMI já iniciado
     * @throws RemoteException se algum objeto não puder ser publicado
     */
    static void publicarModulos(ServidorRmi servidor) throws RemoteException {
        servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoProvisorio());
        servidor.publicar(FinanceiroRemoto.class, criarFinanceiro(Clock.systemDefaultZone()));
    }

    /**
     * Monta o Financeiro (M08): DAOs, services e a implementação remota.
     *
     * <p>Por enquanto as contas ficam na memória do servidor e começam com as contas de
     * exemplo ({@link FinanceiroDeExemplo}). Quando o banco estiver ligado, trocar os DAOs
     * em memória pelos do Hibernate e apagar a linha do {@code FinanceiroDeExemplo}.</p>
     *
     * @param relogio de onde vem a data de hoje
     * @return a implementação pronta para publicar
     */
    static FinanceiroRemotoImpl criarFinanceiro(Clock relogio) {
        ContaPagarDAO contasPagar = new ContaPagarEmMemoriaDAO();
        ContaReceberDAO contasReceber = new ContaReceberEmMemoriaDAO();
        FinanceiroDeExemplo.carregar(contasPagar, contasReceber, LocalDate.now(relogio));
        return new FinanceiroRemotoImpl(
                new ContaPagarService(contasPagar, relogio),
                new ContaReceberService(contasReceber, relogio),
                new FluxoDeCaixaService(contasPagar, contasReceber, relogio,
                        FinanceiroDeExemplo.SALDO_INICIAL, RESERVA_MINIMA));
    }
}

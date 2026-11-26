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
import coreerp.usuario.GestaoDeUsuariosRemoto;
import coreerp.usuario.UsuarioRemoto;
import coreerp.usuario.dao.FuncionarioHibernateDAO;
import coreerp.usuario.remoto.GestaoDeUsuariosRemotoImpl;
import coreerp.usuario.remoto.UsuarioRemotoImpl;
import coreerp.usuario.service.HashDeSenha;
import coreerp.usuario.service.UsuarioService;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ponto de entrada do servidor: a máquina que guarda o PostgreSQL e atende as 2 estações.
 *
 * <p>Ao iniciar, conecta ao banco ({@link Persistencia}), cria o registro RMI na porta
 * {@link Rede#PORTA_SERVIDOR} e publica os módulos. As estações se conectam com
 * {@code -Dcoreerp.servidor=<IP mostrado no console>}. O processo continua rodando até ser
 * fechado (Ctrl+C ou o botão de parar da IDE).</p>
 *
 * <p>Se o banco não estiver disponível, o servidor abre assim mesmo, avisa no console e publica
 * só os módulos que não usam o banco. O login (M01) usa o banco: sem ele, ninguém consegue entrar
 * nas estações.</p>
 *
 * <p>Opções de linha de comando:</p>
 * <ul>
 *   <li>{@code -Djava.rmi.server.hostname=192.168.0.10}: força o IP anunciado às estações
 *       (sem ela, o IP da rede local é descoberto sozinho)</li>
 *   <li>{@code -Dcoreerp.porta=1099}: troca a porta</li>
 *   <li>{@code -Dcoreerp.banco.url}, {@code -Dcoreerp.banco.usuario} e {@code -Dcoreerp.banco.senha}:
 *       o banco (ver {@link ConfiguracaoBanco})</li>
 * </ul>
 */
public class AppServidor {

    /** Saldo mínimo que a loja quer manter no caixa. Depois vem dos parâmetros (M12). */
    private static final BigDecimal RESERVA_MINIMA = new BigDecimal("3000.00");

    /** Log do Hibernate: guardado aqui para o nível configurado não se perder. */
    private static final Logger LOG_HIBERNATE = Logger.getLogger("org.hibernate");

    private AppServidor() {
    }

    /**
     * Inicia o servidor.
     *
     * @param args não usados
     * @throws RemoteException se a porta já estiver em uso
     */
    public static void main(String[] args) throws RemoteException {
        LOG_HIBERNATE.setLevel(Level.WARNING);
        String ip = Rede.prepararEnderecoDestaMaquina();
        ConfiguracaoBanco configuracaoBanco = ConfiguracaoBanco.lerDoAmbiente();
        Optional<Persistencia> banco = conectarAoBanco(configuracaoBanco);
        ServidorRmi servidor = ServidorRmi.iniciar(Rede.portaDoServidor());

        publicarModulos(servidor, banco);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.close();
            banco.ifPresent(Persistencia::close);
        }));

        System.out.println("Servidor do CoreERP no ar.");
        System.out.println("  IP:     " + ip);
        System.out.println("  Porta:  " + servidor.porta());
        System.out.println("  Banco:  " + banco
                .map(persistencia -> persistencia.descricaoDoBanco() + " em " + configuracaoBanco)
                .orElse("NÃO conectado (veja o aviso acima)"));
        System.out.println("  Módulos: " + String.join(", ", servidor.nomesPublicados()));
        System.out.println("Nas estações: -D" + Rede.PROPRIEDADE_SERVIDOR + "=" + ip);
    }

    /**
     * Conecta ao banco. Se não conseguir, avisa no console e deixa o servidor seguir sem banco.
     *
     * @param configuracao endereço e credenciais do banco
     * @return a persistência, ou vazio se o banco não estiver disponível
     */
    static Optional<Persistencia> conectarAoBanco(ConfiguracaoBanco configuracao) {
        try {
            return Optional.of(Persistencia.conectar(configuracao));
        } catch (IllegalStateException e) {
            System.err.println("AVISO: " + e.getMessage());
            System.err.println("AVISO: o servidor vai abrir sem banco; os módulos que usam o banco não serão publicados.");
            return Optional.empty();
        }
    }

    /**
     * Publica na rede um objeto para cada contrato do {@code shared}.
     * Cada módulo novo entra aqui com uma linha.
     *
     * <p>Os módulos que usam o banco só são publicados quando ele está conectado.</p>
     *
     * @param servidor o registro RMI já iniciado
     * @param banco    a persistência, ou vazio se o servidor abriu sem banco
     * @throws RemoteException se algum objeto não puder ser publicado
     */
    static void publicarModulos(ServidorRmi servidor, Optional<Persistencia> banco) throws RemoteException {
        Clock relogio = Clock.systemDefaultZone();
        if (banco.isPresent()) {
            UsuarioService usuarios = criarUsuarios(banco.get(), relogio);
            servidor.publicar(UsuarioRemoto.class, new UsuarioRemotoImpl(usuarios));
            servidor.publicar(GestaoDeUsuariosRemoto.class, new GestaoDeUsuariosRemotoImpl(usuarios));
            if (!usuarios.existeSuperAdmin()) {
                System.err.println("AVISO: nenhum Super Admin no banco: ninguém consegue cadastrar usuários. "
                        + "Crie o primeiro pelo README, seção 4 (\"Primeiro Super Admin\").");
            }
        } else {
            System.err.println("AVISO: sem banco, o login não foi publicado: ninguém consegue entrar nas estações.");
        }
        servidor.publicar(FinanceiroRemoto.class, criarFinanceiro(relogio));
    }

    /**
     * Monta o M01 (login e usuários) sobre o banco: DAO, hash de senha e service.
     *
     * @param banco   a persistência do servidor
     * @param relogio de onde vem a hora gravada no log de auditoria
     * @return o service pronto para as duas implementações remotas do M01
     */
    static UsuarioService criarUsuarios(Persistencia banco, Clock relogio) {
        return new UsuarioService(new FuncionarioHibernateDAO(banco.fabrica()), new HashDeSenha(), relogio);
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

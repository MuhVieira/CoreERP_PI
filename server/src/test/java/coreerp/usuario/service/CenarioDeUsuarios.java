package coreerp.usuario.service;

import coreerp.comum.Documentos;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioEmMemoriaDAO;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Cenário usado nos testes do M01: o DAO em memória com os setores e cargos do
 * {@code 03_dados.sql} que interessam, um relógio parado em 25/11/2026 14:30 e o Lucas já
 * cadastrado como Super Admin (RN01: no piloto, ele acumula Administrativo e Super Admin).
 *
 * <p>O hash usa poucas repetições só para os testes rodarem rápido.</p>
 */
public final class CenarioDeUsuarios {

    /** Senha do Lucas no cenário. */
    public static final String SENHA_DO_LUCAS = "senha-do-lucas";

    /** O mesmo relógio para todos os testes: 25/11/2026, 14:30 em São Paulo. */
    public static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-11-25T17:30:00Z"),
            ZoneId.of("America/Sao_Paulo"));

    private int proximoCpf = 1;

    public final FuncionarioEmMemoriaDAO dao = new FuncionarioEmMemoriaDAO();
    public final HashDeSenha hash = new HashDeSenha(1_000);
    public final UsuarioService service = new UsuarioService(dao, hash, RELOGIO);
    public final Setor administrativo = dao.adicionarSetor("Administrativo");
    public final Setor atendimento = dao.adicionarSetor("Atendimento");
    public final Cargo gerente = dao.adicionarCargo("Gerente Administrativo", new BigDecimal("4500.00"));
    public final Cargo atendente = dao.adicionarCargo("Atendente", new BigDecimal("1900.00"));
    public final Funcionario lucas = gravar("Lucas", "lucas", SENHA_DO_LUCAS, Papel.SUPER_ADMIN);

    /**
     * Grava um funcionário direto no DAO, sem passar pelas regras do service, como se ele já
     * estivesse no banco.
     *
     * @param nome  o nome
     * @param login o login
     * @param senha a senha, que vira hash
     * @param papel o papel, ou {@code null} para imitar um papel antigo do banco
     * @return o funcionário gravado
     */
    public Funcionario gravar(String nome, String login, String senha, Papel papel) {
        Funcionario f = new Funcionario(nome, proximoCpfValido(), login + "@saboremagia.com.br",
                LocalDate.of(1990, 5, 20), LocalDate.of(2022, 2, 1), login, papel);
        f.setSetor(atendimento);
        f.setCargo(atendente);
        f.setSenhaHash(hash.gerar(senha.toCharArray()));
        dao.cadastrar(f, new LogAuditoria(f, "Carga do cenário de teste", "funcionario", LocalDateTime.now(RELOGIO)));
        return f;
    }

    private String proximoCpfValido() {
        String base = String.format("%09d", proximoCpf++);
        for (int verificadores = 0; verificadores < 100; verificadores++) {
            String cpf = base + String.format("%02d", verificadores);
            if (Documentos.cpfValido(cpf)) {
                return cpf;
            }
        }
        throw new IllegalStateException("Sem CPF válido para " + base);
    }

    /**
     * Um funcionário novo com dados válidos, ainda não gravado, para os testes do cadastro.
     *
     * @return a Leonor, Operacional, pronta para o {@link UsuarioService#cadastrar}
     */
    public static Funcionario leonor() {
        return new Funcionario("Leonor Martins", "123.456.789-09", "Leonor@SaboreMagia.com.br",
                LocalDate.of(1998, 8, 15), LocalDate.of(2023, 3, 1), "Leonor", Papel.OPERACIONAL);
    }
}

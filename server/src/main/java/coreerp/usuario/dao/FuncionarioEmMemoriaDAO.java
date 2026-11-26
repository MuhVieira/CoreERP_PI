package coreerp.usuario.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Implementação de {@link FuncionarioDAO} que guarda tudo numa lista na memória.
 *
 * <p>Serve para testar as regras do {@code UsuarioService} sem precisar do PostgreSQL. Ela imita
 * as restrições do banco que importam para as regras: login, CPF e e-mail não se repetem, e o
 * identificador é gerado na hora de gravar. Os setores e cargos entram por
 * {@link #adicionarSetor(String)} e {@link #adicionarCargo(String, BigDecimal)}, já que o M01 não
 * cadastra nenhum dos dois.</p>
 */
public class FuncionarioEmMemoriaDAO implements FuncionarioDAO {

    private final Map<Integer, Funcionario> funcionarios = new LinkedHashMap<>();
    private final Map<Integer, Setor> setores = new LinkedHashMap<>();
    private final Map<Integer, Cargo> cargos = new LinkedHashMap<>();
    private final List<LogAuditoria> registros = new ArrayList<>();
    private int proximoId = 1;

    /** Cria o DAO vazio, sem setores, cargos nem funcionários. */
    public FuncionarioEmMemoriaDAO() {
    }

    /**
     * Coloca um setor na memória, como se ele viesse do {@code 03_dados.sql}.
     *
     * @param nome o nome do setor
     * @return o setor, já com identificador
     */
    public Setor adicionarSetor(String nome) {
        Setor setor = new Setor(nome);
        setor.setIdSetor(setores.size() + 1);
        setores.put(setor.getIdSetor(), setor);
        return setor;
    }

    /**
     * Coloca um cargo na memória, como se ele viesse do {@code 03_dados.sql}.
     *
     * @param nome        o nome do cargo
     * @param salarioBase o salário base
     * @return o cargo, já com identificador
     */
    public Cargo adicionarCargo(String nome, BigDecimal salarioBase) {
        Cargo cargo = new Cargo(nome, salarioBase);
        cargo.setIdCargo(cargos.size() + 1);
        cargos.put(cargo.getIdCargo(), cargo);
        return cargo;
    }

    /**
     * As linhas de log gravadas até agora, na ordem em que entraram.
     *
     * @return a lista, sem poder ser alterada por fora
     */
    public List<LogAuditoria> registros() {
        return Collections.unmodifiableList(registros);
    }

    @Override
    public Funcionario buscarPorId(int idFuncionario) {
        return funcionarios.get(idFuncionario);
    }

    @Override
    public Funcionario buscarPorLogin(String login) {
        if (login == null) {
            return null;
        }
        String procurado = login.trim().toLowerCase(Locale.ROOT);
        return funcionarios.values().stream()
                .filter(f -> f.getLogin().toLowerCase(Locale.ROOT).equals(procurado))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<Funcionario> listarTodos() {
        return funcionarios.values().stream()
                .sorted(Comparator.comparing(Funcionario::getNome))
                .toList();
    }

    @Override
    public boolean cpfEmUso(String cpf) {
        return funcionarios.values().stream().anyMatch(f -> f.getCpf().equals(cpf));
    }

    @Override
    public boolean emailEmUso(String email) {
        return funcionarios.values().stream().anyMatch(f -> f.getEmail().equalsIgnoreCase(email.trim()));
    }

    @Override
    public long contarPorPapel(Papel papel) {
        return funcionarios.values().stream().filter(f -> f.getPapel() == papel).count();
    }

    @Override
    public void cadastrar(Funcionario novo, LogAuditoria registro) {
        if (buscarPorLogin(novo.getLogin()) != null || cpfEmUso(novo.getCpf()) || emailEmUso(novo.getEmail())) {
            throw new RegraDeNegocioException(
                    "Não foi possível gravar o usuário: o login, o CPF ou o e-mail já está cadastrado.");
        }
        novo.setIdFuncionario(proximoId++);
        funcionarios.put(novo.getIdFuncionario(), novo);
        registros.add(registro);
    }

    @Override
    public void atualizar(Funcionario funcionario, LogAuditoria registro) {
        if (!funcionarios.containsKey(funcionario.getIdFuncionario())) {
            throw new IllegalArgumentException(
                    "Funcionário com ID " + funcionario.getIdFuncionario() + " não foi encontrado.");
        }
        funcionarios.put(funcionario.getIdFuncionario(), funcionario);
        registros.add(registro);
    }

    @Override
    public List<Setor> listarSetores() {
        return setores.values().stream().sorted(Comparator.comparing(Setor::getNome)).toList();
    }

    @Override
    public List<Cargo> listarCargos() {
        return cargos.values().stream().sorted(Comparator.comparing(Cargo::getNome)).toList();
    }

    @Override
    public Setor buscarSetor(int idSetor) {
        return setores.get(idSetor);
    }

    @Override
    public Cargo buscarCargo(int idCargo) {
        return cargos.get(idCargo);
    }
}

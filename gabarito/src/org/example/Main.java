package org.example;

import org.example.dao.EquipamentoDAO;
import org.example.dao.EquipamentoEmMemoriaDAO;
import org.example.exception.RegraDeNegocioException;
import org.example.model.Equipamento;
import org.example.service.EquipamentoService;

import java.math.BigDecimal;
import java.time.LocalDate;

/*
 * MAIN — ponto de entrada do programa e "montador" das peças.
 *
 * Aqui não há regra de negócio. O Main só:
 *   1. Monta as camadas (cria o DAO e entrega ao service).
 *   2. Usa o service, como um usuário usaria pelas telas.
 *   3. Mostra os resultados e os erros na tela.
 *
 * Fluxo de cada chamada:  Main -> Service -> (Model + DAO)
 */
public class Main {

    public static void main(String[] args) {

        // ---- 1. MONTAGEM ----
        // A variável é do tipo da INTERFACE (EquipamentoDAO), e o objeto é da
        // implementação (EquipamentoEmMemoriaDAO). Para usar um banco de dados
        // no futuro, só esta linha muda.
        EquipamentoDAO dao = new EquipamentoEmMemoriaDAO();
        EquipamentoService service = new EquipamentoService(dao);

        // ---- 2. CADASTROS VÁLIDOS ----
        titulo("Cadastrando equipamentos");
        // new BigDecimal("15000.00"): sempre crie BigDecimal a partir de TEXTO.
        // new BigDecimal(15000.00) (com double) já carregaria o erro de arredondamento.
        Equipamento torno = service.cadastrar("PAT-0001", "Torno CNC",
                new BigDecimal("15000.00"), LocalDate.of(2024, 3, 10), 500);
        Equipamento prensa = service.cadastrar("PAT-0002", "Prensa hidráulica",
                new BigDecimal("8200.50"), LocalDate.of(2025, 1, 22), 200);

        // O id foi gerado pelo DAO no momento do salvar().
        System.out.println("Cadastrado: " + torno);
        System.out.println("Cadastrado: " + prensa);

        // ---- 3. CADASTROS INVÁLIDOS ----
        // try/catch: "tente fazer isto; se der RegraDeNegocioException, faça aquilo".
        // Sem o catch, a exceção encerraria o programa.
        titulo("Tentando cadastros inválidos");
        try {
            service.cadastrar("PAT-0001", "Furadeira", new BigDecimal("900"),
                    LocalDate.of(2025, 5, 1), 100);
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // patrimônio repetido
        }
        try {
            service.cadastrar("PAT-0003", "", new BigDecimal("900"),
                    LocalDate.of(2025, 5, 1), 100);
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // nome vazio
        }
        try {
            service.cadastrar("PAT-0004", "Esmerilhadeira", new BigDecimal("-50"),
                    LocalDate.of(2025, 5, 1), 100);
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // valor negativo
        }

        // ---- 4. OPERAÇÕES DO DIA A DIA ----
        titulo("Registrando uso");
        service.registrarUso(prensa.getId(), 150);
        service.registrarUso(prensa.getId(), 60);
        service.registrarUso(torno.getId(), 120);
        System.out.println(service.buscarPorId(prensa.getId()));
        System.out.println(service.buscarPorId(torno.getId()));

        try {
            service.registrarUso(torno.getId(), -5);
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // regra do MODEL
        }

        // ---- 5. RELATÓRIO ----
        titulo("Equipamentos que precisam de manutenção");
        for (Equipamento e : service.listarQuePrecisamDeManutencao()) {
            System.out.println("- " + e.getNome() + " (" + e.getHorasDeUso() + "h)");
        }

        // ---- 6. MUDANÇAS DE STATUS ----
        titulo("Manutenção da prensa");
        service.enviarParaManutencao(prensa.getId());
        System.out.println("Status: " + service.buscarPorId(prensa.getId()).getStatus().getDescricao());
        try {
            service.registrarUso(prensa.getId(), 10);
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // não pode usar em manutenção
        }
        service.concluirManutencao(prensa.getId());
        System.out.println("Depois da manutenção: " + service.buscarPorId(prensa.getId()));

        // ---- 7. DESATIVAR E EXCLUIR ----
        titulo("Desativando e excluindo o torno");
        try {
            service.excluir(torno.getId());
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // precisa desativar antes
        }
        service.desativar(torno.getId());
        service.excluir(torno.getId());

        try {
            service.buscarPorId(torno.getId());
        } catch (RegraDeNegocioException e) {
            System.out.println("Erro: " + e.getMessage()); // não existe mais
        }

        // ---- 8. LISTAGEM FINAL ----
        titulo("Todos os equipamentos");
        for (Equipamento e : service.listarTodos()) {
            System.out.println(e);
        }
    }

    // Método auxiliar só para deixar a saída organizada.
    // "private static": usado apenas aqui dentro, sem precisar de um objeto Main.
    private static void titulo(String texto) {
        System.out.println();
        System.out.println("=== " + texto + " ===");
    }
}

package coreerp.importacao.service;

import coreerp.importacao.ErroDeImportacaoDTO;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A carga inicial de insumos por CSV (RF19): confere o arquivo e grava tudo ou nada.
 *
 * <p>Além do formato, confere se o insumo já está cadastrado (pelo nome, sem diferenciar maiúsculas).
 * A gravação de cada insumo chega pronta pelo construtor, para este módulo não depender de como o
 * estoque grava; quem liga deve gravar todos numa transação só.</p>
 */
public class ImportacaoDeInsumosService {

    private final LeitorDeCsvDeInsumos leitor;
    private final Predicate<String> jaCadastrado;
    private final Consumer<List<LinhaDeInsumoDTO>> gravarTodos;

    /**
     * Cria o service.
     *
     * @param leitor       o leitor do CSV
     * @param jaCadastrado diz se já existe um insumo com o nome (sem diferenciar maiúsculas)
     * @param gravarTodos  grava as linhas conferidas, numa transação só
     */
    public ImportacaoDeInsumosService(LeitorDeCsvDeInsumos leitor, Predicate<String> jaCadastrado,
                                      Consumer<List<LinhaDeInsumoDTO>> gravarTodos) {
        this.leitor = leitor;
        this.jaCadastrado = jaCadastrado;
        this.gravarTodos = gravarTodos;
    }

    /**
     * Confere o arquivo sem gravar.
     *
     * @param conteudo o texto do arquivo
     * @return as linhas certas e os erros
     */
    public ResultadoDaImportacaoDTO conferir(String conteudo) {
        ResultadoDaImportacaoDTO lido = leitor.ler(conteudo);
        List<LinhaDeInsumoDTO> validas = new ArrayList<>();
        List<ErroDeImportacaoDTO> erros = new ArrayList<>(lido.erros());
        for (LinhaDeInsumoDTO linha : lido.validas()) {
            if (jaCadastrado.test(linha.nome())) {
                erros.add(new ErroDeImportacaoDTO(linha.linha(), "O insumo \"" + linha.nome() + "\" já está cadastrado."));
            } else {
                validas.add(linha);
            }
        }
        erros.sort((a, b) -> Integer.compare(a.linha(), b.linha()));
        return new ResultadoDaImportacaoDTO(validas, erros, 0);
    }

    /**
     * Confere e grava, só se não houver erro.
     *
     * @param conteudo o texto do arquivo
     * @return o resultado, com quantos insumos foram gravados
     */
    public ResultadoDaImportacaoDTO importar(String conteudo) {
        ResultadoDaImportacaoDTO conferido = conferir(conteudo);
        if (!conferido.podeGravar()) {
            return conferido;
        }
        gravarTodos.accept(conferido.validas());
        return new ResultadoDaImportacaoDTO(conferido.validas(), List.of(), conferido.validas().size());
    }
}

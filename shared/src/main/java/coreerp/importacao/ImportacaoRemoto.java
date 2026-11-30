package coreerp.importacao;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato da carga inicial por planilha (RF19) para as estações, implementado no servidor.
 *
 * <p>O arquivo é um CSV em UTF-8, separado por ponto e vírgula, com vírgula decimal, como o Excel e
 * o LibreOffice gravam em português. A primeira linha é o cabeçalho:</p>
 * <pre>
 *   nome;unidade;estoque_minimo;custo_unitario;validade
 *   Farinha de trigo;kg;5;4,8900;
 *   Leite condensado;un;12;6,2500;31/01/2027
 * </pre>
 * <p>A importação é tudo ou nada: com qualquer erro, nada é gravado.</p>
 */
public interface ImportacaoRemoto extends Remote {

    /**
     * Confere o CSV de insumos sem gravar nada, para mostrar os erros antes.
     *
     * @param conteudo o texto do arquivo
     * @return as linhas certas e os erros
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    ResultadoDaImportacaoDTO conferirInsumos(String conteudo) throws RemoteException;

    /**
     * Confere e grava os insumos do CSV, só se não houver nenhum erro. Só o Administrativo e o Super
     * Admin importam, e a importação vai para o log de auditoria.
     *
     * @param idQuemFaz o usuário logado
     * @param conteudo  o texto do arquivo
     * @return as linhas, os erros e quantos insumos foram gravados
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    ResultadoDaImportacaoDTO importarInsumos(long idQuemFaz, String conteudo) throws RemoteException;
}

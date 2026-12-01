package coreerp.servidor;

import coreerp.comum.TipoMudanca;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.rmi.Remote;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Envolve uma implementação remota publicada no {@link ServidorRmi} para disparar
 * {@link CentralDeNotificacoes#notificar(TipoMudanca)} sempre que uma operação de escrita
 * terminar com sucesso.
 *
 * <p>Operações somente leitura ({@code listar*}, {@code buscar*}, {@code verificar*},
 * {@code conferir*}, etc.) e operações que lançam exceção (ex.: {@code RegraDeNegocioException})
 * não disparam notificação.</p>
 */
final class NotificadorDeMudancas {

    private static final Set<String> LEITURAS_EXATAS = Set.of(
            "fichaTecnica", "fluxoDeCaixa", "painel", "resultadoEntre",
            "resumo", "listaDeCompras", "entrar");

    private NotificadorDeMudancas() {
    }

    static <T extends Remote> T envolver(Class<T> contrato, T alvo, TipoMudanca tipo,
                                         Consumer<TipoMudanca> notificar) {
        Objects.requireNonNull(contrato, "contrato");
        Objects.requireNonNull(alvo, "alvo");
        Objects.requireNonNull(tipo, "tipo");
        Objects.requireNonNull(notificar, "notificar");

        Object proxy = Proxy.newProxyInstance(
                contrato.getClassLoader(),
                new Class<?>[]{contrato},
                (_, metodo, args) -> invocar(alvo, metodo, args, tipo, notificar));
        return contrato.cast(proxy);
    }

    private static Object invocar(Object alvo, Method metodo, Object[] args, TipoMudanca tipo,
                                  Consumer<TipoMudanca> notificar) throws Throwable {
        Object resultado;
        try {
            resultado = metodo.invoke(alvo, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
        if (ehEscrita(metodo)) {
            notificar.accept(tipo);
        }
        return resultado;
    }

    static boolean ehEscrita(Method metodo) {
        if (metodo.getDeclaringClass() == Object.class) {
            return false;
        }
        String nome = metodo.getName();
        if (nome.startsWith("listar") || nome.startsWith("buscar")
                || nome.startsWith("verificar") || nome.startsWith("conferir")) {
            return false;
        }
        return !LEITURAS_EXATAS.contains(nome);
    }
}

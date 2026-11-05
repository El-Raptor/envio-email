package br.com.sankhya.util;

/** Log simples no server.log do Wildfly, com prefixo da origem. */
public final class Log {

    private Log() {
    }

    public static void info(Class<?> origem, String mensagem) {
        System.out.println("[" + origem.getSimpleName() + "] " + mensagem);
    }
}

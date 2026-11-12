package org.example.usuario;

/**
 * Os papéis de usuário do CoreERP (RN01).
 *
 * <p>O papel decide o que cada pessoa vê no menu e o que pode fazer.</p>
 */
public enum Papel {

    /** Atendimento, cozinha e estoque (ex.: Leonor e José). Não vê valores do financeiro. */
    OPERACIONAL("Operacional"),

    /** Dono ou gerente (ex.: Lucas). Acessa as operações e a gestão financeira. */
    ADMINISTRATIVO("Administrativo"),

    /** Acesso total, inclusive usuários e configurações do sistema. */
    SUPER_ADMIN("Super Admin");

    private final String nomeExibicao;

    Papel(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    /**
     * Nome do papel para mostrar na tela.
     *
     * @return o nome em linguagem de loja, ex.: "Administrativo"
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }
}

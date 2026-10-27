package org.example.model;

/*
 * ENUM: um tipo com uma lista FECHADA de valores possíveis.
 *
 * Por que não usar uma String ("disponivel", "Disponível", "DISPONIVEL"...)?
 * Com String, qualquer texto é aceito e um erro de digitação só aparece quando
 * o programa já está rodando. Com enum, o COMPILADOR só aceita os valores
 * abaixo — se você escrever StatusEquipamento.DISPONIVLE, nem compila.
 *
 * 👉 No seu módulo: a unidade de medida do insumo é uma ótima candidata a enum.
 */
public enum StatusEquipamento {

    // Cada valor pode receber dados no "construtor" do enum.
    // Aqui guardamos um texto amigável para mostrar ao usuário.
    DISPONIVEL("Disponível"),
    EM_USO("Em uso"),
    EM_MANUTENCAO("Em manutenção"),
    DESATIVADO("Desativado");

    // Atributo de cada valor do enum. É "final" porque nunca muda.
    private final String descricao;

    // O construtor de um enum é sempre privado: ninguém de fora cria
    // novos valores, eles são só os quatro listados acima.
    StatusEquipamento(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}

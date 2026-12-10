package br.edu.yuri.memora.model;

// Uma partida registrada no WebService (cada item do array "jogadas" do JSON).
public class Partida {
    private int id;
    private String jogador;
    private String data;
    private int pontuacao;
    private int duracao;

    // 0 = sem medalha; 1, 2 ou 3 = lugar entre as maiores pontuações da lista na tela
    private int medalha;

    public Partida(int id, String jogador, String data, int pontuacao, int duracao) {
        this.id = id;
        this.jogador = jogador;
        this.data = data;
        this.pontuacao = pontuacao;
        this.duracao = duracao;
        this.medalha = 0;
    }

    public int getId() { return id; }
    public String getJogador() { return jogador; }
    public String getData() { return data; }
    public int getPontuacao() { return pontuacao; }
    public int getDuracao() { return duracao; }
    public int getMedalha() { return medalha; }

    public void setMedalha(int medalha) {
        this.medalha = medalha;
    }
}

package com.health.prontuario.dto;

public class NotificacaoRequest {
    private String titulo;
    private String mensagem;
    private String tipo;
    private String link;

    public NotificacaoRequest() {}

    public NotificacaoRequest(String titulo, String mensagem, String tipo) {
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.tipo = tipo;
    }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
}

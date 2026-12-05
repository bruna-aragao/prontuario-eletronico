package com.health.prontuario.dto;

import java.time.LocalDateTime;

public class NotificacaoResponse {
    private Long id;
    private String titulo;
    private String mensagem;
    private String tipo;
    private Boolean lida;
    private LocalDateTime dataCriacao;
    private LocalDateTime dataLeitura;
    private String link;

    public NotificacaoResponse() {}

    public NotificacaoResponse(Long id, String titulo, String mensagem, String tipo, Boolean lida,
                              LocalDateTime dataCriacao, LocalDateTime dataLeitura, String link) {
        this.id = id;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.tipo = tipo;
        this.lida = lida;
        this.dataCriacao = dataCriacao;
        this.dataLeitura = dataLeitura;
        this.link = link;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public Boolean getLida() { return lida; }
    public void setLida(Boolean lida) { this.lida = lida; }

    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }

    public LocalDateTime getDataLeitura() { return dataLeitura; }
    public void setDataLeitura(LocalDateTime dataLeitura) { this.dataLeitura = dataLeitura; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
}

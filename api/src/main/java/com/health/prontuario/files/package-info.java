/**
 * Tratamento de arquivos recebidos pela API.
 *
 * <p>{@link com.health.prontuario.files.ValidadorAnexo}: confere o arquivo anexado a um exame
 * (PDF, PNG ou JPG, de 1 byte a 5 MB, conteúdo começando com a assinatura do formato) e limpa o nome
 * (tira caminhos e caracteres perigosos). O conteúdo é cifrado depois, em {@code RegistroService}.
 *
 * <p>Os arquivos do lado do usuário (importação/exportação de CSV e o {@code config.bin}) ficam no
 * cliente desktop, pacote {@code com.health.prontuario.files} do módulo {@code desktop}, porque
 * quem lê e grava esses arquivos é a tela, e o desktop não acessa o banco.
 */
package com.health.prontuario.files;

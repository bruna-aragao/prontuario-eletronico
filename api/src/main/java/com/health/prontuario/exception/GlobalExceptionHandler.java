package com.health.prontuario.exception;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> naoEncontrado(RecursoNaoEncontradoException e) {
        return resposta(HttpStatus.NOT_FOUND, e.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> invalido(MethodArgumentNotValidException e) {
        List<String> campos = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).toList();
        return resposta(HttpStatus.BAD_REQUEST, "Dados inválidos. Corrija os campos indicados.", campos);
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ErroResponse> requisicaoInvalida(Exception e) {
        String msg = (e instanceof IllegalArgumentException) ? e.getMessage()
                : "Alguma informação foi enviada em formato inválido. Confira os dados e tente novamente.";
        return resposta(HttpStatus.BAD_REQUEST, msg, List.of());
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    public ResponseEntity<ErroResponse> falhaLogin(Exception e) {
        return resposta(HttpStatus.UNAUTHORIZED, e.getMessage(), List.of());
    }

    /**
     * Retorna HTTP 403 quando o usuário usa um portal incompatível com o seu perfil
     * (por exemplo, acesso de funcionário na aba de paciente).
     */
    @ExceptionHandler(PortalAcessoException.class)
    public ResponseEntity<ErroResponse> portalIncorreto(PortalAcessoException e) {
        return resposta(HttpStatus.FORBIDDEN, e.getMessage(), List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponse> acessoNegado(AccessDeniedException e) {
        return resposta(HttpStatus.FORBIDDEN,
                "Seu perfil não tem permissão para realizar esta operação.", List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponse> metodoNaoSuportado(HttpRequestMethodNotSupportedException e) {
        return resposta(HttpStatus.METHOD_NOT_ALLOWED,
                "Esta ação não está disponível no servidor em execução. Reinicie a API atualizada e tente novamente.",
                List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> conflitoDados(DataIntegrityViolationException e) {
        return resposta(HttpStatus.CONFLICT,
                "Já existe um cadastro com os mesmos dados informados. Verifique o login ou os campos preenchidos.",
                List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErroResponse> arquivoGrande(MaxUploadSizeExceededException e) {
        return resposta(HttpStatus.BAD_REQUEST, "O arquivo do exame passa de 5 MB. Anexe um arquivo menor.", List.of());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErroResponse> parteFaltando(MissingServletRequestPartException e) {
        return resposta(HttpStatus.BAD_REQUEST,
                "Envio incompleto: falta anexar \"" + e.getRequestPartName() + "\".", List.of());
    }

    @ExceptionHandler(ChaveCriptografiaException.class)
    public ResponseEntity<ErroResponse> erroCriptografia(ChaveCriptografiaException e) {
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage(), List.of());
    }

    private ResponseEntity<ErroResponse> resposta(HttpStatus s, String msg, List<String> det) {
        return ResponseEntity.status(s).body(new ErroResponse(s.value(), msg, det));
    }
}

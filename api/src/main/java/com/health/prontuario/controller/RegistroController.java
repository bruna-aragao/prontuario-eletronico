package com.health.prontuario.controller;

import com.health.prontuario.dto.RegistroRequest;
import com.health.prontuario.dto.RegistroResponse;
import com.health.prontuario.service.RegistroService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/pacientes/{id}")
public class RegistroController {

    private final RegistroService service;

    public RegistroController(RegistroService service) {
        this.service = service;
    }

    /** Receita e atendimento (JSON). Exame por este caminho é recusado: precisa do arquivo. */
    @PostMapping(value = "/registros", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse criar(@PathVariable Long id, @Valid @RequestBody RegistroRequest req,
                                  Authentication auth) {
        return service.criar(id, req, auth.getName(), null, null);
    }

    /** Com arquivo: parte "registro" (JSON) e parte "anexo" (PDF, PNG ou JPG). Obrigatório para exames. */
    @PostMapping(value = "/registros", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse criarComAnexo(@PathVariable Long id,
                                          @Valid @RequestPart("registro") RegistroRequest req,
                                          @RequestPart(value = "anexo", required = false) MultipartFile anexo,
                                          Authentication auth) throws IOException {
        String nome = anexo == null ? null : anexo.getOriginalFilename();
        byte[] bytes = anexo == null ? null : anexo.getBytes();
        return service.criar(id, req, auth.getName(), nome, bytes);
    }

    @GetMapping("/registros/{registroId}/anexo")
    public ResponseEntity<byte[]> anexo(@PathVariable Long id, @PathVariable Long registroId, Authentication auth) {
        RegistroService.ArquivoAnexo a = service.baixarAnexo(id, registroId, ehMedico(auth), auth.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.tipo()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(a.nome(), StandardCharsets.UTF_8).build().toString())
                .body(a.conteudo());
    }

    @GetMapping("/historico")
    public List<RegistroResponse> historico(@PathVariable Long id, Authentication auth) {
        return service.historico(id, ehMedico(auth), auth.getName());
    }

    private static boolean ehMedico(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MEDICO") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}

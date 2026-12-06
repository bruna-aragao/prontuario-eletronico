package com.health.prontuario.controller;

import com.health.prontuario.service.ReceitaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/receitas")
public class ReceitaController {

    private final ReceitaService service;

    public ReceitaController(ReceitaService service) {
        this.service = service;
    }

    @PostMapping("/triagem/{triagemId}")
    public ResponseEntity<byte[]> gerarReceitaPDF(
            @PathVariable Long triagemId,
            @RequestParam(required = false) String medicamentos,
            @RequestParam(required = false) String posologia,
            @RequestParam(required = false) String duracao,
            Authentication auth) {
        try {
            byte[] pdfContent = service.gerarReceitaPDF(triagemId, medicamentos, posologia, duracao);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "receita_triagem_" + triagemId + ".pdf");
            headers.setContentLength(pdfContent.length);
            
            return new ResponseEntity<>(pdfContent, headers, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}

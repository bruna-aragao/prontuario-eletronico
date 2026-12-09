package com.health.prontuario.service;

import com.health.prontuario.model.LogAuditoria;
import com.health.prontuario.repository.LogAuditoriaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    private final LogAuditoriaRepository repo;

    public AuditoriaService(LogAuditoriaRepository repo) {
        this.repo = repo;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String login, String acao, String detalhe) {
        repo.save(new LogAuditoria(login, acao, detalhe));
    }

    @Transactional(readOnly = true)
    public List<LogAuditoria> listarRecentes() {
        return repo.findTop100ByOrderByOcorridoEmDesc();
    }
}

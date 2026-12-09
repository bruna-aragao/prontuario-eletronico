package com.health.prontuario.repository;

import com.health.prontuario.model.LogAuditoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LogAuditoriaRepository extends JpaRepository<LogAuditoria, Long> {
    List<LogAuditoria> findTop100ByOrderByOcorridoEmDesc();
}

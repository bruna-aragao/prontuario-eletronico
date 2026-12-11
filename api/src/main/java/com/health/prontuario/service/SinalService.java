package com.health.prontuario.service;

import com.health.prontuario.dto.AlertaResponse;
import com.health.prontuario.dto.SinalHistoricoResponse;
import com.health.prontuario.dto.SinalRequest;
import com.health.prontuario.dto.SinalResponse;
import com.health.prontuario.model.Alerta;
import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.PerfilUsuario;
import com.health.prontuario.model.SinalVital;
import com.health.prontuario.regra.RegraAlerta;
import com.health.prontuario.repository.AlertaRepository;
import com.health.prontuario.repository.SinalVitalRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço responsável por registrar sinais vitais (pressão, temperatura, saturação, IMC)
 * e executar automaticamente as regras clínicas que geram alertas de risco.
 */
@Service
public class SinalService {

    private final PacienteService pacienteService;
    private final SinalVitalRepository sinais;
    private final AlertaRepository alertas;
    private final List<RegraAlerta> regras;
    private final NotificacaoService notificacoes;

    public SinalService(PacienteService pacienteService, SinalVitalRepository sinais,
                        AlertaRepository alertas, List<RegraAlerta> regras,
                        NotificacaoService notificacoes) {
        this.pacienteService = pacienteService;
        this.sinais = sinais;
        this.alertas = alertas;
        this.regras = regras;
        this.notificacoes = notificacoes;
    }

    /** Registra a leitura e aplica todas as regras na hora (alerta síncrono). */
    @Transactional
    public SinalResponse registrar(Long pacienteId, SinalRequest req, String autor) {
        if (req.frequenciaCardiaca() == null && req.saturacaoO2() == null
                && req.temperaturaC() == null && req.pressaoSistolica() == null
                && req.pressaoDiastolica() == null && req.pesoKg() == null && req.alturaCm() == null) {
            throw new IllegalArgumentException("Informe ao menos um sinal vital");
        }
        if ((req.pressaoSistolica() == null) != (req.pressaoDiastolica() == null)) {
            throw new IllegalArgumentException("Informe a pressão sistólica e a diastólica juntas.");
        }
        if (req.pressaoSistolica() != null && req.pressaoSistolica() <= req.pressaoDiastolica()) {
            throw new IllegalArgumentException("A pressão sistólica deve ser maior que a pressão diastólica.");
        }
        Paciente p = pacienteService.buscar(pacienteId);
        Instant quando = req.medidoEm() != null ? req.medidoEm() : Instant.now();
        SinalVital s = sinais.save(new SinalVital(p, req.frequenciaCardiaca(), req.saturacaoO2(),
                req.temperaturaC(), req.pressaoSistolica(), req.pressaoDiastolica(),
                req.pesoKg(), req.alturaCm(), quando, autor));

        List<AlertaResponse> gerados = new ArrayList<>();
        for (RegraAlerta regra : regras) {
            regra.avaliar(s).ifPresent(res -> {
                Alerta a = alertas.save(new Alerta(p, s, regra.nome(), res.severidade(), res.justificativa()));
                gerados.add(AlertaResponse.de(a));
            });
        }
        if (!gerados.isEmpty() && !"simulador".equalsIgnoreCase(autor)) {
            notificacoes.notificarPerfil(PerfilUsuario.MEDICO,
                    "Alerta clínico (" + gerados.get(0).severidade() + ")",
                    p.getNome() + ": " + gerados.get(0).justificativa(),
                    "ALERTA", "/medico");
        }
        return new SinalResponse(s.getId(), p.getId(), s.getMedidoEm(), gerados);
    }

    @Transactional(readOnly = true)
    public List<SinalHistoricoResponse> listar(Long pacienteId, boolean medico, String login) {
        Paciente p = pacienteService.buscar(pacienteId);
        if (!medico && !login.equals(p.getUsuario())) {
            throw new AccessDeniedException("Acesso restrito aos próprios sinais vitais");
        }
        return sinais.findByPacienteIdOrderByMedidoEmDesc(pacienteId).stream()
                .map(SinalHistoricoResponse::de)
                .toList();
    }
}

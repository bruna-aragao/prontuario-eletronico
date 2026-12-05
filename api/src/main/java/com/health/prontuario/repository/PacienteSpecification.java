package com.health.prontuario.repository;

import com.health.prontuario.model.Paciente;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

/**
 * Specification para filtros avançados de Paciente.
 * Suporta filtros por: nome, CPF, SUS, data de nascimento (range), cidade, estado.
 */
public class PacienteSpecification {

    public static Specification<Paciente> comNome(String nome) {
        return (root, query, cb) -> {
            if (nome == null || nome.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
        };
    }

    public static Specification<Paciente> comCpf(String cpf) {
        return (root, query, cb) -> {
            if (cpf == null || cpf.isBlank()) {
                return cb.conjunction();
            }
            return cb.equal(root.get("cpf"), cpf);
        };
    }

    public static Specification<Paciente> comSus(String susNumero) {
        return (root, query, cb) -> {
            if (susNumero == null || susNumero.isBlank()) {
                return cb.conjunction();
            }
            return cb.equal(root.get("susNumero"), susNumero);
        };
    }

    public static Specification<Paciente> comDataNascimentoEntre(LocalDate dataInicio, LocalDate dataFim) {
        return (root, query, cb) -> {
            if (dataInicio == null && dataFim == null) {
                return cb.conjunction();
            }
            if (dataInicio != null && dataFim == null) {
                return cb.greaterThanOrEqualTo(root.get("dataNascimento"), dataInicio);
            }
            if (dataInicio == null) {
                return cb.lessThanOrEqualTo(root.get("dataNascimento"), dataFim);
            }
            return cb.between(root.get("dataNascimento"), dataInicio, dataFim);
        };
    }

    public static Specification<Paciente> comCidade(String cidade) {
        return (root, query, cb) -> {
            if (cidade == null || cidade.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("cidade")), "%" + cidade.toLowerCase() + "%");
        };
    }

    public static Specification<Paciente> comEstado(String estado) {
        return (root, query, cb) -> {
            if (estado == null || estado.isBlank()) {
                return cb.conjunction();
            }
            return cb.equal(cb.upper(root.get("estado")), estado.toUpperCase());
        };
    }

    public static Specification<Paciente> comTelefone(String telefone) {
        return (root, query, cb) -> {
            if (telefone == null || telefone.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(root.get("telefone"), "%" + telefone + "%");
        };
    }

    public static Specification<Paciente> comEmail(String email) {
        return (root, query, cb) -> {
            if (email == null || email.isBlank()) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("email")), "%" + email.toLowerCase() + "%");
        };
    }
}

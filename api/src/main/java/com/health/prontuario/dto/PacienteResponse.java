package com.health.prontuario.dto;

import com.health.prontuario.model.Paciente;
import java.time.LocalDate;

public record PacienteResponse(
        Long id,
        String nome,
        LocalDate dataNascimento,
        String email,
        String telefone,
        String tipoSanguineo,
        String alergias,
        String comorbidades,
        String contatoEmergencia,
        String endereco,
        String usuario,
        String nomeSocial,
        String cpf,
        String cns,
        String sexoBiologico,
        String identidadeGenero,
        String racaCor,
        String nomeMae,
        String nomePai,
        String nacionalidade,
        String naturalidade,
        String cep,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String municipio,
        String uf,
        String medicamentosUsoContinuo,
        Boolean gestante,
        String deficiencia) {

    public PacienteResponse(Long id, String nome, LocalDate dataNascimento) {
        this(id, nome, dataNascimento, null, null, null, null, null, null, null);
    }

    public PacienteResponse(Long id, String nome, LocalDate dataNascimento, String email, String telefone,
                            String tipoSanguineo, String alergias, String comorbidades,
                            String contatoEmergencia, String endereco) {
        this(id, nome, dataNascimento, email, telefone, tipoSanguineo, alergias, comorbidades,
                contatoEmergencia, endereco, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public static PacienteResponse de(Paciente p) {
        return new PacienteResponse(
                p.getId(), p.getNome(), p.getDataNascimento(),
                p.getEmail(), p.getTelefone(), p.getTipoSanguineo(),
                p.getAlergias(), p.getComorbidades(), p.getContatoEmergencia(), p.getEndereco(),
                p.getUsuario(), p.getNomeSocial(), p.getCpf(), p.getCns(), p.getSexoBiologico(),
                p.getIdentidadeGenero(), p.getRacaCor(), p.getNomeMae(), p.getNomePai(),
                p.getNacionalidade(), p.getNaturalidade(), p.getCep(), p.getLogradouro(),
                p.getNumero(), p.getComplemento(), p.getBairro(), p.getMunicipio(), p.getUf(),
                p.getMedicamentosUsoContinuo(), p.getGestante(), p.getDeficiencia());
    }
}

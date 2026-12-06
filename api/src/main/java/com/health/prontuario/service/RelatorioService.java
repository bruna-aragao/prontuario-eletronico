package com.health.prontuario.service;

import com.health.prontuario.model.Paciente;
import com.health.prontuario.model.Triagem;
import com.health.prontuario.repository.PacienteRepository;
import com.health.prontuario.repository.TriagemRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RelatorioService {

    private final TriagemRepository triagens;
    private final PacienteRepository pacientes;

    public RelatorioService(TriagemRepository triagens, PacienteRepository pacientes) {
        this.triagens = triagens;
        this.pacientes = pacientes;
    }

    @Transactional(readOnly = true)
    public byte[] gerarRelatorioPDF(Long triagemId) throws Exception {
        Triagem triagem = triagens.findById(triagemId)
                .orElseThrow(() -> new IllegalArgumentException("Triagem não encontrada"));
        
        Paciente paciente = triagem.getPaciente();
        
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document();
        PdfWriter.getInstance(document, baos);
        document.open();
        
        Font fontTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font fontHeading = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font fontNormal = FontFactory.getFont(FontFactory.HELVETICA, 10);
        
        // Cabeçalho
        Paragraph header = new Paragraph("RELATÓRIO CLÍNICO", fontTitle);
        header.setAlignment(Paragraph.ALIGN_CENTER);
        document.add(header);
        document.add(new Paragraph(""));
        
        // Dados do Paciente
        document.add(new Paragraph("DADOS DO PACIENTE", fontHeading));
        document.add(new Paragraph("Nome: " + paciente.getNome(), fontNormal));
        document.add(new Paragraph("CPF: " + paciente.getCpf(), fontNormal));
        document.add(new Paragraph("Data de Nascimento: " + paciente.getDataNascimento(), fontNormal));
        document.add(new Paragraph("SUS: " + paciente.getSusNumero(), fontNormal));
        document.add(new Paragraph("Tipo Sanguíneo: " + paciente.getTipoSanguineo(), fontNormal));
        document.add(new Paragraph("Alergias: " + (paciente.getAlergias() != null ? paciente.getAlergias() : "Nenhuma registrada"), fontNormal));
        document.add(new Paragraph(""));
        
        // Dados da Triagem
        document.add(new Paragraph("DADOS DA TRIAGEM", fontHeading));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        document.add(new Paragraph("Data: " + triagem.getDataCriacao().format(formatter), fontNormal));
        document.add(new Paragraph("Responsável: " + (triagem.getCriadaPor() != null ? triagem.getCriadaPor().getLogin() : "N/A"), fontNormal));
        document.add(new Paragraph("Prioridade: " + triagem.getPrioridade(), fontNormal));
        document.add(new Paragraph("Status: " + triagem.getStatus(), fontNormal));
        document.add(new Paragraph(""));
        
        // Sintomas e Histórico
        document.add(new Paragraph("QUEIXA PRINCIPAL", fontHeading));
        document.add(new Paragraph(triagem.getSintomas() != null ? triagem.getSintomas() : "Não registrado", fontNormal));
        document.add(new Paragraph(""));
        
        document.add(new Paragraph("HISTÓRICO DE MEDICAÇÕES", fontHeading));
        document.add(new Paragraph(triagem.getHistoricoMedicacoes() != null ? triagem.getHistoricoMedicacoes() : "Nenhum registrado", fontNormal));
        document.add(new Paragraph(""));
        
        document.add(new Paragraph("ALERGIAS REPORTADAS", fontHeading));
        document.add(new Paragraph(triagem.getAlergias() != null ? triagem.getAlergias() : "Nenhuma registrada", fontNormal));
        document.add(new Paragraph(""));
        
        // Sinais Vitais
        if (triagem.getPressaoArterial() != null || triagem.getFrequenciaCardiaca() != null || 
            triagem.getTemperatura() != null || triagem.getPeso() != null || triagem.getAltura() != null) {
            
            document.add(new Paragraph("SINAIS VITAIS", fontHeading));
            document.add(new Paragraph("Pressão Arterial: " + (triagem.getPressaoArterial() != null ? triagem.getPressaoArterial() : "-"), fontNormal));
            document.add(new Paragraph("Frequência Cardíaca: " + (triagem.getFrequenciaCardiaca() != null ? triagem.getFrequenciaCardiaca() : "-"), fontNormal));
            document.add(new Paragraph("Temperatura: " + (triagem.getTemperatura() != null ? triagem.getTemperatura() + "°C" : "-"), fontNormal));
            document.add(new Paragraph("Peso: " + (triagem.getPeso() != null ? triagem.getPeso() + " kg" : "-"), fontNormal));
            document.add(new Paragraph("Altura: " + (triagem.getAltura() != null ? triagem.getAltura() + " m" : "-"), fontNormal));
            document.add(new Paragraph(""));
        }
        
        // Rodapé
        document.add(new Paragraph(""));
        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 9);
        Paragraph footer = new Paragraph("Documento gerado automaticamente pelo Sistema de Prontuário Eletrônico", fontFooter);
        footer.setAlignment(Paragraph.ALIGN_CENTER);
        document.add(footer);
        
        document.close();
        return baos.toByteArray();
    }
}

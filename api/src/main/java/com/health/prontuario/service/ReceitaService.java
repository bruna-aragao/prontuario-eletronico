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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReceitaService {

    private final TriagemRepository triagens;
    private final PacienteRepository pacientes;

    public ReceitaService(TriagemRepository triagens, PacienteRepository pacientes) {
        this.triagens = triagens;
        this.pacientes = pacientes;
    }

    @Transactional(readOnly = true)
    public byte[] gerarReceitaPDF(Long triagemId, String medicamentos, String posologia, String duracao) throws Exception {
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
        Paragraph header = new Paragraph("RECEITA MÉDICA", fontTitle);
        header.setAlignment(Paragraph.ALIGN_CENTER);
        document.add(header);
        document.add(new Paragraph(""));
        
        // Dados do Paciente
        document.add(new Paragraph("PACIENTE", fontHeading));
        document.add(new Paragraph("Nome: " + paciente.getNome(), fontNormal));
        document.add(new Paragraph("CPF: " + paciente.getCpf(), fontNormal));
        document.add(new Paragraph("Data de Nascimento: " + paciente.getDataNascimento(), fontNormal));
        document.add(new Paragraph("SUS: " + paciente.getSusNumero(), fontNormal));
        document.add(new Paragraph(""));
        
        // Dados da Consulta
        document.add(new Paragraph("CONSULTA", fontHeading));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        document.add(new Paragraph("Data: " + triagem.getDataCriacao().format(formatter), fontNormal));
        document.add(new Paragraph("Responsável: " + (triagem.getCriadaPor() != null ? triagem.getCriadaPor().getLogin() : "N/A"), fontNormal));
        document.add(new Paragraph(""));
        
        // Medicamentos
        document.add(new Paragraph("PRESCRIÇÃO", fontHeading));
        document.add(new Paragraph("Medicamentos Prescritos:", fontHeading));
        document.add(new Paragraph(medicamentos != null && !medicamentos.isBlank() ? medicamentos : "Nenhum medicamento prescrito", fontNormal));
        document.add(new Paragraph(""));
        
        document.add(new Paragraph("Posologia:", fontHeading));
        document.add(new Paragraph(posologia != null && !posologia.isBlank() ? posologia : "Sem posologia registrada", fontNormal));
        document.add(new Paragraph(""));
        
        document.add(new Paragraph("Duração do Tratamento:", fontHeading));
        document.add(new Paragraph(duracao != null && !duracao.isBlank() ? duracao : "Sem duração especificada", fontNormal));
        document.add(new Paragraph(""));
        
        // Observações
        document.add(new Paragraph("OBSERVAÇÕES", fontHeading));
        document.add(new Paragraph("Avisar sobre possíveis alergias: " + 
                (paciente.getAlergias() != null ? paciente.getAlergias() : "Nenhuma registrada"), fontNormal));
        document.add(new Paragraph("Comorbidades do Paciente: " + 
                (paciente.getComorbidades() != null ? paciente.getComorbidades() : "Nenhuma registrada"), fontNormal));
        document.add(new Paragraph(""));
        
        // Assinatura Digital (simulada)
        document.add(new Paragraph(""));
        document.add(new Paragraph("_______________________________", fontNormal));
        document.add(new Paragraph("Assinado eletronicamente em " + LocalDate.now().format(formatter), fontNormal));
        document.add(new Paragraph(""));
        
        // Rodapé
        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 9);
        Paragraph footer = new Paragraph("Documento gerado automaticamente pelo Sistema de Prontuário Eletrônico", fontFooter);
        footer.setAlignment(Paragraph.ALIGN_CENTER);
        document.add(footer);
        
        document.close();
        return baos.toByteArray();
    }
}

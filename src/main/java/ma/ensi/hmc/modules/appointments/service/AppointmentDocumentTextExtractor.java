package ma.ensi.hmc.modules.appointments.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Service
@Slf4j
public class AppointmentDocumentTextExtractor {

    public ExtractionResult extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return new ExtractionResult("SKIPPED", null, "File is empty");
        }

        if (!"application/pdf".equals(file.getContentType())) {
            return new ExtractionResult("SKIPPED", null, "Only PDF extraction is supported for AI RAG currently");
        }

        try (InputStream inputStream = file.getInputStream()) {
            ApachePdfBoxDocumentParser parser = new ApachePdfBoxDocumentParser();
            Document document = parser.parse(inputStream);
            return new ExtractionResult("SUCCESS", document.text(), null);
        } catch (Exception e) {
            log.error("Failed to extract text from PDF", e);
            return new ExtractionResult("FAILED", null, e.getMessage());
        }
    }

    public record ExtractionResult(String status, String text, String error) {}
}
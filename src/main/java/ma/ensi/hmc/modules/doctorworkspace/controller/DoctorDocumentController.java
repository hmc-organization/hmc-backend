package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.DocumentDTO;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorDocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/doctor/patients/{patientId}/documents")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Patient Documents", description = "Documents attached to a patient's chart (lab results, scans, ...)")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorDocumentController {

    private final DoctorDocumentService doctorDocumentService;

    @Operation(summary = "List a patient's documents")
    @GetMapping
    public ResponseEntity<SuccessResponse<List<DocumentDTO>>> list(
            Authentication authentication, @PathVariable Long patientId) {
        List<DocumentDTO> documents = doctorDocumentService.listDocuments(authentication.getName(), patientId);
        return ResponseEntity.ok(SuccessResponse.<List<DocumentDTO>>builder()
                .status(200).title("Success").message("Documents fetched successfully")
                .data(documents).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Upload a document to a patient's chart (PDF/image)")
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<SuccessResponse<DocumentDTO>> upload(
            Authentication authentication, @PathVariable Long patientId,
            @RequestParam("file") MultipartFile file) throws IOException {
        DocumentDTO document = doctorDocumentService.uploadDocument(authentication.getName(), patientId, file);
        return ResponseEntity.ok(SuccessResponse.<DocumentDTO>builder()
                .status(201).title("Created").message("Document uploaded successfully")
                .data(document).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Delete a patient's document")
    @DeleteMapping("/{documentId}")
    public ResponseEntity<SuccessResponse<Void>> delete(
            Authentication authentication, @PathVariable Long patientId, @PathVariable Long documentId) throws IOException {
        doctorDocumentService.deleteDocument(authentication.getName(), patientId, documentId);
        return ResponseEntity.ok(SuccessResponse.<Void>builder()
                .status(200).title("Deleted").message("Document deleted successfully")
                .timestamp(LocalDateTime.now()).build());
    }
}

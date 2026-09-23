package ma.ensi.hmc.modules.prescriptions.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.prescriptions.dto.PrescriptionResponseDTO;
import ma.ensi.hmc.modules.prescriptions.service.PrescriptionService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/prescriptions")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Prescriptions", description = "Patient self-service prescriptions")
@PreAuthorize("isAuthenticated() and hasAuthority('PATIENT')")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    @Operation(summary = "List the authenticated patient's prescriptions, optionally filtered by status (ACTIVE, EXPIRED, CANCELLED)")
    @GetMapping("/my")
    public ResponseEntity<SuccessResponse<List<PrescriptionResponseDTO>>> getMyPrescriptions(
            Authentication authentication,
            @RequestParam(required = false) String status) {
        List<PrescriptionResponseDTO> prescriptions = prescriptionService.getMyPrescriptions(authentication.getName(), status);
        return ResponseEntity.ok(SuccessResponse.<List<PrescriptionResponseDTO>>builder()
                .status(200)
                .title("Success")
                .message("Prescriptions fetched successfully")
                .data(prescriptions)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get one of the authenticated patient's prescriptions by id")
    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse<PrescriptionResponseDTO>> getPrescriptionById(
            Authentication authentication, @PathVariable Long id) {
        PrescriptionResponseDTO prescription = prescriptionService.getPrescriptionById(id, authentication.getName());
        return ResponseEntity.ok(SuccessResponse.<PrescriptionResponseDTO>builder()
                .status(200)
                .title("Success")
                .message("Prescription fetched successfully")
                .data(prescription)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Download one of the authenticated patient's prescriptions as a PDF")
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPrescriptionPdf(Authentication authentication, @PathVariable Long id) {
        byte[] pdf = prescriptionService.generatePrescriptionPdf(id, authentication.getName());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("prescription-" + id + ".pdf")
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(pdf);
    }
}

package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.DoctorPatientCardDTO;
import ma.ensi.hmc.modules.doctorworkspace.dto.DoctorPatientSummaryDTO;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorWorkspaceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/doctor/patients")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Doctor Patients", description = "'My Patients' — patients the authenticated doctor has treated")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorPatientController {

    private final DoctorWorkspaceService doctorWorkspaceService;

    @Operation(summary = "List the authenticated doctor's own patients (most recent visit first), optionally filtered by name or CIN")
    @GetMapping
    public ResponseEntity<SuccessResponse<List<DoctorPatientCardDTO>>> getMyPatients(
            Authentication authentication, @RequestParam(required = false) String search) {
        List<DoctorPatientCardDTO> patients = doctorWorkspaceService.getMyPatients(authentication.getName(), search);
        return ResponseEntity.ok(SuccessResponse.<List<DoctorPatientCardDTO>>builder()
                .status(200).title("Success").message("Patients fetched successfully")
                .data(patients).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Get a patient summary (for the patient summary modal) — only if this patient is under the doctor's care")
    @GetMapping("/{id}/summary")
    public ResponseEntity<SuccessResponse<DoctorPatientSummaryDTO>> getPatientSummary(
            Authentication authentication, @PathVariable Long id) {
        DoctorPatientSummaryDTO summary = doctorWorkspaceService.getPatientSummary(authentication.getName(), id);
        return ResponseEntity.ok(SuccessResponse.<DoctorPatientSummaryDTO>builder()
                .status(200).title("Success").message("Patient summary fetched successfully")
                .data(summary).timestamp(LocalDateTime.now()).build());
    }
}

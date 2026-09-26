package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.*;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorWorkspaceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/doctor/appointments")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Doctor Workspace", description = "Consultation workspace for a single appointment: patient info, vitals, allergies, notes, follow-up")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorWorkspaceController {

    private final DoctorWorkspaceService doctorWorkspaceService;

    @Operation(summary = "Get the full workspace detail for one of the doctor's own appointments")
    @GetMapping("/{id}/workspace")
    public ResponseEntity<SuccessResponse<WorkspaceResponseDTO>> getWorkspace(
            Authentication authentication, @PathVariable Long id) {
        WorkspaceResponseDTO dto = doctorWorkspaceService.getWorkspace(authentication.getName(), id);
        return ResponseEntity.ok(SuccessResponse.<WorkspaceResponseDTO>builder()
                .status(200).title("Success").message("Workspace fetched successfully")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Save/update the patient's vital signs (upserts the patient's medical record)")
    @PutMapping("/{id}/vitals")
    public ResponseEntity<SuccessResponse<VitalsDTO>> saveVitals(
            Authentication authentication, @PathVariable Long id, @RequestBody VitalsUpdateRequest request) {
        VitalsDTO dto = doctorWorkspaceService.saveVitals(authentication.getName(), id, request);
        return ResponseEntity.ok(SuccessResponse.<VitalsDTO>builder()
                .status(200).title("Success").message("Vitals saved successfully")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Save/update the clinical notes for the patient")
    @PutMapping("/{id}/notes")
    public ResponseEntity<SuccessResponse<String>> saveNotes(
            Authentication authentication, @PathVariable Long id, @RequestBody ClinicalNotesUpdateRequest request) {
        String notes = doctorWorkspaceService.saveClinicalNotes(authentication.getName(), id, request);
        return ResponseEntity.ok(SuccessResponse.<String>builder()
                .status(200).title("Success").message("Notes saved successfully")
                .data(notes).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Add (or update the severity of) an allergy for the patient")
    @PostMapping("/{id}/allergies")
    public ResponseEntity<SuccessResponse<AllergyDTO>> addAllergy(
            Authentication authentication, @PathVariable Long id, @Valid @RequestBody AllergyAddRequest request) {
        AllergyDTO dto = doctorWorkspaceService.addAllergy(authentication.getName(), id, request);
        return ResponseEntity.ok(SuccessResponse.<AllergyDTO>builder()
                .status(200).title("Success").message("Allergy added successfully")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Schedule a follow-up appointment for this patient with the same doctor")
    @PostMapping("/{id}/follow-up")
    public ResponseEntity<SuccessResponse<DoctorAgendaAppointmentDTO>> scheduleFollowUp(
            Authentication authentication, @PathVariable Long id, @Valid @RequestBody FollowUpRequest request) {
        DoctorAgendaAppointmentDTO dto = doctorWorkspaceService.scheduleFollowUp(authentication.getName(), id, request);
        return ResponseEntity.ok(SuccessResponse.<DoctorAgendaAppointmentDTO>builder()
                .status(201).title("Created").message("Follow-up scheduled successfully")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }
}

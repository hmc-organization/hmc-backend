package ma.ensi.hmc.modules.patients.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.PaginatedResponse;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.patients.dto.PatientOverviewDTO;
import ma.ensi.hmc.modules.patients.dto.PatientRegistrationRequest;
import ma.ensi.hmc.modules.patients.service.PatientService;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Patients", description = "Patient management & self-service dashboard")
@PreAuthorize("isAuthenticated()")
public class PatientController {

    private final PatientService patientService;

    // ==========================================
    // 1. PATIENT ROLE (Self-Service)
    // ==========================================
    @Operation(summary = "Get the authenticated patient's dashboard overview")
    @GetMapping("/me/overview")
    @PreAuthorize("hasAuthority('PATIENT')")
    public ResponseEntity<SuccessResponse<PatientOverviewDTO>> getMyOverview(Authentication authentication) {
        PatientOverviewDTO overview = patientService.getOverview(authentication.getName());
        return ResponseEntity.ok(SuccessResponse.<PatientOverviewDTO>builder()
                .status(200)
                .title("Success")
                .message("Overview fetched successfully")
                .data(overview)
                .timestamp(LocalDateTime.now())
                .build());
    }

    // ==========================================
    // 2. RECEPTIONIST / DIRECTOR ROLES (Management)
    // ==========================================
    @Operation(summary = "List patients for clinical intake")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('RECEPTIONIST', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<PaginatedResponse<UserDTO>>> getPatients(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        Page<UserDTO> patientsPage = patientService.getAllPatients(search, page, size);
        PaginatedResponse<UserDTO> paginatedData = PaginatedResponse.<UserDTO>builder()
                .items(patientsPage.getContent())
                .currentPage(patientsPage.getNumber())
                .pageSize(patientsPage.getSize())
                .totalElements(patientsPage.getTotalElements())
                .totalPages(patientsPage.getTotalPages())
                .build();
                
        return ResponseEntity.ok(SuccessResponse.<PaginatedResponse<UserDTO>>builder()
                .status(200).title("Success").message("Patients fetched successfully")
                .data(paginatedData).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Register a patient at reception")
    @PostMapping
    @PreAuthorize("hasAnyAuthority('RECEPTIONIST', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<UserDTO>> createPatient(@Valid @RequestBody PatientRegistrationRequest request) {
        return ResponseEntity.status(201).body(SuccessResponse.<UserDTO>builder()
                .status(201).title("Created").message("Patient registered successfully")
                .data(patientService.createPatient(request)).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Update a patient at reception")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('RECEPTIONIST', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<UserDTO>> updatePatient(
            @PathVariable Long id, @Valid @RequestBody PatientRegistrationRequest request) {
        return ResponseEntity.ok(SuccessResponse.<UserDTO>builder()
                .status(200).title("Updated").message("Patient updated successfully")
                .data(patientService.updatePatient(id, request)).timestamp(LocalDateTime.now()).build());
    }
}
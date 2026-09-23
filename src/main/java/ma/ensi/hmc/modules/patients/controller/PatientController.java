package ma.ensi.hmc.modules.patients.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.patients.dto.PatientOverviewDTO;
import ma.ensi.hmc.modules.patients.service.PatientOverviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Patients", description = "Patient self-service dashboard")
@PreAuthorize("isAuthenticated() and hasAuthority('PATIENT')")
public class PatientController {

    private final PatientOverviewService patientOverviewService;

    @Operation(summary = "Get the authenticated patient's dashboard overview (profile, next appointment, visit stats, recent activity)")
    @GetMapping("/me/overview")
    public ResponseEntity<SuccessResponse<PatientOverviewDTO>> getMyOverview(Authentication authentication) {
        PatientOverviewDTO overview = patientOverviewService.getOverview(authentication.getName());
        return ResponseEntity.ok(SuccessResponse.<PatientOverviewDTO>builder()
                .status(200)
                .title("Success")
                .message("Overview fetched successfully")
                .data(overview)
                .timestamp(LocalDateTime.now())
                .build());
    }
}

package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.WorkloadResponseDTO;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorWorkloadService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/doctor/workload")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Doctor Workload", description = "'My Workload' — consultation volume & capacity analytics for the authenticated doctor")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorWorkloadController {

    private final DoctorWorkloadService doctorWorkloadService;

    @Operation(summary = "Get the doctor's workload analytics for 'week' (Mon-Fri of current week) or 'month' (default: week)")
    @GetMapping
    public ResponseEntity<SuccessResponse<WorkloadResponseDTO>> getWorkload(
            Authentication authentication,
            @RequestParam(required = false, defaultValue = "week") String period) {
        WorkloadResponseDTO workload = doctorWorkloadService.getWorkload(authentication.getName(), period);
        return ResponseEntity.ok(SuccessResponse.<WorkloadResponseDTO>builder()
                .status(200).title("Success").message("Workload fetched successfully")
                .data(workload).timestamp(LocalDateTime.now()).build());
    }
}

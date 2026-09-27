package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.TriageAssessRequest;
import ma.ensi.hmc.modules.doctorworkspace.dto.TriageQueueItemDTO;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorTriageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/doctor/triage-queue")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "AI Triage Queue", description = "Emergency patients waiting for an urgency score/priority assessment")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorTriageController {

    private final DoctorTriageService doctorTriageService;

    @Operation(summary = "List emergency patients waiting to be triaged")
    @GetMapping
    public ResponseEntity<SuccessResponse<List<TriageQueueItemDTO>>> getQueue() {
        List<TriageQueueItemDTO> queue = doctorTriageService.getQueue();
        return ResponseEntity.ok(SuccessResponse.<List<TriageQueueItemDTO>>builder()
                .status(200).title("Success").message("Triage queue fetched successfully")
                .data(queue).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Submit an urgency score/priority for a waiting patient (creates the ai_triage record)")
    @PostMapping("/{appointmentId}/assess")
    public ResponseEntity<SuccessResponse<TriageQueueItemDTO>> assess(
            @PathVariable Long appointmentId, @Valid @RequestBody TriageAssessRequest request) {
        TriageQueueItemDTO result = doctorTriageService.assess(appointmentId, request);
        return ResponseEntity.ok(SuccessResponse.<TriageQueueItemDTO>builder()
                .status(200).title("Success").message("Patient triaged successfully")
                .data(result).timestamp(LocalDateTime.now()).build());
    }
}

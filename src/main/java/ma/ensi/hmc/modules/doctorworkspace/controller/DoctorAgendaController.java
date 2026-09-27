package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.DoctorAgendaAppointmentDTO;
import ma.ensi.hmc.modules.doctorworkspace.dto.DoctorAgendaResponseDTO;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorWorkspaceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/doctor/agenda")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Doctor Agenda", description = "Doctor's own daily agenda ('Mon agenda') and consultation lifecycle actions")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorAgendaController {

    private final DoctorWorkspaceService doctorWorkspaceService;

    @Operation(summary = "Get the authenticated doctor's agenda (appointments + stats) for a given date, defaults to today")
    @GetMapping
    public ResponseEntity<SuccessResponse<DoctorAgendaResponseDTO>> getAgenda(
            Authentication authentication,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        DoctorAgendaResponseDTO agenda = doctorWorkspaceService.getAgenda(authentication.getName(), date);
        return ResponseEntity.ok(SuccessResponse.<DoctorAgendaResponseDTO>builder()
                .status(200).title("Success").message("Agenda fetched successfully")
                .data(agenda).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Start a consultation (sets status IN_PROGRESS and records startedAt)")
    @PostMapping("/{id}/start")
    public ResponseEntity<SuccessResponse<DoctorAgendaAppointmentDTO>> start(
            Authentication authentication, @PathVariable Long id) {
        DoctorAgendaAppointmentDTO dto = doctorWorkspaceService.startConsultation(authentication.getName(), id);
        return ResponseEntity.ok(SuccessResponse.<DoctorAgendaAppointmentDTO>builder()
                .status(200).title("Success").message("Consultation started")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "End a consultation (sets status COMPLETED and records endedAt)")
    @PostMapping("/{id}/complete")
    public ResponseEntity<SuccessResponse<DoctorAgendaAppointmentDTO>> complete(
            Authentication authentication, @PathVariable Long id) {
        DoctorAgendaAppointmentDTO dto = doctorWorkspaceService.completeConsultation(authentication.getName(), id);
        return ResponseEntity.ok(SuccessResponse.<DoctorAgendaAppointmentDTO>builder()
                .status(200).title("Success").message("Consultation completed")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Mark an appointment as a no-show")
    @PostMapping("/{id}/no-show")
    public ResponseEntity<SuccessResponse<DoctorAgendaAppointmentDTO>> noShow(
            Authentication authentication, @PathVariable Long id) {
        DoctorAgendaAppointmentDTO dto = doctorWorkspaceService.markNoShow(authentication.getName(), id);
        return ResponseEntity.ok(SuccessResponse.<DoctorAgendaAppointmentDTO>builder()
                .status(200).title("Success").message("Appointment marked as no-show")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Cancel one of the doctor's own appointments")
    @PostMapping("/{id}/cancel")
    public ResponseEntity<SuccessResponse<DoctorAgendaAppointmentDTO>> cancel(
            Authentication authentication, @PathVariable Long id) {
        DoctorAgendaAppointmentDTO dto = doctorWorkspaceService.cancelAppointment(authentication.getName(), id);
        return ResponseEntity.ok(SuccessResponse.<DoctorAgendaAppointmentDTO>builder()
                .status(200).title("Success").message("Appointment cancelled")
                .data(dto).timestamp(LocalDateTime.now()).build());
    }
}

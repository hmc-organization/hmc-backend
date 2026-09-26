package ma.ensi.hmc.modules.appointments.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.appointments.dto.AppointmentCreateRequest;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDoctorDTO;
import ma.ensi.hmc.modules.appointments.service.AppointmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/appointments/schedule")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Reception Scheduling", description = "Cross-doctor appointment calendar for front-desk staff and doctors")
@PreAuthorize("isAuthenticated() and hasAnyAuthority('RECEPTIONIST', 'DIRECTOR')")
public class ReceptionAppointmentController {

    private final AppointmentService appointmentService;

    @Operation(summary = "List all doctors (any grade), optionally filtered by department, for the reception booking form")
    @GetMapping("/doctors")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('RECEPTIONIST', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<List<AvailableDoctorDTO>>> getAllDoctors(
            @RequestParam(required = false) Long departmentId) {
        List<AvailableDoctorDTO> doctors = appointmentService.getAllDoctorsForReception(departmentId);
        return ResponseEntity.ok(SuccessResponse.<List<AvailableDoctorDTO>>builder()
                .status(200)
                .title("Success")
                .message("Doctors fetched successfully")
                .data(doctors)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List appointments across all doctors for a date range (day/week/month calendar), optionally filtered by doctor or department")
    @GetMapping
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('RECEPTIONIST', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<List<AppointmentResponseDTO>>> getSchedule(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long departmentId) {
        List<AppointmentResponseDTO> appointments = appointmentService.getSchedule(start, end, doctorId, departmentId);
        return ResponseEntity.ok(SuccessResponse.<List<AppointmentResponseDTO>>builder()
                .status(200)
                .title("Success")
                .message("Schedule fetched successfully")
                .data(appointments)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get any appointment by id (front-desk view, not restricted to the caller's own appointments)")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('RECEPTIONIST', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<AppointmentResponseDTO>> getAppointmentById(@PathVariable Long id) {
        AppointmentResponseDTO appointment = appointmentService.getAppointmentByIdForReception(id);
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(200)
                .title("Success")
                .message("Appointment fetched successfully")
                .data(appointment)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Book an appointment on behalf of a patient (any doctor grade, not limited to INTERNE/RESIDENT)")
    @PostMapping
    public ResponseEntity<SuccessResponse<AppointmentResponseDTO>> createAppointment(@RequestBody AppointmentCreateRequest request) {
        AppointmentResponseDTO created = appointmentService.createAppointmentForPatient(request);
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(201)
                .title("Created")
                .message("Appointment booked successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }
}

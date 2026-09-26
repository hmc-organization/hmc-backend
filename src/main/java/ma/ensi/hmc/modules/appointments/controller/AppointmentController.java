package ma.ensi.hmc.modules.appointments.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.appointments.dto.AppointmentCreateRequest;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDepartmentDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDoctorDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableSlotDTO;
import ma.ensi.hmc.modules.appointments.service.AppointmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Appointments", description = "Scheduled consultation booking for patients")
@PreAuthorize("isAuthenticated() and hasAuthority('PATIENT')")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @Operation(summary = "List departments currently open for scheduled consultations (ACTIVE only)")
    @GetMapping("/available-departments")
    public ResponseEntity<SuccessResponse<List<AvailableDepartmentDTO>>> getAvailableDepartments() {
        List<AvailableDepartmentDTO> departments = appointmentService.getAvailableDepartments();
        return ResponseEntity.ok(SuccessResponse.<List<AvailableDepartmentDTO>>builder()
                .status(200)
                .title("Success")
                .message("Available departments fetched successfully")
                .data(departments)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List doctors eligible for a scheduled consultation in a department (INTERNE / RESIDENT only)")
    @GetMapping("/available-doctors")
    public ResponseEntity<SuccessResponse<List<AvailableDoctorDTO>>> getAvailableDoctors(
            @RequestParam Long departmentId) {
        List<AvailableDoctorDTO> doctors = appointmentService.getAvailableDoctors(departmentId);
        return ResponseEntity.ok(SuccessResponse.<List<AvailableDoctorDTO>>builder()
                .status(200)
                .title("Success")
                .message("Available doctors fetched successfully")
                .data(doctors)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List available time slots for a doctor on a given date")
    @GetMapping("/available-slots")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('PATIENT', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<List<AvailableSlotDTO>>> getAvailableSlots(
            Authentication authentication,
            @RequestParam Long doctorId,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date) {
        boolean isDoctor = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("DOCTOR"));
        List<AvailableSlotDTO> slots = appointmentService.getAvailableSlots(doctorId, date, !isDoctor);
        return ResponseEntity.ok(SuccessResponse.<List<AvailableSlotDTO>>builder()
                .status(200)
                .title("Success")
                .message("Available slots fetched successfully")
                .data(slots)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Book a scheduled consultation")
    @PostMapping
    public ResponseEntity<SuccessResponse<AppointmentResponseDTO>> createAppointment(
            Authentication authentication, @RequestBody AppointmentCreateRequest request) {
        AppointmentResponseDTO created = appointmentService.createAppointment(authentication.getName(), request);
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(201)
                .title("Created")
                .message("Appointment booked successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List the authenticated patient's appointments")
    @GetMapping("/my")
    public ResponseEntity<SuccessResponse<List<AppointmentResponseDTO>>> getMyAppointments(Authentication authentication) {
        List<AppointmentResponseDTO> appointments = appointmentService.getMyAppointments(authentication.getName());
        return ResponseEntity.ok(SuccessResponse.<List<AppointmentResponseDTO>>builder()
                .status(200)
                .title("Success")
                .message("Appointments fetched successfully")
                .data(appointments)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get one of the authenticated patient's appointments by id")
    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse<AppointmentResponseDTO>> getAppointmentById(
            Authentication authentication, @PathVariable Long id) {
        AppointmentResponseDTO appointment = appointmentService.getAppointmentById(id, authentication.getName());
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(200)
                .title("Success")
                .message("Appointment fetched successfully")
                .data(appointment)
                .timestamp(LocalDateTime.now())
                .build());
    }
}

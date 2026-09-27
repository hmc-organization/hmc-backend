package ma.ensi.hmc.modules.appointments.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.appointments.dto.AppointmentCreateRequest;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDepartmentDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDoctorDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableSlotDTO;
import ma.ensi.hmc.modules.appointments.service.AppointmentService;
import ma.ensi.hmc.modules.appointments.service.UrgentAppointmentScheduler;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "${app.frontend-url}")
@RequiredArgsConstructor
@Tag(name = "Appointments", description = "Scheduled consultation booking for patients")
@PreAuthorize("isAuthenticated() and hasAuthority('PATIENT')")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final UrgentAppointmentScheduler urgentAppointmentScheduler;

    @Operation(summary = "List departments currently open for scheduled consultations (ACTIVE only)")
    @GetMapping("/available-departments")
    public ResponseEntity<SuccessResponse<List<AvailableDepartmentDTO>>> getAvailableDepartments() {
        log.info("📥 [API] Request received: GET /available-departments");
        List<AvailableDepartmentDTO> departments = appointmentService.getAvailableDepartments();
        log.info("📤 [API] Returning {} available departments", departments.size());
        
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
        log.info("📥 [API] Request received: GET /available-doctors for departmentId: {}", departmentId);
        List<AvailableDoctorDTO> doctors = appointmentService.getAvailableDoctors(departmentId);
        log.info("📤 [API] Returning {} available doctors", doctors.size());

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
        log.info("📥 [API] Request received: GET /available-slots for doctorId: {}, date: {}", doctorId, date);

        List<AvailableSlotDTO> slots = appointmentService.getAvailableSlots(doctorId, date, true);
        log.info("📤 [API] Returning {} total slots", slots.size());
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
        log.info("📥 [API] Request received: POST /api/appointments for patient: {}", authentication.getName());
        
        AppointmentResponseDTO created = appointmentService.createAppointment(authentication.getName(), request);
        
        log.info("📤 [API] Appointment successfully booked with Reference: {}", created.getReference());
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(201)
                .title("Created")
                .message("Appointment booked successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Submit an urgent care request with AI triage and optional files")
    @PostMapping(value = "/urgent", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SuccessResponse<AppointmentResponseDTO>> createUrgentAppointment(
            Authentication authentication,
            @RequestParam("departmentId") Long departmentId,
            @RequestParam("enteredSymptoms") String enteredSymptoms,
            @RequestParam("visitReason") String visitReason,
            @RequestParam("emergencyEnRoute") boolean emergencyEnRoute,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {

        log.info("📥 [API] Request received: POST /api/appointments/urgent for patient: {}", authentication.getName());
        log.info("Emergency En Route: {}, Files uploaded: {}", emergencyEnRoute, (files != null ? files.size() : 0));

        AppointmentResponseDTO created = appointmentService.createUrgentAppointment(
                authentication.getName(), departmentId, enteredSymptoms, visitReason, emergencyEnRoute, files);

        log.info("📤 [API] Urgent appointment submitted successfully with Reference: {}", created.getReference());
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(201)
                .title("Created")
                .message("Urgent appointment and AI triage processed successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List the authenticated patient's appointments")
    @GetMapping("/my")
    public ResponseEntity<SuccessResponse<List<AppointmentResponseDTO>>> getMyAppointments(Authentication authentication) {
        log.info("📥 [API] Request received: GET /my appointments for patient: {}", authentication.getName());
        List<AppointmentResponseDTO> appointments = appointmentService.getMyAppointments(authentication.getName());
        log.info("📤 [API] Returning {} appointments for patient", appointments.size());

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
        log.info("📥 [API] Request received: GET /appointments/{} for patient: {}", id, authentication.getName());
        AppointmentResponseDTO appointment = appointmentService.getAppointmentById(id, authentication.getName());
        
        return ResponseEntity.ok(SuccessResponse.<AppointmentResponseDTO>builder()
                .status(200)
                .title("Success")
                .message("Appointment fetched successfully")
                .data(appointment)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping("/trigger-triage-now")
    public ResponseEntity<String> triggerTriageNow() {
        log.info("🎯 Manual trigger requested for Urgent Queue (AI Triage + Allocation)...");
        urgentAppointmentScheduler.processUrgentQueue();
        return ResponseEntity.ok("Urgent queue processed successfully at exact time!");
    }
}
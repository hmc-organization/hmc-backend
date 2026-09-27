package ma.ensi.hmc.modules.appointments.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "appointments")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne
    @JoinColumn(name = "doctor_id")
    private Doctor doctor;

    // ✅ Added Bed relationship
    @ManyToOne
    @JoinColumn(name = "bed_id")
    private Bed bed;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage")
    private AppointmentStage currentStage = AppointmentStage.WAITING;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Column(name = "appointment_time")
    private LocalTime appointmentTime;

    @Column(name = "is_reserve_slot")
    private Boolean isReserveSlot = false;

    @Enumerated(EnumType.STRING)
    private AppointmentType type;

    @Column(name = "visit_reason")
    private String visitReason;

    @Column(name = "entered_symptoms", nullable = false)
    private String enteredSymptoms;

    @Enumerated(EnumType.STRING)
    private AppointmentStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    // ✅ Added missing urgency flow tracking fields
    @Column(name = "emergency_en_route", nullable = false)
    private Boolean emergencyEnRoute = false;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt = LocalDateTime.now();

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}

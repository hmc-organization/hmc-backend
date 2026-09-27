package ma.ensi.hmc.modules.prescriptions.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;

import java.time.LocalDateTime;

@Entity
@Table(name = "prescriptions")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(nullable = false)
    private String medication;

    @Column(nullable = false)
    private String dosage;

    private String duration;

    private String instructions;

    @Enumerated(EnumType.STRING)
    private PrescriptionStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}

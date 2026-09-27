package ma.ensi.hmc.modules.doctorworkspace.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.users.model.Patient;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "medical_records")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "patient_id", nullable = false, unique = true)
    private Patient patient;

    @Column(name = "blood_pressure")
    private String bloodPressure;

    @Column(name = "heart_rate")
    private Integer heartRate;

    private BigDecimal temperature;

    private BigDecimal weight;

    private BigDecimal height;

    private Integer spo2;

    private BigDecimal bmi;

    @Column(name = "clinical_notes")
    private String clinicalNotes;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;
}

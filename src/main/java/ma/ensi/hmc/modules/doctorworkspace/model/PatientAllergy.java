package ma.ensi.hmc.modules.doctorworkspace.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.users.model.Patient;

@Entity
@Table(name = "patient_allergies")
@IdClass(PatientAllergyId.class)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class PatientAllergy {

    @Id
    @ManyToOne
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @Id
    @ManyToOne
    @JoinColumn(name = "allergy_id")
    private Allergy allergy;

    @Column(nullable = false)
    private String severity;
}

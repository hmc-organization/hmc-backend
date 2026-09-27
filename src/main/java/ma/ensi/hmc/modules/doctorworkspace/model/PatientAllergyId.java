package ma.ensi.hmc.modules.doctorworkspace.model;

import lombok.*;

import java.io.Serializable;
import java.util.Objects;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class PatientAllergyId implements Serializable {
    private Long patient;
    private Long allergy;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PatientAllergyId that)) return false;
        return Objects.equals(patient, that.patient) && Objects.equals(allergy, that.allergy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(patient, allergy);
    }
}

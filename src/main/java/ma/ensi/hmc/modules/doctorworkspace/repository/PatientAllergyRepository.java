package ma.ensi.hmc.modules.doctorworkspace.repository;

import ma.ensi.hmc.modules.doctorworkspace.model.PatientAllergy;
import ma.ensi.hmc.modules.doctorworkspace.model.PatientAllergyId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientAllergyRepository extends JpaRepository<PatientAllergy, PatientAllergyId> {
    List<PatientAllergy> findByPatient_Id(Long patientId);
    Optional<PatientAllergy> findByPatient_IdAndAllergy_Id(Long patientId, Long allergyId);
}

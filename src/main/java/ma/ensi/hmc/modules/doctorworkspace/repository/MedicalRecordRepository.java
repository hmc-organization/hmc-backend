package ma.ensi.hmc.modules.doctorworkspace.repository;

import ma.ensi.hmc.modules.doctorworkspace.model.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    Optional<MedicalRecord> findByPatient_Id(Long patientId);
}

package ma.ensi.hmc.modules.doctorworkspace.repository;

import ma.ensi.hmc.modules.doctorworkspace.model.PatientDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatientDocumentRepository extends JpaRepository<PatientDocument, Long> {
    List<PatientDocument> findByPatient_IdOrderByUploadedAtDesc(Long patientId);
}

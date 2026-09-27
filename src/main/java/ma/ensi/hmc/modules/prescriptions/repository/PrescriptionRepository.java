package ma.ensi.hmc.modules.prescriptions.repository;

import ma.ensi.hmc.modules.prescriptions.model.Prescription;
import ma.ensi.hmc.modules.prescriptions.model.PrescriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findByPatient_IdOrderByCreatedAtDesc(Long patientId);

    List<Prescription> findByPatient_IdAndStatusOrderByCreatedAtDesc(Long patientId, PrescriptionStatus status);

    List<Prescription> findByDoctor_IdOrderByCreatedAtDesc(Long doctorId);

    List<Prescription> findByDoctor_IdAndStatusOrderByCreatedAtDesc(Long doctorId, PrescriptionStatus status);
}

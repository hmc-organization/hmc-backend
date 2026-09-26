package ma.ensi.hmc.modules.appointments.repository;

import ma.ensi.hmc.modules.appointments.model.AiTriage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AiTriageRepository extends JpaRepository<AiTriage, Long> {
    Optional<AiTriage> findByAppointment_Id(Long appointmentId);

    List<AiTriage> findByAppointment_IdIn(List<Long> appointmentIds);

}

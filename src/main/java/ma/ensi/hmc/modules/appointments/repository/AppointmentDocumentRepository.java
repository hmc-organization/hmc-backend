package ma.ensi.hmc.modules.appointments.repository;

import ma.ensi.hmc.modules.appointments.model.AppointmentDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentDocumentRepository extends JpaRepository<AppointmentDocument, Long> {
    List<AppointmentDocument> findByAppointment_IdOrderByUploadedAtAsc(Long appointmentId);
}
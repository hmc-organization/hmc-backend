package ma.ensi.hmc.modules.appointments.repository;

import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentStage;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(Long patientId);

    List<Appointment> findByPatient_IdAndAppointmentDateGreaterThanEqualAndStatusNotOrderByAppointmentDateAscAppointmentTimeAsc(
            Long patientId, LocalDate date, AppointmentStatus excludedStatus);

    List<Appointment> findByPatient_IdAndAppointmentDateBetweenAndStatusNot(
            Long patientId, LocalDate start, LocalDate end, AppointmentStatus excludedStatus);

    List<Appointment> findByDoctor_IdAndAppointmentDateAndTypeAndStatusNot(
            Long doctorId, LocalDate date, AppointmentType type, AppointmentStatus excludedStatus);

    boolean existsByDoctor_IdAndAppointmentDateAndAppointmentTimeAndTypeAndStatusNot(
            Long doctorId, LocalDate date, LocalTime time, AppointmentType type, AppointmentStatus excludedStatus);

    List<Appointment> findByAppointmentDateBetweenOrderByAppointmentDateAscAppointmentTimeAsc(
            LocalDate start, LocalDate end);

    List<Appointment> findByDoctor_IdAndAppointmentDateOrderByAppointmentTimeAsc(Long doctorId, LocalDate date);

    Optional<Appointment> findTop1ByPatient_IdAndStatusAndIdNotOrderByAppointmentDateDescAppointmentTimeDesc(
            Long patientId, AppointmentStatus status, Long excludedId);

    List<Appointment> findByDoctor_IdOrderByAppointmentDateDescAppointmentTimeDesc(Long doctorId);

    Optional<Appointment> findTop1ByDoctor_IdAndPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(
            Long doctorId, Long patientId);

    Optional<Appointment> findTop1ByDoctor_IdAndPatient_IdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
            Long doctorId, Long patientId, AppointmentStatus status);

    List<Appointment> findByTypeAndCurrentStageNotOrderByIdAsc(AppointmentType type, AppointmentStage excludedStage);

    List<Appointment> findByDoctor_IdAndAppointmentDateBetween(Long doctorId, LocalDate start, LocalDate end);

    List<Appointment> findByTypeAndCurrentStageOrderByCreatedAtAsc(AppointmentType type, AppointmentStage stage);

    boolean existsByDoctor_IdAndAppointmentDateAndAppointmentTimeAndTypeInAndStatusNot(
            Long doctorId, LocalDate date, LocalTime time, List<AppointmentType> types, AppointmentStatus excludedStatus);

    // ✅ METHODES JDAD: L-Validation dyal 1 RDV par Département
    boolean existsByPatient_IdAndDepartment_IdAndTypeAndStatusIn(
            Long patientId, Long departmentId, AppointmentType type, List<AppointmentStatus> statuses);

    // ✅ METHODES JDAD: L-Scheduler d-l-lil
    List<Appointment> findByTypeAndStatusInOrderByCreatedAtAsc(
            AppointmentType type, List<AppointmentStatus> statuses);

    List<Appointment> findByTypeAndEmergencyEnRouteFalseAndStatusInOrderByCreatedAtAsc(
            AppointmentType type, List<AppointmentStatus> statuses);
}

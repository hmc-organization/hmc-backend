package ma.ensi.hmc.modules.doctorworkspace.service;

import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.model.AiTriage;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentStage;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AiTriageRepository;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.doctorworkspace.dto.TriageAssessRequest;
import ma.ensi.hmc.modules.doctorworkspace.dto.TriageQueueItemDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorTriageService {

    private final AppointmentRepository appointmentRepository;
    private final AiTriageRepository aiTriageRepository;

    public DoctorTriageService(AppointmentRepository appointmentRepository, AiTriageRepository aiTriageRepository) {
        this.appointmentRepository = appointmentRepository;
        this.aiTriageRepository = aiTriageRepository;
    }

    public List<TriageQueueItemDTO> getQueue() {
        List<Appointment> waiting = appointmentRepository
                .findByTypeAndCurrentStageOrderByCreatedAtAsc(AppointmentType.EMERGENCY, AppointmentStage.WAITING);

        List<Long> ids = waiting.stream().map(Appointment::getId).collect(Collectors.toList());
        Set<Long> alreadyTriaged = aiTriageRepository.findByAppointment_IdIn(ids).stream()
                .map(t -> t.getAppointment().getId())
                .collect(Collectors.toSet());

        return waiting.stream()
                .filter(a -> !alreadyTriaged.contains(a.getId()))
                .map(a -> TriageQueueItemDTO.builder()
                        .appointmentId(a.getId())
                        .patientId(a.getPatient().getId())
                        .patientName(a.getPatient().getFirstName() + " " + a.getPatient().getLastName())
                        .reference("P-" + a.getPatient().getId() + a.getId())
                        .departmentName(a.getDepartment().getName())
                        .symptoms(a.getEnteredSymptoms())
                        .waitingSince(a.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public TriageQueueItemDTO assess(Long appointmentId, TriageAssessRequest request) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getType() != AppointmentType.EMERGENCY) {
            throw new ConflictException("Only EMERGENCY appointments can be triaged");
        }
        if (aiTriageRepository.findByAppointment_Id(appointmentId).isPresent()) {
            throw new ConflictException("This appointment has already been triaged");
        }

        AiTriage triage = new AiTriage();
        triage.setAppointment(appointment);
        triage.setUrgencyScore(request.getUrgencyScore());
        triage.setPriorityLevel(request.getPriorityLevel());
        triage.setEvaluationDate(LocalDateTime.now());
        aiTriageRepository.save(triage);

        return TriageQueueItemDTO.builder()
                .appointmentId(appointment.getId())
                .patientId(appointment.getPatient().getId())
                .patientName(appointment.getPatient().getFirstName() + " " + appointment.getPatient().getLastName())
                .reference("P-" + appointment.getPatient().getId() + appointment.getId())
                .departmentName(appointment.getDepartment().getName())
                .symptoms(appointment.getEnteredSymptoms())
                .waitingSince(appointment.getCreatedAt())
                .build();
    }
}

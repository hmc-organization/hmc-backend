package ma.ensi.hmc.modules.doctorworkspace.service;

import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.doctorworkspace.dto.TypeCountDTO;
import ma.ensi.hmc.modules.doctorworkspace.dto.UpcomingLoadDayDTO;
import ma.ensi.hmc.modules.doctorworkspace.dto.WorkloadDayCountDTO;
import ma.ensi.hmc.modules.doctorworkspace.dto.WorkloadResponseDTO;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DoctorWorkloadService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public DoctorWorkloadService(AppointmentRepository appointmentRepository,
                                  DoctorRepository doctorRepository,
                                  UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    public WorkloadResponseDTO getWorkload(String doctorEmail, String period) {
        Doctor doctor = getDoctorByEmail(doctorEmail);

        LocalDate today = LocalDate.now();
        LocalDate rangeStart;
        LocalDate rangeEnd;
        boolean weekdaysOnly;

        if ("month".equalsIgnoreCase(period)) {
            rangeStart = today.with(TemporalAdjusters.firstDayOfMonth());
            rangeEnd = today.with(TemporalAdjusters.lastDayOfMonth());
            weekdaysOnly = false;
        } else {
            rangeStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            rangeEnd = rangeStart.plusDays(4); // Monday..Friday (clinic closed on weekends)
            weekdaysOnly = true;
        }

        List<Appointment> appointments = appointmentRepository
                .findByDoctor_IdAndAppointmentDateBetween(doctor.getId(), rangeStart, rangeEnd);

        long consultations = appointments.size();
        long uniquePatients = appointments.stream()
                .map(a -> a.getPatient().getId())
                .distinct()
                .count();
        long cancelledCount = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.CANCELLED)
                .count();
        Double cancellationRate = consultations > 0 ? (cancelledCount * 100.0 / consultations) : 0.0;

        Double avgConsultMinutes = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED && a.getStartedAt() != null && a.getEndedAt() != null)
                .mapToLong(a -> ChronoUnit.MINUTES.between(a.getStartedAt(), a.getEndedAt()))
                .average()
                .stream().boxed().findFirst().orElse(null);

        Map<LocalDate, List<Appointment>> byDate = appointments.stream()
                .collect(Collectors.groupingBy(Appointment::getAppointmentDate));

        List<WorkloadDayCountDTO> perDay = new ArrayList<>();
        for (LocalDate d = rangeStart; !d.isAfter(rangeEnd); d = d.plusDays(1)) {
            if (weekdaysOnly && (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY)) {
                continue;
            }
            List<Appointment> dayAppointments = byDate.getOrDefault(d, List.of());
            long completed = dayAppointments.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
            long cancelled = dayAppointments.stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count();
            perDay.add(WorkloadDayCountDTO.builder()
                    .date(d)
                    .dayLabel(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                    .completed(completed)
                    .cancelled(cancelled)
                    .build());
        }

        Map<AppointmentType, Long> typeCounts = appointments.stream()
                .filter(a -> a.getType() != null)
                .collect(Collectors.groupingBy(Appointment::getType, Collectors.counting()));
        List<TypeCountDTO> byType = List.of(
                TypeCountDTO.builder().type("CONSULTATION").count(typeCounts.getOrDefault(AppointmentType.CONSULTATION, 0L)).build(),
                TypeCountDTO.builder().type("FOLLOW_UP").count(typeCounts.getOrDefault(AppointmentType.FOLLOW_UP, 0L)).build(),
                TypeCountDTO.builder().type("EMERGENCY").count(typeCounts.getOrDefault(AppointmentType.EMERGENCY, 0L)).build());

        List<UpcomingLoadDayDTO> upcomingLoad = buildUpcomingLoad(doctor.getId(), today);

        return WorkloadResponseDTO.builder()
                .rangeStart(rangeStart)
                .rangeEnd(rangeEnd)
                .consultations(consultations)
                .uniquePatients(uniquePatients)
                .avgConsultMinutes(avgConsultMinutes)
                .cancellationRatePercent(Math.round(cancellationRate * 10.0) / 10.0)
                .cancelledCount(cancelledCount)
                .perDay(perDay)
                .byType(byType)
                .upcomingLoad(upcomingLoad)
                .build();
    }

    private List<UpcomingLoadDayDTO> buildUpcomingLoad(Long doctorId, LocalDate today) {
        LocalDate end = today.plusDays(6);
        List<Appointment> appointments = appointmentRepository
                .findByDoctor_IdAndAppointmentDateBetween(doctorId, today, end).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
                .collect(Collectors.toList());

        Map<LocalDate, Long> countByDate = appointments.stream()
                .collect(Collectors.groupingBy(Appointment::getAppointmentDate, Collectors.counting()));

        List<UpcomingLoadDayDTO> days = new ArrayList<>();
        for (LocalDate d = today; !d.isAfter(end); d = d.plusDays(1)) {
            days.add(UpcomingLoadDayDTO.builder()
                    .date(d)
                    .dayLabel(d.format(DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)))
                    .count(countByDate.getOrDefault(d, 0L))
                    .busiest(false)
                    .build());
        }

        long max = days.stream().mapToLong(UpcomingLoadDayDTO::getCount).max().orElse(0);
        if (max > 0) {
            for (UpcomingLoadDayDTO day : days) {
                if (day.getCount() == max) {
                    day.setBusiest(true);
                    break;
                }
            }
        }
        return days;
    }

    private Doctor getDoctorByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return doctorRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }
}

package ma.ensi.hmc.modules.appointments.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.modules.appointments.model.AiTriage;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentDocument;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AiTriageRepository;
import ma.ensi.hmc.modules.appointments.repository.AppointmentDocumentRepository;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.infrastructure.model.BedStatus;
import ma.ensi.hmc.modules.infrastructure.model.UrgencyRoomName;
import ma.ensi.hmc.modules.infrastructure.repository.BedRepository;
import ma.ensi.hmc.modules.notifications.service.NotificationManager;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UrgentAppointmentScheduler {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentDocumentRepository documentRepository;
    private final AiTriageRepository aiTriageRepository;
    private final OllamaTriageService ollamaTriageService;
    private final BedRepository bedRepository;
    private final NotificationManager notificationManager;
    private final UserRepository userRepository;

    private static final List<LocalTime> WORKING_SLOTS = List.of(
            LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30),
            LocalTime.of(11, 0), LocalTime.of(11, 30),
            LocalTime.of(14, 0), LocalTime.of(14, 30), LocalTime.of(15, 0), LocalTime.of(15, 30),
            LocalTime.of(16, 0), LocalTime.of(16, 30)
    );

    private static class SlotDateTime {
        final LocalDate date;
        final LocalTime time;
        SlotDateTime(LocalDate date, LocalTime time) {
            this.date = date;
            this.time = time;
        }
    }

    @Scheduled(cron = "0 */5 * * * *")
    @Transactional
    public void processUrgentQueue() {
        log.info("🚀 Starting Urgent Queue Processing (AI Triage & Bed Allocation)...");
        
        runAiTriagePhase();
        runAllocationPhase();
    }

    private void runAiTriagePhase() {
        List<Appointment> pendingTriage = appointmentRepository.findByTypeAndEmergencyEnRouteFalseAndStatusInOrderByCreatedAtAsc(
                AppointmentType.URGENCY_VISIT, List.of(AppointmentStatus.TRIAGE_PENDING));

        if (pendingTriage.isEmpty()) return;

        for (Appointment app : pendingTriage) {
            String docsText = documentRepository.findByAppointment_IdOrderByUploadedAtAsc(app.getId())
                    .stream().map(AppointmentDocument::getExtractedText)
                    .collect(Collectors.joining("\n"));

            OllamaTriageService.TriageResult result = ollamaTriageService.evaluate(
                    app.getEnteredSymptoms(), app.getVisitReason(), "Pending team implementation", docsText
            );

            AiTriage triage = new AiTriage();
            triage.setAppointment(app);
            triage.setUrgencyScore(result.score());
            triage.setPriorityLevel(result.priority());
            triage.setTriageStatus("COMPLETED");
            triage.setModelName(result.model());
            triage.setPromptVersion("urgent-v2-langchain");
            triage.setExtractedContext(docsText);
            triage.setRawResponse(result.rawResponse());
            triage.setEvaluatedBy("OLLAMA");
            aiTriageRepository.save(triage);

            // ✅ Dynamic Delay 3la 7ssab Score d AI:
            // Score >= 70 ➔ Qrib (Gheda)
            // Score < 50  ➔ B3id (3 semain) bash n-khalliw blasa l-urgences w l-7alat l-khatra
            int score = result.score();
            SlotDateTime smartSlot = findSmartUrgentSlot(app.getDepartment().getId(), score);
            app.setAppointmentDate(smartSlot.date);
            app.setAppointmentTime(smartSlot.time);

            app.setStatus(AppointmentStatus.WAITING_RECEPTION);
            appointmentRepository.save(app);
        }
    }

    private SlotDateTime findSmartUrgentSlot(Long departmentId, int urgencyScore) {
        LocalDate candidateDate;
        
        if (urgencyScore >= 70) {
            candidateDate = LocalDate.now().plusDays(1); // Qrib: Gheda
        } else if (urgencyScore >= 50) {
            candidateDate = LocalDate.now().plusWeeks(1); // Motawassit: 1 semaine
        } else {
            candidateDate = LocalDate.now().plusWeeks(3); // B3id: 3 semain bash n-khalliw blasa l-urgences
        }
        
        for (int dayOffset = 0; dayOffset < 60; dayOffset++) {
            if (candidateDate.getDayOfWeek() == DayOfWeek.SATURDAY || candidateDate.getDayOfWeek() == DayOfWeek.SUNDAY) {
                candidateDate = candidateDate.plusDays(1);
                continue;
            }

            final LocalDate checkDate = candidateDate;
            Set<LocalTime> bookedSlots = appointmentRepository
                    .findByAppointmentDateBetweenOrderByAppointmentDateAscAppointmentTimeAsc(checkDate, checkDate)
                    .stream()
                    .filter(a -> a.getDepartment() != null && a.getDepartment().getId().equals(departmentId))
                    .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED && a.getStatus() != AppointmentStatus.REJECTED)
                    .map(Appointment::getAppointmentTime)
                    .filter(t -> t != null)
                    .collect(Collectors.toSet());

            for (LocalTime slot : WORKING_SLOTS) {
                if (!bookedSlots.contains(slot)) {
                    log.info("Smart slot allocated for dept ID {} with score {}: {} at {}", departmentId, urgencyScore, checkDate, slot);
                    return new SlotDateTime(checkDate, slot);
                }
            }

            candidateDate = candidateDate.plusDays(1);
        }

        return new SlotDateTime(LocalDate.now().plusDays(1), LocalTime.of(9, 0));
    }

    private void runAllocationPhase() {
        List<Appointment> allocationQueue = appointmentRepository.findByTypeAndStatusInOrderByCreatedAtAsc(
                AppointmentType.URGENCY_VISIT, List.of(AppointmentStatus.WAITING_RECEPTION));

        if (allocationQueue.isEmpty()) return;

        allocationQueue.sort((a1, a2) -> {
            AiTriage t1 = aiTriageRepository.findByAppointment_Id(a1.getId()).orElse(null);
            AiTriage t2 = aiTriageRepository.findByAppointment_Id(a2.getId()).orElse(null);

            int p1 = getPriorityWeight(t1 != null ? t1.getPriorityLevel() : (a1.getEmergencyEnRoute() ? "CRITICAL" : "MEDIUM"));
            int p2 = getPriorityWeight(t2 != null ? t2.getPriorityLevel() : (a2.getEmergencyEnRoute() ? "CRITICAL" : "MEDIUM"));

            if (p1 != p2) return Integer.compare(p1, p2); 

            int s1 = t1 != null ? t1.getUrgencyScore() : (a1.getEmergencyEnRoute() ? 100 : 50);
            int s2 = t2 != null ? t2.getUrgencyScore() : (a2.getEmergencyEnRoute() ? 100 : 50);

            if (s1 != s2) return Integer.compare(s2, s1); 

            return a1.getSubmittedAt().compareTo(a2.getSubmittedAt()); 
        });

        List<Bed> availableBeds = bedRepository.findAll().stream()
                .filter(b -> b.getStatus() == BedStatus.AVAILABLE)
                .collect(Collectors.toList());

        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        for (Appointment app : allocationQueue) {
            AiTriage triageInfo = aiTriageRepository.findByAppointment_Id(app.getId()).orElse(null);
            String formattedTime = app.getAppointmentTime() != null ? app.getAppointmentTime().format(timeFormatter) : "09:00";

            Bed assignedBed = availableBeds.stream()
                    .filter(b -> b.getRoom().getDepartment().getId().equals(app.getDepartment().getId()))
                    .findFirst().orElse(null);

            if (assignedBed != null) {
                app.setBed(assignedBed);
                app.setStatus(AppointmentStatus.CONFIRMED);
                app.setCurrentStage(stageForRoom(assignedBed.getRoom().getName()));
                app.setAssignedAt(java.time.LocalDateTime.now());

                assignedBed.setStatus(BedStatus.OCCUPIED);
                bedRepository.save(assignedBed);
                availableBeds.remove(assignedBed); 

                String detailedPatientMessage = String.format(
                    "🚨 Emergency Care Confirmed [Ref: APT-%d]\n🏢 Department: %s\n🛏️ Assigned Bed: %s\n📅 Scheduled Date: %s at %s\n🧠 AI Urgency Score: %d/100\nPlease arrive on time.",
                    app.getId(),
                    app.getDepartment().getName(),
                    assignedBed.getBedCode(),
                    app.getAppointmentDate(),
                    formattedTime,
                    triageInfo != null ? triageInfo.getUrgencyScore() : 85
                );
                notificationManager.dispatchNotification(app.getPatient(), "Emergency Care Confirmed", detailedPatientMessage, "CRITICAL");

                String staffBedMessage = String.format(
                    "✅ URGENT BED ALLOCATED [Ref: APT-%d]\n👤 Patient: %s %s\n🏢 Dept: %s | 🛏️ Bed: %s\n📅 Scheduled Date: %s at %s\n🧠 AI Priority: %s (Score: %d)",
                    app.getId(),
                    app.getPatient().getFirstName(),
                    app.getPatient().getLastName(),
                    app.getDepartment().getName(),
                    assignedBed.getBedCode(),
                    app.getAppointmentDate(),
                    formattedTime,
                    triageInfo != null ? triageInfo.getPriorityLevel() : "HIGH",
                    triageInfo != null ? triageInfo.getUrgencyScore() : 85
                );
                notifyStaff("Urgent Allocation Confirmed", staffBedMessage);

            } else {
                String priority = getPriorityLevel(app);
                
                if ("CRITICAL".equals(priority) || "HIGH".equals(priority)) {
                    app.setStatus(AppointmentStatus.TRANSFER_REQUIRED);
                    
                    String transferMessage = String.format(
                        "🚨 Hospital Full - Transfer Required [Ref: APT-%d]\n🏢 Department: %s\n📅 Date: %s\nThe urgency department is at full capacity. Please head to the nearest alternative hospital.",
                        app.getId(),
                        app.getDepartment().getName(),
                        app.getAppointmentDate()
                    );
                    notificationManager.dispatchNotification(app.getPatient(), "Hospital Full - Transfer Required", transferMessage, "CRITICAL");
                } else {
                    app.setStatus(AppointmentStatus.WAITLIST);
                    
                    String waitlistMessage = String.format(
                        "⏳ Waitlist Notice [Ref: APT-%d]\n🏢 Department: %s\n📅 Date: %s\nThe department is currently full. You have been placed on the priority waitlist.",
                        app.getId(),
                        app.getDepartment().getName(),
                        app.getAppointmentDate()
                    );
                    notificationManager.dispatchNotification(app.getPatient(), "Waitlist", waitlistMessage, "WARNING");
                }
            }
            appointmentRepository.save(app);
        }
    }

    private void notifyStaff(String title, String message) {
        List<User> staffUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() != null && (
                        u.getRole().name().equals("RECEPTIONIST") || 
                        u.getRole().name().equals("ADMIN") || 
                        u.getRole().name().equals("IT_MANAGER") ||
                        u.getRole().name().equals("DOCTOR")))
                .collect(Collectors.toList());

        for (User staff : staffUsers) {
            notificationManager.dispatchNotification(staff, title, message, "CRITICAL");
        }
    }

    private int getPriorityWeight(String priority) {
        return switch (priority.toUpperCase()) {
            case "CRITICAL" -> 1;
            case "HIGH" -> 2;
            case "MEDIUM" -> 3;
            case "LOW" -> 4;
            default -> 5;
        };
    }

    private String getPriorityLevel(Appointment app) {
        return aiTriageRepository.findByAppointment_Id(app.getId())
                .map(AiTriage::getPriorityLevel)
                .orElse(app.getEmergencyEnRoute() ? "CRITICAL" : "MEDIUM");
    }

    private String stageForRoom(String roomName) {
        if (roomName == null) return "IN_URGENCY_ROOM";
        UrgencyRoomName room = UrgencyRoomName.fromLabel(roomName);
        return switch (room) {
            case SALLE_D_URGENCE -> "IN_URGENCY_ROOM";
            case BLOC_OPERATOIRE -> "IN_SURGERY";
            case REANIMATION -> "IN_ICU";
            case SALLE_DE_SURVEILLANCE -> "IN_SURVEILLANCE";
        };
    }
}
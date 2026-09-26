package ma.ensi.hmc.modules.appointments.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentResponseDTO {
    private Long id;
    private String reference;
    private Long patientId;
    private String patientName;
    private Long departmentId;
    private String departmentName;
    private Long doctorId;
    private String doctorName;
    private String doctorGrade;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String type;
    private String reason;
    private String status;
    private LocalDateTime createdAt;

    // ✅ Added missing urgency flow tracking fields
    private String type;
    private String currentStage;
    private Boolean emergencyEnRoute;
    private Long bedId;
    private String bedCode;
}
package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VisitHistoryItemDTO {
    private Long appointmentId;
    private LocalDate date;
    private LocalTime time;
    private String reason;
    private String doctorName;
    private String type;
    private String status;
}

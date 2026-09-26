package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkloadResponseDTO {
    private LocalDate rangeStart;
    private LocalDate rangeEnd;

    private long consultations;
    private long uniquePatients;
    private Double avgConsultMinutes;
    private Double cancellationRatePercent;
    private long cancelledCount;

    private List<WorkloadDayCountDTO> perDay;
    private List<TypeCountDTO> byType;
    private List<UpcomingLoadDayDTO> upcomingLoad;
}

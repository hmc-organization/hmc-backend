package ma.ensi.hmc.modules.doctorworkspace.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class FollowUpRequest {
    @NotNull(message = "date is required")
    private LocalDate date;

    @NotNull(message = "time is required")
    private LocalTime time;

    private Integer durationMinutes; // UI-only for now, not persisted (appointments have no duration column)
}

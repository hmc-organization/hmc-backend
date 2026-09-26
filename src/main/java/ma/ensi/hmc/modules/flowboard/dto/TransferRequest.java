package ma.ensi.hmc.modules.flowboard.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import ma.ensi.hmc.modules.appointments.model.AppointmentStage;

@Data
public class TransferRequest {
    @NotNull(message = "targetStage is required")
    private AppointmentStage targetStage;
}

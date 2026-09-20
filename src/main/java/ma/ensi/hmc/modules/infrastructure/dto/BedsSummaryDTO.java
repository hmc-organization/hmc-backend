package ma.ensi.hmc.modules.infrastructure.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BedsSummaryDTO {
    private long total;
    private long available;
    private long occupied;
    private long reserved;
}

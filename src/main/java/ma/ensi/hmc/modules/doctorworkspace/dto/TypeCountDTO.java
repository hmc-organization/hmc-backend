package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypeCountDTO {
    private String type;
    private long count;
}

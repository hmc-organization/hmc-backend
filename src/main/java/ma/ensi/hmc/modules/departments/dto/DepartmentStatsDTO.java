package ma.ensi.hmc.modules.departments.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentStatsDTO {
    private long totalDepartments;
    private long fullyActive;
    private long incompleteOrLocked;
    private long managedRooms;
}

package ma.ensi.hmc.core.dto.api;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class PaginatedResponse<T> {
    private List<T> items;
    private int currentPage;
    private int pageSize;
    private long totalElements;
    private int totalPages;
}
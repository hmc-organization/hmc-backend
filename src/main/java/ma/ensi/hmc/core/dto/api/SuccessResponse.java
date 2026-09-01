package ma.ensi.hmc.core.dto.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SuccessResponse<T> {
    private int status;
    private String title;
    private String message;
    private T data;
    private LocalDateTime timestamp;
}
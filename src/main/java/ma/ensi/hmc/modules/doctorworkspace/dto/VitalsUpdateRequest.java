package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.Data;

@Data
public class VitalsUpdateRequest {
    private String bloodPressure;
    private Integer heartRate;
    private Double temperature;
    private Double weight;
    private Double height;
    private Integer spo2;
}

package ma.ensi.hmc.modules.doctorworkspace.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.doctorworkspace.dto.MedicalRecordFullDTO;
import ma.ensi.hmc.modules.doctorworkspace.service.DoctorMedicalRecordService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/doctor/patients/{patientId}/medical-record")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Medical Records", description = "Full medical record for a patient under the doctor's care")
@PreAuthorize("isAuthenticated() and hasAuthority('DOCTOR')")
public class DoctorMedicalRecordController {

    private final DoctorMedicalRecordService doctorMedicalRecordService;

    @Operation(summary = "Get a patient's full medical record: demographics, allergies, vitals, notes, visit history, prescriptions, documents")
    @GetMapping
    public ResponseEntity<SuccessResponse<MedicalRecordFullDTO>> getMedicalRecord(
            Authentication authentication, @PathVariable Long patientId) {
        MedicalRecordFullDTO record = doctorMedicalRecordService.getMedicalRecord(authentication.getName(), patientId);
        return ResponseEntity.ok(SuccessResponse.<MedicalRecordFullDTO>builder()
                .status(200).title("Success").message("Medical record fetched successfully")
                .data(record).timestamp(LocalDateTime.now()).build());
    }
}

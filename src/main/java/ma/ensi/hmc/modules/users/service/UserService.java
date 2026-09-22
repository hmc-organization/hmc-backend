package ma.ensi.hmc.modules.users.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.security.JwtService;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.model.DepartmentStatus;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import ma.ensi.hmc.modules.infrastructure.service.InfrastructureService;
import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import ma.ensi.hmc.modules.notifications.repository.NotificationPreferenceRepository;
import ma.ensi.hmc.modules.users.dto.ChangePasswordRequest;
import ma.ensi.hmc.modules.users.dto.PatientRegistrationRequest;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.model.*;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import com.warrenstrange.googleauth.GoogleAuthenticatorQRGenerator;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DepartmentRepository departmentRepository;
    private final NotificationPreferenceRepository notificationPreferenceRepository;
    private final InfrastructureService infrastructureService;
    private final PasswordEncoder passwordEncoder;
    private final Cloudinary cloudinary;
    private final JwtService jwtService;

    private void validateUserAccess(Long targetId, Principal principal) {
        if (principal == null) {
            throw new RuntimeException("Unauthorized: No principal found");
        }
        User currentUser = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new RuntimeException("Current user not found"));

        boolean isITManager = currentUser.getRole().name().equals("IT_MANAGER");
        boolean isSelf = currentUser.getId().equals(targetId);

        if (!isSelf && !isITManager) {
            throw new RuntimeException("Access Denied: You cannot access or modify another user's data.");
        }
    }

    public Page<UserDTO> getAllUsers(String search, String role, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<User> users;
        if (search != null && !search.trim().isEmpty()) {
            if ("PATIENT".equalsIgnoreCase(role)) {
                users = userRepository.searchByRole(search, Role.PATIENT, pageable);
            } else {
                users = userRepository.searchUsers(search, pageable);
            }
        } else if (role != null && !role.equals("ALL")) {
            try {
                Role enumRole = Role.valueOf(role.toUpperCase());
                users = userRepository.findByRole(enumRole, pageable);
            } catch (IllegalArgumentException e) {
                users = userRepository.findAll(pageable);
            }
        } else {
            users = userRepository.findAll(pageable);
        }
        return users.map(this::mapToDTO);
    }

    @Transactional
    public UserDTO createPatient(PatientRegistrationRequest dto) {
        String phone = dto.getPhone().trim();
        if (userRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already exists!");
        }

        String email = dto.getEmail() == null || dto.getEmail().trim().isEmpty()
                ? null : dto.getEmail().trim();
        if (email != null && userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists!");
        }
        if (dto.getCin() != null && !dto.getCin().trim().isEmpty()
                && patientRepository.existsByCin(dto.getCin().trim())) {
            throw new RuntimeException("CIN already exists!");
        }

        Patient patient = new Patient();
        patient.setFirstName(dto.getFirstName().trim());
        patient.setLastName(dto.getLastName().trim());
        patient.setPhone(phone);
        patient.setEmail(email);
        patient.setRole(Role.PATIENT);
        patient.setStatus(Status.ACTIVE);
        patient.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        patient.setCin(dto.getCin() == null || dto.getCin().trim().isEmpty() ? null : dto.getCin().trim());
        patient.setDateOfBirth(dto.getDateOfBirth());
        patient.setGender(dto.getGender() == null || dto.getGender().trim().isEmpty()
                ? null : Gender.valueOf(dto.getGender().toUpperCase()));
        patient.setAddress(dto.getAddress() == null || dto.getAddress().trim().isEmpty()
                ? null : dto.getAddress().trim());

        User savedPatient = userRepository.save(patient);
        NotificationPreference defaultPrefs = NotificationPreference.builder()
                .userId(savedPatient.getId())
                .inAppEnabled(true)
                .smsEnabled(true)
                .emailEnabled(false)
                .whatsappEnabled(false)
                .build();
        defaultPrefs.setUser(savedPatient);
        notificationPreferenceRepository.save(defaultPrefs);
        return mapToDTO(savedPatient);
    }

    @Transactional
    public UserDTO updatePatient(Long id, PatientRegistrationRequest dto) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        if (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()
                && !dto.getEmail().trim().equals(patient.getEmail())
                && userRepository.existsByEmail(dto.getEmail().trim())) {
            throw new RuntimeException("Email already exists!");
        }
        if (!dto.getPhone().trim().equals(patient.getPhone())
                && userRepository.existsByPhone(dto.getPhone().trim())) {
            throw new RuntimeException("Phone number already exists!");
        }
        if (!dto.getCin().equals(patient.getCin()) && patientRepository.existsByCin(dto.getCin())) {
            throw new RuntimeException("CIN already exists!");
        }

        patient.setFirstName(dto.getFirstName().trim());
        patient.setLastName(dto.getLastName().trim());
        patient.setPhone(dto.getPhone().trim());
        patient.setEmail(dto.getEmail() == null || dto.getEmail().trim().isEmpty() ? null : dto.getEmail().trim());
        patient.setCin(dto.getCin().trim());
        patient.setDateOfBirth(dto.getDateOfBirth());
        patient.setGender(dto.getGender() == null || dto.getGender().trim().isEmpty()
                ? null : Gender.valueOf(dto.getGender().toUpperCase()));
        patient.setAddress(dto.getAddress() == null || dto.getAddress().trim().isEmpty()
                ? null : dto.getAddress().trim());
        return mapToDTO(userRepository.save(patient));
    }

    public UserDTO getUserById(Long id, Principal principal) {
        validateUserAccess(id, principal);
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        return mapToDTO(user);
    }

    @Transactional
    public UserDTO createUser(UserDTO dto, String rawPassword) {
        if (dto.getStatus() == null || dto.getStatus().trim().isEmpty()) {
            throw new RuntimeException("Status is required");
        }

        Role role = Role.valueOf(dto.getRole().toUpperCase());

        if (role != Role.PATIENT && (dto.getEmail() == null || dto.getEmail().trim().isEmpty())) {
            throw new RuntimeException("Email is required for staff accounts!");
        }

        String emailToSave = (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()) ? dto.getEmail() : null;
        if (emailToSave != null && userRepository.existsByEmail(emailToSave)) {
            throw new RuntimeException("Email already exists!");
        }

        User user;
        if (role == Role.DOCTOR) {
            if (dto.getLicenseNumber() != null && doctorRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
                throw new RuntimeException("License number already exists!");
            }
            Doctor doctor = new Doctor();
            doctor.setSpecialty(dto.getSpecialty());
            doctor.setLicenseNumber(dto.getLicenseNumber() != null ? dto.getLicenseNumber() : "DOC-" + System.currentTimeMillis());

            if (dto.getDepartmentId() == null) throw new RuntimeException("Department is required for a doctor");
            Department department = departmentRepository.findById(dto.getDepartmentId()).orElseThrow(() -> new RuntimeException("Department not found"));
            if (dto.getGrade() == null) throw new RuntimeException("Grade is required for a doctor");

            DoctorGrade grade = DoctorGrade.fromLabel(dto.getGrade());
            if (doctorRepository.existsByDepartment_IdAndGrade(department.getId(), grade)) {
                throw new RuntimeException("This grade is already assigned in this department!");
            }

            doctor.setDepartment(department);
            doctor.setGrade(grade);
            user = doctor;
        } else if (role == Role.PATIENT) {
            if (dto.getCin() != null && patientRepository.existsByCin(dto.getCin())) {
                throw new RuntimeException("CIN already exists!");
            }
            Patient patient = new Patient();
            patient.setCin(dto.getCin());
            patient.setDateOfBirth(dto.getDateOfBirth());
            patient.setGender(Gender.valueOf(dto.getGender().toUpperCase()));
            patient.setAddress(dto.getAddress());
            user = patient;
        } else {
            user = new User();
        }

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(emailToSave);
        user.setPhone(dto.getPhone());
        user.setRole(role);
        user.setStatus(Status.valueOf(dto.getStatus().toUpperCase()));
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setProfileImageUrl(dto.getProfileImageUrl());

        User savedUser = userRepository.save(user);

        NotificationPreference defaultPrefs = NotificationPreference.builder()
                .userId(savedUser.getId())
                .inAppEnabled(true)
                .smsEnabled(true)
                .emailEnabled(false)
                .whatsappEnabled(false)
                .build();
        defaultPrefs.setUser(savedUser);
        notificationPreferenceRepository.save(defaultPrefs);

        if (savedUser instanceof Doctor savedDoctor && savedDoctor.getDepartment() != null) {
            syncDepartmentStatus(savedDoctor.getDepartment());
        }
        return mapToDTO(savedUser);
    }

    private void syncDepartmentStatus(Department department) {
        List<Doctor> doctors = doctorRepository.findByDepartment_Id(department.getId());
        Map<DoctorGrade, Doctor> doctorsByGrade = doctors.stream()
                .filter(d -> d.getGrade() != null)
                .collect(Collectors.toMap(Doctor::getGrade, d -> d, (a, b) -> a));

        boolean allGradesFilled = doctorsByGrade.size() == DoctorGrade.values().length;

        if (allGradesFilled && department.getStatus() != DepartmentStatus.ACTIVE) {
            department.setStatus(DepartmentStatus.ACTIVE);
            departmentRepository.save(department);
            infrastructureService.setupDepartmentInfrastructure(department, doctorsByGrade);
        } else if (!allGradesFilled && department.getStatus() == DepartmentStatus.ACTIVE) {
            department.setStatus(DepartmentStatus.INACTIVE);
            departmentRepository.save(department);
        }
    }

    @Transactional
    public UserDTO updateUser(Long id, UserDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Role finalRole = dto.getRole() != null ? Role.valueOf(dto.getRole().toUpperCase()) : user.getRole();

        if (finalRole != Role.PATIENT && (dto.getEmail() == null || dto.getEmail().trim().isEmpty())) {
            throw new RuntimeException("Email is required for staff accounts!");
        }

        String emailToSave = (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()) ? dto.getEmail() : null;
        if (emailToSave != null && !emailToSave.equals(user.getEmail()) && userRepository.existsByEmail(emailToSave)) {
            throw new RuntimeException("Email already exists!");
        }

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(emailToSave);
        user.setPhone(dto.getPhone());

        if (dto.getProfileImageUrl() != null) {
            user.setProfileImageUrl(dto.getProfileImageUrl());
        }

        if (dto.getStatus() != null) {
            user.setStatus(Status.valueOf(dto.getStatus().toUpperCase()));
        }

        if (dto.getRole() != null) {
            Role newRole = Role.valueOf(dto.getRole().toUpperCase());
            if (user instanceof Doctor && newRole != Role.DOCTOR) throw new RuntimeException("Cannot change DOCTOR role.");
            if (user instanceof Patient && newRole != Role.PATIENT) throw new RuntimeException("Cannot change PATIENT role.");
            if (!(user instanceof Doctor) && newRole == Role.DOCTOR) throw new RuntimeException("Cannot change to DOCTOR.");
            if (!(user instanceof Patient) && newRole == Role.PATIENT) throw new RuntimeException("Cannot change to PATIENT.");
            user.setRole(newRole);
        }

        Department oldDepartment = null;
        Department newDepartment = null;

        if (user instanceof Doctor doctor) {
            oldDepartment = doctor.getDepartment();
            if (dto.getSpecialty() != null) {
                doctor.setSpecialty(dto.getSpecialty());
                Department targetDept = departmentRepository.findByNameIgnoreCase(dto.getSpecialty()).orElse(null);
                if (targetDept != null) {
                    doctor.setDepartment(targetDept);
                    newDepartment = targetDept;
                }
            }
            if (dto.getGrade() != null) {
                DoctorGrade newGrade = DoctorGrade.fromLabel(dto.getGrade());
                if (doctor.getDepartment() != null && !newGrade.equals(doctor.getGrade())) {
                    if (doctorRepository.existsByDepartment_IdAndGrade(doctor.getDepartment().getId(), newGrade)) {
                        throw new RuntimeException("This grade is already assigned in this department!");
                    }
                }
                doctor.setGrade(newGrade);
            }
            if (dto.getLicenseNumber() != null && !dto.getLicenseNumber().equals(doctor.getLicenseNumber())) {
                if (doctorRepository.existsByLicenseNumber(dto.getLicenseNumber())) throw new RuntimeException("License number already exists!");
                doctor.setLicenseNumber(dto.getLicenseNumber());
            }
        } else if (user instanceof Patient patient) {
            if (dto.getCin() != null && !dto.getCin().equals(patient.getCin())) {
                if (patientRepository.existsByCin(dto.getCin())) throw new RuntimeException("CIN already exists!");
                patient.setCin(dto.getCin());
            }
            if (dto.getDateOfBirth() != null) patient.setDateOfBirth(dto.getDateOfBirth());
            if (dto.getGender() != null) patient.setGender(Gender.valueOf(dto.getGender().toUpperCase()));
            if (dto.getAddress() != null) patient.setAddress(dto.getAddress());
        }

        User savedUser = userRepository.save(user);

        if (savedUser instanceof Doctor savedDoctor) {
            if (oldDepartment != null) syncDepartmentStatus(oldDepartment);
            if (newDepartment != null && (oldDepartment == null || !oldDepartment.getId().equals(newDepartment.getId()))) {
                syncDepartmentStatus(newDepartment);
            } else if (savedDoctor.getDepartment() != null) {
                syncDepartmentStatus(savedDoctor.getDepartment());
            }
        }

        UserDTO resultDTO = mapToDTO(savedUser);
        String newToken = jwtService.generateToken(savedUser);
        resultDTO.setToken(newToken); 

        return resultDTO;
    }

    @Transactional
    public UserDTO updateProfile(Long id, UserDTO dto, Principal principal) {
        validateUserAccess(id, principal);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (dto.getPhone() != null && !dto.getPhone().equals(user.getPhone()) && userRepository.existsByPhone(dto.getPhone())) {
            throw new RuntimeException("Phone number already exists!");
        }

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setPhone(dto.getPhone());

        if (user instanceof Patient patient && dto.getAddress() != null) {
            patient.setAddress(dto.getAddress());
        }

        User savedUser = userRepository.save(user);

        UserDTO resultDTO = mapToDTO(savedUser);
        String newToken = jwtService.generateToken(savedUser); 
        resultDTO.setToken(newToken);

        return resultDTO;
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        Department department = (user instanceof Doctor doctor) ? doctor.getDepartment() : null;
        userRepository.deleteById(id);
        if (department != null) syncDepartmentStatus(department);
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request, Principal principal) {
        validateUserAccess(id, principal);
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) throw new RuntimeException("Current password is incorrect");
        if (!request.getNewPassword().equals(request.getConfirmPassword())) throw new RuntimeException("New passwords do not match");
        if (request.getNewPassword().length() < 6) throw new RuntimeException("Password must be at least 6 characters long");
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public Map<String, Object> toggle2FA(Long id, Principal principal) {
        validateUserAccess(id, principal);
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        boolean isCurrentlyEnabled = user.getIs2faEnabled() != null && user.getIs2faEnabled();

        Map<String, Object> response = new HashMap<>();

        if (isCurrentlyEnabled) {
            user.setIs2faEnabled(false);
            user.setTwoFactorSecret(null);
            userRepository.save(user);
            response.put("enabled", false);
        } else {
            GoogleAuthenticator gAuth = new GoogleAuthenticator();
            GoogleAuthenticatorKey credentials = gAuth.createCredentials();
            String secret = credentials.getKey();

            user.setTwoFactorSecret(secret);
            user.setIs2faEnabled(true);
            userRepository.save(user);

            String otpAuthUrl = GoogleAuthenticatorQRGenerator.getOtpAuthTotpURL("HMC System", user.getEmail(), credentials);

            try {
                QRCodeWriter qrCodeWriter = new QRCodeWriter();
                BitMatrix bitMatrix = qrCodeWriter.encode(otpAuthUrl, BarcodeFormat.QR_CODE, 200, 200);

                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
                String base64Image = Base64.getEncoder().encodeToString(outputStream.toByteArray());

                response.put("enabled", true);
                response.put("qrCode", "data:image/png;base64," + base64Image);
                response.put("secret", secret);
            } catch (Exception e) {
                throw new RuntimeException("Failed to generate QR Code", e);
            }
        }
        return response;
    }

    @Transactional
    public String uploadProfileImage(Long id, MultipartFile file, Principal principal) throws IOException {
        validateUserAccess(id, principal);
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "folder", "hmc-app/profiles"
        ));

        String url = uploadResult.get("secure_url").toString();
        user.setProfileImageUrl(url);
        userRepository.save(user);
        return url;
    }

    @Transactional
    public void removeProfileImage(Long id, Principal principal) throws IOException {
        validateUserAccess(id, principal);
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getProfileImageUrl() != null) {
            String publicId = extractPublicIdFromUrl(user.getProfileImageUrl());

            if (publicId != null) {
                cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            }

            user.setProfileImageUrl(null);
            userRepository.save(user);
        }
    }

    private String extractPublicIdFromUrl(String url) {
        try {
            String[] parts = url.split("/upload/");
            if (parts.length > 1) {
                String afterUpload = parts[1];

                if (afterUpload.startsWith("v")) {
                    afterUpload = afterUpload.substring(afterUpload.indexOf("/") + 1);
                }

                int lastDotIndex = afterUpload.lastIndexOf(".");
                if (lastDotIndex != -1) {
                    return afterUpload.substring(0, lastDotIndex);
                }
                return afterUpload;
            }
        } catch (Exception e) {
            System.err.println("Failed to extract Cloudinary Public ID: " + e.getMessage());
        }
        return null;
    }

    private UserDTO mapToDTO(User user) {
        UserDTO.UserDTOBuilder builder = UserDTO.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().toString())
                .status(user.getStatus().toString())
                .profileImageUrl(user.getProfileImageUrl())
                .is2FaEnabled(user.getIs2faEnabled() != null && user.getIs2faEnabled())
                .lastAccess("Just now");

        if (user instanceof Doctor doctor) {
            builder.specialty(doctor.getSpecialty());
            builder.licenseNumber(doctor.getLicenseNumber());
            builder.departmentId(doctor.getDepartment() != null ? doctor.getDepartment().getId() : null);
            builder.grade(doctor.getGrade() != null ? doctor.getGrade().getLabel() : null);
        } else if (user instanceof Patient patient) {
            builder.cin(patient.getCin());
            builder.dateOfBirth(patient.getDateOfBirth());
            builder.gender(patient.getGender() != null ? patient.getGender().toString() : null);
            builder.address(patient.getAddress());
        } else {
            builder.specialty("—");
        }
        return builder.build();
    }
}
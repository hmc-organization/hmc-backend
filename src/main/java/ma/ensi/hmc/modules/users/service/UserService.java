package ma.ensi.hmc.modules.users.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.model.DepartmentStatus;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import ma.ensi.hmc.modules.infrastructure.service.InfrastructureService;
import ma.ensi.hmc.modules.users.dto.ResetPasswordRequest;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.model.*;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DepartmentRepository departmentRepository;
    private final InfrastructureService infrastructureService;
    private final PasswordEncoder passwordEncoder;

    public Page<UserDTO> getAllUsers(String search, String role, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<User> users;

        if (search != null && !search.trim().isEmpty()) {
            users = userRepository.searchUsers(search, pageable);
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
    public UserDTO createUser(UserDTO dto, String rawPassword) {
        if (dto.getStatus() == null || dto.getStatus().trim().isEmpty()) {
            throw new RuntimeException("Status is required");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email already exists!");
        }

        Role role = Role.valueOf(dto.getRole().toUpperCase());
        User user;

        if (role == Role.DOCTOR) {
            if (dto.getLicenseNumber() != null && doctorRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
                throw new RuntimeException("License number already exists!");
            }

            Doctor doctor = new Doctor();
            doctor.setSpecialty(dto.getSpecialty());
            doctor.setLicenseNumber(dto.getLicenseNumber() != null ? dto.getLicenseNumber() : "DOC-" + System.currentTimeMillis());

            if (dto.getDepartmentId() == null) {
                throw new RuntimeException("Department is required for a doctor");
            }
            Department department = departmentRepository.findById(dto.getDepartmentId())
                    .orElseThrow(() -> new RuntimeException("Department not found"));

            if (dto.getGrade() == null) {
                throw new RuntimeException("Grade is required for a doctor");
            }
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
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setRole(role);
        user.setStatus(Status.valueOf(dto.getStatus().toUpperCase()));
        user.setPassword(passwordEncoder.encode(rawPassword));

        User savedUser = userRepository.save(user);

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

        if (dto.getEmail() != null && !dto.getEmail().equals(user.getEmail())
                && userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email already exists!");
        }

        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());

        if (dto.getStatus() != null) {
            user.setStatus(Status.valueOf(dto.getStatus().toUpperCase()));
        }

        if (dto.getRole() != null) {
            Role newRole = Role.valueOf(dto.getRole().toUpperCase());

            if (user instanceof Doctor && newRole != Role.DOCTOR) {
                throw new RuntimeException("Architectural Violation: Cannot change a DOCTOR to a different role.");
            }
            if (user instanceof Patient && newRole != Role.PATIENT) {
                throw new RuntimeException("Architectural Violation: Cannot change a PATIENT to a different role.");
            }
            if (!(user instanceof Doctor) && newRole == Role.DOCTOR) {
                throw new RuntimeException("Architectural Violation: Cannot change a standard user to a DOCTOR.");
            }
            if (!(user instanceof Patient) && newRole == Role.PATIENT) {
                throw new RuntimeException("Architectural Violation: Cannot change a standard user to a PATIENT.");
            }

            user.setRole(newRole);
        }

        Department oldDepartment = null;
        Department newDepartment = null;

        if (user instanceof Doctor doctor) {
            oldDepartment = doctor.getDepartment();

            if (dto.getSpecialty() != null) {
                doctor.setSpecialty(dto.getSpecialty());
                // Find and assign the new department by name or specialty
                Department targetDept = departmentRepository.findByNameIgnoreCase(dto.getSpecialty())
                        .orElse(null);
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
                if (doctorRepository.existsByLicenseNumber(dto.getLicenseNumber())) {
                    throw new RuntimeException("License number already exists!");
                }
                doctor.setLicenseNumber(dto.getLicenseNumber());
            }
        } else if (user instanceof Patient patient) {
            if (dto.getCin() != null && !dto.getCin().equals(patient.getCin())) {
                if (patientRepository.existsByCin(dto.getCin())) {
                    throw new RuntimeException("CIN already exists!");
                }
                patient.setCin(dto.getCin());
            }
            if (dto.getDateOfBirth() != null) patient.setDateOfBirth(dto.getDateOfBirth());
            if (dto.getGender() != null) patient.setGender(Gender.valueOf(dto.getGender().toUpperCase()));
            if (dto.getAddress() != null) patient.setAddress(dto.getAddress());
        }

        User savedUser = userRepository.save(user);

        // Sync department status for both old and new departments if it's a doctor
        if (savedUser instanceof Doctor savedDoctor) {
            if (oldDepartment != null) {
                syncDepartmentStatus(oldDepartment);
            }
            if (newDepartment != null && (oldDepartment == null || !oldDepartment.getId().equals(newDepartment.getId()))) {
                syncDepartmentStatus(newDepartment);
            } else if (savedDoctor.getDepartment() != null) {
                syncDepartmentStatus(savedDoctor.getDepartment());
            }
        }

        return mapToDTO(savedUser);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Department department = (user instanceof Doctor doctor) ? doctor.getDepartment() : null;

        userRepository.deleteById(id);

        if (department != null) {
            syncDepartmentStatus(department);
        }
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() != Role.DOCTOR) {
            throw new RuntimeException("Password reset via this endpoint is only allowed for doctors");
        }

        String newPassword = request.getNewPassword();
        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new RuntimeException("New password is required");
        }
        if (newPassword.length() < 8) {
            throw new RuntimeException("Password must be at least 8 characters long");
        }
        if (request.getConfirmPassword() == null || !request.getConfirmPassword().equals(newPassword)) {
            throw new RuntimeException("Passwords do not match");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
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
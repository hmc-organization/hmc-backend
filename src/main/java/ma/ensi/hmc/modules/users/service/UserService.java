package ma.ensi.hmc.modules.users.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.model.*;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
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
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email already exists!");
        }

        Role role = Role.valueOf(dto.getRole().toUpperCase());
        User user;

        if (role == Role.DOCTOR) {
            Doctor doctor = new Doctor();
            doctor.setSpecialty(dto.getSpecialty());
            doctor.setLicenseNumber(dto.getLicenseNumber() != null ? dto.getLicenseNumber() : "DOC-" + System.currentTimeMillis());
            user = doctor;
        } else if (role == Role.PATIENT) {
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

        return mapToDTO(userRepository.save(user));
    }

    @Transactional
    public UserDTO updateUser(Long id, UserDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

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

        if (user instanceof Doctor doctor) {
            if (dto.getSpecialty() != null) doctor.setSpecialty(dto.getSpecialty());
            if (dto.getLicenseNumber() != null) doctor.setLicenseNumber(dto.getLicenseNumber());
        } else if (user instanceof Patient patient) {
            if (dto.getCin() != null) patient.setCin(dto.getCin());
            if (dto.getDateOfBirth() != null) patient.setDateOfBirth(dto.getDateOfBirth());
            if (dto.getGender() != null) patient.setGender(Gender.valueOf(dto.getGender().toUpperCase()));
            if (dto.getAddress() != null) patient.setAddress(dto.getAddress());
        }

        return mapToDTO(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found");
        }
        userRepository.deleteById(id);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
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
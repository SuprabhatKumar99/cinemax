package com.cinemax.auth_service.service;

import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.auth_service.dto.request.CreateStaffRequest;
import com.cinemax.auth_service.dto.request.UpdateStaffRequest;
import com.cinemax.auth_service.dto.response.StaffResponse;
import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.entity.enums.AuthProvider;
import com.cinemax.auth_service.entity.enums.Role;
import com.cinemax.auth_service.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<StaffResponse> listStaff() {
        return userRepository.findAllByRoleOrderByCreatedAtDesc(Role.STAFF)
            .stream()
            .map(StaffResponse::from)
            .toList();
    }

    @Transactional
    public StaffResponse createStaff(CreateStaffRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException(
                "Email already in use: " + request.email()
            );
        }

        User staff = User.builder()
            .email(request.email())
            .password(passwordEncoder.encode(request.password()))
            .name(request.name())
            .phone(request.phone())
            .role(Role.STAFF)
            .provider(AuthProvider.LOCAL)
            .enabled(true)
            .build();

        return StaffResponse.from(userRepository.save(staff));
    }

    @Transactional
    public StaffResponse updateStaff(UUID id, UpdateStaffRequest request) {
        User staff = getStaff(id);

        staff.setName(request.name());
        staff.setPhone(request.phone());

        if (request.enabled() != null) {
            staff.setEnabled(request.enabled());
        }

        return StaffResponse.from(userRepository.save(staff));
    }

    @Transactional
    public void deleteStaff(UUID id) {
        User staff = getStaff(id);

        staff.setEnabled(false);

        userRepository.save(staff);
    }

    @Transactional(readOnly = true)
    public User getStaff(UUID id) {
        User staff = userRepository.findById(id)
            .orElseThrow(() ->
                new IllegalArgumentException("Staff member not found")
            );

        if (staff.getRole() != Role.STAFF) {
            throw new IllegalArgumentException(
                "User is not a staff member"
            );
        }

        return staff;
    }

    @Transactional(readOnly = true)
    public StaffResponse getCurrentStaff(User user) {
        if (user.getRole() != Role.STAFF) {
            throw new IllegalArgumentException(
                "Current user is not a staff member"
            );
        }

        return StaffResponse.from(user);
    }
}
package com.queueless.service;

import com.queueless.dto.AuthResponse;
import com.queueless.dto.LoginRequest;
import com.queueless.dto.RegisterRequest;
import com.queueless.entity.Role;
import com.queueless.entity.RoleName;
import com.queueless.entity.User;
import com.queueless.exception.BusinessException;
import com.queueless.exception.DuplicateResourceException;
import com.queueless.exception.ResourceNotFoundException;
import com.queueless.repository.RoleRepository;
import com.queueless.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       SecurityContextRepository securityContextRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @Transactional
    public AuthResponse registerStudent(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        String studentId = req.getStudentId().trim().toUpperCase();

        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BusinessException("Password and confirm password do not match.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        if (userRepository.existsByStudentIdIgnoreCase(studentId)) {
            throw new DuplicateResourceException("This Student ID / Roll Number is already registered.");
        }

        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_STUDENT)));

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setStudentId(studentId);
        user.setEmail(email);
        user.setDepartment(req.getDepartment().trim());
        user.setYearOfStudy(req.getYearOfStudy().trim());
        user.setPhone(req.getPhone().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setEnabled(true);
        user.setRoles(Set.of(studentRole));

        User saved = userRepository.save(user);
        return DtoMapper.toAuthResponse(saved, "Registration successful. You can now log in.");
    }

    public AuthResponse login(LoginRequest req,
                              RoleName requiredRole,
                              HttpServletRequest request,
                              HttpServletResponse response) {
        String email = req.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!user.isEnabled()) {
            throw new BusinessException("Your account has been deactivated. Please contact the administrator.");
        }
        if (requiredRole != null && !user.hasRole(requiredRole)) {
            if (requiredRole == RoleName.ROLE_ADMIN) {
                throw new BadCredentialsException("Access denied. This portal is restricted to administrators.");
            }
            throw new BadCredentialsException("Please use the Admin Login portal for administrator accounts.");
        }

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, req.getPassword())
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        HttpSession session = request.getSession(false);
        if (session != null) {
            // Remember-me extends session lifetime to 7 days; default is 2 hours
            session.setMaxInactiveInterval(req.isRememberMe() ? 7 * 24 * 60 * 60 : 2 * 60 * 60);
        }

        return DtoMapper.toAuthResponse(user, "Login successful.");
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @Transactional(readOnly = true)
    public User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new BadCredentialsException("Authentication required.");
        }
        String email = authentication.getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }
}

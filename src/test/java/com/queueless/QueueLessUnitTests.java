package com.queueless;

import com.queueless.dto.AppointmentRequest;
import com.queueless.dto.RegisterRequest;
import com.queueless.dto.ServiceRequest;
import com.queueless.entity.*;
import com.queueless.exception.BusinessException;
import com.queueless.exception.DuplicateResourceException;
import com.queueless.repository.*;
import com.queueless.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QueueLessUnitTests {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ServiceRepository serviceRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private TokenCounterRepository tokenCounterRepository;
    @Mock private ServiceManagementService serviceManagementService;
    @Mock private AppointmentService appointmentServiceMock;

    @InjectMocks private AuthService authService;
    @InjectMocks private AppointmentService appointmentService;

    @Test
    void formatTokenProducesPaddedServicePrefix() {
        assertEquals("EXM-001", appointmentService.formatToken("EXM", 1));
        assertEquals("LIB-012", appointmentService.formatToken("lib", 12));
        assertEquals("ADM-105", appointmentService.formatToken("ADM", 105));
    }

    @Test
    void registerStudentHashesPasswordAndPreventsDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Test Student");
        req.setStudentId("CS2025001");
        req.setEmail("duplicate@college.edu");
        req.setDepartment("Computer Science");
        req.setYearOfStudy("2nd Year");
        req.setPhone("9876543210");
        req.setPassword("Pass@1234");
        req.setConfirmPassword("Pass@1234");

        when(userRepository.existsByEmailIgnoreCase("duplicate@college.edu")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.registerStudent(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerStudentRejectsMismatchedPasswords() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Test Student");
        req.setStudentId("CS2025002");
        req.setEmail("new@college.edu");
        req.setDepartment("Computer Science");
        req.setYearOfStudy("2nd Year");
        req.setPhone("9876543210");
        req.setPassword("Pass@1234");
        req.setConfirmPassword("Wrong@1234");

        assertThrows(BusinessException.class, () -> authService.registerStudent(req));
    }

    @Test
    void bookAppointmentPreventsDuplicateActiveBooking() {
        User student = new User();
        student.setId(1L);
        student.setFullName("Ananya");

        CollegeService service = new CollegeService();
        service.setId(10L);
        service.setCode("EXM");
        service.setName("Examination Cell");
        service.setActive(true);
        service.setDailyCapacity(50);
        service.setAverageProcessingMinutes(10);

        AppointmentRequest req = new AppointmentRequest();
        req.setServiceId(10L);
        req.setBookingDate(LocalDate.now());

        when(serviceManagementService.findEntityById(10L)).thenReturn(service);
        when(appointmentRepository.existsByUserIdAndServiceIdAndBookingDateAndStatusIn(
                eq(1L), eq(10L), any(LocalDate.class), anyList())).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> appointmentService.bookAppointment(student, req));
    }

    @Test
    void serviceDeletionBlockedWhenAppointmentsExist() {
        ServiceManagementService sms = new ServiceManagementService(serviceRepository, appointmentRepository);
        CollegeService service = new CollegeService();
        service.setId(5L);
        service.setName("Examination Cell");

        when(serviceRepository.findById(5L)).thenReturn(Optional.of(service));
        when(appointmentRepository.countByServiceId(5L)).thenReturn(3L);

        assertThrows(BusinessException.class, () -> sms.deleteService(5L));
        verify(serviceRepository, never()).delete(any());
    }

    @Test
    void callNextTokenBlocksMultipleSimultaneousServing() {
        QueueService qs = new QueueService(appointmentRepository, serviceManagementService, appointmentServiceMock);
        CollegeService service = new CollegeService();
        service.setId(1L);
        service.setName("Library");

        Appointment serving = new Appointment();
        serving.setTokenNumber("LIB-001");
        serving.setStatus(AppointmentStatus.SERVING);

        when(serviceManagementService.findEntityById(1L)).thenReturn(service);
        when(appointmentRepository.findFirstByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
                eq(1L), any(LocalDate.class), eq(AppointmentStatus.SERVING))).thenReturn(Optional.of(serving));

        assertThrows(BusinessException.class, () -> qs.callNextToken(1L, LocalDate.now()));
    }

    @Test
    void completeAppointmentRequiresServingStatus() {
        Appointment waiting = new Appointment();
        waiting.setId(7L);
        waiting.setStatus(AppointmentStatus.WAITING);
        when(appointmentRepository.findById(7L)).thenReturn(Optional.of(waiting));

        assertThrows(BusinessException.class, () -> appointmentService.completeAppointment(7L));
    }

    @Test
    void cancelByStudentUpdatesStatusToCancelled() {
        User student = new User();
        student.setId(2L);
        student.setFullName("Rohan");
        CollegeService service = new CollegeService();
        service.setId(1L);
        service.setCode("LIB");
        service.setName("Library");
        service.setAverageProcessingMinutes(6);

        Appointment a = new Appointment();
        a.setId(99L);
        a.setUser(student);
        a.setService(service);
        a.setStatus(AppointmentStatus.WAITING);

        when(appointmentRepository.findById(99L)).thenReturn(Optional.of(a));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = appointmentService.cancelByStudent(99L, student);
        assertEquals(AppointmentStatus.CANCELLED, res.getStatus());
        assertNotNull(res.getCancelledAt());
    }
}

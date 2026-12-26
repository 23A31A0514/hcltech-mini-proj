package com.queueless;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queueless.dto.*;
import com.queueless.entity.AppointmentStatus;
import com.queueless.repository.ServiceRepository;
import com.queueless.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QueueLessIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ServiceRepository serviceRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void fullEndToEndStudentAndAdminWorkflow() throws Exception {
        // 1. Register new student
        RegisterRequest reg = new RegisterRequest();
        reg.setFullName("Kavya Rao");
        reg.setStudentId("CS2026999");
        reg.setEmail("kavya.test@college.edu");
        reg.setDepartment("Computer Science");
        reg.setYearOfStudy("3rd Year");
        reg.setPhone("9876543211");
        reg.setPassword("Secure@123");
        reg.setConfirmPassword("Secure@123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("kavya.test@college.edu"))
                .andExpect(jsonPath("$.password").doesNotExist());

        // Verify password is BCrypt hashed in DB
        var savedUser = userRepository.findByEmailIgnoreCase("kavya.test@college.edu").orElseThrow();
        assertNotEquals("Secure@123", savedUser.getPassword());
        assertTrue(passwordEncoder.matches("Secure@123", savedUser.getPassword()));

        // 2. Duplicate registration rejected (409)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isConflict());

        // 3. Student login
        LoginRequest studentLogin = new LoginRequest();
        studentLogin.setEmail("kavya.test@college.edu");
        studentLogin.setPassword("Secure@123");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(studentLogin)))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession studentSession = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(studentSession);

        // 4. Student MUST NOT access admin endpoints (403)
        mockMvc.perform(get("/api/admin/dashboard").session(studentSession))
                .andExpect(status().isForbidden());

        // 5. Student books a token for Examination Cell
        Long examId = serviceRepository.findByNameIgnoreCase("Examination Cell").orElseThrow().getId();
        AppointmentRequest bookReq = new AppointmentRequest();
        bookReq.setServiceId(examId);
        bookReq.setBookingDate(LocalDate.now());

        MvcResult bookRes = mockMvc.perform(post("/api/appointments/book")
                        .session(studentSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenNumber").value("EXM-001"))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andReturn();
        AppointmentResponse appt = objectMapper.readValue(
                bookRes.getResponse().getContentAsString(), AppointmentResponse.class);

        // 6. Duplicate booking for same service & date prevented (409)
        mockMvc.perform(post("/api/appointments/book")
                        .session(studentSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookReq)))
                .andExpect(status().isConflict());

        // 7. Queue position calculation
        mockMvc.perform(get("/api/queue/my-position/" + appt.getId()).session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myTokenNumber").value("EXM-001"))
                .andExpect(jsonPath("$.peopleAhead").value(0));

        // 8. Admin login
        LoginRequest adminLogin = new LoginRequest();
        adminLogin.setEmail("admin@queueless.com");
        adminLogin.setPassword("Admin@123");

        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/admin-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession adminSession = (MockHttpSession) adminLoginRes.getRequest().getSession(false);

        // 9. Admin dashboard & analytics return real data
        mockMvc.perform(get("/api/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.todayAppointments").value(1));

        // 10. Admin calls next token -> SERVING
        mockMvc.perform(post("/api/admin/queue/" + examId + "/next").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenNumber").value("EXM-001"))
                .andExpect(jsonPath("$.status").value("SERVING"));

        // 11. Admin completes token -> COMPLETED
        mockMvc.perform(post("/api/admin/appointments/" + appt.getId() + "/complete").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(AppointmentStatus.COMPLETED.name()));
    }
}

package com.queueless.config;

import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import com.queueless.entity.CollegeService;
import com.queueless.entity.Role;
import com.queueless.entity.RoleName;
import com.queueless.entity.TokenCounter;
import com.queueless.entity.User;
import com.queueless.repository.AppointmentRepository;
import com.queueless.repository.RoleRepository;
import com.queueless.repository.ServiceRepository;
import com.queueless.repository.TokenCounterRepository;
import com.queueless.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final ServiceRepository serviceRepository;
    private final TokenCounterRepository tokenCounterRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${queueless.init.demo-admin.enabled:true}")
    private boolean demoAdminEnabled;

    @Value("${queueless.init.demo-admin.email:admin@queueless.com}")
    private String adminEmail;

    @Value("${queueless.init.demo-admin.password:Admin@123}")
    private String adminPassword;

    @Value("${queueless.init.demo-students.enabled:true}")
    private boolean demoStudentsEnabled;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           ServiceRepository serviceRepository,
                           TokenCounterRepository tokenCounterRepository,
                           AppointmentRepository appointmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.tokenCounterRepository = tokenCounterRepository;
        this.appointmentRepository = appointmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_STUDENT)));
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_ADMIN)));

        seedServices();

        if (demoAdminEnabled) {
            seedAdmin(adminRole);
        }

        if (demoStudentsEnabled) {
            seedDemoStudentsAndSampleAppointments(studentRole);
        }
    }

    private void seedServices() {
        createServiceIfMissing("EXM", "Examination Cell",
                "Examination forms, hall tickets and results-related assistance.",
                "bi-file-earmark-text", 10, 60);
        createServiceIfMissing("ADM", "Administrative Office",
                "Certificates, student records and official documentation.",
                "bi-building-check", 12, 50);
        createServiceIfMissing("LIB", "Library",
                "Library membership, book-related assistance and clearance.",
                "bi-book", 6, 80);
        createServiceIfMissing("LAB", "Computer Laboratory",
                "Laboratory access and technical support requests.",
                "bi-pc-display", 8, 45);
        createServiceIfMissing("PLC", "Placement Cell",
                "Placement registration and career-related assistance.",
                "bi-briefcase", 15, 40);
    }

    private void createServiceIfMissing(String code, String name, String desc,
                                        String icon, int avgMinutes, int capacity) {
        if (!serviceRepository.existsByNameIgnoreCase(name)) {
            CollegeService s = new CollegeService();
            s.setCode(code);
            s.setName(name);
            s.setDescription(desc);
            s.setIcon(icon);
            s.setAverageProcessingMinutes(avgMinutes);
            s.setDailyCapacity(capacity);
            s.setActive(true);
            serviceRepository.save(s);
            log.info("Initialized service: {} ({})", name, code);
        }
    }

    private void seedAdmin(Role adminRole) {
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            User admin = new User();
            admin.setFullName("Campus Administrator");
            admin.setStudentId("ADMIN-001");
            admin.setEmail(adminEmail.toLowerCase());
            admin.setPhone("9876543210");
            admin.setDepartment("Administration");
            admin.setYearOfStudy("Staff");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setEnabled(true);
            admin.setRoles(Set.of(adminRole));
            userRepository.save(admin);
            log.info("Initialized demo admin account: {}", adminEmail);
        }
    }

    private void seedDemoStudentsAndSampleAppointments(Role studentRole) {
        User s1 = createStudentIfMissing("Ananya Sharma", "CS2023001", "ananya.sharma@college.edu",
                "9876501001", "Computer Science", "3rd Year", "Student@123", studentRole);
        User s2 = createStudentIfMissing("Rohan Mehta", "IT2023014", "rohan.mehta@college.edu",
                "9876501002", "Information Technology", "3rd Year", "Student@123", studentRole);
        User s3 = createStudentIfMissing("Priya Nair", "EC2024008", "priya.nair@college.edu",
                "9876501003", "Electronics", "2nd Year", "Student@123", studentRole);
        User s4 = createStudentIfMissing("Karthik Reddy", "CS2022019", "karthik.reddy@college.edu",
                "9876501004", "Computer Science", "4th Year", "Student@123", studentRole);

        // Only seed demo appointments if the table is completely empty
        if (appointmentRepository.count() > 0) {
            return;
        }

        List<CollegeService> services = serviceRepository.findAllByOrderByCreatedAtAsc();
        if (services.size() < 5) {
            return;
        }

        LocalDate today = LocalDate.now();
        CollegeService exam = serviceRepository.findByNameIgnoreCase("Examination Cell").orElse(services.get(0));
        CollegeService admin = serviceRepository.findByNameIgnoreCase("Administrative Office").orElse(services.get(1));
        CollegeService lib = serviceRepository.findByNameIgnoreCase("Library").orElse(services.get(2));
        CollegeService lab = serviceRepository.findByNameIgnoreCase("Computer Laboratory").orElse(services.get(3));
        CollegeService plc = serviceRepository.findByNameIgnoreCase("Placement Cell").orElse(services.get(4));

        // Past days for analytics chart (real DB rows)
        createSeedAppointment(s1, exam, today.minusDays(4), 1, AppointmentStatus.COMPLETED, LocalTime.of(9, 30));
        createSeedAppointment(s2, lib, today.minusDays(4), 1, AppointmentStatus.COMPLETED, LocalTime.of(10, 15));
        createSeedAppointment(s3, admin, today.minusDays(3), 1, AppointmentStatus.COMPLETED, LocalTime.of(11, 0));
        createSeedAppointment(s4, plc, today.minusDays(3), 1, AppointmentStatus.COMPLETED, LocalTime.of(14, 10));
        createSeedAppointment(s1, lib, today.minusDays(2), 1, AppointmentStatus.COMPLETED, LocalTime.of(10, 5));
        createSeedAppointment(s2, exam, today.minusDays(2), 1, AppointmentStatus.COMPLETED, LocalTime.of(11, 20));
        createSeedAppointment(s3, lab, today.minusDays(2), 1, AppointmentStatus.CANCELLED, LocalTime.of(15, 0));
        createSeedAppointment(s4, exam, today.minusDays(1), 1, AppointmentStatus.COMPLETED, LocalTime.of(9, 45));
        createSeedAppointment(s1, admin, today.minusDays(1), 1, AppointmentStatus.COMPLETED, LocalTime.of(11, 30));
        createSeedAppointment(s2, plc, today.minusDays(1), 1, AppointmentStatus.COMPLETED, LocalTime.of(13, 15));

        // Today's live queue demo rows
        createSeedAppointment(s1, exam, today, 1, AppointmentStatus.COMPLETED, LocalTime.of(9, 10));
        createSeedAppointment(s2, exam, today, 2, AppointmentStatus.SERVING, LocalTime.of(9, 35));
        createSeedAppointment(s3, exam, today, 3, AppointmentStatus.WAITING, LocalTime.of(9, 55));
        createSeedAppointment(s4, exam, today, 4, AppointmentStatus.WAITING, LocalTime.of(10, 12));

        createSeedAppointment(s3, lib, today, 1, AppointmentStatus.SERVING, LocalTime.of(10, 0));
        createSeedAppointment(s1, lib, today, 2, AppointmentStatus.WAITING, LocalTime.of(10, 20));

        createSeedAppointment(s4, plc, today, 1, AppointmentStatus.WAITING, LocalTime.of(10, 40));
        createSeedAppointment(s2, admin, today, 1, AppointmentStatus.COMPLETED, LocalTime.of(9, 20));
        createSeedAppointment(s1, lab, today, 1, AppointmentStatus.WAITING, LocalTime.of(11, 5));

        log.info("Initialized sample students and appointments for QueueLess demo.");
    }

    private User createStudentIfMissing(String fullName, String studentId, String email,
                                        String phone, String department, String year,
                                        String rawPassword, Role studentRole) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setFullName(fullName);
            u.setStudentId(studentId);
            u.setEmail(email);
            u.setPhone(phone);
            u.setDepartment(department);
            u.setYearOfStudy(year);
            u.setPassword(passwordEncoder.encode(rawPassword));
            u.setEnabled(true);
            u.setRoles(Set.of(studentRole));
            return userRepository.save(u);
        });
    }

    private void createSeedAppointment(User user, CollegeService service, LocalDate date,
                                       int sequence, AppointmentStatus status, LocalTime time) {
        TokenCounter counter = tokenCounterRepository
                .findByServiceIdAndCounterDateForUpdate(service.getId(), date)
                .orElseGet(() -> new TokenCounter(service, date, 0));
        if (sequence > counter.getLastSequence()) {
            counter.setLastSequence(sequence);
            tokenCounterRepository.save(counter);
        }

        Appointment a = new Appointment();
        a.setUser(user);
        a.setService(service);
        a.setBookingDate(date);
        a.setBookingTime(time);
        a.setTokenSequence(sequence);
        a.setTokenNumber(String.format("%s-%03d", service.getCode(), sequence));
        a.setStatus(status);
        LocalDateTime base = date.atTime(time);
        a.setCreatedAt(base);
        if (status == AppointmentStatus.SERVING) {
            a.setServingAt(base.plusMinutes(5));
        } else if (status == AppointmentStatus.COMPLETED) {
            a.setServingAt(base.plusMinutes(4));
            a.setCompletedAt(base.plusMinutes(4 + service.getAverageProcessingMinutes()));
        } else if (status == AppointmentStatus.CANCELLED) {
            a.setCancelledAt(base.plusMinutes(6));
        }
        appointmentRepository.save(a);
    }
}

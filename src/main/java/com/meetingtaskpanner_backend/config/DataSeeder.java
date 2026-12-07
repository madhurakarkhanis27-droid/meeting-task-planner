package com.meetingtaskpanner_backend.config;

import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Unified Data Seeder for Meeting Task Planner.
 * Consolidates Department, User, Meeting, and Workflow seeding into a single, modular class.
 * Ensures the database has a consistent set of baseline data for development and testing.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEFAULT_PASSWORD = "password";

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;
    private final MeetingNoteRepository meetingNoteRepository;
    private final TaskRepository taskRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final AttendanceRepository attendanceRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    private static final List<String> DEFAULT_DEPARTMENTS = List.of(
            "Engineering", "Finance", "HR", "Legal", "Marketing", "Operations", "Sales", "Strategic Planning"
    );

    private static final Map<String, List<String>> MEETING_SUBJECTS = Map.of(
            "Engineering", List.of("Platform Stability Review", "API Reliability Sprint", "Infrastructure Modernization", "Security Patch Planning"),
            "Marketing", List.of("Campaign Launch Review", "Brand Outreach Sync", "Digital Performance Review", "Quarterly Content Planning"),
            "Finance", List.of("Budget Allocation Review", "Quarterly Cost Analysis", "Revenue Monitoring Session", "Audit Readiness Sync"),
            "Sales", List.of("Pipeline Health Review", "Regional Sales Strategy", "Client Retention Planning", "Forecast Alignment Meeting"),
            "Operations", List.of("Operations Readiness Review", "Service Delivery Sync", "Process Improvement Session", "Vendor Escalation Review"),
            "Legal", List.of("Compliance Advisory Review", "Contract Governance Meeting", "Policy Risk Assessment", "Regulatory Readiness Session"),
            "HR", List.of("Hiring Progress Review", "Attendance Compliance Meeting", "Employee Engagement Planning", "Training Calendar Review"),
            "Strategic Planning", List.of("Strategy Execution Review", "Cross-Unit Alignment Meeting", "OKR Governance Session", "Transformation Steering Meeting")
    );

    private static final List<String> SEEDED_EMPLOYEE_NAMES = List.of(
            "Sakshi Dhope", "Swati Nanavare", "Swati Yallulkar", "Pravin Mahamuni",
            "Amit Deshmukh", "Priyanka Patil", "Rahul Kulkarni", "Snehal Joshi",
            "Vikram More", "Anita Suryawanshi", "Sandeep Gaikwad", "Varsha Mane",
            "Ajay Bhosale", "Sunita Shinde", "Vijay Jadhav", "Manisha Kadam",
            "Rohan Deshpande", "Megha Thorat", "Sachin Pawar", "Seema Kamble"
    );

    public DataSeeder(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            MeetingRepository meetingRepository,
            MeetingParticipantRepository meetingParticipantRepository,
            MeetingNoteRepository meetingNoteRepository,
            TaskRepository taskRepository,
            TaskAssignedUserRepository taskAssignedUserRepository,
            AttendanceRepository attendanceRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.meetingRepository = meetingRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
        this.meetingNoteRepository = meetingNoteRepository;
        this.taskRepository = taskRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.attendanceRepository = attendanceRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        syncSeededEmployeeDirectory();

        if (departmentRepository.count() > 0 || userRepository.count() > 0) {
            logger.info("Database already contains data. Skipping initial seeding.");
            return;
        }

        logger.info("Starting database seeding process...");
        try {
            seedDepartments();
            seedUsers();
            seedMeetings();
            // seedWorkflow();
            logger.info("Database seeding completed successfully.");
        } catch (Exception e) {
            logger.error("An error occurred during database seeding: {}", e.getMessage(), e);
        }
    }

    private void seedDepartments() {
        logger.info("Seeding departments...");
        DEFAULT_DEPARTMENTS.forEach(name -> {
            if (!departmentRepository.existsByName(name)) {
                Department department = new Department();
                department.setName(name);
                departmentRepository.save(department);
            }
        });
        logger.info("Seeded {} departments.", DEFAULT_DEPARTMENTS.size());
    }

    private void seedUsers() {
        logger.info("Seeding core users and employees...");
        
        // Seed Core Users
        Department strategicPlanning = departmentRepository.findByName("Strategic Planning").orElse(null);
        Department engineering = departmentRepository.findByName("Engineering").orElse(null);

        createUser("collector@agency.gov", "Collector User", Role.COLLECTOR, strategicPlanning);
        createUser("organizer@agency.gov", "Organizer User", Role.ORGANIZER, engineering);

        // Seed Generic Employees across all departments
        List<Department> departments = departmentRepository.findAll();
        int employeeCount = SEEDED_EMPLOYEE_NAMES.size();
        for (int i = 0; i < employeeCount; i++) {
            String email = buildSeededEmployeeEmail(SEEDED_EMPLOYEE_NAMES.get(i));
            Department dept = departments.get(i % departments.size());
            createUser(email, SEEDED_EMPLOYEE_NAMES.get(i), Role.EMPLOYEE, dept);
        }
        
        logger.info("Seeded core users and {} employees.", employeeCount);
    }

    private void syncSeededEmployeeDirectory() {
        int updatedCount = 0;

        for (int i = 0; i < SEEDED_EMPLOYEE_NAMES.size(); i++) {
            String legacyEmail = "employee" + (i + 1) + "@agency.gov";
            String expectedName = SEEDED_EMPLOYEE_NAMES.get(i);
            String expectedEmail = buildSeededEmployeeEmail(expectedName);
            String dottedEmail = buildSeededEmployeeEmailWithDots(expectedName);

            Optional<User> existingUser = userRepository.findByEmailIncludingInactive(expectedEmail);
            if (existingUser.isEmpty()) {
                existingUser = userRepository.findByEmailIncludingInactive(legacyEmail);
            }
            if (existingUser.isEmpty()) {
                existingUser = userRepository.findByEmailIncludingInactive(dottedEmail);
            }
            if (existingUser.isEmpty()) {
                continue;
            }

            User user = existingUser.get();
            if (Objects.equals(user.getName(), expectedName) && Objects.equals(user.getEmail(), expectedEmail)) {
                continue;
            }

            user.setName(expectedName);
            user.setEmail(expectedEmail);
            userRepository.save(user);
            updatedCount++;
        }

        if (updatedCount > 0) {
            logger.info("Synchronized {} seeded employee records with the demo directory.", updatedCount);
        }
    }

    private String buildSeededEmployeeEmail(String employeeName) {
        return employeeName.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "") + "@agency.gov";
    }

    private String buildSeededEmployeeEmailWithDots(String employeeName) {
        return employeeName.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", ".") + "@agency.gov";
    }

    private void seedMeetings() {
        // This is handled as part of seedWorkflow to maintain continuity
        logger.info("Basic meeting templates ready (integrated with workflow seeding).");
    }

    private void seedWorkflow() {
        logger.info("Seeding historical workflow data (Meetings, Participants)...");
        
        User organizer = userRepository.findByEmail("organizer@agency.gov")
                .orElseThrow(() -> new IllegalStateException("Default organizer not found during workflow seeding"));

        List<Department> departments = departmentRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
        Map<String, List<User>> employeesByDepartment = loadEmployeesByDepartment(departments);
        
        Random random = new Random(20260407L);
        LocalDate startDate = LocalDate.now().minusDays(120);

        for (int index = 0; index < 50; index++) {
            Department department = departments.get(index % departments.size());
            LocalDate meetingDate = startDate.plusDays(index * 3L);
            String title = buildMeetingTitle(department.getName(), index, random);
            List<User> attendees = buildAttendees(organizer, employeesByDepartment.getOrDefault(department.getName(), List.of()), random);

            createHistoricalMeeting(organizer, department, title, meetingDate, attendees, random);
        }
        logger.info("Seeded 50 historical meetings with participants.");
    }

    private User createUser(String email, String name, Role role, Department department) {
        if (userRepository.existsByEmail(email)) {
            return userRepository.findByEmail(email).orElse(null);
        }

        User user = new User();
        user.setEmail(email);
        user.setName(name);
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setRole(role);
        user.setActive(true);

        User savedUser = userRepository.save(user);

        if (role == Role.EMPLOYEE || role == Role.HOD) {
            Employee employee = new Employee();
            employee.setUserId(savedUser.getId());
            employee.setDepartment(department);
            employeeRepository.save(employee);
        }

        return savedUser;
    }

    private Map<String, List<User>> loadEmployeesByDepartment(List<Department> departments) {
        Map<String, List<User>> employeesByDepartment = new HashMap<>();
        for (Department department : departments) {
            List<Long> userIds = employeeRepository.findByDepartment_NameIgnoreCase(department.getName()).stream()
                    .map(Employee::getUserId)
                    .toList();

            List<User> users = userRepository.findAllById(userIds).stream()
                    .filter(user -> user.getRole() == Role.EMPLOYEE)
                    .toList();

            employeesByDepartment.put(department.getName(), users);
        }
        return employeesByDepartment;
    }

    private List<User> buildAttendees(User organizer, List<User> employees, Random random) {
        List<User> attendees = new ArrayList<>();
        attendees.add(organizer);

        List<User> shuffledEmployees = new ArrayList<>(employees);
        Collections.shuffle(shuffledEmployees, random);
        attendees.addAll(shuffledEmployees.subList(0, Math.min(3, shuffledEmployees.size())));

        return attendees;
    }

    private String buildMeetingTitle(String departmentName, int index, Random random) {
        List<String> subjects = MEETING_SUBJECTS.getOrDefault(departmentName, List.of("Review"));
        return subjects.get(random.nextInt(subjects.size())) + " " + (index + 1);
    }

    private void createHistoricalMeeting(
            User organizer,
            Department department,
            String title,
            LocalDate meetingDate,
            List<User> attendees,
            Random random
    ) {
        Meeting meeting = new Meeting();
        meeting.setTitle(title);
        meeting.setMeetingDate(meetingDate);
        meeting.setDepartment(department);
        meeting.setUserId(organizer.getId());
        meeting.setStartTime(LocalTime.of(10, 0));
        meeting.setEndTime(LocalTime.of(11, 0));
        meeting.setDurationMinutes(60);
        meeting.setMode(MeetingMode.OFFLINE);
        meeting.setVirtual(false);
        meeting.setStatus(MeetingStatus.COMPLETED);
        meeting.setVenue("Conference Room " + (random.nextInt(5) + 1));
        meeting.setActive(true);

        Meeting savedMeeting = meetingRepository.save(meeting);

        if (attendees != null && !attendees.isEmpty()) {
            List<MeetingParticipant> participants = attendees.stream()
                    .map(user -> new MeetingParticipant(savedMeeting.getId(), user.getId()))
                    .collect(Collectors.toList());
            meetingParticipantRepository.saveAll(participants);
        }
    }
}

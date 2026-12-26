package in.eduintern.config;

import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.service.DtoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UniversityRepository universityRepo;
    private final CollegeRepository collegeRepo;
    private final UserRepository userRepo;
    private final CourseRepository courseRepo;
    private final LearningMaterialRepository materialRepo;
    private final InternshipBatchRepository batchRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final PaymentRepository paymentRepo;
    private final AssignmentRepository assignmentRepo;
    private final AssignmentSubmissionRepository assignmentSubRepo;
    private final AttendanceRepository attendanceRepo;
    private final AssessmentRepository assessmentRepo;
    private final AssessmentSubmissionRepository assessmentSubRepo;
    private final CertificateRepository certRepo;
    private final ActivityLogRepository activityRepo;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper mapper;
    private final boolean seedEnabled;
    private final String baseUrl;

    public DataSeeder(
            UniversityRepository universityRepo,
            CollegeRepository collegeRepo,
            UserRepository userRepo,
            CourseRepository courseRepo,
            LearningMaterialRepository materialRepo,
            InternshipBatchRepository batchRepo,
            EnrollmentRepository enrollmentRepo,
            PaymentRepository paymentRepo,
            AssignmentRepository assignmentRepo,
            AssignmentSubmissionRepository assignmentSubRepo,
            AttendanceRepository attendanceRepo,
            AssessmentRepository assessmentRepo,
            AssessmentSubmissionRepository assessmentSubRepo,
            CertificateRepository certRepo,
            ActivityLogRepository activityRepo,
            PasswordEncoder passwordEncoder,
            DtoMapper mapper,
            @Value("${app.seed.enabled:true}") boolean seedEnabled,
            @Value("${app.base-url:http://localhost:4200}") String baseUrl) {
        this.universityRepo = universityRepo;
        this.collegeRepo = collegeRepo;
        this.userRepo = userRepo;
        this.courseRepo = courseRepo;
        this.materialRepo = materialRepo;
        this.batchRepo = batchRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.paymentRepo = paymentRepo;
        this.assignmentRepo = assignmentRepo;
        this.assignmentSubRepo = assignmentSubRepo;
        this.attendanceRepo = attendanceRepo;
        this.assessmentRepo = assessmentRepo;
        this.assessmentSubRepo = assessmentSubRepo;
        this.certRepo = certRepo;
        this.activityRepo = activityRepo;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
        this.seedEnabled = seedEnabled;
        this.baseUrl = baseUrl;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled || universityRepo.count() > 0) {
            return;
        }
        log.info("Seeding EduIntern development database...");

        // 1. Universities
        University u1 = new University();
        u1.setName("Chaudhary Charan Singh University (Sample)");
        u1.setCode("CCSU-DEMO");
        u1.setState("Uttar Pradesh");
        u1.setAddress("University Campus, Meerut, UP");
        u1 = universityRepo.save(u1);

        University u2 = new University();
        u2.setName("Mahatma Jyotiba Phule Rohilkhand University (Sample)");
        u2.setCode("MJPRU-DEMO");
        u2.setState("Uttar Pradesh");
        u2.setAddress("Pilibhit Bypass Road, Bareilly, UP");
        u2 = universityRepo.save(u2);

        // 2. Colleges
        College c1 = new College();
        c1.setName("Vidya Institute of Science & Commerce (Sample)");
        c1.setCollegeCode("VISC-101");
        c1.setUniversity(u1);
        c1.setCity("Meerut");
        c1.setAddress("Baghpat Road, Meerut");
        c1 = collegeRepo.save(c1);

        College c2 = new College();
        c2.setName("Agrasen Degree College (Sample)");
        c2.setCollegeCode("ADC-204");
        c2.setUniversity(u2);
        c2.setCity("Bareilly");
        c2.setAddress("Civil Lines, Bareilly");
        c2 = collegeRepo.save(c2);

        // 3. Courses (6 realistic structured internship programs)
        Course web = createCourse(
                "Full-Stack Web Development with Java & React",
                "जावा और रिएक्ट के साथ फुल-स्टैक वेब डेवलपमेंट",
                "full-stack-java-react",
                "Information Technology",
                "सूचना प्रौद्योगिकी",
                45, 60, new BigDecimal("1499"),
                "BCA, B.Tech, B.Sc (CS/IT), MCA students",
                "बीसीए, बी.टेक, बी.एससी (सीएस/आईटी), एमसीए विद्यार्थी",
                "Hands-on guided internship covering REST API design using Spring Boot, relational database modeling, modern React UI architecture, authentication, and deployment fundamentals.",
                "स्प्रिंग बूट के साथ REST API डिज़ाइन, डेटाबेस मॉडलिंग, आधुनिक रिएक्ट UI, सुरक्षा और डिप्लॉयमेंट पर व्यावहारिक निर्देशित इंटर्नशिप।",
                List.of("Design and build REST APIs with Spring Boot", "Create responsive React + TypeScript interfaces", "Implement JWT authentication and role-based security", "Prepare and submit a complete internship project report"),
                List.of("स्प्रिंग बूट के साथ REST API बनाना", "रिस्पॉन्सिव रिएक्ट और टाइपस्क्रिप्ट इंटरफेस तैयार करना", "JWT प्रमाणीकरण और भूमिका-आधारित सुरक्षा लागू करना", "पूर्ण इंटर्नशिप प्रोजेक्ट रिपोर्ट तैयार करना"),
                List.of(
                        Map.of("week", "Week 1", "topic", "Web Foundations, Git & Java Core Recap"),
                        Map.of("week", "Week 2", "topic", "Spring Boot REST APIs & JPA Database Modeling"),
                        Map.of("week", "Week 3", "topic", "React Components, State, Forms & API Integration"),
                        Map.of("week", "Week 4", "topic", "Security, Validation & File Handling"),
                        Map.of("week", "Week 5-6", "topic", "Capstone Project, Documentation & MCQ Assessment")
                ),
                "Dr. Rajesh Verma", "Principal Technical Mentor", "12+ years in Enterprise Java & Higher Education Training",
                "Mon, Wed, Fri • 6:00 PM – 7:30 PM IST", 75, 60
        );

        Course data = createCourse(
                "Data Analytics & Business Intelligence",
                "डेटा एनालिटिक्स एवं बिज़नेस इंटेलिजेंस",
                "data-analytics-bi",
                "Data & Analytics",
                "डेटा और एनालिटिक्स",
                30, 45, new BigDecimal("1299"),
                "B.Com, BBA, B.Sc, BA (Economics/Maths), MBA students",
                "बी.कॉम, बीबीए, बी.एससी, बीए (अर्थशास्त्र/गणित), एमबीए विद्यार्थी",
                "Learn structured data cleaning, Excel pivot modeling, SQL querying, descriptive statistics, and executive dashboard storytelling using realistic institutional datasets.",
                "व्यावहारिक डेटासेट के माध्यम से डेटा क्लीनिंग, एक्सेल मॉडलिंग, SQL क्वेरी, सांख्यिकी और डैशबोर्ड रिपोर्टिंग सीखें।",
                List.of("Clean and validate tabular datasets in Excel", "Write analytical SQL queries and aggregations", "Build decision-ready KPI dashboards", "Document analytical findings in a formal report"),
                List.of("एक्सेल में डेटा क्लीनिंग और सत्यापन", "विश्लेषणात्मक SQL क्वेरी लिखना", "KPI डैशबोर्ड तैयार करना", "औपचारिक रिपोर्ट में निष्कर्ष प्रस्तुत करना"),
                List.of(
                        Map.of("week", "Week 1", "topic", "Data Literacy, Spreadsheet Hygiene & Formulas"),
                        Map.of("week", "Week 2", "topic", "SQL Fundamentals & Relational Joins"),
                        Map.of("week", "Week 3", "topic", "Visualization Principles & KPI Dashboards"),
                        Map.of("week", "Week 4", "topic", "Case Study Analysis & Final Evaluation")
                ),
                "Prof. Ananya Kulkarni", "Lead Analytics Educator", "10+ years in Applied Statistics & BI",
                "Tue, Thu, Sat • 5:30 PM – 7:00 PM IST", 75, 60
        );

        Course fin = createCourse(
                "Financial Accounting, GST & Tally Fundamentals",
                "वित्तीय लेखांकन, GST और टैली के मूल सिद्धांत",
                "financial-accounting-gst",
                "Commerce & Finance",
                "वाणिज्य एवं वित्त",
                30, 40, new BigDecimal("999"),
                "B.Com, BBA, M.Com, Finance students",
                "बी.कॉम, बीबीए, एम.कॉम एवं वित्त विद्यार्थी",
                "Structured practical exposure to double-entry bookkeeping, GST invoicing, TDS basics, bank reconciliation, and financial statement preparation.",
                "डबल-एंट्री बहीखाता, GST इनवॉइसिंग, TDS के मूल नियम, बैंक समाधान और वित्तीय विवरण तैयार करने का व्यावहारिक प्रशिक्षण।",
                List.of("Maintain accurate ledgers and trial balances", "Prepare GST-compliant tax invoices", "Perform monthly bank reconciliation", "Interpret balance sheets and P&L statements"),
                List.of("सटीक लेज़र और ट्रायल बैलेंस बनाए रखना", "GST-अनुपालक चालान तैयार करना", "बैंक समाधान करना", "बैलेंस शीट और लाभ-हानि विवरण समझना"),
                List.of(
                        Map.of("week", "Week 1", "topic", "Accounting Cycles, Vouchers & Ledgers"),
                        Map.of("week", "Week 2", "topic", "GST Workflow, Returns Overview & Compliance"),
                        Map.of("week", "Week 3", "topic", "Bank Reconciliation & TDS Concepts"),
                        Map.of("week", "Week 4", "topic", "Final Accounts, Audit Readiness & Assessment")
                ),
                "CA Vivek Sharma", "Chartered Accountant & Mentor", "14+ years in Taxation & Corporate Accounting",
                "Mon, Wed, Fri • 4:30 PM – 6:00 PM IST", 75, 60
        );

        Course mkt = createCourse(
                "Digital Marketing & Content Strategy",
                "डिजिटल मार्केटिंग एवं कंटेंट स्ट्रैटेजी",
                "digital-marketing-strategy",
                "Management",
                "प्रबंधन",
                30, 40, new BigDecimal("1199"),
                "BBA, B.Com, BA, MBA, Mass Communication students",
                "बीबीए, बी.कॉम, बीए, एमबीए एवं जनसंचार विद्यार्थी",
                "Practical introduction to SEO fundamentals, audience research, campaign planning, social media governance, and web analytics measurement.",
                "SEO, ऑडियंस रिसर्च, कैंपेन प्लानिंग, सोशल मीडिया संचालन और वेब एनालिटिक्स मापन का व्यावहारिक परिचय।",
                List.of("Conduct structured keyword and audience research", "Design a measurable multi-channel campaign plan", "Analyze website conversion metrics", "Submit a campaign strategy internship report"),
                List.of("कीवर्ड और ऑडियंस रिसर्च करना", "मापने योग्य कैंपेन योजना बनाना", "वेबसाइट कन्वर्ज़न मेट्रिक्स का विश्लेषण", "कैंपेन रणनीति रिपोर्ट प्रस्तुत करना"),
                List.of(
                        Map.of("week", "Week 1", "topic", "Digital Channels, Positioning & Brand Voice"),
                        Map.of("week", "Week 2", "topic", "Search Engine Optimization & Content Calendars"),
                        Map.of("week", "Week 3", "topic", "Campaign Execution & Analytics Fundamentals"),
                        Map.of("week", "Week 4", "topic", "Strategy Presentation & Final MCQ Test")
                ),
                "Neha Tiwari", "Digital Strategy Mentor", "9+ years in Growth & Institutional Branding",
                "Tue, Thu • 6:30 PM – 8:00 PM IST", 75, 60
        );

        Course ai = createCourse(
                "Applied Python & AI Foundations",
                "अप्लाइड पायथन और AI के मूल सिद्धांत",
                "applied-python-ai",
                "Information Technology",
                "सूचना प्रौद्योगिकी",
                45, 55, new BigDecimal("1599"),
                "BCA, B.Tech, B.Sc, MCA students with basic programming interest",
                "बीसीए, बी.टेक, बी.एससी, एमसीए विद्यार्थी",
                "Guided internship introducing Python scripting, data preprocessing with Pandas, core machine learning workflows, and responsible AI practices.",
                "पायथन स्क्रिप्टिंग, डेटा प्रीप्रोसेसिंग, मशीन लर्निंग वर्कफ़्लो और जिम्मेदार AI अभ्यास पर निर्देशित इंटर्नशिप।",
                List.of("Write modular Python scripts for data tasks", "Preprocess and visualize datasets using Pandas", "Train and evaluate baseline ML models", "Recognize data ethics and model bias risks"),
                List.of("मॉड्यूलर पायथन स्क्रिप्ट लिखना", "पांडास के साथ डेटा प्रोसेसिंग", "मशीन लर्निंग मॉडल का मूल्यांकन", "डेटा नैतिकता और पूर्वाग्रह जोखिम समझना"),
                List.of(
                        Map.of("week", "Week 1-2", "topic", "Python Essentials, Data Structures & Automation"),
                        Map.of("week", "Week 3", "topic", "NumPy, Pandas & Exploratory Data Analysis"),
                        Map.of("week", "Week 4-5", "topic", "Supervised Learning & Evaluation Metrics"),
                        Map.of("week", "Week 6", "topic", "Mini Project, Ethics Review & Final Exam")
                ),
                "Dr. Siddharth Nair", "AI Curriculum Advisor", "11+ years in Applied ML & Research",
                "Sat, Sun • 11:00 AM – 1:00 PM IST", 75, 60
        );

        Course comm = createCourse(
                "Academic Research, Report Writing & Communication",
                "शैक्षणिक शोध, रिपोर्ट लेखन और संचार कौशल",
                "academic-research-communication",
                "Skill Development",
                "कौशल विकास",
                21, 30, new BigDecimal("799"),
                "Open to all UG & PG disciplines",
                "सभी स्नातक और स्नातकोत्तर विद्यार्थियों के लिए",
                "Build clarity in academic writing, citation standards, literature review structure, workplace communication, and internship presentation skills.",
                "शैक्षणिक लेखन, उद्धरण मानक, साहित्य समीक्षा संरचना, कार्यस्थल संचार और प्रस्तुति कौशल में दक्षता प्राप्त करें।",
                List.of("Structure literature reviews and references properly", "Draft professional internship reports", "Avoid plagiarism through proper citation", "Deliver concise slide presentations"),
                List.of("साहित्य समीक्षा और संदर्भ व्यवस्थित करना", "पेशेवर इंटर्नशिप रिपोर्ट लिखना", "सही उद्धरण से साहित्यिक चोरी से बचना", "प्रभावी प्रस्तुति देना"),
                List.of(
                        Map.of("week", "Week 1", "topic", "Academic Writing Standards & Citation Ethics"),
                        Map.of("week", "Week 2", "topic", "Structuring Internship Reports & Case Studies"),
                        Map.of("week", "Week 3", "topic", "Workplace Emails, Interviews & Presentations")
                ),
                "Dr. Kavita Joshi", "Communication Faculty", "15+ years in University Academic Writing",
                "Wed, Fri • 5:00 PM – 6:30 PM IST", 75, 60
        );

        // 4. Batches
        createBatch("Winter Cohort 2026-27 (Open)", web, null, LocalDate.now().minusDays(10), LocalDate.now().plusDays(35), "ACTIVE");
        createBatch("VISC Commerce Batch A", fin, c1, LocalDate.now().minusDays(5), LocalDate.now().plusDays(25), "ACTIVE");
        createBatch("Data Analytics January Cohort", data, null, LocalDate.now().plusDays(7), LocalDate.now().plusDays(37), "UPCOMING");

        // 5. Learning Materials (live classes, recordings, PDFs, report templates)
        seedMaterials(web);
        seedMaterials(data);
        seedMaterials(fin);
        seedMaterials(mkt);
        seedMaterials(ai);
        seedMaterials(comm);

        // 6. Assignments & Assessments for all courses
        Assignment webA1 = seedAssignment(web, "REST API Design & ER Diagram", "REST API डिज़ाइन एवं ER आरेख",
                "Submit a 2-page architecture document containing database entities, relationships, and REST endpoint contracts for an internship portal module.");
        seedAssignment(data, "Student Performance Dashboard Summary", "विद्यार्थी प्रदर्शन डैशबोर्ड सारांश",
                "Analyze a sample college dataset and upload a concise PDF summary highlighting attendance, completion rates, and 3 actionable recommendations.");
        seedAssignment(fin, "Sample GST Invoice & Ledger Sheet", "GST चालान और लेज़र अभ्यास",
                "Prepare a sample GST-compliant invoice and corresponding journal entries for five simulated transactions.");
        seedAssignment(mkt, "30-Day Campus Campaign Plan", "30-दिवसीय कैंपस कैंपेन योजना",
                "Draft a structured digital outreach plan identifying audience segments, content calendar, and measurable KPIs.");
        seedAssignment(ai, "Exploratory Data Analysis Notebook Export", "डेटा विश्लेषण नोटबुक रिपोर्ट",
                "Submit a PDF export summarizing missing-value handling, summary statistics, and feature observations on a public dataset.");
        seedAssignment(comm, "Executive Summary & Reference List", "कार्यकारी सारांश एवं संदर्भ सूची",
                "Submit a 400-word executive summary formatted in APA style with at least five properly cited references.");

        Assessment webAss = seedAssessment(web, "Java & React Final MCQ Assessment", "जावा और रिएक्ट अंतिम बहुविकल्पीय परीक्षा", 60, 20, List.of(
                q("Which HTTP method is idempotent and typically used to update an existing resource completely?", "कौन सी HTTP विधि संसाधन को पूरी तरह अपडेट करने के लिए उपयोग होती है?",
                        List.of("POST", "PUT", "CONNECT", "TRACE"), 1, "PUT replaces the target resource and is idempotent."),
                q("What is the primary purpose of BCrypt in user authentication?", "उपयोगकर्ता प्रमाणीकरण में BCrypt का मुख्य उद्देश्य क्या है?",
                        List.of("Encrypting URLs", "Adaptive one-way password hashing", "Compressing JSON responses", "Signing TLS certificates"), 1, "BCrypt hashes passwords with salt and configurable work factor."),
                q("In Spring Boot, which annotation exposes a class as a REST controller?", "स्प्रिंग बूट में REST कंट्रोलर के लिए किस एनोटेशन का उपयोग होता है?",
                        List.of("@Service", "@RestController", "@Entity", "@Repository"), 1, "@RestController combines @Controller and @ResponseBody."),
                q("Which React hook manages side effects such as API fetching?", "API कॉल जैसे साइड इफेक्ट के लिए कौन सा रिएक्ट हुक उपयोग होता है?",
                        List.of("useMemo", "useEffect", "useRef", "useId"), 1, "useEffect synchronizes a component with external systems."),
                q("Why should correct MCQ answers never be sent to the client before submission?", "सबमिशन से पहले सही उत्तर क्लाइंट को क्यों नहीं भेजने चाहिए?",
                        List.of("To save CSS memory", "To prevent cheating and preserve assessment integrity", "Because JSON forbids booleans", "To disable browser cookies"), 1, "Server-side grading protects exam integrity.")
        ));
        seedAssessment(data, "Data Analytics Final MCQ Assessment", "डेटा एनालिटिक्स अंतिम परीक्षा", 60, 15, List.of(
                q("Which SQL clause filters aggregated groups after GROUP BY?", "GROUP BY के बाद समूहित डेटा को फ़िल्टर करने के लिए कौन सा SQL क्लॉज़ है?",
                        List.of("WHERE", "HAVING", "ORDER BY", "DISTINCT"), 1, "HAVING filters grouped results."),
                q("What is the median of [10, 20, 30, 40, 100]?", "[10, 20, 30, 40, 100] की माध्यिका क्या है?",
                        List.of("40", "30", "20", "35"), 1, "The middle sorted value is 30."),
                q("Which chart best compares category totals side-by-side?", "श्रेणियों के योग की तुलना के लिए कौन सा चार्ट सर्वोत्तम है?",
                        List.of("Bar chart", "Scatter plot", "Radar mesh", "Area sparkline"), 0, "Bar charts make categorical comparisons clear."),
                q("Why is data cleaning necessary before KPI reporting?", "KPI रिपोर्टिंग से पहले डेटा क्लीनिंग क्यों आवश्यक है?",
                        List.of("To increase file size", "To remove duplicates, errors, and missing anomalies", "To hide outliers", "To remove headers"), 1, "Accurate insights require clean source data.")
        ));
        seedGenericAssessment(fin, "Accounting & GST Final MCQ Assessment", "लेखांकन और GST अंतिम परीक्षा");
        seedGenericAssessment(mkt, "Digital Marketing Final MCQ Assessment", "डिजिटल मार्केटिंग अंतिम परीक्षा");
        seedGenericAssessment(ai, "Python & AI Final MCQ Assessment", "पायथन और AI अंतिम परीक्षा");
        seedGenericAssessment(comm, "Research & Communication Final MCQ Assessment", "शोध और संचार अंतिम परीक्षा");

        // 7. Users (1 Super Admin, 2 Coordinators, 4 Students)
        User admin = createUser("Dr. Arvind Mehta", "admin@eduintern.in", "9800000001", "Admin@1234",
                Role.SUPER_ADMIN, null, null, null, null, null, null, PaymentStatus.PAID, null);

        User coord1 = createUser("Prof. Sunita Deshmukh", "coordinator@visc.edu.in", "9800000002", "Coord@1234",
                Role.COLLEGE_COORDINATOR, u1, c1, null, null, "Computer Science", null, PaymentStatus.PAID, null);

        createUser("Prof. Ramesh Gupta", "coordinator@adc.edu.in", "9800000003", "Coord@1234",
                Role.COLLEGE_COORDINATOR, u2, c2, null, null, "Commerce", null, PaymentStatus.PAID, null);

        // Student 1: Completed everything with verified issued certificate!
        User s1 = createUser("Aarav Sharma", "aarav.student@visc.edu.in", "9811111111", "Student@1234",
                Role.STUDENT, u1, c1, "230101045", "REG-CCSU-2023-451", "BCA", "5th Semester", PaymentStatus.PAID, "pay_mock_seed001");
        s1.setEnrolledCourse(web);
        s1 = userRepo.save(s1);

        // Student 2: Paid & active, pending assessment (great for testing assessment flow!)
        User s2 = createUser("Priya Verma", "priya.student@visc.edu.in", "9822222222", "Student@1234",
                Role.STUDENT, u1, c1, "230101078", "REG-CCSU-2023-782", "B.Sc (CS)", "5th Semester", PaymentStatus.PAID, "pay_mock_seed002");
        s2.setEnrolledCourse(web);
        s2 = userRepo.save(s2);

        // Student 3: Registered, payment PENDING (great for testing mock checkout!)
        User s3 = createUser("Rohan Patel", "rohan.student@visc.edu.in", "9833333333", "Student@1234",
                Role.STUDENT, u1, c1, "230101092", "REG-CCSU-2023-923", "B.Com", "3rd Semester", PaymentStatus.PENDING, null);
        s3.setEnrolledCourse(fin);
        s3 = userRepo.save(s3);

        // Student 4: Different college, paid in Data Analytics
        User s4 = createUser("Anjali Singh", "anjali.student@adc.edu.in", "9844444444", "Student@1234",
                Role.STUDENT, u2, c2, "240202019", "REG-MJPRU-2024-019", "BBA", "4th Semester", PaymentStatus.PAID, "pay_mock_seed004");
        s4.setEnrolledCourse(data);
        s4 = userRepo.save(s4);

        // Enrollments & Payments
        createEnrollment(s1, web, "COMPLETED");
        createEnrollment(s2, web, "ACTIVE");
        createEnrollment(s3, fin, "PENDING_PAYMENT");
        createEnrollment(s4, data, "ACTIVE");

        createPaidPayment(s1, web, "order_mock_seed001", "pay_mock_seed001", "EDU-RCP-2026-100001");
        createPaidPayment(s2, web, "order_mock_seed002", "pay_mock_seed002", "EDU-RCP-2026-100002");
        createPaidPayment(s4, data, "order_mock_seed004", "pay_mock_seed004", "EDU-RCP-2026-100004");

        // Attendance for s1 (100% of 3 sessions) & s2 (100% so she can take exam & immediately earn certificate!)
        for (int i = 1; i <= 3; i++) {
            createAttendance(s1, web, "session-" + i, "Live Module " + i + " Session", LocalDate.now().minusDays(12 - i * 3L), AttendanceStatus.PRESENT, 85, coord1);
            createAttendance(s2, web, "session-" + i, "Live Module " + i + " Session", LocalDate.now().minusDays(12 - i * 3L), AttendanceStatus.PRESENT, 80, coord1);
        }
        createAttendance(s4, data, "session-1", "Live Module 1 Session", LocalDate.now().minusDays(4), AttendanceStatus.PRESENT, 75, admin);

        // Assignment submission for s1 (graded) & s2 (submitted)
        AssignmentSubmission as1 = new AssignmentSubmission();
        as1.setStudent(s1);
        as1.setAssignment(webA1);
        as1.setSubmissionText("Completed ER diagram with normalized tables (users, courses, payments, assessments, certificates) and REST endpoint OpenAPI summary.");
        as1.setStatus(AssignmentSubmissionStatus.GRADED);
        as1.setMarks(92);
        as1.setFeedback("Clear normalization and well-structured endpoint naming. Well done.");
        as1.setGradedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        assignmentSubRepo.save(as1);

        AssignmentSubmission as2 = new AssignmentSubmission();
        as2.setStudent(s2);
        as2.setAssignment(webA1);
        as2.setSubmissionText("Submitted REST API specification covering authentication, enrollment, and certificate verification endpoints.");
        as2.setStatus(AssignmentSubmissionStatus.SUBMITTED);
        assignmentSubRepo.save(as2);

        // Assessment submission + verifiable certificate for s1
        String certId = "EDU-2026-DEMO0001";
        AssessmentSubmission sub1 = new AssessmentSubmission();
        sub1.setStudent(s1);
        sub1.setCourse(web);
        sub1.setAssessment(webAss);
        sub1.setAnswersJson("{\"seed\":true}");
        sub1.setObtainedMarks(5);
        sub1.setTotalMarks(5);
        sub1.setScorePercent(100.0);
        sub1.setPassed(true);
        sub1.setCertificateId(certId);
        assessmentSubRepo.save(sub1);

        Certificate cert1 = new Certificate();
        cert1.setStudent(s1);
        cert1.setCourse(web);
        cert1.setCertificateId(certId);
        cert1.setIssueDate(LocalDate.now().minusDays(1));
        cert1.setCompletionDate(LocalDate.now().minusDays(1));
        cert1.setScorePercent(100.0);
        cert1.setAttendancePercent(100.0);
        cert1.setVerificationUrl((baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl) + "/verify/" + certId);
        cert1.setStatus(CertificateStatus.ISSUED);
        certRepo.save(cert1);

        ActivityLog logEntry = new ActivityLog();
        logEntry.setActorId(admin.getId());
        logEntry.setActorName("SYSTEM");
        logEntry.setActorRole("SYSTEM");
        logEntry.setAction("DATABASE_SEEDED");
        logEntry.setEntityType("System");
        logEntry.setEntityId("init");
        logEntry.setDetails("Seeded sample universities, colleges, 6 courses, assessments, users, and verifiable certificate " + certId);
        activityRepo.save(logEntry);

        log.info("EduIntern seed complete. Demo cert ID: {}", certId);
    }

    private Course createCourse(String title, String titleHi, String slug, String cat, String catHi,
                                int days, int hours, BigDecimal fee, String elig, String eligHi,
                                String desc, String descHi, List<String> outcomes, List<String> outcomesHi,
                                List<Map<String, String>> syllabus, String mentor, String mentorRole,
                                String mentorExp, String schedule, int minAtt, int passPct) {
        Course c = new Course();
        c.setTitle(title);
        c.setTitleHi(titleHi);
        c.setSlug(slug);
        c.setCategory(cat);
        c.setCategoryHi(catHi);
        c.setDurationDays(days);
        c.setDurationHours(hours);
        c.setFeeInr(fee);
        c.setEligibility(elig);
        c.setEligibilityHi(eligHi);
        c.setDescription(desc);
        c.setDescriptionHi(descHi);
        c.setLearningOutcomesJson(mapper.toJson(outcomes));
        c.setLearningOutcomesHiJson(mapper.toJson(outcomesHi));
        c.setSyllabusJson(mapper.toJson(syllabus));
        c.setMentorName(mentor);
        c.setMentorRole(mentorRole);
        c.setMentorExperience(mentorExp);
        c.setScheduleText(schedule);
        c.setMinAttendancePercent(minAtt);
        c.setPassingPercentage(passPct);
        c.setActive(true);
        return courseRepo.save(c);
    }

    private void createBatch(String name, Course course, College college, LocalDate start, LocalDate end, String status) {
        InternshipBatch b = new InternshipBatch();
        b.setName(name);
        b.setCourse(course);
        b.setCollege(college);
        b.setStartDate(start);
        b.setEndDate(end);
        b.setCapacity(120);
        b.setScheduleText(course.getScheduleText());
        b.setLiveMeetingUrl("https://meet.eduintern.example/room/" + course.getSlug());
        b.setStatus(status);
        batchRepo.save(b);
    }

    private void seedMaterials(Course c) {
        LearningMaterial m1 = new LearningMaterial();
        m1.setCourse(c);
        m1.setTitle("Module 1: Orientation & Program Roadmap");
        m1.setTitleHi("मॉड्यूल 1: परिचय और कार्यक्रम रूपरेखा");
        m1.setType(MaterialType.LIVE_CLASS);
        m1.setDescription("Live kickoff session explaining expectations, tools, attendance rules, and report format.");
        m1.setResourceUrl("https://meet.eduintern.example/room/" + c.getSlug() + "-m1");
        m1.setScheduledAt(Instant.now().plus(2, ChronoUnit.DAYS));
        m1.setDurationMinutes(90);
        m1.setModuleOrder(1);
        materialRepo.save(m1);

        LearningMaterial m2 = new LearningMaterial();
        m2.setCourse(c);
        m2.setTitle("Recorded Session: Core Concepts Walkthrough");
        m2.setTitleHi("रिकॉर्डेड सत्र: मुख्य अवधारणाओं की व्याख्या");
        m2.setType(MaterialType.RECORDING);
        m2.setDescription("Reviewable recording covering core concepts and guided lab demonstrations.");
        m2.setResourceUrl("https://media.eduintern.example/recordings/" + c.getSlug() + "-m2");
        m2.setDurationMinutes(75);
        m2.setModuleOrder(2);
        materialRepo.save(m2);

        LearningMaterial m3 = new LearningMaterial();
        m3.setCourse(c);
        m3.setTitle("Live Doubt-Solving & Capstone Review");
        m3.setTitleHi("लाइव शंका समाधान एवं प्रोजेक्ट समीक्षा");
        m3.setType(MaterialType.LIVE_CLASS);
        m3.setDescription("Interactive mentor Q&A before assignment and MCQ submission.");
        m3.setResourceUrl("https://meet.eduintern.example/room/" + c.getSlug() + "-m3");
        m3.setScheduledAt(Instant.now().plus(5, ChronoUnit.DAYS));
        m3.setDurationMinutes(60);
        m3.setModuleOrder(3);
        materialRepo.save(m3);

        LearningMaterial m4 = new LearningMaterial();
        m4.setCourse(c);
        m4.setTitle("Structured Study Guide & Handbook");
        m4.setTitleHi("संरचित अध्ययन मार्गदर्शिका और पुस्तिका");
        m4.setType(MaterialType.PDF);
        m4.setDescription("Reference notes, glossary, and practice exercises aligned with the syllabus.");
        m4.setResourceUrl("/api/documents/" + c.getId() + "/report-guide");
        m4.setModuleOrder(4);
        materialRepo.save(m4);
    }

    private Assignment seedAssignment(Course c, String title, String titleHi, String desc) {
        Assignment a = new Assignment();
        a.setCourse(c);
        a.setTitle(title);
        a.setTitleHi(titleHi);
        a.setDescription(desc);
        a.setDueDate(LocalDate.now().plusDays(14));
        a.setMaxMarks(100);
        return assignmentRepo.save(a);
    }

    private record QData(String text, String textHi, List<String> opts, int correct, String exp) {}
    private QData q(String t, String tHi, List<String> opts, int correct, String exp) {
        return new QData(t, tHi, opts, correct, exp);
    }

    private Assessment seedAssessment(Course c, String title, String titleHi, int passPct, int mins, List<QData> qs) {
        Assessment a = new Assessment();
        a.setCourse(c);
        a.setTitle(title);
        a.setTitleHi(titleHi);
        a.setDescription("Complete this server-graded MCQ assessment to fulfill your final internship evaluation requirement.");
        a.setPassingPercentage(passPct);
        a.setDurationMinutes(mins);
        a.setRandomizeQuestions(true);
        a.setActive(true);
        int order = 1;
        for (QData qd : qs) {
            AssessmentQuestion aq = new AssessmentQuestion();
            aq.setAssessment(a);
            aq.setQuestionText(qd.text());
            aq.setQuestionTextHi(qd.textHi());
            aq.setOptionsJson(mapper.toJson(qd.opts()));
            aq.setCorrectOptionIndex(qd.correct());
            aq.setExplanation(qd.exp());
            aq.setMarks(1);
            aq.setQuestionOrder(order++);
            a.getQuestions().add(aq);
        }
        return assessmentRepo.save(a);
    }

    private void seedGenericAssessment(Course c, String title, String titleHi) {
        seedAssessment(c, title, titleHi, 60, 15, List.of(
                q("What is the recommended practice for documenting internship learnings?", "इंटर्नशिप सीखने का दस्तावेज़ीकरण करने का सही तरीका क्या है?",
                        List.of("Skip weekly notes", "Maintain a structured weekly log and executive summary", "Copy from unrelated reports", "Ignore references"), 1, "Weekly logs ensure verifiable learning outcomes."),
                q("Formal academic credit for platform-based training depends on:", "प्लेटफ़ॉर्म-आधारित प्रशिक्षण के लिए औपचारिक शैक्षणिक क्रेडिट किस पर निर्भर करता है?",
                        List.of("Automatic platform claims", "The respective university's ordinances and approval", "Social media likes", "Payment method used"), 1, "Academic credit is governed by university policy."),
                q("Which document summarizes attendance, assignment status, and assessment score?", "कौन सा दस्तावेज़ उपस्थिति, असाइनमेंट और परीक्षा स्कोर का सारांश देता है?",
                        List.of("Performance Marksheet", "Unverified Flyer", "Temporary Draft", "Password Reset Email"), 0, "The marksheet summarizes evaluation components.")
        ));
    }

    private User createUser(String name, String email, String mobile, String rawPwd, Role role,
                            University uni, College col, String roll, String regNo, String dept,
                            String sem, PaymentStatus ps, String ref) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setMobile(mobile);
        u.setPasswordHash(passwordEncoder.encode(rawPwd));
        u.setRole(role);
        u.setUniversity(uni);
        u.setCollege(col);
        u.setUniversityName(uni != null ? uni.getName() : null);
        u.setCollegeName(col != null ? col.getName() : null);
        u.setUniversityRollNumber(roll);
        u.setUniversityRegistrationNumber(regNo);
        u.setDepartment(dept);
        u.setSemester(sem);
        u.setAcademicSession("2026-27");
        u.setPaymentStatus(ps);
        u.setPaymentRef(ref);
        u.setActive(true);
        return userRepo.save(u);
    }

    private void createEnrollment(User s, Course c, String status) {
        Enrollment e = new Enrollment();
        e.setStudent(s);
        e.setCourse(c);
        e.setStatus(status);
        e.setConsentAccepted(true);
        if ("COMPLETED".equals(status)) e.setCompletedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        enrollmentRepo.save(e);
    }

    private void createPaidPayment(User s, Course c, String orderId, String payId, String receiptNo) {
        Payment p = new Payment();
        p.setStudent(s);
        p.setCourse(c);
        p.setOrderId(orderId);
        p.setPaymentId(payId);
        p.setReceiptNumber(receiptNo);
        p.setAmount(c.getFeeInr());
        p.setCurrency("INR");
        p.setStatus(PaymentStatus.PAID);
        p.setProvider("MOCK");
        p.setGatewayResponse("{\"verified\":true,\"seed\":true}");
        p.setPaidAt(Instant.now().minus(10, ChronoUnit.DAYS));
        paymentRepo.save(p);
    }

    private void createAttendance(User s, Course c, String classId, String title, LocalDate date,
                                  AttendanceStatus status, int mins, User marker) {
        Attendance a = new Attendance();
        a.setStudent(s);
        a.setCourse(c);
        a.setClassId(classId);
        a.setSessionTitle(title);
        a.setSessionDate(date);
        a.setAttendanceStatus(status);
        a.setAttendedMinutes(mins);
        a.setMarkedBy(marker);
        attendanceRepo.save(a);
    }
}

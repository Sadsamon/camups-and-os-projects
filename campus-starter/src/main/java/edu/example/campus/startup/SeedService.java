package edu.example.campus.startup;

import edu.example.campus.model.*;
import edu.example.campus.rules.InputRules;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.security.PasswordHasher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.util.logging.Logger;

/**
 * Start-up data, called once by {@link Bootstrap}.
 *  1. Makes sure one headmaster account exists. Its password comes from the environment
 *     variable CAMPUS_ADMIN_PASSWORD; if that is missing or too weak, a random password is
 *     generated and written to the server log (once).
 *  2. On an empty database, adds demo teachers, students and classes, unless
 *     CAMPUS_SEED_DEMO=false. Demo accounts use CAMPUS_DEMO_PASSWORD (or a random one).
 * No password is stored in the source code.
 */
@ApplicationScoped
public class SeedService {
    private static final Logger LOG = Logger.getLogger(SeedService.class.getName());
    public static final String HEADMASTER_USERNAME = "headmaster";

    @PersistenceContext(unitName = "campusPU")
    private EntityManager em;

    @Transactional
    public void seed() {
        long headmasters = em.createQuery("SELECT COUNT(u) FROM AppUser u WHERE u.role = :r", Long.class)
            .setParameter("r", Role.HEADMASTER).getSingleResult();
        if (headmasters == 0) {
            String password = chooseSecret("CAMPUS_ADMIN_PASSWORD", "headmaster");
            em.persist(new AppUser(HEADMASTER_USERNAME, PasswordHasher.hash(password),
                Role.HEADMASTER, AccountStatus.ACTIVE, "Headmaster"));
        }
        boolean demo = !"false".equalsIgnoreCase(System.getenv("CAMPUS_SEED_DEMO"));
        long people = em.createQuery("SELECT COUNT(s) FROM Student s", Long.class).getSingleResult()
            + em.createQuery("SELECT COUNT(t) FROM Teacher t", Long.class).getSingleResult();
        if (demo && people == 0) seedDemo();
    }

    private void seedDemo() {
        String hash = PasswordHasher.hash(chooseSecret("CAMPUS_DEMO_PASSWORD", "demo accounts (teachers and students)"));

        AppUser leeUser = new AppUser("lee", hash, Role.TEACHER, AccountStatus.ACTIVE, "Dr. Lee Wen");
        Teacher lee = new Teacher("Dr. Lee Wen", "lee@demo.invalid", "Computer Science", leeUser);
        AppUser patUser = new AppUser("pat", hash, Role.TEACHER, AccountStatus.PENDING, "Pat Morgan");
        Teacher pat = new Teacher("Pat Morgan", "pat@demo.invalid", "Electrical Engineering", patUser);
        em.persist(leeUser); em.persist(lee);
        em.persist(patUser); em.persist(pat);

        String[][] people = {
            {"Ana", "ana@demo.invalid", "CS"}, {"Ben", "ben@demo.invalid", "CS"},
            {"Mei", "mei@demo.invalid", "CS"}, {"Zoe", "zoe@demo.invalid", "CS"},
            {"Lan", "lan@demo.invalid", "EE"}, {"Omar", "omar@demo.invalid", "EE"}};
        Student[] students = new Student[people.length];
        for (int i = 0; i < people.length; i++) {
            AppUser u = new AppUser(people[i][0].toLowerCase(), hash, Role.STUDENT, AccountStatus.ACTIVE, people[i][0]);
            em.persist(u);
            students[i] = new Student(people[i][0], people[i][1], people[i][2]);
            students[i].attachUser(u);
            em.persist(students[i]);
        }

        Course java = new Course("CS101", "Java Basics");
        Course web = new Course("CS205", "Web Applications");
        Course circuits = new Course("EE110", "Digital Circuits");
        java.assignTeacher(lee);
        web.assignTeacher(lee);
        em.persist(java); em.persist(web); em.persist(circuits);

        String semester = "2026-FALL";
        Registration first = new Registration(students[0], java, semester);
        first.setGrade(92);
        em.persist(first);
        em.persist(new Registration(students[1], java, semester));
        em.persist(new Registration(students[2], java, semester));
        em.persist(new Registration(students[0], web, semester));
        em.persist(new Registration(students[4], circuits, semester));

        em.persist(new Announcement("Welcome", "This is a fictional classroom database."));
        em.persist(new Announcement("Quiz on Friday", "Bring a pen. Chapters 1 to 3.", java, "lee"));
    }

    /** Password from the environment when it is strong enough, otherwise a random one that is logged. */
    private String chooseSecret(String variable, String purpose) {
        String fromEnv = System.getenv(variable);
        if (fromEnv != null && !fromEnv.isEmpty()) {
            try {
                return InputRules.password(fromEnv);
            } catch (InputProblem weak) {
                LOG.warning(variable + " is not usable (" + weak.getMessage() + "); a random password is used instead.");
            }
        }
        String generated = PasswordHasher.randomPassword(14);
        LOG.warning("=====================================================================");
        LOG.warning(" " + variable + " is not set. Generated password for " + purpose + ":");
        LOG.warning("   " + generated);
        LOG.warning(" This is shown only once. Sign in and change it, or set " + variable + ".");
        LOG.warning("=====================================================================");
        return generated;
    }
}

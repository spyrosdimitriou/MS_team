package mockdb.impl;

import mockdb.IDataStore;
import model.Admin;
import model.Announcement;
import model.Assignment;
import model.Course;
import model.Note;
import model.Student;
import model.Submission;
import model.Teacher;
import model.User;
import model.enums.Role;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The central data repository. All data lives in memory (maps) and is written to one file
 * after every change, so nothing is lost when the program is closed. The first time the
 * program runs (no file yet) it is filled with demo data.
 */
public class DataStoreImpl implements IDataStore {

    /** Everything that is saved to the file. */
    private static class Database implements Serializable {
        private static final long serialVersionUID = 1L;
        final Map<String, User> users = new LinkedHashMap<>();
        final Map<String, Course> courses = new LinkedHashMap<>();
        final Map<String, Announcement> announcements = new LinkedHashMap<>();
        final Map<String, Assignment> assignments = new LinkedHashMap<>();
        final Map<String, Submission> submissions = new LinkedHashMap<>();
        // Not final: a data file saved before notes existed has no "notes", so it is null after loading
        // (loading does not run "= new ..."). notes() below creates the map in that case.
        Map<String, Note> notes = new LinkedHashMap<>();
        int counter = 0;
    }

    /** The notes map; also works with data files saved before notes existed. */
    private Map<String, Note> notes() {
        if (db.notes == null) {
            db.notes = new LinkedHashMap<>();
        }
        return db.notes;
    }

    /**
     * What a brand new (empty) system contains the very first time the program runs.
     * false = only the administrator account (the admin then creates everything in the app).
     * true  = also a few sample teachers, students, courses and one assignment, handy for testing.
     * It only matters when there is no data file yet: delete ms-classroom-data.ser to start over.
     */
    public static final boolean LOAD_SAMPLE_DATA = true;

    private final Path file;       // null = memory only (used by the tests)
    private Database db;

    public DataStoreImpl(Path file) {
        this(file, LOAD_SAMPLE_DATA);
    }

    public DataStoreImpl(Path file, boolean sampleData) {
        this.file = file;
        this.db = load();
        if (db == null) {
            db = new Database();
            seedData(sampleData);
            persist();
        }
    }

    // ================= persistence =================

    private Database load() {
        if (file == null || !Files.exists(file)) {
            return null;
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (Database) in.readObject();
        } catch (Exception e) {
            System.err.println("Could not read " + file + " - starting with fresh data (" + e + ")");
            return null;
        }
    }

    private void persist() {
        if (file == null) {
            return;
        }
        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))) {
                out.writeObject(db);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Could not save data: " + e);
        }
    }

    @Override
    public String nextId(String prefix) {
        db.counter++;
        persist();
        return prefix + db.counter;
    }

    // ================= users =================

    @Override
    public void addUser(User user) {
        db.users.put(user.getId(), user);
        persist();
    }

    @Override
    public User findUserById(String id) {
        return db.users.get(id);
    }

    @Override
    public User findUserByUsername(String username) {
        for (User u : db.users.values()) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return u;
            }
        }
        return null;
    }

    @Override
    public User authenticate(String username, String password) {
        User u = findUserByUsername(username == null ? "" : username.trim());
        return (u != null && u.checkPassword(password)) ? u : null;
    }

    @Override
    public List<User> getAllUsers() {
        return new ArrayList<>(db.users.values());
    }

    @Override
    public List<Teacher> getTeachers() {
        return db.users.values().stream().filter(u -> u instanceof Teacher)
                .map(u -> (Teacher) u).collect(Collectors.toList());
    }

    @Override
    public List<Student> getStudents() {
        return db.users.values().stream().filter(u -> u instanceof Student)
                .map(u -> (Student) u).collect(Collectors.toList());
    }

    @Override
    public void removeUser(String id) {
        User user = db.users.remove(id);
        if (user == null) {
            return;
        }
        for (Course c : db.courses.values()) {
            if (id.equals(c.getTeacherId())) {
                c.setTeacherId(null);
            }
            c.removeStudent(id);
        }
        db.submissions.values().removeIf(s -> s.getStudentId().equals(id));
        notes().values().removeIf(n -> n.getUserId().equals(id));
        persist();
    }

    @Override
    public void changePassword(String userId, String newPassword) {
        User u = db.users.get(userId);
        if (u != null) {
            u.setPassword(newPassword);
            persist();
        }
    }

    @Override
    public void updateUser(String userId, String fullName, String username) {
        User u = db.users.get(userId);
        if (u != null) {
            u.setFullName(fullName);
            u.setUsername(username);
            persist();
        }
    }

    @Override
    public void changeRole(String userId, Role role) {
        User old = db.users.get(userId);
        if (old == null || old.getRole() == role) {
            return;
        }
        for (Course c : db.courses.values()) {
            if (old.getRole() == Role.TEACHER && userId.equals(c.getTeacherId())) {
                c.setTeacherId(null);                    // a former teacher no longer teaches
            }
            if (old.getRole() == Role.STUDENT) {
                c.removeStudent(userId);                 // a former student leaves the courses
            }
        }
        if (old.getRole() == Role.STUDENT) {
            db.submissions.values().removeIf(s -> s.getStudentId().equals(userId));
        }
        db.users.put(userId, User.copyWithRole(old, role));   // same id, so the place in the list stays
        persist();
    }

    @Override
    public void requestPasswordReset(String username) {
        User u = findUserByUsername(username == null ? "" : username.trim());
        if (u != null) {
            u.requestPasswordReset();
            persist();
        }
    }

    @Override
    public List<User> getPasswordResetRequests() {
        return db.users.values().stream().filter(User::isPasswordResetRequested).collect(Collectors.toList());
    }

    // ================= courses =================

    @Override
    public void addCourse(Course course) {
        db.courses.put(course.getId(), course);
        persist();
    }

    @Override
    public Course findCourseById(String id) {
        return db.courses.get(id);
    }

    @Override
    public List<Course> getAllCourses() {
        return db.courses.values().stream()
                .sorted(Comparator.comparing(Course::getName, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    @Override
    public List<Course> getCoursesByTeacher(String teacherId) {
        return getAllCourses().stream().filter(c -> teacherId.equals(c.getTeacherId()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Course> getCoursesByStudent(String studentId) {
        return getAllCourses().stream().filter(c -> c.isEnrolled(studentId))
                .collect(Collectors.toList());
    }

    @Override
    public void removeCourse(String courseId) {
        db.courses.remove(courseId);
        db.announcements.values().removeIf(a -> a.getCourseId().equals(courseId));
        List<String> assignmentIds = db.assignments.values().stream()
                .filter(a -> a.getCourseId().equals(courseId))
                .map(Assignment::getId).collect(Collectors.toList());
        db.assignments.keySet().removeAll(assignmentIds);
        db.submissions.values().removeIf(s -> assignmentIds.contains(s.getAssignmentId()));
        persist();
    }

    @Override
    public void assignTeacher(String courseId, String teacherId) {
        Course c = db.courses.get(courseId);
        if (c != null) {
            c.setTeacherId(teacherId);
            persist();
        }
    }

    @Override
    public void renameCourse(String courseId, String name) {
        Course c = db.courses.get(courseId);
        if (c != null) {
            c.setName(name);
            persist();
        }
    }

    @Override
    public void updateCourseInfo(String courseId, String description) {
        Course c = db.courses.get(courseId);
        if (c != null) {
            c.setDescription(description);
            persist();
        }
    }

    @Override
    public void setEnrollments(String courseId, Collection<String> studentIds) {
        Course c = db.courses.get(courseId);
        if (c != null) {
            c.setStudentIds(studentIds);
            persist();
        }
    }

    // ================= announcements =================

    @Override
    public void addAnnouncement(Announcement a) {
        db.announcements.put(a.getId(), a);
        persist();
    }

    @Override
    public List<Announcement> getAnnouncementsByCourse(String courseId) {
        return db.announcements.values().stream()
                .filter(a -> a.getCourseId().equals(courseId))
                .sorted(Comparator.comparing(Announcement::getPostedAt).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public void updateAnnouncement(String announcementId, String title, String message) {
        Announcement a = db.announcements.get(announcementId);
        if (a != null) {
            a.edit(title, message);
            persist();
        }
    }

    @Override
    public void removeAnnouncement(String announcementId) {
        db.announcements.remove(announcementId);
        persist();
    }

    // ================= assignments =================

    @Override
    public void addAssignment(Assignment a) {
        db.assignments.put(a.getId(), a);
        persist();
    }

    @Override
    public Assignment findAssignmentById(String id) {
        return db.assignments.get(id);
    }

    @Override
    public List<Assignment> getAssignmentsByCourse(String courseId) {
        return db.assignments.values().stream()
                .filter(a -> a.getCourseId().equals(courseId))
                .sorted(Comparator.comparing(Assignment::getDueDate))
                .collect(Collectors.toList());
    }

    @Override
    public void updateAssignment(String assignmentId, String title, String description, LocalDate dueDate,
                                 int maxGrade) {
        Assignment a = db.assignments.get(assignmentId);
        if (a != null) {
            a.edit(title, description, dueDate, maxGrade);
            persist();
        }
    }

    @Override
    public void removeAssignment(String assignmentId) {
        db.assignments.remove(assignmentId);
        db.submissions.values().removeIf(s -> s.getAssignmentId().equals(assignmentId));
        persist();
    }

    @Override
    public List<Assignment> getAssignmentsDueBetween(Collection<String> courseIds, LocalDate from, LocalDate to) {
        return db.assignments.values().stream()
                .filter(a -> courseIds.contains(a.getCourseId()))
                .filter(a -> !a.getDueDate().isBefore(from) && !a.getDueDate().isAfter(to))
                .sorted(Comparator.comparing(Assignment::getDueDate))
                .collect(Collectors.toList());
    }

    // ================= personal calendar notes =================

    @Override
    public void addNote(Note note) {
        notes().put(note.getId(), note);
        persist();
    }

    @Override
    public void updateNote(String noteId, String text, LocalDate date) {
        Note n = notes().get(noteId);
        if (n != null) {
            n.edit(text, date);
            persist();
        }
    }

    @Override
    public void removeNote(String noteId) {
        notes().remove(noteId);
        persist();
    }

    @Override
    public List<Note> getNotesBetween(String userId, LocalDate from, LocalDate to) {
        return notes().values().stream()
                .filter(n -> n.getUserId().equals(userId))
                .filter(n -> !n.getDate().isBefore(from) && !n.getDate().isAfter(to))
                .sorted(Comparator.comparing(Note::getDate))
                .collect(Collectors.toList());
    }

    // ================= submissions =================

    @Override
    public void saveSubmission(Submission s) {
        db.submissions.put(s.getId(), s);
        persist();
    }

    @Override
    public Submission findSubmission(String assignmentId, String studentId) {
        for (Submission s : db.submissions.values()) {
            if (s.getAssignmentId().equals(assignmentId) && s.getStudentId().equals(studentId)) {
                return s;
            }
        }
        return null;
    }

    @Override
    public List<Submission> getSubmissionsByAssignment(String assignmentId) {
        return db.submissions.values().stream()
                .filter(s -> s.getAssignmentId().equals(assignmentId))
                .collect(Collectors.toList());
    }

    @Override
    public List<Submission> getSubmissionsByStudent(String studentId) {
        return db.submissions.values().stream()
                .filter(s -> s.getStudentId().equals(studentId))
                .collect(Collectors.toList());
    }

    // ================= first start data =================

    private void seedData(boolean sampleData) {
        // The administrator always exists, otherwise nobody could log in and create anything.
        // Change the name, username and password here if you want different ones.
        addUserSilently(new Admin(nextIdSilently("u"), "Admin", "admin", "admin123"));
        if (!sampleData) {
            return;
        }
        Teacher t1 = new Teacher(nextIdSilently("u"), "Evgenia Vagianou", "Evgenia", "evgenia123");
        addUserSilently(t1);

        // Each student is {full name, username}. All of them get the password on the "new Student" line below.
        String[][] students = {{"Spyridon Dimitriou", "spyridon"}, {"Melina Rosca", "melina"}};
        List<String> studentIds = new ArrayList<>();
        for (String[] s : students) {
            Student st = new Student(nextIdSilently("u"), s[0], s[1], "student123");
            addUserSilently(st);
            studentIds.add(st.getId());
        }

        Course c1 = new Course(nextIdSilently("c"), "Software Engineering Practices");
        Course c2 = new Course(nextIdSilently("c"), "fundamentals of RDBMS");
        Course c3 = new Course(nextIdSilently("c"), "UX & interaction design");
        c1.setTeacherId(t1.getId());
        c2.setTeacherId(t1.getId());
        c1.setStudentIds(studentIds);
        c2.setStudentIds(studentIds);
        db.courses.put(c1.getId(), c1);
        db.courses.put(c2.getId(), c2);
        db.courses.put(c3.getId(), c3);

        Announcement a = new Announcement(nextIdSilently("n"), c1.getId(), "Welcome to the course",
                "Welcome everybody! The team project description is available in the first assignment.");
        db.announcements.put(a.getId(), a);

        Assignment as = new Assignment(nextIdSilently("a"), c1.getId(), "Project proposal",
                "Write one page describing the system your team will build and who the users are.",
                LocalDate.now().plusDays(14), 10);
        db.assignments.put(as.getId(), as);
    }

    private void addUserSilently(User u) {
        db.users.put(u.getId(), u);
    }

    private String nextIdSilently(String prefix) {
        db.counter++;
        return prefix + db.counter;
    }
}
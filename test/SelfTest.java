import mockdb.IDataStore;
import mockdb.impl.DataStoreImpl;
import model.Announcement;
import model.Assignment;
import model.Course;
import model.Note;
import model.Student;
import model.Attachment;
import model.Submission;
import model.Teacher;
import model.User;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Testing proof without any library: run main() and read the PASS / FAIL lines.
 * It walks through the whole story of the app: admin -> teacher -> student -> grade.
 */
public class SelfTest {
    private static int failures = 0;

    private static void check(String name, boolean condition) {
        System.out.println((condition ? "PASS  " : "FAIL  ") + name);
        if (!condition) {
            failures++;
        }
    }

    public static void main(String[] args) throws Exception {
        Path file = Files.createTempFile("ms-classroom-test", ".ser");
        Files.delete(file);                       // start without a data file
        IDataStore store = new DataStoreImpl(file);

        // ---- login ----
        check("admin can log in", store.authenticate("admin", "admin123") != null);
        check("wrong password is refused", store.authenticate("admin", "nope") == null);
        check("unknown user is refused", store.authenticate("ghost", "x") == null);
        check("username is not case sensitive", store.authenticate("ADMIN", "admin123") != null);

        // ---- admin: users, course, teacher assignment, enrollment ----
        Teacher teacher = new Teacher(store.nextId("u"), "Test Teacher", "tt", "pass1234");
        Student student = new Student(store.nextId("u"), "Test Student", "ts", "pass1234");
        store.addUser(teacher);
        store.addUser(student);
        check("new teacher can log in", store.authenticate("tt", "pass1234") == teacher);
        check("teacher list contains the teacher", store.getTeachers().contains(teacher));
        check("student list contains the student", store.getStudents().contains(student));

        // ---- forgot password: request, seen by the admin, answered by a new password ----
        check("no password requests at first", store.getPasswordResetRequests().isEmpty());
        store.requestPasswordReset("TS");                       // not case sensitive, like the login
        check("password request is listed for the admin", store.getPasswordResetRequests().contains(student));
        store.requestPasswordReset("nobody");
        check("request for an unknown username is ignored", store.getPasswordResetRequests().size() == 1);
        store.changePassword(student.getId(), "pass1234");
        check("new password closes the request", store.getPasswordResetRequests().isEmpty());

        Course course = new Course(store.nextId("c"), "Test Course");
        store.addCourse(course);
        check("course without teacher is not listed for the teacher", store.getCoursesByTeacher(teacher.getId()).isEmpty());
        store.assignTeacher(course.getId(), teacher.getId());
        check("assigned teacher sees the course", store.getCoursesByTeacher(teacher.getId()).contains(course));
        store.setEnrollments(course.getId(), java.util.List.of(student.getId()));
        check("enrolled student sees the course", store.getCoursesByStudent(student.getId()).contains(course));

        // ---- teacher: announcement and assignment ----
        store.addAnnouncement(new Announcement(store.nextId("n"), course.getId(), "Hello", "First message"));
        check("student side sees the announcement", store.getAnnouncementsByCourse(course.getId()).size() == 1);

        Assignment assignment = new Assignment(store.nextId("a"), course.getId(), "HW1", "Do it",
                LocalDate.now().plusDays(3), 10);
        store.addAssignment(assignment);
        check("assignment is listed for the course", store.getAssignmentsByCourse(course.getId()).contains(assignment));
        check("assignment in the future is not overdue", !assignment.isOverdue());

        // ---- calendar: deadlines in a date range ----
        java.util.List<String> courseIds = java.util.List.of(course.getId());
        LocalDate today = LocalDate.now();
        check("calendar shows a deadline inside the range",
                store.getAssignmentsDueBetween(courseIds, today, today.plusDays(7)).contains(assignment));
        check("calendar includes a deadline on the last day of the range",
                store.getAssignmentsDueBetween(courseIds, today, today.plusDays(3)).contains(assignment));
        check("calendar hides a deadline outside the range",
                store.getAssignmentsDueBetween(courseIds, today.plusDays(4), today.plusDays(30)).isEmpty());
        check("calendar hides deadlines of other courses",
                store.getAssignmentsDueBetween(java.util.List.of("other"), today, today.plusDays(7)).isEmpty());

        // ---- calendar: personal notes ----
        Note note = new Note(store.nextId("m"), student.getId(), today.plusDays(2), "Study for the quiz");
        store.addNote(note);
        check("note is shown in the calendar of its writer",
                store.getNotesBetween(student.getId(), today, today.plusDays(7)).contains(note));
        check("notes are private: other users do not see them",
                store.getNotesBetween(teacher.getId(), today, today.plusDays(7)).isEmpty());
        Note extra = new Note(store.nextId("m"), student.getId(), today, "Delete me");
        store.addNote(extra);
        store.removeNote(extra.getId());
        check("deleted note disappears",
                !store.getNotesBetween(student.getId(), today, today.plusDays(7)).contains(extra));

        // ---- editing (and moving by drag and drop, which uses the same operations) ----
        store.renameCourse(course.getId(), "Test Course 2");
        check("course can be renamed", store.findCourseById(course.getId()).getName().equals("Test Course 2"));
        store.updateUser(student.getId(), "Test Student B", "tsb");
        check("user can be edited (name and username)", store.authenticate("tsb", "pass1234") == student
                && student.getFullName().equals("Test Student B"));
        store.updateUser(student.getId(), "Test Student", "ts");                // back, for the checks below
        Announcement ann = new Announcement(store.nextId("n"), course.getId(), "Typo", "Txt");
        store.addAnnouncement(ann);
        store.updateAnnouncement(ann.getId(), "Fixed", "Text");
        check("announcement can be edited", ann.getTitle().equals("Fixed") && ann.getMessage().equals("Text"));
        store.removeAnnouncement(ann.getId());
        store.updateAssignment(assignment.getId(), "HW1", "Do it", today.plusDays(5), 10);
        check("assignment due date can be moved", store.getAssignmentsDueBetween(courseIds,
                today.plusDays(5), today.plusDays(5)).contains(assignment));
        store.updateNote(note.getId(), "Study for the quiz!", today.plusDays(4));
        check("note can be edited and moved to another day",
                store.getNotesBetween(student.getId(), today.plusDays(4), today.plusDays(4)).size() == 1
                        && note.getText().equals("Study for the quiz!"));

        // ---- changing the role of a user (with their own temporary course, so the checks above stay valid) ----
        Teacher t2 = new Teacher(store.nextId("u"), "Second Teacher", "t2", "pass1234");
        Student s2 = new Student(store.nextId("u"), "Second Student", "s2", "pass1234");
        store.addUser(t2);
        store.addUser(s2);
        Course c2 = new Course(store.nextId("c"), "Role Course");
        store.addCourse(c2);
        store.assignTeacher(c2.getId(), t2.getId());
        store.setEnrollments(c2.getId(), java.util.List.of(s2.getId()));
        Assignment a2 = new Assignment(store.nextId("a"), c2.getId(), "R1", "", today.plusDays(1), 10);
        store.addAssignment(a2);
        store.saveSubmission(new Submission(store.nextId("s"), a2.getId(), s2.getId(), "answer"));
        store.changeRole(t2.getId(), model.enums.Role.STUDENT);
        User t2now = store.findUserById(t2.getId());
        check("teacher made student: new role, same password",
                t2now instanceof Student && store.authenticate("t2", "pass1234") == t2now);
        check("teacher made student: the course has no teacher", store.findCourseById(c2.getId()).getTeacherId() == null);
        store.changeRole(s2.getId(), model.enums.Role.TEACHER);
        check("student made teacher: left the course and the submissions are deleted",
                !store.findCourseById(c2.getId()).isEnrolled(s2.getId())
                        && store.getSubmissionsByAssignment(a2.getId()).isEmpty()
                        && store.findUserById(s2.getId()) instanceof Teacher);
        store.removeCourse(c2.getId());
        store.removeUser(t2.getId());
        store.removeUser(s2.getId());

        // ---- student: submit, re-submit ----
        check("no submission at first", store.findSubmission(assignment.getId(), student.getId()) == null);
        Submission sub = new Submission(store.nextId("s"), assignment.getId(), student.getId(), "my answer");
        store.saveSubmission(sub);
        check("submission is found", store.findSubmission(assignment.getId(), student.getId()) == sub);
        check("submission is not graded yet", !sub.isGraded());
        sub.resubmit("better answer");
        store.saveSubmission(sub);
        check("re-submission changes the answer", sub.getAnswer().equals("better answer"));
        check("a submission has no files at first", sub.getAttachments().isEmpty());
        sub.setAttachments(java.util.List.of(new Attachment("report.pdf", new byte[]{1, 2, 3})));
        store.saveSubmission(sub);

        // ---- teacher: grade ----
        sub.grade(8.5, "Good work");
        store.saveSubmission(sub);
        check("grade is stored", store.findSubmission(assignment.getId(), student.getId()).getGrade() == 8.5);
        check("feedback is stored", "Good work".equals(sub.getFeedback()));
        check("student has one submission", store.getSubmissionsByStudent(student.getId()).size() == 1);

        // ---- persistence ----
        IDataStore reloaded = new DataStoreImpl(file);
        User again = reloaded.findUserByUsername("ts");
        check("data survives a restart (user)", again != null && again.checkPassword("pass1234"));
        check("data survives a restart (grade)",
                reloaded.findSubmission(assignment.getId(), student.getId()).getGrade() == 8.5);
        Submission reloadedSub = reloaded.findSubmission(assignment.getId(), student.getId());
        check("data survives a restart (files of a submission)", reloadedSub.getAttachments().size() == 1
                && reloadedSub.getAttachments().get(0).getFileName().equals("report.pdf")
                && java.util.Arrays.equals(reloadedSub.getAttachments().get(0).getContent(), new byte[]{1, 2, 3}));
        check("data survives a restart (enrollment)", reloaded.getCoursesByStudent(student.getId()).size() == 1);
        check("data survives a restart (note)",
                reloaded.getNotesBetween(student.getId(), today, today.plusDays(7)).size() == 1);
        check("data survives a restart (moved due date)",
                reloaded.findAssignmentById(assignment.getId()).getDueDate().equals(today.plusDays(5)));

        // ---- deleting ----
        reloaded.removeUser(student.getId());
        check("deleted student is removed from the course", reloaded.findCourseById(course.getId()).getStudentIds().isEmpty());
        check("deleted student's submissions are removed", reloaded.getSubmissionsByAssignment(assignment.getId()).isEmpty());
        check("deleted student's notes are removed",
                reloaded.getNotesBetween(student.getId(), today, today.plusDays(7)).isEmpty());
        reloaded.removeUser(teacher.getId());
        check("deleted teacher leaves the course without teacher", reloaded.findCourseById(course.getId()).getTeacherId() == null);
        reloaded.removeCourse(course.getId());
        check("deleting a course deletes its assignments", reloaded.findAssignmentById(assignment.getId()) == null);
        check("deleting a course deletes its announcements", reloaded.getAnnouncementsByCourse(course.getId()).isEmpty());

        Files.deleteIfExists(file);
        System.out.println(failures == 0 ? "\nALL TESTS PASSED" : "\n" + failures + " TEST(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
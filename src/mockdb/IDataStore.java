package mockdb;

import model.Announcement;
import model.Assignment;
import model.Course;
import model.Note;
import model.Student;
import model.Submission;
import model.Teacher;
import model.User;
import model.enums.Role;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** Everything the screens need from the data layer (the replacement of IMockDbManager). */
public interface IDataStore {

    // ---------- users ----------
    void addUser(User user);

    User findUserById(String id);

    User findUserByUsername(String username);

    /** Returns the user if username and password match, otherwise null. */
    User authenticate(String username, String password);

    List<User> getAllUsers();

    List<Teacher> getTeachers();

    List<Student> getStudents();

    void removeUser(String id);

    /** Changes the full name and the username of a user (the caller checks that the username is free). */
    void updateUser(String userId, String fullName, String username);

    /**
     * Gives a user another role. What belonged to the old role is cleaned up: a former teacher's courses get
     * no teacher, a former student leaves all courses and their submissions are deleted.
     */
    void changeRole(String userId, Role role);

    /** Sets a new password; this also closes an open "forgot password" request of the user. */
    void changePassword(String userId, String newPassword);

    /**
     * "Forgot your password?" from the login window: marks the user so the administrator sees the request.
     * An unknown username is ignored (the login window shows the same message either way).
     */
    void requestPasswordReset(String username);

    /** The users who asked for a new password and have not received one yet. */
    List<User> getPasswordResetRequests();

    // ---------- courses ----------
    void addCourse(Course course);

    Course findCourseById(String id);

    List<Course> getAllCourses();

    List<Course> getCoursesByTeacher(String teacherId);

    List<Course> getCoursesByStudent(String studentId);

    void removeCourse(String courseId);

    void assignTeacher(String courseId, String teacherId);

    void renameCourse(String courseId, String name);

    /** Saves the course info (description) written by the teacher. */
    void updateCourseInfo(String courseId, String description);

    void setEnrollments(String courseId, Collection<String> studentIds);

    // ---------- announcements ----------
    void addAnnouncement(Announcement announcement);

    /** Newest first. */
    List<Announcement> getAnnouncementsByCourse(String courseId);

    void updateAnnouncement(String announcementId, String title, String message);

    void removeAnnouncement(String announcementId);

    // ---------- assignments ----------
    void addAssignment(Assignment assignment);

    Assignment findAssignmentById(String id);

    /** Ordered by due date. */
    List<Assignment> getAssignmentsByCourse(String courseId);

    /** Edits an assignment; also used when the teacher drags it to another day in the calendar. */
    void updateAssignment(String assignmentId, String title, String description, LocalDate dueDate, int maxGrade);

    void removeAssignment(String assignmentId);

    /**
     * The assignments of the given courses that are due between "from" and "to" (both days included),
     * ordered by due date. Used by the calendar.
     */
    List<Assignment> getAssignmentsDueBetween(Collection<String> courseIds, LocalDate from, LocalDate to);

    // ---------- personal calendar notes ----------
    void addNote(Note note);

    /** Edits a note; also used when the user drags it to another day. */
    void updateNote(String noteId, String text, LocalDate date);

    void removeNote(String noteId);

    /** The notes of one user between "from" and "to" (both days included), ordered by date. */
    List<Note> getNotesBetween(String userId, LocalDate from, LocalDate to);

    // ---------- submissions & grades ----------
    /** Inserts or updates (for example after grading) and saves. */
    void saveSubmission(Submission submission);

    Submission findSubmission(String assignmentId, String studentId);

    List<Submission> getSubmissionsByAssignment(String assignmentId);

    List<Submission> getSubmissionsByStudent(String studentId);

    /** A new unique id such as "c3" or "u7". */
    String nextId(String prefix);
}
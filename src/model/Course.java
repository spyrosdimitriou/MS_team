package model;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** A course. The admin assigns one teacher and enrolls students. */
public class Course implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String teacherId;                       // null = no teacher assigned yet
    private String description = "";                // course info written by the teacher
    private final Set<String> studentIds = new LinkedHashSet<>();

    public Course(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    /** The course info written by the teacher (empty text when nothing was written yet). */
    public String getDescription() {
        return description == null ? "" : description;     // old saved data has no description: null
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public Set<String> getStudentIds() {
        return Collections.unmodifiableSet(studentIds);
    }

    public void setStudentIds(Iterable<String> ids) {
        studentIds.clear();
        for (String s : ids) {
            studentIds.add(s);
        }
    }

    public void removeStudent(String studentId) {
        studentIds.remove(studentId);
    }

    public boolean isEnrolled(String studentId) {
        return studentIds.contains(studentId);
    }

    @Override
    public String toString() {
        return name;
    }
}
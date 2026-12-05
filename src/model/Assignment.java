package model;

import java.io.Serializable;
import java.time.LocalDate;

/** Work a teacher sets for a course. Students answer it with a {@link Submission}. */
public class Assignment implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String courseId;
    private String title;          // not final: the teacher can edit the assignment or move its date
    private String description;
    private LocalDate dueDate;
    private int maxGrade;

    public Assignment(String id, String courseId, String title, String description,
                      LocalDate dueDate, int maxGrade) {
        this.id = id;
        this.courseId = courseId;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.maxGrade = maxGrade;
    }

    public String getId() {
        return id;
    }

    public String getCourseId() {
        return courseId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public int getMaxGrade() {
        return maxGrade;
    }

    /** Changes everything the teacher typed when creating the assignment. */
    public void edit(String newTitle, String newDescription, LocalDate newDueDate, int newMaxGrade) {
        this.title = newTitle;
        this.description = newDescription;
        this.dueDate = newDueDate;
        this.maxGrade = newMaxGrade;
    }

    public boolean isOverdue() {
        return LocalDate.now().isAfter(dueDate);
    }

    @Override
    public String toString() {
        return title;
    }
}

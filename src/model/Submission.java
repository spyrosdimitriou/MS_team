package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A student's answer to an assignment. Once the teacher grades it, it also carries the grade. */
public class Submission implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String assignmentId;
    private final String studentId;
    private String answer;
    private LocalDateTime submittedAt;
    private Double grade;          // null = not graded yet
    private String feedback;
    // Files the student added. Not final: submissions saved before this field existed load with null here.
    private List<Attachment> attachments = new ArrayList<>();

    public Submission(String id, String assignmentId, String studentId, String answer) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.answer = answer;
        this.submittedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getAnswer() {
        return answer;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    /** A student may re-submit until the teacher has graded the work. */
    public void resubmit(String newAnswer) {
        this.answer = newAnswer;
        this.submittedAt = LocalDateTime.now();
    }

    /** The files of the submission (an empty list when there are none). */
    public List<Attachment> getAttachments() {
        return attachments == null ? Collections.emptyList() : Collections.unmodifiableList(attachments);
    }

    /** Replaces the files (the student added or removed some before handing in). */
    public void setAttachments(List<Attachment> files) {
        this.attachments = new ArrayList<>(files);
    }

    public boolean isGraded() {
        return grade != null;
    }

    public Double getGrade() {
        return grade;
    }

    public String getFeedback() {
        return feedback;
    }

    public void grade(double grade, String feedback) {
        this.grade = grade;
        this.feedback = feedback;
    }
}

package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** A message a teacher posts for the students of one course. */
public class Announcement implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String courseId;
    private String title;          // not final: the teacher can edit the announcement
    private String message;
    private final LocalDateTime postedAt;

    public Announcement(String id, String courseId, String title, String message) {
        this.id = id;
        this.courseId = courseId;
        this.title = title;
        this.message = message;
        this.postedAt = LocalDateTime.now();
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

    public String getMessage() {
        return message;
    }

    /** Changes the text after posting (the time it was posted stays the same). */
    public void edit(String newTitle, String newMessage) {
        this.title = newTitle;
        this.message = newMessage;
    }

    public LocalDateTime getPostedAt() {
        return postedAt;
    }
}

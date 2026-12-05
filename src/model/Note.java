package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** A personal note a user writes on a day of the calendar. Only the user who wrote it can see it. */
public class Note implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String userId;
    private LocalDate date;        // not final: the note can be edited or dragged to another day
    private String text;
    private final LocalDateTime createdAt;

    public Note(String id, String userId, LocalDate date, String text) {
        this.id = id;
        this.userId = userId;
        this.date = date;
        this.text = text;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getText() {
        return text;
    }

    /** Changes the text and / or the day of the note. */
    public void edit(String newText, LocalDate newDate) {
        this.text = newText;
        this.date = newDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return text;
    }
}

package model.enums;

public enum SemesterEnum {
    ONE("Semester 1"),
    TWO("Semester 2"),
    THREE("Semester 3"),
    FOUR("Semester 4");

    private final String display;

    SemesterEnum(String display) {
        this.display = display;
    }

    @Override
    public String toString() {
        return display;
    }
}

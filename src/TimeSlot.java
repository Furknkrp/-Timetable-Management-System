import java.util.Objects;

public class TimeSlot {
    private String day;
    private int startHour;
    private int endHour;

    public TimeSlot(String day, int startHour) {
        this(day, startHour, startHour + 1);
    }

    public TimeSlot(String day, int startHour, int endHour) {
        this.day = day;
        this.startHour = startHour;
        this.endHour = endHour;
    }

    public String getDay() {
        return day;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getEndHour() {
        return endHour;
    }

    public boolean overlapsWith(TimeSlot other) {
        if (other == null || !this.day.equalsIgnoreCase(other.day)) {
            return false;
        }
        return Math.max(this.startHour, other.startHour) < Math.min(this.endHour, other.endHour);
    }

    @Override
    public String toString() {
        return String.format("%s %02d:00-%02d:00", day, startHour, endHour);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TimeSlot timeSlot = (TimeSlot) o;
        return startHour == timeSlot.startHour
                && endHour == timeSlot.endHour
                && day != null && timeSlot.day != null
                && day.equalsIgnoreCase(timeSlot.day);
    }

    @Override
    public int hashCode() {
        return Objects.hash(day == null ? null : day.toUpperCase(), startHour, endHour);
    }
}

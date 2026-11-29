import java.util.ArrayList;
import java.util.List;

public class Room {
    private String id;
    private String type;
    private int capacity;
    private List<TimeSlot> unavailableSlots;

    public Room(String id, String type, int capacity) {
        this.id = id;
        this.type = type;
        this.capacity = capacity;
        this.unavailableSlots = new ArrayList<>();
    }

    public boolean isSuitableFor(Session session) {
        if (this.capacity < session.getCourse().getStudents()) {
            return false;
        }

        if (session.getType() == 'T' && !this.type.equalsIgnoreCase("Classroom")) {
            return false;
        }
        if (session.getType() == 'L' && !this.type.equalsIgnoreCase("Laboratory")) {
            return false;
        }

        return true;
    }

    public boolean canHost(Session session) {
        return isSuitableFor(session);
    }

    public boolean isAvailable(TimeSlot slot) {
        for (TimeSlot unavailable : unavailableSlots) {
            if (unavailable.overlapsWith(slot)) {
                return false;
            }
        }
        return true;
    }

    public void addUnavailableSlot(TimeSlot slot) {
        this.unavailableSlots.add(slot);
    }

    public List<TimeSlot> getUnavailableSlots() {
        return unavailableSlots;
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }
}

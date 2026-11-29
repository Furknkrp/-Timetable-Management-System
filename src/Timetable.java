import java.util.ArrayList;
import java.util.List;

public class Timetable {
    private List<Session> scheduledSessions;
    private List<Session> unscheduledSessions;
    private List<String> warnings;

    public Timetable() {
        this.scheduledSessions = new ArrayList<>();
        this.unscheduledSessions = new ArrayList<>();
        this.warnings = new ArrayList<>();
    }

    public void assign(Session session, TimeSlot slot, Room room) {
        session.assign(slot, room);
        if (!scheduledSessions.contains(session)) {
            scheduledSessions.add(session);
        }
    }

    public void addScheduled(Session session) {
        if (!scheduledSessions.contains(session)) {
            scheduledSessions.add(session);
        }
    }

    public void addUnscheduled(Session session, String problemType, String reason) {
        session.setProblemType(problemType);
        session.setUnscheduledReason(reason);
        if (!unscheduledSessions.contains(session)) {
            unscheduledSessions.add(session);
        }
    }

    public void addWarning(String warning) {
        warnings.add(warning);
    }

    public void remove(Session session) {
        session.unassign();
        scheduledSessions.remove(session);
    }

    public boolean isRoomFree(Room room, TimeSlot slot, int hours) {
        TimeSlot candidate = new TimeSlot(slot.getDay(), slot.getStartHour(), slot.getStartHour() + hours);
        for (Session s : scheduledSessions) {
            if (s.getAssignedRoom() != null && s.getAssignedRoom().getId().equalsIgnoreCase(room.getId())) {
                TimeSlot assigned = s.getAssignedSlot();
                if (assigned != null) {
                    TimeSlot existing = new TimeSlot(assigned.getDay(), assigned.getStartHour(), assigned.getStartHour() + s.getHours());
                    if (existing.overlapsWith(candidate)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public boolean isInstructorFree(Instructor instructor, TimeSlot slot, int hours) {
        TimeSlot candidate = new TimeSlot(slot.getDay(), slot.getStartHour(), slot.getStartHour() + hours);
        for (Session s : scheduledSessions) {
            if (s.getCourse().getInstructorId().equalsIgnoreCase(instructor.getId())) {
                TimeSlot assigned = s.getAssignedSlot();
                if (assigned != null) {
                    TimeSlot existing = new TimeSlot(assigned.getDay(), assigned.getStartHour(), assigned.getStartHour() + s.getHours());
                    if (existing.overlapsWith(candidate)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public boolean isYearGroupFree(int year, TimeSlot slot, int hours) {
        TimeSlot candidate = new TimeSlot(slot.getDay(), slot.getStartHour(), slot.getStartHour() + hours);
        for (Session s : scheduledSessions) {
            if (s.getCourse().getYear() == year) {
                TimeSlot assigned = s.getAssignedSlot();
                if (assigned != null) {
                    TimeSlot existing = new TimeSlot(assigned.getDay(), assigned.getStartHour(), assigned.getStartHour() + s.getHours());
                    if (existing.overlapsWith(candidate)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public List<Session> getScheduledSessions() {
        return scheduledSessions;
    }

    public List<Session> getUnscheduledSessions() {
        return unscheduledSessions;
    }

    public List<String> getWarnings() {
        return warnings;
    }
}

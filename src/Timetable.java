import java.util.ArrayList;
import java.util.List;

public class Timetable {
    private List<Session> scheduledSessions;
    private List<Session> unscheduledSessions;
    private List<String> dataWarnings;
    private List<String> schedulingWarnings;

    public Timetable() {
        this.scheduledSessions = new ArrayList<>();
        this.unscheduledSessions = new ArrayList<>();
        this.dataWarnings = new ArrayList<>();
        this.schedulingWarnings = new ArrayList<>();
    }

    public void assign(Session session, TimeSlot slot, Room room) {
        TimeSlot blockSlot = new TimeSlot(slot.getDay(), slot.getStartHour(), slot.getStartHour() + session.getHours());
        session.assign(blockSlot, room);
        unscheduledSessions.remove(session);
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
        session.unassign();
        session.setProblemType(problemType);
        session.setUnscheduledReason(reason);
        scheduledSessions.remove(session);
        if (!unscheduledSessions.contains(session)) {
            unscheduledSessions.add(session);
        }
    }

    public void clear() {
        for (Session s : scheduledSessions) {
            s.unassign();
            s.setProblemType(null);
            s.setUnscheduledReason(null);
        }
        for (Session s : unscheduledSessions) {
            s.unassign();
            s.setProblemType(null);
            s.setUnscheduledReason(null);
        }
        scheduledSessions.clear();
        unscheduledSessions.clear();
        // data warnings from DataLoader are kept
        schedulingWarnings.clear();
    }

    public void addWarning(String warning) {
        dataWarnings.add(warning);
    }

    public void addSchedulingWarning(String warning) {
        if (!schedulingWarnings.contains(warning)) {
            schedulingWarnings.add(warning);
        }
    }

    public void remove(Session session) {
        session.unassign();
        scheduledSessions.remove(session);
    }

    public boolean isRoomFree(Room room, TimeSlot slot, int hours) {
        if (room == null || slot == null) {
            return false;
        }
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
        if (instructor == null || slot == null) {
            return true;
        }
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
        List<String> all = new ArrayList<>(dataWarnings);
        all.addAll(schedulingWarnings);
        return all;
    }

    public List<String> getDataWarnings() {
        return dataWarnings;
    }

    public List<String> getSchedulingWarnings() {
        return schedulingWarnings;
    }
}

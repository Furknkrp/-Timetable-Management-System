public class Session {
    private Course course;
    private char type;
    private int hours;
    private TimeSlot assignedSlot;
    private Room assignedRoom;
    private String problemType;
    private String unscheduledReason;

    public Session(Course course, char type, int hours) {
        this.course = course;
        this.type = type;
        this.hours = hours;
        this.assignedSlot = null;
        this.assignedRoom = null;
        this.problemType = null;
        this.unscheduledReason = null;
    }

    public String getName() {
        return course.getCode() + "-" + type;
    }

    public String getSessionId() {
        return getName();
    }

    public boolean isScheduled() {
        return assignedSlot != null && assignedRoom != null;
    }

    public void assign(TimeSlot slot, Room room) {
        this.assignedSlot = slot;
        this.assignedRoom = room;
        this.problemType = null;
        this.unscheduledReason = null;
    }

    public void unassign() {
        this.assignedSlot = null;
        this.assignedRoom = null;
    }

    public Course getCourse() {
        return course;
    }

    public char getType() {
        return type;
    }

    public int getHours() {
        return hours;
    }

    public TimeSlot getAssignedSlot() {
        return assignedSlot;
    }

    public void setAssignedSlot(TimeSlot assignedSlot) {
        this.assignedSlot = assignedSlot;
    }

    public Room getAssignedRoom() {
        return assignedRoom;
    }

    public void setAssignedRoom(Room assignedRoom) {
        this.assignedRoom = assignedRoom;
    }

    public String getProblemType() {
        return problemType;
    }

    public void setProblemType(String problemType) {
        this.problemType = problemType;
    }

    public String getUnscheduledReason() {
        return unscheduledReason;
    }

    public void setUnscheduledReason(String unscheduledReason) {
        this.unscheduledReason = unscheduledReason;
    }
}

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

public class Timetable {
    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};
    private static final String[] DAY_NAMES = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
    private static final int FIRST_HOUR = 9;
    private static final int LAST_HOUR = 17;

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

    public void printYearGroupTimetable(int year) {
        printYearGroupTimetable(year, System.out);
    }

    private void printYearGroupTimetable(int year, PrintStream out) {
        String border = "+-------------+" + "----------------+".repeat(DAYS.length);

        out.println("=== WEEKLY TIMETABLE - YEAR " + year + " ===");
        out.println(border);
        StringBuilder header = new StringBuilder(String.format("| %-11s |", "Time"));
        for (String name : DAY_NAMES) {
            header.append(String.format(" %-14s |", name));
        }
        out.println(header);
        out.println(border);

        for (int hour = FIRST_HOUR; hour < LAST_HOUR; hour++) {
            StringBuilder row = new StringBuilder(String.format("| %02d:00-%02d:00 |", hour, hour + 1));
            for (String day : DAYS) {
                Session s = findSessionAt(year, day, hour);
                String cell = s == null ? "" : s.getName() + " " + s.getAssignedRoom().getId();
                row.append(String.format(" %-14s |", cell));
            }
            out.println(row);
        }
        out.println(border);
        out.println("T = Theory, L = Laboratory");
        out.println();

        List<Session> yearSessions = new ArrayList<>();
        for (Session s : scheduledSessions) {
            if (s.getCourse().getYear() == year) {
                yearSessions.add(s);
            }
        }
        yearSessions.sort((a, b) -> {
            int byDay = Integer.compare(dayIndex(a.getAssignedSlot().getDay()), dayIndex(b.getAssignedSlot().getDay()));
            if (byDay != 0) {
                return byDay;
            }
            return Integer.compare(a.getAssignedSlot().getStartHour(), b.getAssignedSlot().getStartHour());
        });

        out.println("Session details:");
        if (yearSessions.isEmpty()) {
            out.println("  No sessions scheduled for Year " + year + ".");
        }
        for (Session s : yearSessions) {
            Course c = s.getCourse();
            String instructorName = c.getInstructor() != null ? c.getInstructor().getName() : c.getInstructorId();
            out.println(String.format("  %-10s %-38s %-11s %-16s %s",
                    s.getName(), c.getTitle(), instructorName, s.getAssignedSlot(), s.getAssignedRoom().getId()));
        }

        List<String> notPlaced = new ArrayList<>();
        for (Session s : unscheduledSessions) {
            if (s.getCourse().getYear() == year) {
                notPlaced.add(s.getName() + " (" + s.getHours() + " h)");
            }
        }
        if (!notPlaced.isEmpty()) {
            out.println();
            out.println("Not scheduled for Year " + year + ": " + String.join(", ", notPlaced) + " -> see option 5");
        }
    }

    public void printAllScheduledSessions() {
        printAllScheduledSessions(System.out);
    }

    private void printAllScheduledSessions(PrintStream out) {
        if (scheduledSessions.isEmpty()) {
            out.println("No scheduled sessions yet. Please generate the timetable first (option 2).");
            return;
        }

        List<Session> sorted = new ArrayList<>(scheduledSessions);
        sorted.sort((a, b) -> {
            int byYear = Integer.compare(a.getCourse().getYear(), b.getCourse().getYear());
            if (byYear != 0) {
                return byYear;
            }
            int byDay = Integer.compare(dayIndex(a.getAssignedSlot().getDay()), dayIndex(b.getAssignedSlot().getDay()));
            if (byDay != 0) {
                return byDay;
            }
            return Integer.compare(a.getAssignedSlot().getStartHour(), b.getAssignedSlot().getStartHour());
        });

        out.println("=== ALL SCHEDULED SESSIONS ===");
        out.printf("%-10s | %-4s | %-36s | %-12s | %-16s | %s%n",
                "Session", "Year", "Course Title", "Instructor", "TimeSlot", "Room");
        out.println("-".repeat(95));
        for (Session s : sorted) {
            Course c = s.getCourse();
            String instructorName = c.getInstructor() != null ? c.getInstructor().getName() : c.getInstructorId();
            out.printf("%-10s | %-4d | %-36s | %-12s | %-16s | %s%n",
                    s.getName(), c.getYear(), c.getTitle(), instructorName,
                    s.getAssignedSlot(), s.getAssignedRoom().getId());
        }
        out.println("-".repeat(95));
        out.println("Total scheduled sessions: " + sorted.size());
    }

    public void printUnscheduledAndWarnings() {
        printUnscheduledAndWarnings(System.out);
    }

    private void printUnscheduledAndWarnings(PrintStream out) {
        out.println("=== UNSCHEDULED SESSIONS ===");
        if (unscheduledSessions.isEmpty()) {
            out.println("All sessions were scheduled.");
        } else {
            out.printf("%-2s | %-10s | %-4s | %-5s | %-8s | %-12s | %s%n",
                    "#", "Session", "Year", "Hours", "Students", "Problem type", "Reason");
            out.println("-".repeat(95));
            boolean hasNoRoom = false;
            boolean hasConstraint = false;
            for (int i = 0; i < unscheduledSessions.size(); i++) {
                Session s = unscheduledSessions.get(i);
                Course c = s.getCourse();
                String type = s.getProblemType() != null ? s.getProblemType() : "UNKNOWN";
                String reason = s.getUnscheduledReason() != null ? s.getUnscheduledReason() : "-";
                if ("NO ROOM".equalsIgnoreCase(type)) {
                    hasNoRoom = true;
                } else if ("CONSTRAINT".equalsIgnoreCase(type)) {
                    hasConstraint = true;
                }
                out.printf("%-2d | %-10s | %-4d | %-5d | %-8d | %-12s | %s%n",
                        i + 1, s.getName(), c.getYear(), s.getHours(), c.getStudents(), type, reason);
            }
            out.println("-".repeat(95));
            if (hasNoRoom) {
                out.println("-> Sessions with NO ROOM can be solved with a classroom request (option 7).");
            }
            if (hasConstraint) {
                out.println("-> CONSTRAINT problems must be reviewed by the coordinator.");
            }
        }

        out.println();
        out.println("=== SOFT-CONSTRAINT WARNINGS ===");
        if (schedulingWarnings.isEmpty()) {
            out.println("None.");
        } else {
            for (String w : schedulingWarnings) {
                out.println("  " + w);
            }
        }

        if (!dataWarnings.isEmpty()) {
            out.println();
            out.println("=== INPUT WARNINGS ===");
            for (String w : dataWarnings) {
                out.println("  " + w);
            }
        }
    }

    public boolean saveToFile(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return false;
        }
        File outFile = new File(filePath);
        File parent = outFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (PrintStream fileOut = new PrintStream(new FileOutputStream(outFile))) {
            for (int year = 1; year <= 4; year++) {
                printYearGroupTimetable(year, fileOut);
                fileOut.println();
            }
            printAllScheduledSessions(fileOut);
            fileOut.println();
            printUnscheduledAndWarnings(fileOut);
            return true;
        } catch (IOException e) {
            System.out.println("Error saving timetable to " + filePath + ": " + e.getMessage());
            return false;
        }
    }

    // session of this year that covers the given hour
    private Session findSessionAt(int year, String day, int hour) {
        for (Session s : scheduledSessions) {
            TimeSlot slot = s.getAssignedSlot();
            if (s.getCourse().getYear() == year && slot != null
                    && slot.getDay().equalsIgnoreCase(day)
                    && slot.getStartHour() <= hour && hour < slot.getEndHour()) {
                return s;
            }
        }
        return null;
    }

    private int dayIndex(String day) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(day)) {
                return i;
            }
        }
        return DAYS.length;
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

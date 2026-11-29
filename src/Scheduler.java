import java.util.ArrayList;
import java.util.List;

public class Scheduler {
    private List<Course> courses;
    private List<Instructor> instructors;
    private List<Room> rooms;
    private List<SpecialRequest> requests;
    private Timetable timetable;
    private List<Session> unscheduledSessions;
    private DataLoader dataLoader;
    private boolean dataLoaded;

    public Scheduler() {
        this.courses = new ArrayList<>();
        this.instructors = new ArrayList<>();
        this.rooms = new ArrayList<>();
        this.requests = new ArrayList<>();
        this.timetable = new Timetable();
        this.unscheduledSessions = new ArrayList<>();
        this.dataLoader = new DataLoader();
        this.dataLoaded = false;
    }

    public void loadAllData() {
        dataLoader.clearWarnings();
        timetable = new Timetable();
        unscheduledSessions.clear();

        System.out.println("=== LOAD INPUT DATA ===");
        this.instructors = dataLoader.loadInstructors("data/instructors.txt");
        this.rooms = dataLoader.loadRooms("data/rooms.csv");
        this.courses = dataLoader.loadCourses("data/courses.csv", this.instructors);
        this.requests = dataLoader.loadRequests("data/constraints.txt", this.courses, this.rooms);

        int mandatoryCount = 0;
        int preferredCount = 0;
        for (SpecialRequest req : requests) {
            if (req.isMandatory()) {
                mandatoryCount++;
            } else {
                preferredCount++;
            }
        }

        System.out.println("Reading data/courses.csv ........ " + courses.size() + " courses loaded");
        System.out.println("Reading data/instructors.txt .... " + instructors.size() + " instructors loaded");
        System.out.println("Reading data/rooms.csv .......... " + rooms.size() + " rooms loaded");
        System.out.println("Reading data/constraints.txt .... " + requests.size() + " requests loaded ("
                + mandatoryCount + " mandatory, " + preferredCount + " preferred)");
        System.out.println();

        List<String> warnings = dataLoader.getWarningLogs();
        if (!warnings.isEmpty()) {
            System.out.println("WARNINGS:");
            for (String w : warnings) {
                System.out.println("  " + w);
                timetable.addWarning(w);
            }
            System.out.println();
        }

        System.out.println("Data loaded with " + warnings.size() + " warnings.");
        this.dataLoaded = true;
    }

    public boolean isDataLoaded() {
        return dataLoaded;
    }

    public void generateTimetable() {
        scheduleFixedSessions();
        scheduleRemainingSessions();
    }

    public void scheduleFixedSessions() {
    }

    public void scheduleRemainingSessions() {
    }

    public boolean checkHardConstraints(Session session, TimeSlot slot, Room room) {
        return true;
    }

    public List<Course> getCourses() {
        return courses;
    }

    public List<Instructor> getInstructors() {
        return instructors;
    }

    public List<Room> getRooms() {
        return rooms;
    }

    public List<SpecialRequest> getRequests() {
        return requests;
    }

    public Timetable getTimetable() {
        return timetable;
    }

    public List<Session> getUnscheduledSessions() {
        return unscheduledSessions;
    }
}

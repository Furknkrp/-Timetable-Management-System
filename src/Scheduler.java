import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Scheduler {
    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};
    private static final int WORK_START_HOUR = 9;
    private static final int WORK_END_HOUR = 17;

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
        if (!dataLoaded) {
            System.out.println("Please load input data first (option 1).");
            return;
        }

        timetable.clear();
        unscheduledSessions.clear();
        for (Course course : courses) {
            for (Session session : course.getSessions()) {
                session.unassign();
                session.setProblemType(null);
                session.setUnscheduledReason(null);
            }
        }

        System.out.println("=== GENERATE TIMETABLE ===");
        System.out.println();

        // Phase 1: fixed sessions
        scheduleFixedSessions();
        System.out.println();
        // Phase 2: remaining sessions (First-Fit)
        scheduleRemainingSessions();

        // soft constraints after all placements
        System.out.println();
        System.out.println("Soft Constraint Check...");
        List<String> softWarnings = evaluateSoftConstraints();
        if (softWarnings.isEmpty()) {
            System.out.println("  (No soft constraint warnings.)");
        } else {
            for (String w : softWarnings) {
                System.out.println("  [WARN] " + w.replace("[WARNING] ", ""));
            }
        }

        int totalSessions = 0;
        for (Course course : courses) {
            totalSessions += course.getSessions().size();
        }
        int scheduledCount = timetable.getScheduledSessions().size();
        int unscheduledCount = unscheduledSessions.size();

        System.out.println();
        System.out.println("--------------------------------------------------");
        System.out.println("SUMMARY Total sessions: " + totalSessions
                + " | Scheduled: " + scheduledCount
                + " | Unscheduled: " + unscheduledCount
                + " | Warnings: " + softWarnings.size());
        System.out.println("--------------------------------------------------");
    }

    public void scheduleFixedSessions() {
        System.out.println("Phase 1: Scheduling Fixed Sessions...");
        int fixedRequestCount = 0;

        for (SpecialRequest req : requests) {
            if (!req.isMandatory() || !isFixedRequest(req) || req.getFixedSlot() == null) {
                continue;
            }

            Course course = findCourseByCode(req.getCourseCode());
            if (course == null || course.getSessions().isEmpty()) {
                continue;
            }

            Session session = selectFixedSession(course);
            if (session == null || session.isScheduled() || unscheduledSessions.contains(session)) {
                continue;
            }

            fixedRequestCount++;
            TimeSlot fixedSlot = req.getFixedSlot();
            if (req.getFixedDuration() != session.getHours()) {
                String reason = "[REJECTED] HC-08: Fixed slot duration does not match session hours.";
                if (!unscheduledSessions.contains(session)) {
                    unscheduledSessions.add(session);
                }
                timetable.addUnscheduled(session, "CONSTRAINT", reason);
                System.out.println("  [FAIL] " + session.getName() + " -> " + fixedSlot
                        + " | [CONSTRAINT] " + reason);
                continue;
            }
            TimeSlot blockSlot = new TimeSlot(
                    fixedSlot.getDay(),
                    fixedSlot.getStartHour(),
                    fixedSlot.getStartHour() + session.getHours()
            );

            boolean placed = false;
            String firstRejection = null;
            String suitableRejection = null;

            for (Room room : getOrderedRoomsForSession(session)) {
                String rejection = checkHardConstraints(session, blockSlot, room);
                if (rejection == null) {
                    timetable.assign(session, blockSlot, room);
                    String instructorName = session.getCourse().getInstructor() != null
                            ? session.getCourse().getInstructor().getName()
                            : session.getCourse().getInstructorId();
                    System.out.println("  [OK]   " + session.getName() + " -> " + blockSlot
                            + " | Room: " + room.getId() + " | " + instructorName + " (FIXED)");
                    placed = true;
                    break;
                }
                if (firstRejection == null) {
                    firstRejection = rejection;
                }
                if (suitableRejection == null && room.canHost(session)) {
                    suitableRejection = rejection;
                }
            }

            if (!placed) {
                String reason = suitableRejection != null
                        ? suitableRejection
                        : (firstRejection != null ? firstRejection : "[REJECTED] No suitable room available for fixed slot.");
                if (!unscheduledSessions.contains(session)) {
                    unscheduledSessions.add(session);
                }
                timetable.addUnscheduled(session, "CONSTRAINT", reason);
                System.out.println("  [FAIL] " + session.getName() + " -> " + blockSlot
                        + " | [CONSTRAINT] " + reason);
            }
        }

        if (fixedRequestCount == 0) {
            System.out.println("  (No mandatory fixed session requests.)");
        }
    }

    public void scheduleRemainingSessions() {
        System.out.println("Phase 2: Scheduling Remaining Sessions...");
        List<Session> remaining = new ArrayList<>();
        for (Course course : courses) {
            for (Session session : course.getSessions()) {
                if (!session.isScheduled() && !unscheduledSessions.contains(session)) {
                    remaining.add(session);
                }
            }
        }

        remaining.sort((s1, s2) -> {
            int typeOrder1 = s1.getType() == 'T' ? 0 : 1;
            int typeOrder2 = s2.getType() == 'T' ? 0 : 1;
            if (typeOrder1 != typeOrder2) {
                return Integer.compare(typeOrder1, typeOrder2);
            }
            return Integer.compare(s2.getCourse().getStudents(), s1.getCourse().getStudents());
        });

        for (Session session : remaining) {
            List<Room> candidateRooms = getOrderedRoomsForSession(session);
            String[] lastSuitableRejection = new String[1];
            boolean placed = tryPlaceSession(session, candidateRooms, true, lastSuitableRejection);
            if (!placed) {
                placed = tryPlaceSession(session, candidateRooms, false, lastSuitableRejection);
            }

            if (!placed) {
                boolean hasCapableRoom = false;
                for (Room room : rooms) {
                    if (room.canHost(session)) {
                        hasCapableRoom = true;
                        break;
                    }
                }

                String problemType;
                String reason;
                if (!hasCapableRoom) {
                    problemType = "NO ROOM";
                    reason = buildNoRoomReason(session);
                } else {
                    problemType = "CONSTRAINT";
                    reason = lastSuitableRejection[0] != null
                            ? lastSuitableRejection[0]
                            : "No conflict-free time slot available within Mon-Fri 09:00-17:00.";
                }

                if (!unscheduledSessions.contains(session)) {
                    unscheduledSessions.add(session);
                }
                timetable.addUnscheduled(session, problemType, reason);
                System.out.println("  [FAIL] " + session.getName() + " -> [" + problemType + "] " + reason);
            }
        }
    }

    private boolean tryPlaceSession(Session session, List<Room> candidateRooms,
                                    boolean preferSoft, String[] lastSuitableRejection) {
        for (String day : DAYS) {
            for (int startHour = WORK_START_HOUR; startHour <= WORK_END_HOUR - session.getHours(); startHour++) {
                TimeSlot candidateSlot = new TimeSlot(day, startHour, startHour + session.getHours());
                if (preferSoft && !matchesSoftPreferences(session, candidateSlot)) {
                    continue;
                }
                for (Room room : candidateRooms) {
                    String rejection = checkHardConstraints(session, candidateSlot, room);
                    if (rejection == null) {
                        timetable.assign(session, candidateSlot, room);
                        String instructorName = session.getCourse().getInstructor() != null
                                ? session.getCourse().getInstructor().getName()
                                : session.getCourse().getInstructorId();
                        System.out.println("  [OK]   " + session.getName() + " -> " + candidateSlot
                                + " | Room: " + room.getId() + " | " + instructorName);
                        return true;
                    }
                    if (room.canHost(session)) {
                        lastSuitableRejection[0] = rejection;
                    }
                }
            }
        }
        return false;
    }

    private boolean matchesSoftPreferences(Session session, TimeSlot slot) {
        Course course = session.getCourse();
        Instructor instructor = course.getInstructor();
        if (instructor != null && !instructor.prefers(slot)) {
            return false;
        }
        if (session.getType() == 'L' && !hasLabFirstRequest(course.getCode())) {
            for (Session other : course.getSessions()) {
                if (other.getType() == 'T' && other.isScheduled()
                        && isLabBeforeTheory(slot, other.getAssignedSlot())) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isLabBeforeTheory(TimeSlot labSlot, TimeSlot theorySlot) {
        int labDay = dayIndex(labSlot.getDay());
        int theoryDay = dayIndex(theorySlot.getDay());
        return labDay < theoryDay
                || (labDay == theoryDay && labSlot.getStartHour() < theorySlot.getStartHour());
    }

    public String checkHardConstraints(Session session, TimeSlot slot, Room room) {
        if (session == null || slot == null || room == null) {
            return "[REJECTED] HC-04: Invalid session, time slot, or room.";
        }

        Course course = session.getCourse();
        int hours = session.getHours();
        String day = slot.getDay();
        int startHour = slot.getStartHour();
        int endHour = startHour + hours;

        // HC-04: Mon-Fri, 09:00-17:00
        if (!isValidDay(day) || hours <= 0 || startHour < WORK_START_HOUR || endHour > WORK_END_HOUR) {
            return "[REJECTED] HC-04: Time slot " + day + " "
                    + String.format("%02d:00-%02d:00", startHour, endHour)
                    + " is outside working hours (Mon-Fri 09:00-17:00).";
        }

        // HC-05 & HC-06: capacity and room type
        if (!room.isSuitableFor(session)) {
            if (room.getCapacity() < course.getStudents()) {
                return "[REJECTED] HC-05: Room " + room.getId() + " capacity (" + room.getCapacity()
                        + ") is less than student count (" + course.getStudents() + ").";
            }
            return "[REJECTED] HC-06: Room " + room.getId() + " (" + room.getType()
                    + ") does not match session type '" + session.getType() + "'.";
        }

        TimeSlot blockSlot = new TimeSlot(day, startHour, endHour);

        // HC-09: room availability and mandatory room
        if (!room.isAvailable(blockSlot)) {
            return "[REJECTED] HC-09: Room " + room.getId() + " is unavailable during " + blockSlot + ".";
        }
        for (SpecialRequest req : requests) {
            if (req.isMandatory()
                    && req.getCourseCode().equalsIgnoreCase(course.getCode())
                    && isRoomRequest(req)
                    && req.getRequiredRoomId() != null) {
                Room requiredRoom = findRoomById(req.getRequiredRoomId());
                if (requiredRoom != null
                        && roomTypeMatchesSession(requiredRoom, session)
                        && !room.getId().equalsIgnoreCase(requiredRoom.getId())) {
                    return "[REJECTED] HC-09: Course " + course.getCode()
                            + " requires mandatory room " + requiredRoom.getId() + ".";
                }
            }
        }

        // HC-08: mandatory fixed slot
        for (SpecialRequest req : requests) {
            if (req.isMandatory()
                    && isFixedRequest(req)
                    && req.getCourseCode().equalsIgnoreCase(course.getCode())
                    && req.getFixedSlot() != null
                    && session.equals(selectFixedSession(course))
                    && !blockSlot.equals(req.getFixedSlot())) {
                return "[REJECTED] HC-08: Course " + course.getCode()
                        + " has a mandatory fixed slot " + req.getFixedSlot() + ".";
            }
        }

        // HC-07: instructor availability
        Instructor instructor = course.getInstructor();
        if (instructor != null && !instructor.isAvailable(blockSlot)) {
            return "[REJECTED] HC-07: Instructor " + instructor.getName() + " (" + instructor.getId()
                    + ") is unavailable during " + blockSlot + ".";
        }

        // HC-01: instructor conflict
        if (instructor != null && !timetable.isInstructorFree(instructor, blockSlot, hours)) {
            return "[REJECTED] HC-01: Instructor " + instructor.getName() + " (" + instructor.getId()
                    + ") already has a session during " + blockSlot + ".";
        }

        // HC-02: room conflict
        if (!timetable.isRoomFree(room, blockSlot, hours)) {
            return "[REJECTED] HC-02: Room " + room.getId()
                    + " is already occupied during " + blockSlot + ".";
        }

        // HC-03: year group conflict
        if (!timetable.isYearGroupFree(course.getYear(), blockSlot, hours)) {
            return "[REJECTED] HC-03: Year " + course.getYear()
                    + " already has a session during " + blockSlot + ".";
        }

        return null;
    }

    // SC-01 and SC-02 for one placed session
    public List<String> checkSoftConstraints(Session session, TimeSlot slot) {
        List<String> result = new ArrayList<>();
        if (session == null || slot == null) {
            return result;
        }
        Course course = session.getCourse();

        // SC-01: theory before laboratory (checked from the lab session)
        if (session.getType() == 'L' && !hasLabFirstRequest(course.getCode())) {
            for (Session other : course.getSessions()) {
                if (other.getType() == 'T' && other.isScheduled()) {
                    TimeSlot theorySlot = other.getAssignedSlot();
                    if (isLabBeforeTheory(slot, theorySlot)) {
                        result.add("[WARNING] SC-01: " + course.getCode() + "-L (" + slot
                                + ") is scheduled before theory (" + theorySlot + ").");
                    }
                }
            }
        }

        // SC-02: instructor preferences
        Instructor instructor = course.getInstructor();
        if (instructor != null && !instructor.prefers(slot)) {
            result.add("[WARNING] SC-02: " + session.getName() + " placed at " + slot + "; "
                    + instructor.getName() + " prefers " + instructor.getPreferredSlots() + ".");
        }
        return result;
    }

    public List<String> evaluateSoftConstraints() {
        timetable.getSchedulingWarnings().clear();
        List<String> warnings = new ArrayList<>();
        List<Session> scheduled = timetable.getScheduledSessions();

        // SC-01, SC-02
        for (Session s : scheduled) {
            warnings.addAll(checkSoftConstraints(s, s.getAssignedSlot()));
        }

        // SC-03: gaps per year group and day
        for (int year = 1; year <= 4; year++) {
            for (String day : DAYS) {
                List<Session> daySessions = new ArrayList<>();
                for (Session s : scheduled) {
                    if (s.getCourse().getYear() == year && s.getAssignedSlot().getDay().equalsIgnoreCase(day)) {
                        daySessions.add(s);
                    }
                }
                daySessions.sort((a, b) -> Integer.compare(a.getAssignedSlot().getStartHour(),
                        b.getAssignedSlot().getStartHour()));
                for (int i = 1; i < daySessions.size(); i++) {
                    int prevEnd = daySessions.get(i - 1).getAssignedSlot().getEndHour();
                    int nextStart = daySessions.get(i).getAssignedSlot().getStartHour();
                    if (nextStart > prevEnd) {
                        warnings.add("[WARNING] SC-03: Year " + year + " has a " + (nextStart - prevEnd)
                                + "-hour gap on " + day + " ("
                                + String.format("%02d:00-%02d:00", prevEnd, nextStart) + ").");
                    }
                }
            }
        }

        // SC-04: each block must be one consecutive piece (normally always true)
        for (Session s : scheduled) {
            TimeSlot slot = s.getAssignedSlot();
            if (slot.getEndHour() - slot.getStartHour() != s.getHours()) {
                warnings.add("[WARNING] SC-04: " + s.getName() + " is not placed as one consecutive block.");
            }
        }

        for (String w : warnings) {
            timetable.addSchedulingWarning(w);
        }
        return warnings;
    }

    public Session findSessionByName(String sessionName) {
        if (sessionName == null) {
            return null;
        }
        String target = sessionName.trim();
        for (Course course : courses) {
            for (Session session : course.getSessions()) {
                if (session.getName().equalsIgnoreCase(target)) {
                    return session;
                }
            }
        }
        return null;
    }

    public boolean removeAssignment(String sessionId) {
        Session session = findSessionByName(sessionId);
        if (session == null || !session.isScheduled()) {
            return false;
        }
        timetable.remove(session);
        if (!unscheduledSessions.contains(session)) {
            unscheduledSessions.add(session);
        }
        timetable.addUnscheduled(session, "COORDINATOR", "Removed manually by coordinator.");
        evaluateSoftConstraints();
        return true;
    }

    public boolean modifyAssignment(String sessionId, TimeSlot newSlot, Room newRoom) {
        return modifyAssignment(sessionId, newSlot, newRoom, null);
    }

    public boolean modifyAssignment(String sessionId, TimeSlot newSlot, Room newRoom, Scanner in) {
        Session session = findSessionByName(sessionId);
        if (session == null || newSlot == null || newRoom == null) {
            return false;
        }

        boolean wasScheduled = session.isScheduled();
        TimeSlot oldSlot = session.getAssignedSlot();
        Room oldRoom = session.getAssignedRoom();
        String oldType = session.getProblemType();
        String oldReason = session.getUnscheduledReason();

        // remove temporarily to avoid self-conflict
        if (wasScheduled) {
            timetable.remove(session);
        }

        TimeSlot blockSlot = new TimeSlot(
                newSlot.getDay(),
                newSlot.getStartHour(),
                newSlot.getStartHour() + session.getHours()
        );
        String err = checkHardConstraints(session, blockSlot, newRoom);
        if (err != null) {
            System.out.println("[X] " + err);
            System.out.println("Modification REJECTED.");
            restoreSession(session, wasScheduled, oldSlot, oldRoom, oldType, oldReason);
            return false;
        }

        timetable.assign(session, blockSlot, newRoom);
        unscheduledSessions.remove(session);

        List<String> softWarnings = collectModificationSoftWarnings(session, blockSlot);
        if (!softWarnings.isEmpty() && in != null) {
            for (String w : softWarnings) {
                System.out.println("  " + w);
            }
            System.out.print("Apply the change anyway? (y/n): ");
            if (!in.hasNextLine() || !in.nextLine().trim().equalsIgnoreCase("y")) {
                timetable.remove(session);
                restoreSession(session, wasScheduled, oldSlot, oldRoom, oldType, oldReason);
                evaluateSoftConstraints();
                System.out.println("Modification cancelled.");
                return false;
            }
        }

        evaluateSoftConstraints();
        return true;
    }

    private void restoreSession(Session session, boolean wasScheduled, TimeSlot oldSlot,
                                Room oldRoom, String oldType, String oldReason) {
        if (wasScheduled) {
            timetable.assign(session, oldSlot, oldRoom);
            unscheduledSessions.remove(session);
        } else {
            if (!unscheduledSessions.contains(session)) {
                unscheduledSessions.add(session);
            }
            timetable.addUnscheduled(session, oldType, oldReason);
        }
    }

    private List<String> collectModificationSoftWarnings(Session session, TimeSlot blockSlot) {
        List<String> warnings = new ArrayList<>(checkSoftConstraints(session, blockSlot));
        if (session.getType() == 'T') {
            for (Session other : session.getCourse().getSessions()) {
                if (other.getType() == 'L' && other.isScheduled()) {
                    for (String w : checkSoftConstraints(other, other.getAssignedSlot())) {
                        if (w.contains("SC-01") && !warnings.contains(w)) {
                            warnings.add(w);
                        }
                    }
                }
            }
        }

        int year = session.getCourse().getYear();
        String day = blockSlot.getDay();
        List<Session> daySessions = new ArrayList<>();
        for (Session s : timetable.getScheduledSessions()) {
            if (s.getCourse().getYear() == year && s.getAssignedSlot().getDay().equalsIgnoreCase(day)) {
                daySessions.add(s);
            }
        }
        daySessions.sort((a, b) -> Integer.compare(
                a.getAssignedSlot().getStartHour(), b.getAssignedSlot().getStartHour()));
        for (int i = 1; i < daySessions.size(); i++) {
            int prevEnd = daySessions.get(i - 1).getAssignedSlot().getEndHour();
            int nextStart = daySessions.get(i).getAssignedSlot().getStartHour();
            if (nextStart > prevEnd) {
                warnings.add("[WARNING] SC-03: Year " + year + " has a " + (nextStart - prevEnd)
                        + "-hour gap on " + day + " ("
                        + String.format("%02d:00-%02d:00", prevEnd, nextStart) + ").");
            }
        }
        return warnings;
    }

    private boolean hasLabFirstRequest(String courseCode) {
        for (SpecialRequest req : requests) {
            if (req.getCourseCode().equalsIgnoreCase(courseCode)
                    && "LAB_FIRST".equalsIgnoreCase(req.getRequestType())) {
                return true;
            }
        }
        return false;
    }

    private int dayIndex(String day) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(day)) {
                return i;
            }
        }
        return DAYS.length;
    }

    private Course findCourseByCode(String courseCode) {
        if (courseCode == null) {
            return null;
        }
        for (Course c : courses) {
            if (c.getCode().equalsIgnoreCase(courseCode)) {
                return c;
            }
        }
        return null;
    }

    public Room findRoomById(String roomId) {
        if (roomId == null) {
            return null;
        }
        for (Room r : rooms) {
            if (r.getId().equalsIgnoreCase(roomId)) {
                return r;
            }
        }
        return null;
    }

    private Session selectFixedSession(Course course) {
        for (Session s : course.getSessions()) {
            if (s.getType() == 'T') {
                return s;
            }
        }
        return course.getSessions().isEmpty() ? null : course.getSessions().get(0);
    }

    private List<Room> getOrderedRoomsForSession(Session session) {
        List<Room> ordered = new ArrayList<>(rooms);
        Room preferredRoom = null;

        for (SpecialRequest req : requests) {
            if (!req.isMandatory()
                    && req.getCourseCode().equalsIgnoreCase(session.getCourse().getCode())
                    && isRoomRequest(req)
                    && req.getRequiredRoomId() != null) {
                Room candidate = findRoomById(req.getRequiredRoomId());
                if (candidate != null && roomTypeMatchesSession(candidate, session)) {
                    preferredRoom = candidate;
                    break;
                }
            }
        }

        if (preferredRoom != null && ordered.remove(preferredRoom)) {
            ordered.add(0, preferredRoom);
        }
        return ordered;
    }

    private boolean roomTypeMatchesSession(Room room, Session session) {
        if (room == null || session == null) {
            return false;
        }
        if (session.getType() == 'T') {
            return room.getType().equalsIgnoreCase("Classroom");
        }
        if (session.getType() == 'L') {
            return room.getType().equalsIgnoreCase("Laboratory");
        }
        return false;
    }

    private boolean isFixedRequest(SpecialRequest req) {
        if (req == null || req.getRequestType() == null) {
            return false;
        }
        String type = req.getRequestType();
        return type.equalsIgnoreCase("FIXED") || type.equalsIgnoreCase("FIXED_TIME");
    }

    private boolean isRoomRequest(SpecialRequest req) {
        if (req == null || req.getRequestType() == null) {
            return false;
        }
        String type = req.getRequestType();
        return type.equalsIgnoreCase("ROOM") || type.equalsIgnoreCase("SPECIFIC_ROOM");
    }

    private boolean isValidDay(String day) {
        if (day == null) {
            return false;
        }
        for (String valid : DAYS) {
            if (valid.equalsIgnoreCase(day.trim())) {
                return true;
            }
        }
        return false;
    }

    private String buildNoRoomReason(Session session) {
        String expectedType = session.getType() == 'T' ? "Classroom" : "Laboratory";
        int students = session.getCourse().getStudents();
        int maxCap = 0;
        for (Room room : rooms) {
            if (room.getType().equalsIgnoreCase(expectedType) && room.getCapacity() > maxCap) {
                maxCap = room.getCapacity();
            }
        }
        if (maxCap == 0) {
            return "No " + expectedType + " exists in room list for " + students + " students.";
        }
        return "No suitable " + expectedType + " with capacity >= " + students
                + " (max available: " + maxCap + ").";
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

    public List<Session> getNoRoomSessions() {
        List<Session> result = new ArrayList<>();
        for (Session s : unscheduledSessions) {
            if ("NO ROOM".equalsIgnoreCase(s.getProblemType())) {
                result.add(s);
            }
        }
        return result;
    }

    public TimeSlot findSuggestedSlot(Session session) {
        if (session == null || session.getCourse() == null) {
            return null;
        }
        Course course = session.getCourse();
        Instructor instructor = course.getInstructor();
        int hours = session.getHours();

        for (String day : DAYS) {
            for (int start = WORK_START_HOUR; start <= WORK_END_HOUR - hours; start++) {
                TimeSlot candidate = new TimeSlot(day, start, start + hours);
                if (!timetable.isYearGroupFree(course.getYear(), candidate, hours)) {
                    continue;
                }
                if (instructor != null) {
                    if (!instructor.isAvailable(candidate)
                            || !timetable.isInstructorFree(instructor, candidate, hours)) {
                        continue;
                    }
                }
                return candidate;
            }
        }
        return null;
    }

    public String buildClassroomRequestEmail(Session session, TimeSlot suggestedSlot) {
        Course course = session.getCourse();
        String sessionType = session.getType() == 'L' ? "Laboratory" : "Theory";
        String roomType = session.getType() == 'L' ? "Laboratory" : "Classroom";
        String preferredTime = suggestedSlot != null ? suggestedSlot.toString() : "To be arranged";

        StringBuilder sb = new StringBuilder();
        sb.append("Subject: Classroom Request - ").append(course.getCode()).append("\n\n");
        sb.append("Dear Student Affairs Office,\n\n");
        sb.append("We are preparing the department course timetable for the upcoming semester.\n");
        sb.append("A suitable room could not be assigned for the following session:\n\n");
        sb.append("Course: ").append(course.getCode()).append(" - ").append(course.getTitle())
                .append(" (").append(sessionType).append(")\n");
        sb.append("Number of Students: ").append(course.getStudents()).append("\n");
        sb.append("Required Room Type: ").append(roomType).append("\n");
        sb.append("Preferred Time: ").append(preferredTime).append("\n\n");
        sb.append("We kindly request your assistance in identifying an available room\n");
        sb.append("that meets these requirements.\n\n");
        sb.append("Best regards,\n");
        sb.append("Department Timetable Coordinator");
        return sb.toString();
    }

    public boolean generateClassroomRequestEmail(Session session, String outputPath) {
        if (session == null || outputPath == null || outputPath.isEmpty()) {
            return false;
        }
        File outFile = new File(outputPath);
        File parent = outFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        TimeSlot suggested = findSuggestedSlot(session);
        String emailText = buildClassroomRequestEmail(session, suggested);
        try (PrintWriter writer = new PrintWriter(new FileWriter(outFile))) {
            writer.println(emailText);
            return true;
        } catch (IOException e) {
            System.out.println("Error saving email draft to " + outputPath + ": " + e.getMessage());
            return false;
        }
    }

    public List<Session> getUnscheduledSessions() {
        return unscheduledSessions;
    }
}

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        Scheduler scheduler = new Scheduler();
        int choice = -1;

        while (choice != 0) {
            printMenu();
            if (!in.hasNextLine()) {
                break;
            }
            String line = in.nextLine().trim();
            try {
                choice = Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number from the menu.");
                continue;
            }

            switch (choice) {
                case 1 -> scheduler.loadAllData();
                case 2 -> scheduler.generateTimetable();
                case 3 -> showYearTimetable(in, scheduler);
                case 4 -> scheduler.getTimetable().printAllScheduledSessions();
                case 5 -> showUnscheduledAndWarnings(scheduler);
                case 6 -> modifyAssignmentMenu(in, scheduler);
                case 7 -> classroomRequestMenu(in, scheduler);
                case 8 -> saveTimetableMenu(scheduler);
                case 0 -> System.out.println("Goodbye.");
                default -> System.out.println("Unknown option: " + choice);
            }
        }
    }

    private static void showYearTimetable(Scanner in, Scheduler scheduler) {
        if (scheduler.getTimetable().getScheduledSessions().isEmpty()
                && scheduler.getUnscheduledSessions().isEmpty()) {
            System.out.println("Please generate the timetable first (option 2).");
            return;
        }

        System.out.print("Enter year group (1-4): ");
        if (!in.hasNextLine()) {
            return;
        }
        String input = in.nextLine().trim();
        int year;
        try {
            year = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("Invalid year group \"" + input + "\". Please enter a number between 1 and 4.");
            return;
        }
        if (year < 1 || year > 4) {
            System.out.println("Year group " + year + " does not exist. Please enter a number between 1 and 4.");
            return;
        }
        scheduler.getTimetable().printYearGroupTimetable(year);
    }

    private static void showUnscheduledAndWarnings(Scheduler scheduler) {
        if (scheduler.getTimetable().getScheduledSessions().isEmpty()
                && scheduler.getUnscheduledSessions().isEmpty()) {
            System.out.println("Please generate the timetable first (option 2).");
            return;
        }
        scheduler.getTimetable().printUnscheduledAndWarnings();
    }

    private static void modifyAssignmentMenu(Scanner in, Scheduler scheduler) {
        if (scheduler.getTimetable().getScheduledSessions().isEmpty()
                && scheduler.getUnscheduledSessions().isEmpty()) {
            System.out.println("Please generate the timetable first (option 2).");
            return;
        }

        System.out.println("=== MODIFY / REMOVE AN ASSIGNMENT ===");
        printSessionNameList("Scheduled", scheduler.getTimetable().getScheduledSessions());
        printSessionNameList("Unscheduled", scheduler.getTimetable().getUnscheduledSessions());

        System.out.print("Enter session name (e.g. SENG203-L): ");
        if (!in.hasNextLine()) {
            return;
        }
        String sessionName = in.nextLine().trim();
        Session session = scheduler.findSessionByName(sessionName);
        if (session == null) {
            System.out.println("Session \"" + sessionName + "\" not found.");
            return;
        }

        if (session.isScheduled()) {
            System.out.println("Current: " + session.getName() + " -> " + session.getAssignedSlot()
                    + " | Room: " + session.getAssignedRoom().getId());
        } else {
            System.out.println("Current: " + session.getName() + " -> Unscheduled");
        }

        System.out.println(" 1. Move / assign to new slot and room");
        System.out.println(" 2. Remove assignment");
        System.out.println(" 0. Cancel");
        System.out.print("Select an option: ");
        if (!in.hasNextLine()) {
            return;
        }
        String actionInput = in.nextLine().trim();
        int action;
        try {
            action = Integer.parseInt(actionInput);
        } catch (NumberFormatException e) {
            System.out.println("Please enter 1, 2 or 0.");
            return;
        }

        if (action == 0) {
            System.out.println("Cancelled.");
            return;
        }
        if (action == 2) {
            if (!session.isScheduled()) {
                System.out.println(session.getName() + " is not scheduled.");
                return;
            }
            if (scheduler.removeAssignment(session.getName())) {
                System.out.println("[OK] Removed assignment for " + session.getName() + ".");
            }
            return;
        }
        if (action != 1) {
            System.out.println("Unknown option: " + action);
            return;
        }

        while (true) {
            System.out.print("New day (Mon-Fri): ");
            if (!in.hasNextLine()) {
                return;
            }
            String day = DataLoader.normalizeDay(in.nextLine().trim());
            if (day == null) {
                System.out.println("Invalid day. Use Mon, Tue, Wed, Thu or Fri.");
                if (!askRetry(in)) {
                    return;
                }
                continue;
            }

            System.out.print("New start time (9-16, e.g. 15 or 15:00): ");
            if (!in.hasNextLine()) {
                return;
            }
            int startHour = parseStartHour(in.nextLine().trim());
            if (startHour < 9 || startHour > 16) {
                System.out.println("Invalid start time. Enter an hour between 9 and 16 (e.g. 15 or 15:00).");
                if (!askRetry(in)) {
                    return;
                }
                continue;
            }

            System.out.print("New room (e.g. B202): ");
            if (!in.hasNextLine()) {
                return;
            }
            String roomId = in.nextLine().trim();
            Room newRoom = scheduler.findRoomById(roomId);
            if (newRoom == null) {
                System.out.println("Room \"" + roomId + "\" not found.");
                if (!askRetry(in)) {
                    return;
                }
                continue;
            }

            TimeSlot newSlot = new TimeSlot(day, startHour, startHour + session.getHours());
            if (scheduler.modifyAssignment(session.getName(), newSlot, newRoom, in)) {
                System.out.println("[OK] " + session.getName() + " -> " + session.getAssignedSlot()
                        + " | Room: " + newRoom.getId());
                return;
            }
            if (!askRetry(in)) {
                return;
            }
        }
    }

    private static void classroomRequestMenu(Scanner in, Scheduler scheduler) {
        if (scheduler.getTimetable().getScheduledSessions().isEmpty()
                && scheduler.getUnscheduledSessions().isEmpty()) {
            System.out.println("Please generate the timetable first (option 2).");
            return;
        }

        java.util.List<Session> noRoomSessions = scheduler.getNoRoomSessions();
        if (noRoomSessions.isEmpty()) {
            System.out.println("No sessions are unassigned due to room shortages.");
            return;
        }

        System.out.println("=== CLASSROOM REQUEST ===");
        System.out.println("Sessions without a suitable room:");
        for (int i = 0; i < noRoomSessions.size(); i++) {
            Session s = noRoomSessions.get(i);
            String roomType = s.getType() == 'L' ? "Laboratory" : "Classroom";
            System.out.println("  " + (i + 1) + ". " + s.getName()
                    + " (Year " + s.getCourse().getYear()
                    + ", " + s.getCourse().getStudents() + " students, "
                    + roomType + ", " + s.getHours() + " h)");
        }
        System.out.println("  0. Cancel");
        System.out.print("Select a session: ");
        if (!in.hasNextLine()) {
            return;
        }
        String input = in.nextLine().trim();
        int selection;
        try {
            selection = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("Invalid selection. Please enter a number.");
            return;
        }

        if (selection == 0) {
            System.out.println("Cancelled.");
            return;
        }
        if (selection < 1 || selection > noRoomSessions.size()) {
            System.out.println("Invalid selection: " + selection);
            return;
        }

        Session chosen = noRoomSessions.get(selection - 1);
        TimeSlot suggested = scheduler.findSuggestedSlot(chosen);
        if (suggested != null) {
            System.out.println("Suggested time (year group and instructor both free): " + suggested);
        } else {
            System.out.println("Suggested time: No common free slot found.");
        }

        String draft = scheduler.buildClassroomRequestEmail(chosen, suggested);
        System.out.println("------------------- EMAIL DRAFT -------------------");
        System.out.println(draft);
        System.out.println("---------------------------------------------------");

        System.out.print("Save this email to a file? (y/n): ");
        if (in.hasNextLine() && in.nextLine().trim().equalsIgnoreCase("y")) {
            int sameCourseCount = 0;
            for (Session s : noRoomSessions) {
                if (s.getCourse().getCode().equalsIgnoreCase(chosen.getCourse().getCode())) {
                    sameCourseCount++;
                }
            }
            String code = chosen.getCourse().getCode();
            String filePath = sameCourseCount > 1
                    ? "output/classroom_request_" + code + "-" + chosen.getType() + ".txt"
                    : "output/classroom_request_" + code + ".txt";
            if (scheduler.generateClassroomRequestEmail(chosen, filePath)) {
                System.out.println("Saved to " + filePath);
            }
        }
    }

    private static void saveTimetableMenu(Scheduler scheduler) {
        if (scheduler.getTimetable().getScheduledSessions().isEmpty()
                && scheduler.getUnscheduledSessions().isEmpty()) {
            System.out.println("Please generate the timetable first (option 2).");
            return;
        }
        String filePath = "output/timetable.txt";
        if (scheduler.getTimetable().saveToFile(filePath)) {
            System.out.println("Timetable saved to " + filePath);
        }
    }

    private static void printSessionNameList(String label, java.util.List<Session> sessions) {
        if (sessions.isEmpty()) {
            System.out.println(label + ": None");
            return;
        }
        StringBuilder sb = new StringBuilder(label + ": ");
        for (int i = 0; i < sessions.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(sessions.get(i).getName());
        }
        System.out.println(sb);
    }

    private static int parseStartHour(String text) {
        if (text == null || text.isEmpty()) {
            return -1;
        }
        try {
            if (text.contains(":")) {
                String[] parts = text.split(":");
                if (parts.length != 2 || Integer.parseInt(parts[1].trim()) != 0) {
                    return -1;
                }
                return Integer.parseInt(parts[0].trim());
            }
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static boolean askRetry(Scanner in) {
        System.out.print("Try another option? (y/n): ");
        return in.hasNextLine() && in.nextLine().trim().equalsIgnoreCase("y");
    }

    private static void printMenu() {
        System.out.println("==================================================");
        System.out.println(" DEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM");
        System.out.println(" Software Engineering Department");
        System.out.println("==================================================");
        System.out.println(" 1. Load input data");
        System.out.println(" 2. Generate timetable automatically");
        System.out.println(" 3. View timetable by year group");
        System.out.println(" 4. View all scheduled sessions");
        System.out.println(" 5. View unscheduled sessions and warnings");
        System.out.println(" 6. Modify / remove an assignment");
        System.out.println(" 7. Generate classroom request email");
        System.out.println(" 8. Save timetable to file");
        System.out.println(" 0. Exit");
        System.out.println("--------------------------------------------------");
        System.out.print("Select an option: ");
    }
}

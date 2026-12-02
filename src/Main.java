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
                case 6 -> System.out.println("Modify / remove an assignment: not implemented yet.");
                case 7 -> System.out.println("Generate classroom request email: not implemented yet.");
                case 8 -> System.out.println("Save timetable to file: not implemented yet.");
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

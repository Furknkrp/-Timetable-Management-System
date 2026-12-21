import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DataLoader {
    private List<String> warningLogs;

    public DataLoader() {
        this.warningLogs = new ArrayList<>();
    }

    public List<String> getWarningLogs() {
        return warningLogs;
    }

    public void clearWarnings() {
        warningLogs.clear();
    }

    public List<Instructor> loadInstructors(String path) {
        List<Instructor> instructors = new ArrayList<>();
        File file = new File(path);
        if (!file.exists()) {
            warningLogs.add(file.getName() + ": file not found -> check data/ folder");
            return instructors;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (lineNum == 1 && trimmed.toLowerCase(java.util.Locale.ROOT).startsWith("instructorid")) {
                    continue;
                }

                String[] parts = trimmed.split(",");
                if (parts.length < 2) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": incomplete record -> record skipped");
                    continue;
                }

                String id = parts[0].trim();
                String name = parts[1].trim();
                String unavailRaw = parts.length >= 3 ? parts[2].trim() : "NONE";
                String prefRaw = parts.length >= 4 ? parts[3].trim() : "NONE";

                if (id.isEmpty() || name.isEmpty()) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": missing id or name -> record skipped");
                    continue;
                }
                if (hasInstructorId(instructors, id)) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": duplicate instructor id \"" + id + "\" -> record skipped");
                    continue;
                }

                Instructor instructor = new Instructor(id, name, prefRaw);
                if (!unavailRaw.isEmpty() && !unavailRaw.equalsIgnoreCase("NONE")) {
                    String[] slotTokens = unavailRaw.split(";");
                    for (String token : slotTokens) {
                        TimeSlot slot = parseTimeSlotRange(token.trim());
                        if (slot != null) {
                            instructor.addUnavailableSlot(slot);
                        } else {
                            warningLogs.add(file.getName() + ", line " + lineNum + ": invalid time slot \"" + token.trim() + "\" -> slot ignored");
                        }
                    }
                }
                instructors.add(instructor);
            }
        } catch (IOException e) {
            warningLogs.add(file.getName() + ": error reading file (" + e.getMessage() + ")");
        }
        return instructors;
    }

    public List<Room> loadRooms(String path) {
        List<Room> rooms = new ArrayList<>();
        File file = new File(path);
        if (!file.exists()) {
            warningLogs.add(file.getName() + ": file not found -> check data/ folder");
            return rooms;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (lineNum == 1 && trimmed.toLowerCase(java.util.Locale.ROOT).startsWith("roomid")) {
                    continue;
                }

                String[] parts = trimmed.split(",");
                if (parts.length < 3) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": incomplete record -> record skipped");
                    continue;
                }

                String id = parts[0].trim();
                String type = parts[1].trim();
                String capStr = parts[2].trim();
                String unavailRaw = parts.length >= 4 ? parts[3].trim() : "NONE";

                if (id.isEmpty()) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": missing room id -> record skipped");
                    continue;
                }
                if (hasRoomId(rooms, id)) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": duplicate room id \"" + id + "\" -> record skipped");
                    continue;
                }

                if (!type.equalsIgnoreCase("Classroom") && !type.equalsIgnoreCase("Laboratory")) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": invalid room type \"" + type + "\" -> record skipped");
                    continue;
                }

                int capacity;
                try {
                    capacity = Integer.parseInt(capStr);
                } catch (NumberFormatException e) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": invalid value \"" + capStr + "\" for capacity -> record skipped");
                    continue;
                }

                if (capacity <= 0) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": capacity must be > 0 -> record skipped");
                    continue;
                }

                Room room = new Room(id, type, capacity);
                if (!unavailRaw.isEmpty() && !unavailRaw.equalsIgnoreCase("NONE")) {
                    String[] slotTokens = unavailRaw.split(";");
                    for (String token : slotTokens) {
                        TimeSlot slot = parseTimeSlotRange(token.trim());
                        if (slot != null) {
                            room.addUnavailableSlot(slot);
                        } else {
                            warningLogs.add(file.getName() + ", line " + lineNum + ": invalid time slot \"" + token.trim() + "\" -> slot ignored");
                        }
                    }
                }
                rooms.add(room);
            }
        } catch (IOException e) {
            warningLogs.add(file.getName() + ": error reading file (" + e.getMessage() + ")");
        }
        return rooms;
    }

    public List<Course> loadCourses(String path, List<Instructor> instructors) {
        List<Course> courses = new ArrayList<>();
        File file = new File(path);
        if (!file.exists()) {
            warningLogs.add(file.getName() + ": file not found -> check data/ folder");
            return courses;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (lineNum == 1 && trimmed.toLowerCase().startsWith("code")) {
                    continue;
                }

                String[] parts = trimmed.split(",");
                if (parts.length < 7) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": incomplete record -> record skipped");
                    continue;
                }

                String code = parts[0].trim();
                String title = parts[1].trim();
                String yearStr = parts[2].trim();
                String instructorId = parts[3].trim();
                String theoryStr = parts[4].trim();
                String labStr = parts[5].trim();
                String studentsStr = parts[6].trim();

                if (code.isEmpty() || title.isEmpty()) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": missing code or title -> record skipped");
                    continue;
                }
                if (hasCourseCode(courses, code)) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": duplicate course code \"" + code + "\" -> record skipped");
                    continue;
                }

                int year;
                try {
                    year = Integer.parseInt(yearStr);
                } catch (NumberFormatException e) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": invalid value \"" + yearStr + "\" for year -> record skipped");
                    continue;
                }
                if (year < 1 || year > 4) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": year \"" + year + "\" out of range (1-4) -> record skipped");
                    continue;
                }

                int theoryHours;
                try {
                    theoryHours = Integer.parseInt(theoryStr);
                } catch (NumberFormatException e) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": invalid value \"" + theoryStr + "\" for theory hours -> record skipped");
                    continue;
                }

                int labHours;
                try {
                    labHours = Integer.parseInt(labStr);
                } catch (NumberFormatException e) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": invalid value \"" + labStr + "\" for lab hours -> record skipped");
                    continue;
                }

                int students;
                try {
                    students = Integer.parseInt(studentsStr);
                } catch (NumberFormatException e) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": invalid value \"" + studentsStr + "\" for students -> record skipped");
                    continue;
                }

                if (theoryHours < 0 || labHours < 0 || students <= 0) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": negative hours or non-positive students -> record skipped");
                    continue;
                }
                if (theoryHours == 0 && labHours == 0) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": theory and lab hours cannot both be 0 -> record skipped");
                    continue;
                }

                Instructor matchedInstructor = null;
                if (instructors != null && !instructors.isEmpty()) {
                    for (Instructor ins : instructors) {
                        if (ins.getId().equalsIgnoreCase(instructorId)) {
                            matchedInstructor = ins;
                            break;
                        }
                    }
                    if (matchedInstructor == null) {
                        warningLogs.add(file.getName() + ", line " + lineNum + ": instructor \"" + instructorId + "\" not found -> record skipped");
                        continue;
                    }
                }

                Course course = new Course(code, title, year, instructorId, theoryHours, labHours, students);
                course.setInstructor(matchedInstructor);
                courses.add(course);
            }
        } catch (IOException e) {
            warningLogs.add(file.getName() + ": error reading file (" + e.getMessage() + ")");
        }
        return courses;
    }

    public List<SpecialRequest> loadRequests(String path, List<Course> courses, List<Room> rooms) {
        List<SpecialRequest> requests = new ArrayList<>();
        File file = new File(path);
        if (!file.exists()) {
            warningLogs.add(file.getName() + ": file not found -> check data/ folder");
            return requests;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (lineNum == 1 && trimmed.toLowerCase().startsWith("coursecode")) {
                    continue;
                }

                String[] parts = trimmed.split(",");
                if (parts.length < 3) {
                    warningLogs.add(file.getName() + ", line " + lineNum + ": incomplete record -> request ignored");
                    continue;
                }

                String courseCode = parts[0].trim();
                String reqType = parts[1].trim().toUpperCase();
                String details = parts[2].trim();
                String priorityStr = parts.length >= 4 ? parts[3].trim().toUpperCase() : "";

                boolean mandatory;
                if (priorityStr.equals("PREFERRED")) {
                    mandatory = false;
                } else if (priorityStr.equals("MANDATORY")) {
                    mandatory = true;
                } else {
                    mandatory = !reqType.equals("LAB_FIRST");
                }

                if (courses != null && !courses.isEmpty()) {
                    boolean foundCourse = false;
                    for (Course c : courses) {
                        if (c.getCode().equalsIgnoreCase(courseCode)) {
                            foundCourse = true;
                            break;
                        }
                    }
                    if (!foundCourse) {
                        warningLogs.add(file.getName() + ", line " + lineNum + ": course \"" + courseCode + "\" not found -> request ignored");
                        continue;
                    }
                }

                TimeSlot fixedSlot = null;
                int fixedDuration = 0;
                String requiredRoomId = null;

                if (reqType.equals("FIXED") || reqType.equals("FIXED_TIME")) {
                    fixedSlot = parseTimeSlotRange(details);
                    if (fixedSlot == null) {
                        warningLogs.add(file.getName() + ", line " + lineNum + ": invalid fixed slot \"" + details + "\" -> request ignored");
                        continue;
                    }
                    fixedDuration = fixedSlot.getEndHour() - fixedSlot.getStartHour();
                } else if (reqType.equals("ROOM") || reqType.equals("SPECIFIC_ROOM")) {
                    requiredRoomId = details;
                    if (rooms != null && !rooms.isEmpty()) {
                        boolean foundRoom = false;
                        for (Room r : rooms) {
                            if (r.getId().equalsIgnoreCase(requiredRoomId)) {
                                foundRoom = true;
                                break;
                            }
                        }
                        if (!foundRoom) {
                            warningLogs.add(file.getName() + ", line " + lineNum + ": room \"" + requiredRoomId + "\" not found -> request ignored");
                            continue;
                        }
                    }
                }

                requests.add(new SpecialRequest(courseCode, reqType, details, mandatory, fixedSlot, fixedDuration, requiredRoomId));
            }
        } catch (IOException e) {
            warningLogs.add(file.getName() + ": error reading file (" + e.getMessage() + ")");
        }
        return requests;
    }

    public static TimeSlot parseTimeSlotRange(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            int colonIdx = text.indexOf(':');
            if (colonIdx < 0) {
                return null;
            }
            String dayRaw = text.substring(0, colonIdx).trim();
            String day = normalizeDay(dayRaw);
            if (day == null) {
                return null;
            }
            String rangePart = text.substring(colonIdx + 1).trim();
            String[] times = rangePart.split("-");
            if (times.length != 2) {
                return null;
            }
            int startHour = parseHour(times[0].trim());
            int endHour = parseHour(times[1].trim());
            if (endHour <= startHour) {
                return null;
            }
            return new TimeSlot(day, startHour, endHour);
        } catch (Exception e) {
            return null;
        }
    }

    private static int parseHour(String timeToken) {
        int colon = timeToken.indexOf(':');
        if (colon >= 0) {
            return Integer.parseInt(timeToken.substring(0, colon).trim());
        }
        return Integer.parseInt(timeToken.trim());
    }

    private boolean hasInstructorId(List<Instructor> instructors, String id) {
        for (Instructor ins : instructors) {
            if (ins.getId().equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasRoomId(List<Room> rooms, String id) {
        for (Room r : rooms) {
            if (r.getId().equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasCourseCode(List<Course> courses, String code) {
        for (Course c : courses) {
            if (c.getCode().equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }

    public static String normalizeDay(String raw) {
        if (raw == null) return null;
        String up = raw.trim().toUpperCase();
        if (up.startsWith("MON")) return "Mon";
        if (up.startsWith("TUE")) return "Tue";
        if (up.startsWith("WED")) return "Wed";
        if (up.startsWith("THU")) return "Thu";
        if (up.startsWith("FRI")) return "Fri";
        return null;
    }
}

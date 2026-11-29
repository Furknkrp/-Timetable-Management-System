public class SpecialRequest {
    private String courseCode;
    private String requestType; // "FIXED", "ROOM", "LAB_FIRST"
    private String details;
    private boolean mandatory;
    private TimeSlot fixedSlot;
    private int fixedDuration;
    private String requiredRoomId;

    public SpecialRequest(String courseCode, String requestType, String details, boolean mandatory,
                          TimeSlot fixedSlot, int fixedDuration, String requiredRoomId) {
        this.courseCode = courseCode;
        this.requestType = requestType;
        this.details = details;
        this.mandatory = mandatory;
        this.fixedSlot = fixedSlot;
        this.fixedDuration = fixedDuration;
        this.requiredRoomId = requiredRoomId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getRequestType() {
        return requestType;
    }

    public String getDetails() {
        return details;
    }

    public boolean isMandatory() {
        return mandatory;
    }

    public TimeSlot getFixedSlot() {
        return fixedSlot;
    }

    public int getFixedDuration() {
        return fixedDuration;
    }

    public String getRequiredRoomId() {
        return requiredRoomId;
    }
}

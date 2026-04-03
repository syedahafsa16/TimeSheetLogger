package model;

import javafx.beans.property.SimpleStringProperty;

public class TimeLog {
    private final SimpleStringProperty date;
    private final SimpleStringProperty checkIn;
    private final SimpleStringProperty checkOut;
    private final SimpleStringProperty duration;
    private final SimpleStringProperty projectName; // New Field

    public TimeLog(String date, String checkIn, String checkOut, String duration, String projectName) {
        this.date = new SimpleStringProperty(date);
        this.checkIn = new SimpleStringProperty(checkIn);
        this.checkOut = new SimpleStringProperty(checkOut);
        this.duration = new SimpleStringProperty(duration);
        this.projectName = new SimpleStringProperty(projectName);
    }

    public String getDate() { return date.get(); }
    public String getCheckIn() { return checkIn.get(); }
    public String getCheckOut() { return checkOut.get(); }
    public String getDuration() { return duration.get(); }
    public String getProjectName() { return projectName.get(); }
}
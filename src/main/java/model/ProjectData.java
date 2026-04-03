package model; // Ensure this matches your actual package name

import javafx.beans.property.*;

public class ProjectData {
    private final StringProperty projectName;
    private final DoubleProperty totalHours;

    public ProjectData(String projectName, double totalHours) {
        this.projectName = new SimpleStringProperty(projectName);
        this.totalHours = new SimpleDoubleProperty(totalHours);
    }

    // Properties (Needed for TableView to auto-sync)
    public StringProperty projectNameProperty() { return projectName; }
    public DoubleProperty totalHoursProperty() { return totalHours; }

    // Standard Getters
    public String getProjectName() { return projectName.get(); }
    public double getTotalHours() { return totalHours.get(); }
}

package model;

public class AdminTimeLog {

    private String employeeId;
    private String employeeName;
    private String date;
    private String checkIn;
    private String checkOut;
    private String duration;

    public AdminTimeLog(String employeeId,String employeeName,String date,
                        String checkIn,String checkOut,String duration){

        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.date = date;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.duration = duration;
    }

    public String getEmployeeId(){ return employeeId; }
    public String getEmployeeName(){ return employeeName; }
    public String getDate(){ return date; }
    public String getCheckIn(){ return checkIn; }
    public String getCheckOut(){ return checkOut; }
    public String getDuration(){ return duration; }

}
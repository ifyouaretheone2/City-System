package model;

public class Project {
    public int id;
    public String name;
    public String description;
    public String status;
    public String level;
    public String startDate;
    public String endDate;

    public Project(int id, String name, String description, String status, String level, String startDate, String endDate) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.status = status;
        this.level = level;
        this.startDate = startDate;
        this.endDate = endDate;
    }
}

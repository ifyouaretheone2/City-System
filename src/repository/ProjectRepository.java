package repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import model.Project;

public class ProjectRepository {
    private static final List<Project> PROJECTS = new ArrayList<>();
    private static final AtomicInteger ID_SEQ = new AtomicInteger(1001);

    public static int getNextId() {
        return ID_SEQ.getAndIncrement();
    }

    public static List<Project> findAll() {
        synchronized (PROJECTS) {
            List<Project> copy = new ArrayList<>(PROJECTS);
            copy.sort(Comparator.comparingInt(p -> p.id));
            return copy;
        }
    }

    public static void save(Project project) {
        synchronized (PROJECTS) {
            PROJECTS.add(project);
        }
    }

    public static boolean update(int id, Project updated) {
        synchronized (PROJECTS) {
            for (Project p : PROJECTS) {
                if (p.id == id) {
                    if (updated.name != null) {
                        p.name = updated.name;
                    }
                    if (updated.description != null) {
                        p.description = updated.description;
                    }
                    if (updated.status != null) {
                        p.status = updated.status;
                    }
                    if (updated.level != null) {
                        p.level = updated.level;
                    }
                    if (updated.startDate != null) {
                        p.startDate = updated.startDate;
                    }
                    if (updated.endDate != null) {
                        p.endDate = updated.endDate;
                    }
                    return true;
                }
            }
        }
        return false;
    }

    public static Project findById(int id) {
        synchronized (PROJECTS) {
            for (Project p : PROJECTS) {
                if (p.id == id) {
                    return new Project(p.id, p.name, p.description, p.status, p.level, p.startDate, p.endDate);
                }
            }
        }
        return null;
    }

    public static boolean delete(int id) {
        synchronized (PROJECTS) {
            return PROJECTS.removeIf(p -> p.id == id);
        }
    }
}

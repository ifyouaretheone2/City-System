package repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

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

    public static PageResult findByFilter(FilterParams params) {
        synchronized (PROJECTS) {
            List<Project> result = PROJECTS.stream()
                .filter(p -> matchesKeyword(p, params.keyword))
                .filter(p -> matchesStatus(p, params.status))
                .filter(p -> matchesLevel(p, params.level))
                .filter(p -> matchesDateRange(p, params.startDateFrom, params.startDateTo))
                .collect(Collectors.toList());

            List<Project> sorted = sortList(result, params.sortBy, params.sortDir);

            int total = sorted.size();
            int page = params.page <= 0 ? 1 : params.page;
            int pageSize = params.pageSize <= 0 ? 10 : params.pageSize;
            int totalPages = total > 0 ? (total + pageSize - 1) / pageSize : 1;

            if (total > 0 && page > totalPages) {
                page = totalPages;
            }

            int fromIndex = (page - 1) * pageSize;
            int toIndex = Math.min(fromIndex + pageSize, total);

            List<Project> pageData = fromIndex < toIndex 
                ? new ArrayList<>(sorted.subList(fromIndex, toIndex)) 
                : new ArrayList<>();

            return new PageResult(pageData, total, page, pageSize, totalPages);
        }
    }

    private static boolean matchesKeyword(Project p, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String lower = keyword.toLowerCase();
        return p.name.toLowerCase().contains(lower) 
            || p.description.toLowerCase().contains(lower);
    }

    private static boolean matchesStatus(Project p, String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        return status.equals(p.status);
    }

    private static boolean matchesLevel(Project p, String level) {
        if (level == null || level.isBlank()) {
            return true;
        }
        return level.equals(p.level);
    }

    private static boolean matchesDateRange(Project p, String from, String to) {
        if (from == null && to == null) {
            return true;
        }
        String date = p.startDate;
        if (date == null) {
            return false;
        }
        if (from != null && !from.isBlank() && date.compareTo(from) < 0) {
            return false;
        }
        if (to != null && !to.isBlank() && date.compareTo(to) > 0) {
            return false;
        }
        return true;
    }

    private static List<Project> sortList(List<Project> list, String sortBy, String sortDir) {
        List<Project> sorted = new ArrayList<>(list);
        Comparator<Project> comparator;

        if (sortBy == null) {
            sortBy = "id";
        }

        switch (sortBy) {
            case "startDate":
                comparator = Comparator.comparing(p -> p.startDate == null ? "" : p.startDate);
                break;
            case "level":
                comparator = Comparator.comparing(ProjectRepository::levelOrder);
                break;
            case "status":
                comparator = Comparator.comparing(ProjectRepository::statusOrder);
                break;
            case "id":
            default:
                comparator = Comparator.comparingInt(p -> p.id);
                break;
        }

        if ("desc".equalsIgnoreCase(sortDir)) {
            comparator = comparator.reversed();
        }

        sorted.sort(comparator);
        return sorted;
    }

    private static int levelOrder(Project p) {
        if (p.level == null) return 3;
        switch (p.level) {
            case "高": return 1;
            case "中": return 2;
            case "低": return 3;
            default: return 4;
        }
    }

    private static int statusOrder(Project p) {
        if (p.status == null) return 4;
        switch (p.status) {
            case "延期": return 1;
            case "建设中": return 2;
            case "未开始": return 3;
            case "已完成": return 4;
            default: return 5;
        }
    }

    public static class FilterParams {
        public String keyword;
        public String status;
        public String level;
        public String startDateFrom;
        public String startDateTo;
        public String sortBy;
        public String sortDir;
        public int page;
        public int pageSize;
    }

    public static class PageResult {
        public final List<Project> data;
        public final int total;
        public final int page;
        public final int pageSize;
        public final int totalPages;

        public PageResult(List<Project> data, int total, int page, int pageSize, int totalPages) {
            this.data = data;
            this.total = total;
            this.page = page;
            this.pageSize = pageSize;
            this.totalPages = totalPages;
        }
    }
}

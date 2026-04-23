package service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import model.Project;
import repository.ProjectRepository;
import util.ValidationUtil;

public class ProjectService {

    public List<Project> listAll() {
        return ProjectRepository.findAll();
    }

    public ProjectRepository.PageResult listByFilter(ProjectRepository.FilterParams params) {
        return ProjectRepository.findByFilter(params);
    }

    public Project createProject(Map<String, String> params) {
        String name = ValidationUtil.required(params, "name");
        String description = params.getOrDefault("description", "");
        String status = ValidationUtil.normalizeStatus(params.getOrDefault("status", "未开始"));
        String level = ValidationUtil.normalizeLevel(params.getOrDefault("level", "中"));
        String startDate = ValidationUtil.normalizeDate(params.getOrDefault("startDate", LocalDate.now().toString()));
        String endDate = ValidationUtil.normalizeDate(params.getOrDefault("endDate", LocalDate.now().plusMonths(2).toString()));

        Project project = new Project(
            ProjectRepository.getNextId(),
            name, description, status, level, startDate, endDate
        );
        ProjectRepository.save(project);
        return project;
    }

    public Project updateProject(int id, Map<String, String> params) {
        Project updated = new Project(id,
            params.get("name"),
            params.get("description"),
            params.containsKey("status") ? ValidationUtil.normalizeStatus(params.get("status")) : null,
            params.containsKey("level") ? ValidationUtil.normalizeLevel(params.get("level")) : null,
            params.containsKey("startDate") ? ValidationUtil.normalizeDate(params.get("startDate")) : null,
            params.containsKey("endDate") ? ValidationUtil.normalizeDate(params.get("endDate")) : null
        );

        if (ProjectRepository.update(id, updated)) {
            return ProjectRepository.findById(id);
        }
        return null;
    }

    public boolean deleteProject(int id) {
        return ProjectRepository.delete(id);
    }

    public static void seedData() {
        ProjectRepository.save(new Project(ProjectRepository.getNextId(), 
            "人民路改造", "一标段人行道与照明提升", "建设中", "高", "2026-04-01", "2026-08-30"));
        ProjectRepository.save(new Project(ProjectRepository.getNextId(), 
            "滨河街绿化", "沿街绿化带补植与灌溉升级", "未开始", "中", "2026-05-10", "2026-07-20"));
        ProjectRepository.save(new Project(ProjectRepository.getNextId(), 
            "朝阳巷排水修复", "雨季前完成排水节点整治", "延期", "高", "2026-03-15", "2026-06-15"));
    }
}

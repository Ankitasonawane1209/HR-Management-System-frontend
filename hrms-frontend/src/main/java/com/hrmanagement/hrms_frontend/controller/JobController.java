package com.hrmanagement.frontend.contgit add hrms-frontend/src/main/java/com/hrmanagement/hrms_frontend/controller/JobController.java
        git commit -m "Implemented Job Controller"roller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;

@Controller
public class JobController {

    private final RestClient restClient;

    public JobController(RestClient restClient) {
        this.restClient = restClient;
    }

    // =========================
    // JOB FORM FIELDS
    // =========================

    private List<Map<String, Object>> fields() {

        List<Map<String, Object>> fields = new ArrayList<>();

        fields.add(field("jobTitle", "Job Title", "text", true));
        fields.add(field("minSalary", "Minimum Salary", "number", true));
        fields.add(field("maxSalary", "Maximum Salary", "number", true));

        return fields;
    }

    private Map<String, Object> field(
            String name,
            String label,
            String type,
            boolean required) {

        Map<String, Object> field = new LinkedHashMap<>();

        field.put("name", name);
        field.put("label", label);
        field.put("type", type);
        field.put("required", required);
        field.put("limit", name.equals("jobTitle") ? 35 : 100);

        return field;
    }

    // =========================
    // COMMON MODEL ATTRIBUTES
    // =========================

    private void common(Model model) {

        model.addAttribute("owner", "Varun");
        model.addAttribute("title", "Jobs");
        model.addAttribute("singular", "Job");
        model.addAttribute("route", "jobs");
        model.addAttribute("fields", fields());
        model.addAttribute("displayFields", fields());
        model.addAttribute("options", Map.of());
        model.addAttribute("keys", List.of());
        model.addAttribute("linkField", "jobTitle");
        model.addAttribute("association", "Employees");
    }

    // =========================
    // LIST / SEARCH JOBS
    // =========================

    @GetMapping("/jobs")
    public String list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "") String search,
            Model model) {

        common(model);

        page = Math.max(page, 0);
        size = Math.max(1, Math.min(size, 100));
        search = search.trim();

        List<Map<String, Object>> rows = new ArrayList<>();

        int totalRecords = 0;
        int totalPages = 0;
        boolean loaded = false;

        try {

            List<Map<String, Object>> response = restClient.get()
                    .uri("/jobs")
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            List<Map<String, Object>>>() {});

            List<Map<String, Object>> jobs = new ArrayList<>();

            if (response != null) {

                for (Map<String, Object> job : response) {

                    Map<String, Object> row =
                            new LinkedHashMap<>(job);

                    Object jobId = job.get("jobId");

                    if (jobId == null) {
                        jobId = job.get("id");
                    }

                    if (jobId == null) {
                        throw new IllegalStateException(
                                "Job API response has no Job ID");
                    }

                    row.put("_key", jobId);

                    String title = String.valueOf(
                            job.getOrDefault("jobTitle", ""));

                    if (search.isBlank() ||
                            title.toLowerCase(Locale.ROOT)
                                    .contains(search.toLowerCase(Locale.ROOT))) {

                        jobs.add(row);
                    }
                }
            }

            totalRecords = jobs.size();

            totalPages = (int) Math.ceil(
                    (double) totalRecords / size);

            page = Math.min(page, Math.max(0, totalPages - 1));

            int start = page * size;
            int end = Math.min(start + size, totalRecords);

            rows.addAll(jobs.subList(start, end));

            loaded = true;

        } catch (Exception ex) {

            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Unable to fetch jobs: " + ex.getMessage());
        }

        // Pagination attributes matching EmployeeController

        model.addAttribute("rows", rows);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalRecords", totalRecords);
        model.addAttribute("size", size);
        model.addAttribute("search", search);

        // Compatibility with existing shared templates

        model.addAttribute("pageLoaded", loaded);
        model.addAttribute("pageNumber", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("totalElements", totalRecords);
        model.addAttribute("hasPrevious", page > 0);
        model.addAttribute("hasNext", page + 1 < totalPages);

        model.addAttribute("firstRecord",
                rows.isEmpty() ? 0 : page * size + 1);

        model.addAttribute("lastRecord",
                rows.isEmpty() ? 0 : page * size + rows.size());

        List<Integer> pageLinks = new ArrayList<>();

        for (int i = 0; i < totalPages; i++) {
            pageLinks.add(i);
        }

        model.addAttribute("pageLinks", pageLinks);
        model.addAttribute("pageSizes", List.of(10, 20, 50, 100));

        return "jobs/list";
    }

    // =========================
    // ADD JOB FORM
    // =========================

    @GetMapping("/jobs/add")
    public String addForm(Model model) {

        common(model);

        model.addAttribute("id", "");
        model.addAttribute(
                "record",
                new LinkedHashMap<String, Object>());

        return "jobs/form";
    }

    // =========================
    // UPDATE JOB FORM
    // =========================

    @GetMapping("/jobs/update")
    public String updateForm(
            @RequestParam(value = "id", required = false) String id,
            Model model) {

        common(model);

        if (id == null || id.isBlank()
                || "null".equalsIgnoreCase(id)) {

            model.addAttribute(
                    "errorMessage", "Job ID is missing.");

            model.addAttribute("id", "");
            model.addAttribute("record", new LinkedHashMap<>());
            model.addAttribute("formDisabled", true);

            return "jobs/form";
        }

        try {

            Map<String, Object> job = restClient.get()
                    .uri("/jobs/{id}", id)
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            Map<String, Object>>() {});

            if (job == null || job.isEmpty()) {

                throw new IllegalStateException("Job not found.");
            }

            model.addAttribute("id", id);
            model.addAttribute("record", job);

        } catch (Exception ex) {

            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Unable to load job: " + ex.getMessage());

            model.addAttribute("id", id);
            model.addAttribute("record", new LinkedHashMap<>());
            model.addAttribute("formDisabled", true);
        }

        return "jobs/form";
    }

    // =========================
    // JOB + ASSOCIATED EMPLOYEES
    // =========================

    @GetMapping("/jobs/detail")
    public String detail(
            @RequestParam(value = "id", required = false) String id,
            Model model) {

        common(model);

        model.addAttribute("record", new LinkedHashMap<>());
        model.addAttribute("related", List.of());

        model.addAttribute("relatedFields", List.of(
                field("firstName", "First Name", "text", false),
                field("lastName", "Last Name", "text", false),
                field("email", "Email", "text", false)
        ));

        if (id == null || id.isBlank()
                || "null".equalsIgnoreCase(id)) {

            model.addAttribute(
                    "errorMessage", "Job ID is missing.");

            model.addAttribute(
                    "relationMessage", "Job ID is missing.");

            return "jobs/detail";
        }

        try {

            Map<String, Object> job = restClient.get()
                    .uri("/jobs/{id}/employees", id)
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            Map<String, Object>>() {});

            if (job == null) {

                throw new IllegalStateException(
                        "Empty association response.");
            }

            Object employees = job.get("employees");

            if (!(employees instanceof List<?>)) {
                employees = job.get("employeeDetails");
            }

            if (!(employees instanceof List<?>)) {

                List<?> candidates = job.values().stream()
                        .filter(value -> value instanceof List<?>)
                        .toList();

                if (candidates.size() == 1) {
                    employees = candidates.get(0);
                }
            }

            if (!(employees instanceof List<?>)) {

                throw new IllegalStateException(
                        "Associated employee list is missing.");
            }

            model.addAttribute("id", id);
            model.addAttribute("record", job);
            model.addAttribute("related", employees);

        } catch (Exception ex) {

            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Unable to load associated employees.");

            model.addAttribute(
                    "relationMessage",
                    "Unable to load associated employees.");
        }

        return "jobs/detail";
    }

    // =========================
    // SAVE / UPDATE JOB
    // =========================

    @PostMapping("/jobs/save")
    public String save(
            @RequestParam Map<String, String> form,
            Model model) {

        common(model);

        String id = form.get("_id");

        Map<String, Object> job = new LinkedHashMap<>();

        job.put("jobTitle", form.get("jobTitle"));
        job.put("minSalary", form.get("minSalary"));
        job.put("maxSalary", form.get("maxSalary"));

        try {

            String title = form
                    .getOrDefault("jobTitle", "").trim();

            if (title.isEmpty() || title.length() > 35) {

                throw new IllegalArgumentException(
                        "Enter a valid job title.");
            }

            BigDecimal minSalary =
                    new BigDecimal(form.getOrDefault("minSalary", ""));

            BigDecimal maxSalary =
                    new BigDecimal(form.getOrDefault("maxSalary", ""));

            if (minSalary.signum() < 0
                    || maxSalary.signum() < 0
                    || minSalary.compareTo(maxSalary) > 0
                    || maxSalary.compareTo(
                    BigDecimal.valueOf(999999)) > 0
                    || minSalary.stripTrailingZeros().scale() > 0
                    || maxSalary.stripTrailingZeros().scale() > 0) {

                throw new IllegalArgumentException(
                        "Enter a valid salary range using whole numbers.");
            }

            job.put("jobTitle", title);
            job.put("minSalary", minSalary);
            job.put("maxSalary", maxSalary);

            if (id == null || id.isBlank()) {

                restClient.post()
                        .uri("/jobs")
                        .body(job)
                        .retrieve()
                        .toBodilessEntity();

            } else {

                if ("null".equalsIgnoreCase(id)) {
                    throw new IllegalArgumentException(
                            "Job ID is missing.");
                }

                restClient.put()
                        .uri("/jobs/{id}", id)
                        .body(job)
                        .retrieve()
                        .toBodilessEntity();
            }

            return "fragments/editor :: saved";

        } catch (Exception ex) {

            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Job save/update failed: " + ex.getMessage());

            model.addAttribute("id", id == null ? "" : id);
            model.addAttribute("record", job);

            return "jobs/form";
        }
    }
}
package com.hrmanagement.frontend.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EmployeeController {

    private final RestClient restClient;

    public EmployeeController(RestClient restClient) {
        this.restClient = restClient;
    }

    // =========================
    // EMPLOYEE FORM FIELDS
    // =========================

    private List<Map<String, Object>> fields() {

        List<Map<String, Object>> fields = new ArrayList<>();

        fields.add(field("firstName", "First Name", "text", true, 20));
        fields.add(field("lastName", "Last Name", "text", true, 25));
        fields.add(field("email", "Email", "email", true, 25));
        fields.add(field("phoneNumber", "Phone Number", "text", false, 20));
        fields.add(field("hireDate", "Hire Date", "date", true, 100));
        fields.add(field("jobId", "Job ID", "text", true, 10));
        fields.add(field("salary", "Salary", "decimal", true, 100));

        return fields;
    }

    private Map<String, Object> field(
            String name,
            String label,
            String type,
            boolean required,
            int limit) {

        Map<String, Object> field = new LinkedHashMap<>();

        field.put("name", name);
        field.put("label", label);
        field.put("type", type);
        field.put("required", required);
        field.put("limit", limit);

        return field;
    }

    // =========================
    // COMMON MODEL ATTRIBUTES
    // =========================

    private void common(Model model) {

        model.addAttribute("owner", "Ankita");
        model.addAttribute("title", "Employees");
        model.addAttribute("singular", "Employee");
        model.addAttribute("route", "employees");
        model.addAttribute("fields", fields());
        model.addAttribute("displayFields", fields());
        model.addAttribute("options", Map.of());
        model.addAttribute("keys", List.of());
        model.addAttribute("linkField", "firstName");
        model.addAttribute("association", "Department");
    }

    // =========================
    // COMMON EDITOR METHOD
    // =========================

    private String editor(
            Model model,
            String id,
            Map<String, Object> record,
            boolean modal) {

        common(model);

        model.addAttribute("id", id == null ? "" : id);
        model.addAttribute("record", record);

        return modal
                ? "fragments/editor :: editor"
                : "employees/form";
    }

    // =========================
    // CHECK EMPLOYEE ID
    // =========================

    private boolean invalidId(String id) {

        return id == null
                || id.isBlank()
                || "null".equalsIgnoreCase(id);
    }

    // =========================
    // LIST / SEARCH EMPLOYEES
    // =========================

    @GetMapping("/employees")
    public String list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "") String search,
            Model model) {

        common(model);

        final int requestedPage = Math.max(page, 0);
        final int requestedSize = Math.max(1, Math.min(size, 100));
        final String searchText = search == null ? "" : search.trim();

        List<Map<String, Object>> rows = new ArrayList<>();

        int currentPage = requestedPage;
        int totalPages = 0;
        int actualSize = requestedSize;
        long totalRecords = 0;

        boolean loaded = false;

        try {

            Map<String, Object> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/employees")
                            .queryParam("page", requestedPage)
                            .queryParam("size", requestedSize)
                            .queryParam("search", searchText)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            Map<String, Object>>() {});

            if (response == null) {

                throw new IllegalStateException(
                        "Empty employee API response.");
            }

            Object content = response.get("content");

            if (content instanceof List<?> employees) {

                for (Object item : employees) {

                    if (!(item instanceof Map<?, ?> employee)) {
                        continue;
                    }

                    Map<String, Object> row =
                            new LinkedHashMap<>();

                    employee.forEach((key, value) ->
                            row.put(String.valueOf(key), value));

                    Object employeeId = row.get("employeeId");

                    if (employeeId == null) {
                        employeeId = row.get("id");
                    }

                    if (employeeId == null) {

                        throw new IllegalStateException(
                                "Employee API response has no employee ID.");
                    }

                    row.put("_key", employeeId);
                    rows.add(row);
                }

            } else {

                throw new IllegalStateException(
                        "Employee API content array is missing.");
            }

            currentPage = ((Number) response
                    .getOrDefault("number", requestedPage))
                    .intValue();

            totalPages = ((Number) response
                    .getOrDefault("totalPages", 1))
                    .intValue();

            totalRecords = ((Number) response
                    .getOrDefault("totalElements", rows.size()))
                    .longValue();

            actualSize = Math.max(1, ((Number) response
                    .getOrDefault("size", requestedSize))
                    .intValue());

            loaded = true;

        } catch (Exception ex) {

            ex.printStackTrace();

            rows.clear();

            model.addAttribute(
                    "errorMessage",
                    "Unable to load employees: " + ex.getMessage());
        }

        // Employee template attributes

        model.addAttribute("rows", rows);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalRecords", totalRecords);
        model.addAttribute("size", actualSize);
        model.addAttribute("search", searchText);

        // Shared template compatibility

        model.addAttribute("pageLoaded", loaded);
        model.addAttribute("pageNumber", currentPage);
        model.addAttribute("pageSize", actualSize);
        model.addAttribute("totalElements", totalRecords);
        model.addAttribute("hasPrevious", currentPage > 0);
        model.addAttribute("hasNext", currentPage + 1 < totalPages);

        model.addAttribute("firstRecord",
                rows.isEmpty()
                        ? 0
                        : (long) currentPage * actualSize + 1);

        model.addAttribute("lastRecord",
                rows.isEmpty()
                        ? 0
                        : (long) currentPage * actualSize + rows.size());

        List<Integer> pageLinks = new ArrayList<>();

        for (int i = Math.max(0, currentPage - 2);
             i <= Math.min(totalPages - 1, currentPage + 2);
             i++) {

            pageLinks.add(i);
        }

        model.addAttribute("pageLinks", pageLinks);
        model.addAttribute("pageSizes", List.of(10, 20, 50, 100));

        return "employees/list";
    }

    // =========================
    // ADD EMPLOYEE FORM
    // =========================

    @GetMapping("/employees/add")
    public String addForm(
            Model model,
            @RequestHeader(
                    value = "X-InfoCloud-Modal",
                    defaultValue = "false") boolean modal) {

        return editor(
                model,
                "",
                new LinkedHashMap<>(),
                modal);
    }

    // =========================
    // UPDATE EMPLOYEE FORM
    // =========================

    @GetMapping("/employees/update")
    public String updateForm(
            @RequestParam(value = "id", required = false) String id,
            Model model,
            RedirectAttributes redirect,
            @RequestHeader(
                    value = "X-InfoCloud-Modal",
                    defaultValue = "false") boolean modal) {

        if (invalidId(id)) {

            redirect.addFlashAttribute(
                    "errorMessage", "Employee ID is missing.");

            return "redirect:/employees";
        }

        try {

            Map<String, Object> employee = restClient.get()
                    .uri("/employees/{id}", id)
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            Map<String, Object>>() {});

            if (employee == null || employee.isEmpty()) {

                throw new IllegalStateException(
                        "Employee not found.");
            }

            return editor(model, id, employee, modal);

        } catch (Exception ex) {

            ex.printStackTrace();

            redirect.addFlashAttribute(
                    "errorMessage",
                    "Unable to load employee: " + ex.getMessage());

            return "redirect:/employees";
        }
    }

    // =========================
    // EMPLOYEE + DEPARTMENT
    // =========================

    @GetMapping("/employees/detail")
    public String detail(
            @RequestParam(value = "id", required = false) String id,
            Model model) {

        common(model);

        model.addAttribute("id", id == null ? "" : id);
        model.addAttribute("record", new LinkedHashMap<>());
        model.addAttribute("related", List.of());

        model.addAttribute("relatedFields", List.of(
                field("departmentName",
                        "Department Name", "text", false, 100)
        ));

        if (invalidId(id)) {

            model.addAttribute(
                    "errorMessage", "Employee ID is missing.");

            return "employees/detail";
        }

        try {

            Map<String, Object> employee = restClient.get()
                    .uri("/employees/{id}/department", id)
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            Map<String, Object>>() {});

            if (employee == null) {

                throw new IllegalStateException(
                        "Empty employee department response.");
            }

            model.addAttribute("id", id);
            model.addAttribute("record", employee);
            model.addAttribute("related", List.of());

        } catch (Exception ex) {

            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Unable to load employee and department details: "
                            + ex.getMessage());
        }

        return "employees/detail";
    }

    // =========================
    // SAVE / UPDATE EMPLOYEE
    // =========================

    @PostMapping("/employees/save")
    public String save(
            @RequestParam Map<String, String> form,
            Model model,
            RedirectAttributes redirect,
            @RequestHeader(
                    value = "X-InfoCloud-Modal",
                    defaultValue = "false") boolean modal) {

        common(model);

        String id = form.getOrDefault("_id", "");

        Map<String, Object> employee = new LinkedHashMap<>();

        employee.put("firstName", form.get("firstName"));
        employee.put("lastName", form.get("lastName"));
        employee.put("email", form.get("email"));
        employee.put("phoneNumber", form.get("phoneNumber"));
        employee.put("hireDate", form.get("hireDate"));
        employee.put("jobId", form.get("jobId"));
        employee.put("salary", form.get("salary"));

        try {

            // Validate required fields

            for (Map<String, Object> field : fields()) {

                String name = String.valueOf(field.get("name"));
                String value = form.get(name);

                if (Boolean.TRUE.equals(field.get("required"))
                        && (value == null || value.isBlank())) {

                    throw new IllegalArgumentException(
                            field.get("label") + " is required.");
                }

                if (value != null
                        && value.length() > ((Number)
                        field.get("limit")).intValue()) {

                    throw new IllegalArgumentException(
                            field.get("label") + " is too long.");
                }
            }

            // Validate salary

            BigDecimal salary = new BigDecimal(
                    form.get("salary").trim());

            if (salary.signum() < 0) {

                throw new IllegalArgumentException(
                        "Salary cannot be negative.");
            }

            employee.put("salary", salary);

            if ("null".equalsIgnoreCase(id)) {

                throw new IllegalArgumentException(
                        "Employee ID is missing.");
            }

            // ADD EMPLOYEE

            if (id.isBlank()) {

                restClient.post()
                        .uri("/employees")
                        .body(employee)
                        .retrieve()
                        .toBodilessEntity();

            } else {

                // UPDATE EMPLOYEE

                restClient.put()
                        .uri("/employees/{id}", id)
                        .body(employee)
                        .retrieve()
                        .toBodilessEntity();
            }

            // Successful floating form submission

            if (modal) {

                return "fragments/editor :: saved";
            }

            redirect.addFlashAttribute(
                    "successMessage",
                    "Employee saved successfully.");

            return "redirect:/employees";

        } catch (Exception ex) {

            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Employee save/update failed: " + ex.getMessage());

            return editor(model, id, employee, modal);
        }
    }
}
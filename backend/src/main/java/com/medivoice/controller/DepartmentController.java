package com.medivoice.controller;

import com.medivoice.entity.Department;
import com.medivoice.repository.DepartmentRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final DepartmentRepository repository;
    public DepartmentController(DepartmentRepository repository) { this.repository = repository; }

    @GetMapping
    public List<Department> getAllDepartments() { return repository.findAll(); }
}

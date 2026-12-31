package com.flatsync.task.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.task.constants.TaskConstants;
import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.responsedtos.TaskCategoryResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
@Tag(name = "Task Categories", description = "Predefined household task categories and quick suggestions.")
public class TaskCategoryController {

    @GetMapping("/categories")
    @Operation(summary = "Get predefined household task categories")
    public ResponseEntity<ApiResponseDTO<List<TaskCategoryResponseDTO>>> getCategories() {
        List<TaskCategoryResponseDTO> list = Arrays.stream(TaskCategory.values())
                .map(c -> TaskCategoryResponseDTO.builder()
                        .code(c.name())
                        .label(c.getLabel())
                        .icon(c.getIcon())
                        .build())
                .toList();
        return ResponseEntity.ok(ApiResponseDTO.ok("Task categories loaded", list));
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Get quick task title suggestions")
    public ResponseEntity<ApiResponseDTO<List<String>>> getSuggestions() {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task suggestions loaded", TaskConstants.QUICK_SUGGESTIONS));
    }
}

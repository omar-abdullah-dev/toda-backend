package com.toda.todoservice.controller;

import com.toda.todoservice.dto.request.CreateTodoRequest;
import com.toda.todoservice.dto.request.UpdateTodoRequest;
import com.toda.todoservice.dto.response.TodoResponse;
import com.toda.todoservice.service.TodoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/todos")
@RequiredArgsConstructor
@Tag(name = "Todos", description = "Operations for managing ToDo items")
public class TodoController {

    private final TodoService todoService;

    @PostMapping
    @Operation(summary = "Create a new ToDo item")
    public ResponseEntity<TodoResponse> createTodo(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @Valid @RequestBody CreateTodoRequest request) {
        TodoResponse response = todoService.createTodo(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List ToDo items with pagination and sorting")
    public ResponseEntity<Page<TodoResponse>> getTodos(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        return ResponseEntity.ok(todoService.getTodos(userId, page, size, sortBy, direction));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a ToDo item by ID")
    public ResponseEntity<TodoResponse> getTodoById(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long id) {
        return ResponseEntity.ok(todoService.getTodoById(userId, id));
    }

    @GetMapping("/search")
    @Operation(summary = "Search ToDo items by title")
    public ResponseEntity<Page<TodoResponse>> searchTodos(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @RequestParam String title,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(todoService.searchTodosByTitle(userId, title, page, size));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing ToDo item")
    public ResponseEntity<TodoResponse> updateTodo(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTodoRequest request) {
        return ResponseEntity.ok(todoService.updateTodo(userId, id, request));
    }

    @PatchMapping("/{id}/toggle")
    @Operation(summary = "Toggle ToDo item status between PENDING and COMPLETED")
    public ResponseEntity<TodoResponse> toggleTodoStatus(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long id) {
        return ResponseEntity.ok(todoService.toggleTodoStatus(userId, id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a ToDo item by ID")
    public ResponseEntity<Void> deleteTodo(
            @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
            @PathVariable Long id) {
        todoService.deleteTodo(userId, id);
        return ResponseEntity.noContent().build();
    }
}

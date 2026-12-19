package com.toda.todoservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.toda.todoservice.dto.request.CreateTodoRequest;
import com.toda.todoservice.dto.response.TodoResponse;
import com.toda.todoservice.entity.Priority;
import com.toda.todoservice.entity.TaskStatus;
import com.toda.todoservice.exception.GlobalExceptionHandler;
import com.toda.todoservice.exception.ResourceNotFoundException;
import com.toda.todoservice.security.AuthenticatedUser;
import com.toda.todoservice.security.TokenValidationFilter;
import com.toda.todoservice.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TodoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TodoService todoService;

    @MockBean
    private TokenValidationFilter tokenValidationFilter;

    private Authentication mockAuth() {
        AuthenticatedUser principal = new AuthenticatedUser(1L, "omar@test.com", "USER");
        return new UsernamePasswordAuthenticationToken(principal, null, List.of());
    }

    @Test
    void createTodoShouldReturn201WhenValid() throws Exception {
        CreateTodoRequest request = CreateTodoRequest.builder()
                .title("New Task")
                .description("Details")
                .priority(Priority.HIGH)
                .build();
        TodoResponse response = TodoResponse.builder()
                .id(1L)
                .title("New Task")
                .userId(1L)
                .priority(Priority.HIGH)
                .status(TaskStatus.PENDING)
                .build();
        when(todoService.createTodo(eq(1L), any(CreateTodoRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/todos")
                        .principal(mockAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("New Task"));
    }

    @Test
    void createTodoShouldReturn400WhenTitleIsBlank() throws Exception {
        CreateTodoRequest invalidRequest = CreateTodoRequest.builder()
                .title("")
                .build();

        mockMvc.perform(post("/api/v1/todos")
                        .principal(mockAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.title").value("Title is required"));
    }

    @Test
    void getTodoByIdShouldReturn404WhenNotFound() throws Exception {
        when(todoService.getTodoById(1L, 99L))
                .thenThrow(new ResourceNotFoundException("Todo item not found with id: 99"));

        mockMvc.perform(get("/api/v1/todos/99")
                        .principal(mockAuth()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Todo item not found with id: 99"));
    }
}

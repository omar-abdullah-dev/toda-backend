package com.toda.todoservice.dto.response;

import com.toda.todoservice.entity.Priority;
import com.toda.todoservice.entity.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TodoResponse {

    private Long id;
    private String title;
    private Long userId;
    private String description;
    private LocalDateTime createdAt;
    private Priority priority;
    private TaskStatus status;
}

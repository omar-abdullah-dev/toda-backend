package com.toda.todoservice.service;

import com.toda.todoservice.dto.request.CreateTodoRequest;
import com.toda.todoservice.dto.request.UpdateTodoRequest;
import com.toda.todoservice.dto.response.TodoResponse;
import com.toda.todoservice.entity.Item;
import com.toda.todoservice.entity.ItemDetails;
import com.toda.todoservice.entity.Priority;
import com.toda.todoservice.entity.TaskStatus;
import com.toda.todoservice.exception.ResourceNotFoundException;
import com.toda.todoservice.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @InjectMocks
    private TodoService todoService;

    private Item item;

    @BeforeEach
    void setUp() {
        ItemDetails details = ItemDetails.builder()
                .id(10L)
                .description("Study JPA")
                .createdAt(LocalDateTime.now())
                .priority(Priority.MEDIUM)
                .status(TaskStatus.PENDING)
                .build();

        item = Item.builder()
                .id(1L)
                .title("Finish Homework")
                .userId(5L)
                .itemDetails(details)
                .build();
    }

    @Test
    void createTodoShouldApplyDefaultsAndSaveItem() {
        CreateTodoRequest request = CreateTodoRequest.builder()
                .title("Finish Homework")
                .description("Study JPA")
                .build();
        when(itemRepository.save(any(Item.class))).thenReturn(item);

        TodoResponse response = todoService.createTodo(5L, request);

        assertEquals(1L, response.getId());
        assertEquals("Finish Homework", response.getTitle());
        assertEquals(Priority.MEDIUM, response.getPriority());
        assertEquals(TaskStatus.PENDING, response.getStatus());
    }

    @Test
    void getTodosShouldReturnPaginatedResponse() {
        Page<Item> page = new PageImpl<>(List.of(item));
        when(itemRepository.findByUserId(eq(5L), any(Pageable.class))).thenReturn(page);

        Page<TodoResponse> result = todoService.getTodos(5L, 0, 10, "id", "desc");

        assertEquals(1, result.getTotalElements());
        assertEquals("Finish Homework", result.getContent().get(0).getTitle());
    }

    @Test
    void getTodoByIdShouldThrowWhenItemNotOwnedOrMissing() {
        when(itemRepository.findByIdAndUserId(99L, 5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> todoService.getTodoById(5L, 99L));
    }

    @Test
    void searchTodosByTitleShouldReturnMatchingPage() {
        Page<Item> page = new PageImpl<>(List.of(item));
        when(itemRepository.searchByTitle(eq(5L), eq("Home"), any(Pageable.class))).thenReturn(page);

        Page<TodoResponse> result = todoService.searchTodosByTitle(5L, "Home", 0, 10);

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void updateTodoShouldModifyFieldsAndSave() {
        UpdateTodoRequest request = UpdateTodoRequest.builder()
                .title("Updated Title")
                .description("Updated Desc")
                .priority(Priority.HIGH)
                .status(TaskStatus.COMPLETED)
                .build();
        when(itemRepository.findByIdAndUserId(1L, 5L)).thenReturn(Optional.of(item));
        when(itemRepository.save(item)).thenReturn(item);

        TodoResponse response = todoService.updateTodo(5L, 1L, request);

        assertEquals("Updated Title", response.getTitle());
        assertEquals(Priority.HIGH, response.getPriority());
        assertEquals(TaskStatus.COMPLETED, response.getStatus());
    }

    @Test
    void toggleTodoStatusShouldFlipPendingToCompleted() {
        when(itemRepository.findByIdAndUserId(1L, 5L)).thenReturn(Optional.of(item));
        when(itemRepository.save(item)).thenReturn(item);

        TodoResponse response = todoService.toggleTodoStatus(5L, 1L);

        assertEquals(TaskStatus.COMPLETED, response.getStatus());
    }

    @Test
    void deleteTodoShouldDeleteOwnedItem() {
        when(itemRepository.findByIdAndUserId(1L, 5L)).thenReturn(Optional.of(item));

        todoService.deleteTodo(5L, 1L);

        verify(itemRepository).delete(item);
    }
}

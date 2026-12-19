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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TodoService {

    private final ItemRepository itemRepository;

    @Transactional
    public TodoResponse createTodo(Long userId, CreateTodoRequest request) {
        ItemDetails details = ItemDetails.builder()
                .description(request.getDescription())
                .priority(request.getPriority() != null ? request.getPriority() : Priority.MEDIUM)
                .status(request.getStatus() != null ? request.getStatus() : TaskStatus.PENDING)
                .build();

        Item item = Item.builder()
                .title(request.getTitle())
                .userId(userId)
                .itemDetails(details)
                .build();

        Item savedItem = itemRepository.save(item);
        return mapToResponse(savedItem);
    }

    @Transactional(readOnly = true)
    public Page<TodoResponse> getTodos(Long userId, int page, int size, String sortBy, String direction) {
        Sort.Direction sortDirection = "asc".equalsIgnoreCase(direction)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));

        return itemRepository.findByUserId(userId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public TodoResponse getTodoById(Long userId, Long id) {
        Item item = findOwnedItem(id, userId);
        return mapToResponse(item);
    }

    @Transactional(readOnly = true)
    public Page<TodoResponse> searchTodosByTitle(Long userId, String title, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return itemRepository.searchByTitle(userId, title, pageable)
                .map(this::mapToResponse);
    }

    @Transactional
    public TodoResponse updateTodo(Long userId, Long id, UpdateTodoRequest request) {
        Item item = findOwnedItem(id, userId);
        ItemDetails details = item.getItemDetails();

        item.setTitle(request.getTitle());
        details.setDescription(request.getDescription());
        details.setPriority(request.getPriority());
        details.setStatus(request.getStatus());

        Item updatedItem = itemRepository.save(item);
        return mapToResponse(updatedItem);
    }

    @Transactional
    public TodoResponse toggleTodoStatus(Long userId, Long id) {
        Item item = findOwnedItem(id, userId);
        ItemDetails details = item.getItemDetails();

        TaskStatus nextStatus = details.getStatus() == TaskStatus.COMPLETED
                ? TaskStatus.PENDING
                : TaskStatus.COMPLETED;
        details.setStatus(nextStatus);

        Item updatedItem = itemRepository.save(item);
        return mapToResponse(updatedItem);
    }

    @Transactional
    public void deleteTodo(Long userId, Long id) {
        Item item = findOwnedItem(id, userId);
        itemRepository.delete(item);
    }

    private Item findOwnedItem(Long id, Long userId) {
        return itemRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Todo item not found with id: " + id));
    }

    private TodoResponse mapToResponse(Item item) {
        ItemDetails details = item.getItemDetails();
        return TodoResponse.builder()
                .id(item.getId())
                .title(item.getTitle())
                .userId(item.getUserId())
                .description(details.getDescription())
                .createdAt(details.getCreatedAt())
                .priority(details.getPriority())
                .status(details.getStatus())
                .build();
    }
}

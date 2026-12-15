package com.toda.todoservice.repository;

import com.toda.todoservice.entity.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    Page<Item> findByUserId(Long userId, Pageable pageable);

    Optional<Item> findByIdAndUserId(Long id, Long userId);

    Page<Item> findByUserIdAndTitleContainingIgnoreCase(Long userId, String title, Pageable pageable);
}

package com.toda.todoservice.repository;

import com.toda.todoservice.entity.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    Page<Item> findByUserId(Long userId, Pageable pageable);

    Optional<Item> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT i FROM Item i WHERE i.userId = :userId AND LOWER(i.title) LIKE LOWER(CONCAT('%', :title, '%'))")
    Page<Item> searchByTitle(@Param("userId") Long userId, @Param("title") String title, Pageable pageable);
}

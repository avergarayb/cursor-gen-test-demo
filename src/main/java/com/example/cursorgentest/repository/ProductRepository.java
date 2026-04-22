package com.example.cursorgentest.repository;

import com.example.cursorgentest.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}

package com.example.cursorgentest.service;

import com.example.cursorgentest.dto.product.ProductRequestDto;
import com.example.cursorgentest.dto.product.ProductResponseDto;
import com.example.cursorgentest.entity.Product;
import com.example.cursorgentest.exception.ResourceNotFoundException;
import com.example.cursorgentest.mapper.ProductMapper;
import com.example.cursorgentest.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductService productService;

    @Test
    void shouldReturnMappedProducts_whenFindAllAndRepositoryHasProducts() {
        Product p = sampleProduct(1L);
        ProductResponseDto dto = sampleResponse(1L);
        when(productRepository.findAll()).thenReturn(List.of(p));
        when(productMapper.toResponse(p)).thenReturn(dto);

        assertThat(productService.findAll()).containsExactly(dto);
        verify(productMapper).toResponse(p);
    }

    @Test
    void shouldReturnEmptyList_whenFindAllAndRepositoryEmpty() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertThat(productService.findAll()).isEmpty();
        verify(productMapper, never()).toResponse(any());
    }

    @Test
    void shouldReturnProduct_whenFindByIdAndExists() {
        Product p = sampleProduct(2L);
        ProductResponseDto dto = sampleResponse(2L);
        when(productRepository.findById(2L)).thenReturn(Optional.of(p));
        when(productMapper.toResponse(p)).thenReturn(dto);

        assertThat(productService.findById(2L)).isEqualTo(dto);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenFindByIdAndMissing() {
        when(productRepository.findById(3L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> productService.findById(3L));
        assertThat(ex.getMessage()).contains("Producto").contains("3");
        verify(productMapper, never()).toResponse(any());
    }

    @Test
    void shouldCreateProduct_whenCreate() {
        ProductRequestDto request = ProductRequestDto.builder().name("P").price(9.99).build();
        Product entity = new Product();
        Product saved = sampleProduct(10L);
        ProductResponseDto response = sampleResponse(10L);
        when(productMapper.toEntity(request)).thenReturn(entity);
        when(productRepository.save(entity)).thenReturn(saved);
        when(productMapper.toResponse(saved)).thenReturn(response);

        assertThat(productService.create(request)).isEqualTo(response);
        verify(productRepository).save(entity);
    }

    @Test
    void shouldUpdateProduct_whenUpdateAndExists() {
        ProductRequestDto request = ProductRequestDto.builder().name("Up").price(1.0).build();
        Product product = sampleProduct(4L);
        Product saved = sampleProduct(4L);
        ProductResponseDto response = sampleResponse(4L);
        when(productRepository.findById(4L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(saved);
        when(productMapper.toResponse(saved)).thenReturn(response);

        assertThat(productService.update(4L, request)).isEqualTo(response);
        verify(productMapper).updateEntity(request, product);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndProductMissing() {
        when(productRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.update(5L, sampleRequest("X", 1.0)));
        verify(productMapper, never()).updateEntity(any(), any());
    }

    @Test
    void shouldDelete_whenDeleteAndProductExists() {
        when(productRepository.existsById(6L)).thenReturn(true);

        productService.delete(6L);

        verify(productRepository).deleteById(6L);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenDeleteAndProductMissing() {
        when(productRepository.existsById(7L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> productService.delete(7L));
        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void shouldReturnProduct_whenGetProductAndExists() {
        Product p = sampleProduct(8L);
        when(productRepository.findById(8L)).thenReturn(Optional.of(p));

        assertThat(productService.getProduct(8L)).isEqualTo(p);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenGetProductAndMissing() {
        when(productRepository.findById(8L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.getProduct(8L));
    }

    private static Product sampleProduct(Long id) {
        Product p = new Product();
        p.setId(id);
        p.setName("P");
        p.setPrice(1.0);
        return p;
    }

    private static ProductResponseDto sampleResponse(Long id) {
        return ProductResponseDto.builder().id(id).name("P").price(1.0).build();
    }

    private static ProductRequestDto sampleRequest(String name, double price) {
        return ProductRequestDto.builder().name(name).price(price).build();
    }
}

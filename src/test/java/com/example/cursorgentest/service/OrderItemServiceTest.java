package com.example.cursorgentest.service;

import com.example.cursorgentest.dto.orderitem.OrderItemRequestDto;
import com.example.cursorgentest.dto.orderitem.OrderItemResponseDto;
import com.example.cursorgentest.entity.Order;
import com.example.cursorgentest.entity.OrderItem;
import com.example.cursorgentest.entity.Product;
import com.example.cursorgentest.entity.User;
import com.example.cursorgentest.exception.ResourceNotFoundException;
import com.example.cursorgentest.mapper.OrderItemMapper;
import com.example.cursorgentest.repository.OrderItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderItemServiceTest {

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private OrderItemMapper orderItemMapper;

    @Mock
    private OrderService orderService;

    @Mock
    private ProductService productService;

    @InjectMocks
    private OrderItemService orderItemService;

    @Test
    void shouldReturnMappedItems_whenFindAllAndRepositoryHasItems() {
        OrderItem item = sampleItem(1L);
        OrderItemResponseDto dto = sampleResponse(1L);
        when(orderItemRepository.findAll()).thenReturn(List.of(item));
        when(orderItemMapper.toResponse(item)).thenReturn(dto);

        assertThat(orderItemService.findAll()).containsExactly(dto);
        verify(orderItemMapper).toResponse(item);
    }

    @Test
    void shouldReturnEmptyList_whenFindAllAndRepositoryEmpty() {
        when(orderItemRepository.findAll()).thenReturn(List.of());

        assertThat(orderItemService.findAll()).isEmpty();
        verify(orderItemMapper, never()).toResponse(any());
    }

    @Test
    void shouldReturnItem_whenFindByIdAndExists() {
        OrderItem item = sampleItem(2L);
        OrderItemResponseDto dto = sampleResponse(2L);
        when(orderItemRepository.findById(2L)).thenReturn(Optional.of(item));
        when(orderItemMapper.toResponse(item)).thenReturn(dto);

        assertThat(orderItemService.findById(2L)).isEqualTo(dto);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenFindByIdAndMissing() {
        when(orderItemRepository.findById(3L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> orderItemService.findById(3L));
        assertThat(ex.getMessage()).contains("Línea de pedido");
        verify(orderItemMapper, never()).toResponse(any());
    }

    @Test
    void shouldReturnItemsForOrder_whenFindByOrderIdAndOrderExists() {
        Long orderId = 10L;
        Order order = sampleOrder(orderId);
        OrderItem item = sampleItem(1L);
        OrderItemResponseDto dto = sampleResponse(1L);
        when(orderService.getOrder(orderId)).thenReturn(order);
        when(orderItemRepository.findByOrderId(orderId)).thenReturn(List.of(item));
        when(orderItemMapper.toResponse(item)).thenReturn(dto);

        assertThat(orderItemService.findByOrderId(orderId)).containsExactly(dto);
        verify(orderItemRepository).findByOrderId(orderId);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenFindByOrderIdAndOrderMissing() {
        Long orderId = 11L;
        when(orderService.getOrder(orderId)).thenThrow(ResourceNotFoundException.forId("Pedido", orderId));

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.findByOrderId(orderId));
        verify(orderItemRepository, never()).findByOrderId(any());
    }

    @Test
    void shouldReturnEmptyList_whenFindByOrderIdAndNoLines() {
        Long orderId = 12L;
        when(orderService.getOrder(orderId)).thenReturn(sampleOrder(orderId));
        when(orderItemRepository.findByOrderId(orderId)).thenReturn(List.of());

        assertThat(orderItemService.findByOrderId(orderId)).isEmpty();
    }

    @Test
    void shouldCreateItem_whenCreateAndOrderAndProductExist() {
        OrderItemRequestDto request = sampleRequest(20L, 30L, 2);
        Order order = sampleOrder(20L);
        Product product = sampleProduct(30L);
        OrderItem mapped = new OrderItem();
        OrderItem saved = sampleItem(100L);
        OrderItemResponseDto response = sampleResponse(100L);
        when(orderService.getOrder(20L)).thenReturn(order);
        when(productService.getProduct(30L)).thenReturn(product);
        when(orderItemMapper.toEntity(request)).thenReturn(mapped);
        when(orderItemRepository.save(mapped)).thenReturn(saved);
        when(orderItemMapper.toResponse(saved)).thenReturn(response);

        assertThat(orderItemService.create(request)).isEqualTo(response);
        verify(orderItemMapper).toEntity(request);
        ArgumentCaptor<OrderItem> captor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemRepository).save(captor.capture());
        assertThat(captor.getValue().getOrder()).isEqualTo(order);
        assertThat(captor.getValue().getProduct()).isEqualTo(product);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenCreateAndOrderMissing() {
        OrderItemRequestDto request = sampleRequest(21L, 30L, 1);
        when(orderService.getOrder(21L)).thenThrow(ResourceNotFoundException.forId("Pedido", 21L));

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.create(request));
        verify(productService, never()).getProduct(any());
    }

    @Test
    void shouldThrowResourceNotFoundException_whenCreateAndProductMissing() {
        OrderItemRequestDto request = sampleRequest(20L, 31L, 1);
        when(orderService.getOrder(20L)).thenReturn(sampleOrder(20L));
        when(productService.getProduct(31L)).thenThrow(ResourceNotFoundException.forId("Producto", 31L));

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.create(request));
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void shouldUpdateItemFully_whenUpdateWithOrderIdAndProductId() {
        OrderItemRequestDto request = sampleRequest(40L, 50L, 3);
        OrderItem item = sampleItem(5L);
        Order newOrder = sampleOrder(40L);
        Product newProduct = sampleProduct(50L);
        OrderItem saved = sampleItem(5L);
        when(orderItemRepository.findById(5L)).thenReturn(Optional.of(item));
        when(orderService.getOrder(40L)).thenReturn(newOrder);
        when(productService.getProduct(50L)).thenReturn(newProduct);
        when(orderItemRepository.save(item)).thenReturn(saved);
        when(orderItemMapper.toResponse(saved)).thenReturn(sampleResponse(5L));

        orderItemService.update(5L, request);

        verify(orderItemMapper).updateEntity(request, item);
        assertThat(item.getOrder()).isEqualTo(newOrder);
        assertThat(item.getProduct()).isEqualTo(newProduct);
    }

    @Test
    void shouldNotReloadOrderOrProduct_whenUpdateAndIdsNull() {
        OrderItemRequestDto request = OrderItemRequestDto.builder()
                .orderId(null)
                .productId(null)
                .quantity(1)
                .build();
        OrderItem item = sampleItem(6L);
        when(orderItemRepository.findById(6L)).thenReturn(Optional.of(item));
        when(orderItemRepository.save(item)).thenReturn(item);
        when(orderItemMapper.toResponse(item)).thenReturn(sampleResponse(6L));

        orderItemService.update(6L, request);

        verify(orderItemMapper).updateEntity(request, item);
        verify(orderService, never()).getOrder(any());
        verify(productService, never()).getProduct(any());
    }

    @Test
    void shouldReloadOnlyOrder_whenUpdateAndOrderIdPresentAndProductIdNull() {
        OrderItem item = sampleItem(17L);
        Product originalProduct = sampleProduct(2L);
        item.setProduct(originalProduct);
        OrderItemRequestDto request = OrderItemRequestDto.builder()
                .orderId(50L)
                .productId(null)
                .quantity(2)
                .build();
        Order newOrder = sampleOrder(50L);
        when(orderItemRepository.findById(17L)).thenReturn(Optional.of(item));
        when(orderService.getOrder(50L)).thenReturn(newOrder);
        when(orderItemRepository.save(item)).thenReturn(item);
        when(orderItemMapper.toResponse(item)).thenReturn(sampleResponse(17L));

        orderItemService.update(17L, request);

        assertThat(item.getOrder()).isEqualTo(newOrder);
        assertThat(item.getProduct()).isEqualTo(originalProduct);
        verify(productService, never()).getProduct(any());
    }

    @Test
    void shouldReloadOnlyProduct_whenUpdateAndProductIdPresentAndOrderIdNull() {
        OrderItem item = sampleItem(18L);
        Order originalOrder = sampleOrder(3L);
        item.setOrder(originalOrder);
        OrderItemRequestDto request = OrderItemRequestDto.builder()
                .orderId(null)
                .productId(60L)
                .quantity(1)
                .build();
        Product newProduct = sampleProduct(60L);
        when(orderItemRepository.findById(18L)).thenReturn(Optional.of(item));
        when(productService.getProduct(60L)).thenReturn(newProduct);
        when(orderItemRepository.save(item)).thenReturn(item);
        when(orderItemMapper.toResponse(item)).thenReturn(sampleResponse(18L));

        orderItemService.update(18L, request);

        assertThat(item.getProduct()).isEqualTo(newProduct);
        assertThat(item.getOrder()).isEqualTo(originalOrder);
        verify(orderService, never()).getOrder(any());
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndItemMissing() {
        when(orderItemRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.update(7L, sampleRequest(1L, 1L, 1)));
        verify(orderItemMapper, never()).updateEntity(any(), any());
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndNewOrderMissing() {
        OrderItem item = sampleItem(8L);
        OrderItemRequestDto request = sampleRequest(99L, 1L, 1);
        when(orderItemRepository.findById(8L)).thenReturn(Optional.of(item));
        when(orderService.getOrder(99L)).thenThrow(ResourceNotFoundException.forId("Pedido", 99L));

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.update(8L, request));
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndNewProductMissing() {
        OrderItem item = sampleItem(9L);
        OrderItemRequestDto request = sampleRequest(1L, 99L, 1);
        when(orderItemRepository.findById(9L)).thenReturn(Optional.of(item));
        when(orderService.getOrder(1L)).thenReturn(sampleOrder(1L));
        when(productService.getProduct(99L)).thenThrow(ResourceNotFoundException.forId("Producto", 99L));

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.update(9L, request));
        verify(orderItemRepository, never()).save(any());
    }

    @Test
    void shouldDelete_whenDeleteAndItemExists() {
        when(orderItemRepository.existsById(14L)).thenReturn(true);

        orderItemService.delete(14L);

        verify(orderItemRepository).deleteById(14L);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenDeleteAndItemMissing() {
        when(orderItemRepository.existsById(15L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.delete(15L));
        verify(orderItemRepository, never()).deleteById(any());
    }

    @Test
    void shouldReturnOrderItem_whenGetOrderItemAndExists() {
        OrderItem item = sampleItem(20L);
        when(orderItemRepository.findById(20L)).thenReturn(Optional.of(item));

        assertThat(orderItemService.getOrderItem(20L)).isEqualTo(item);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenGetOrderItemAndMissing() {
        when(orderItemRepository.findById(20L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderItemService.getOrderItem(20L));
    }

    private static Order sampleOrder(Long id) {
        User u = new User();
        u.setId(1L);
        u.setName("U");
        u.setEmail("u@t.com");
        Order o = new Order();
        o.setId(id);
        o.setDate(LocalDateTime.now());
        o.setUser(u);
        return o;
    }

    private static Product sampleProduct(Long id) {
        Product p = new Product();
        p.setId(id);
        p.setName("P");
        p.setPrice(1.0);
        return p;
    }

    private static OrderItem sampleItem(Long id) {
        OrderItem i = new OrderItem();
        i.setId(id);
        i.setOrder(sampleOrder(1L));
        i.setProduct(sampleProduct(1L));
        i.setQuantity(1);
        return i;
    }

    private static OrderItemResponseDto sampleResponse(Long id) {
        return OrderItemResponseDto.builder()
                .id(id)
                .orderId(1L)
                .productId(1L)
                .productName("P")
                .productPrice(1.0)
                .quantity(1)
                .build();
    }

    private static OrderItemRequestDto sampleRequest(Long orderId, Long productId, int qty) {
        return OrderItemRequestDto.builder()
                .orderId(orderId)
                .productId(productId)
                .quantity(qty)
                .build();
    }
}

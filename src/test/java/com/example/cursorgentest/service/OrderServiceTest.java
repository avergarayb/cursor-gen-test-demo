package com.example.cursorgentest.service;

import com.example.cursorgentest.dto.order.OrderRequestDto;
import com.example.cursorgentest.dto.order.OrderResponseDto;
import com.example.cursorgentest.entity.Order;
import com.example.cursorgentest.entity.User;
import com.example.cursorgentest.exception.ResourceNotFoundException;
import com.example.cursorgentest.mapper.OrderMapper;
import com.example.cursorgentest.repository.OrderRepository;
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
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private OrderService orderService;

    @Test
    void shouldReturnMappedOrders_whenFindAllAndRepositoryHasOrders() {
        Order order = sampleOrder(10L);
        OrderResponseDto dto = sampleResponse(10L);
        when(orderRepository.findAll()).thenReturn(List.of(order));
        when(orderMapper.toResponse(order)).thenReturn(dto);

        List<OrderResponseDto> result = orderService.findAll();

        assertThat(result).containsExactly(dto);
        verify(orderRepository).findAll();
        verify(orderMapper).toResponse(order);
    }

    @Test
    void shouldReturnEmptyList_whenFindAllAndRepositoryEmpty() {
        when(orderRepository.findAll()).thenReturn(List.of());

        List<OrderResponseDto> result = orderService.findAll();

        assertThat(result).isEmpty();
        verify(orderRepository).findAll();
        verify(orderMapper, never()).toResponse(any());
    }

    @Test
    void shouldReturnOrder_whenFindByIdAndExists() {
        Long id = 5L;
        Order order = sampleOrder(id);
        OrderResponseDto dto = sampleResponse(id);
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));
        when(orderMapper.toResponse(order)).thenReturn(dto);

        OrderResponseDto result = orderService.findById(id);

        assertThat(result).isEqualTo(dto);
        verify(orderRepository).findById(id);
        verify(orderMapper).toResponse(order);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenFindByIdAndMissing() {
        Long id = 99L;
        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> orderService.findById(id));

        assertThat(ex.getMessage()).contains("Pedido").contains("99");
        verify(orderRepository).findById(id);
        verify(orderMapper, never()).toResponse(any());
    }

    @Test
    void shouldReturnMappedOrders_whenFindByUserIdAndUserExists() {
        Long userId = 3L;
        Order order = sampleOrder(1L);
        OrderResponseDto dto = sampleResponse(1L);
        User user = sampleUser(userId);
        when(userService.getUser(userId)).thenReturn(user);
        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));
        when(orderMapper.toResponse(order)).thenReturn(dto);

        List<OrderResponseDto> result = orderService.findByUserId(userId);

        assertThat(result).containsExactly(dto);
        verify(userService).getUser(userId);
        verify(orderRepository).findByUserId(userId);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenFindByUserIdAndUserMissing() {
        Long userId = 404L;
        when(userService.getUser(userId)).thenThrow(ResourceNotFoundException.forId("Usuario", userId));

        assertThrows(ResourceNotFoundException.class, () -> orderService.findByUserId(userId));

        verify(userService).getUser(userId);
        verify(orderRepository, never()).findByUserId(any());
    }

    @Test
    void shouldReturnEmptyList_whenFindByUserIdAndNoOrdersForUser() {
        Long userId = 2L;
        User user = sampleUser(userId);
        when(userService.getUser(userId)).thenReturn(user);
        when(orderRepository.findByUserId(userId)).thenReturn(List.of());

        List<OrderResponseDto> result = orderService.findByUserId(userId);

        assertThat(result).isEmpty();
        verify(orderRepository).findByUserId(userId);
    }

    @Test
    void shouldCreateAndReturnOrder_whenCreateWithExplicitDate() {
        LocalDateTime fixed = LocalDateTime.of(2026, 4, 1, 12, 0);
        OrderRequestDto request = OrderRequestDto.builder().userId(7L).date(fixed).build();
        User user = sampleUser(7L);
        Order mapped = new Order();
        Order saved = sampleOrder(100L);
        saved.setUser(user);
        saved.setDate(fixed);
        OrderResponseDto response = sampleResponse(100L);
        when(userService.getUser(7L)).thenReturn(user);
        when(orderMapper.toEntity(request)).thenReturn(mapped);
        when(orderRepository.save(mapped)).thenReturn(saved);
        when(orderMapper.toResponse(saved)).thenReturn(response);

        OrderResponseDto result = orderService.create(request);

        assertThat(result).isEqualTo(response);
        verify(userService).getUser(7L);
        verify(orderMapper).toEntity(request);
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isEqualTo(user);
        assertThat(captor.getValue().getDate()).isEqualTo(fixed);
        verify(orderMapper).toResponse(saved);
    }

    @Test
    void shouldSetCurrentDate_whenCreateAndDateIsNull() {
        OrderRequestDto request = OrderRequestDto.builder().userId(8L).date(null).build();
        User user = sampleUser(8L);
        Order mapped = new Order();
        Order saved = sampleOrder(200L);
        OrderResponseDto response = sampleResponse(200L);
        when(userService.getUser(8L)).thenReturn(user);
        when(orderMapper.toEntity(request)).thenReturn(mapped);
        when(orderRepository.save(mapped)).thenReturn(saved);
        when(orderMapper.toResponse(saved)).thenReturn(response);

        orderService.create(request);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getDate()).isNotNull();
        assertThat(captor.getValue().getDate()).isBeforeOrEqualTo(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    void shouldThrowResourceNotFoundException_whenCreateAndUserMissing() {
        OrderRequestDto request = OrderRequestDto.builder().userId(11L).build();
        when(userService.getUser(11L)).thenThrow(ResourceNotFoundException.forId("Usuario", 11L));

        assertThrows(ResourceNotFoundException.class, () -> orderService.create(request));

        verify(orderMapper, never()).toEntity(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldUpdateOrder_whenUpdateWithUserIdAndDate() {
        Long id = 30L;
        LocalDateTime newDate = LocalDateTime.of(2026, 5, 10, 9, 30);
        OrderRequestDto dto = OrderRequestDto.builder().userId(4L).date(newDate).build();
        Order existing = sampleOrder(id);
        User newUser = sampleUser(4L);
        Order saved = sampleOrder(id);
        OrderResponseDto response = sampleResponse(id);
        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(userService.getUser(4L)).thenReturn(newUser);
        when(orderRepository.save(existing)).thenReturn(saved);
        when(orderMapper.toResponse(saved)).thenReturn(response);

        OrderResponseDto result = orderService.update(id, dto);

        assertThat(result).isEqualTo(response);
        verify(orderMapper).updateEntity(dto, existing);
        verify(userService).getUser(4L);
        assertThat(existing.getUser()).isEqualTo(newUser);
        assertThat(existing.getDate()).isEqualTo(newDate);
        verify(orderRepository).save(existing);
    }

    @Test
    void shouldNotReloadUser_whenUpdateAndUserIdNull() {
        Long id = 31L;
        OrderRequestDto dto = OrderRequestDto.builder().userId(null).date(LocalDateTime.now()).build();
        Order existing = sampleOrder(id);
        User originalUser = sampleUser(99L);
        existing.setUser(originalUser);
        Order saved = sampleOrder(id);
        OrderResponseDto response = sampleResponse(id);
        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(orderRepository.save(existing)).thenReturn(saved);
        when(orderMapper.toResponse(saved)).thenReturn(response);

        orderService.update(id, dto);

        verify(orderMapper).updateEntity(dto, existing);
        verify(userService, never()).getUser(any());
        assertThat(existing.getUser()).isEqualTo(originalUser);
    }

    @Test
    void shouldKeepExistingDate_whenUpdateAndDateNull() {
        Long id = 32L;
        LocalDateTime originalDate = LocalDateTime.of(2026, 1, 1, 10, 0);
        OrderRequestDto dto = OrderRequestDto.builder().userId(5L).date(null).build();
        Order existing = sampleOrder(id);
        existing.setDate(originalDate);
        Order saved = sampleOrder(id);
        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(userService.getUser(5L)).thenReturn(sampleUser(5L));
        when(orderRepository.save(existing)).thenReturn(saved);
        when(orderMapper.toResponse(saved)).thenReturn(sampleResponse(id));

        orderService.update(id, dto);

        assertThat(existing.getDate()).isEqualTo(originalDate);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndOrderMissing() {
        Long id = 77L;
        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.update(id, sampleRequest(1L)));

        verify(orderRepository).findById(id);
        verify(orderMapper, never()).updateEntity(any(), any());
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndNewUserMissing() {
        Long id = 33L;
        OrderRequestDto dto = OrderRequestDto.builder().userId(55L).build();
        Order existing = sampleOrder(id);
        when(orderRepository.findById(id)).thenReturn(Optional.of(existing));
        when(userService.getUser(55L)).thenThrow(ResourceNotFoundException.forId("Usuario", 55L));

        assertThrows(ResourceNotFoundException.class, () -> orderService.update(id, dto));

        verify(orderMapper).updateEntity(dto, existing);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldDelete_whenDeleteAndOrderExists() {
        Long id = 40L;
        when(orderRepository.existsById(id)).thenReturn(true);

        orderService.delete(id);

        verify(orderRepository).existsById(id);
        verify(orderRepository).deleteById(id);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenDeleteAndOrderMissing() {
        Long id = 41L;
        when(orderRepository.existsById(id)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> orderService.delete(id));

        assertThat(ex.getMessage()).contains("Pedido").contains("41");
        verify(orderRepository).existsById(id);
        verify(orderRepository, never()).deleteById(any());
    }

    @Test
    void shouldReturnOrder_whenGetOrderAndExists() {
        Long id = 50L;
        Order order = sampleOrder(id);
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));

        Order result = orderService.getOrder(id);

        assertThat(result).isEqualTo(order);
        verify(orderRepository).findById(id);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenGetOrderAndMissing() {
        Long id = 51L;
        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.getOrder(id));
    }

    private static Order sampleOrder(Long id) {
        Order o = new Order();
        o.setId(id);
        o.setDate(LocalDateTime.of(2026, 3, 15, 8, 0));
        o.setUser(sampleUser(1L));
        return o;
    }

    private static User sampleUser(Long id) {
        User u = new User();
        u.setId(id);
        u.setName("Test User");
        u.setEmail("user" + id + "@test.com");
        return u;
    }

    private static OrderResponseDto sampleResponse(Long id) {
        return OrderResponseDto.builder()
                .id(id)
                .date(LocalDateTime.of(2026, 3, 15, 8, 0))
                .userId(1L)
                .userName("Test User")
                .userEmail("user1@test.com")
                .items(List.of())
                .build();
    }

    private static OrderRequestDto sampleRequest(Long userId) {
        return OrderRequestDto.builder().userId(userId).build();
    }
}

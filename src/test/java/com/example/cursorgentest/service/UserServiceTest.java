package com.example.cursorgentest.service;

import com.example.cursorgentest.dto.user.UserRequestDto;
import com.example.cursorgentest.dto.user.UserResponseDto;
import com.example.cursorgentest.entity.User;
import com.example.cursorgentest.exception.DuplicateEmailException;
import com.example.cursorgentest.exception.ResourceNotFoundException;
import com.example.cursorgentest.mapper.UserMapper;
import com.example.cursorgentest.repository.UserRepository;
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
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldReturnMappedUsers_whenFindAllAndRepositoryHasUsers() {
        User entity = sampleUser(1L, "a@test.com");
        UserResponseDto dto = sampleResponse(1L, "a@test.com");
        when(userRepository.findAll()).thenReturn(List.of(entity));
        when(userMapper.toResponse(entity)).thenReturn(dto);

        List<UserResponseDto> result = userService.findAll();

        assertThat(result).containsExactly(dto);
        verify(userRepository).findAll();
        verify(userMapper).toResponse(entity);
    }

    @Test
    void shouldReturnEmptyList_whenFindAllAndRepositoryEmpty() {
        when(userRepository.findAll()).thenReturn(List.of());

        assertThat(userService.findAll()).isEmpty();
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    void shouldReturnUser_whenFindByIdAndExists() {
        User entity = sampleUser(2L, "b@test.com");
        UserResponseDto dto = sampleResponse(2L, "b@test.com");
        when(userRepository.findById(2L)).thenReturn(Optional.of(entity));
        when(userMapper.toResponse(entity)).thenReturn(dto);

        assertThat(userService.findById(2L)).isEqualTo(dto);
        verify(userMapper).toResponse(entity);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenFindByIdAndMissing() {
        when(userRepository.findById(9L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> userService.findById(9L));
        assertThat(ex.getMessage()).contains("Usuario").contains("9");
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    void shouldCreateUser_whenCreateAndEmailAvailable() {
        UserRequestDto request = UserRequestDto.builder().name("N").email("new@test.com").build();
        User entity = new User();
        User saved = sampleUser(10L, "new@test.com");
        UserResponseDto response = sampleResponse(10L, "new@test.com");
        when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(entity);
        when(userRepository.save(entity)).thenReturn(saved);
        when(userMapper.toResponse(saved)).thenReturn(response);

        assertThat(userService.create(request)).isEqualTo(response);
        verify(userRepository).existsByEmail("new@test.com");
        verify(userRepository).save(entity);
    }

    @Test
    void shouldThrowDuplicateEmailException_whenCreateAndEmailExists() {
        UserRequestDto request = UserRequestDto.builder().name("N").email("dup@test.com").build();
        when(userRepository.existsByEmail("dup@test.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.create(request));
        verify(userMapper, never()).toEntity(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldUpdateUser_whenUpdateAndEmailNotUsedByOther() {
        UserRequestDto request = UserRequestDto.builder().name("U").email("other@test.com").build();
        User user = sampleUser(3L, "old@test.com");
        User saved = sampleUser(3L, "other@test.com");
        UserResponseDto response = sampleResponse(3L, "other@test.com");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("other@test.com")).thenReturn(false);
        when(userRepository.save(user)).thenReturn(saved);
        when(userMapper.toResponse(saved)).thenReturn(response);

        assertThat(userService.update(3L, request)).isEqualTo(response);
        verify(userMapper).updateEntity(request, user);
    }

    @Test
    void shouldUpdateWithoutDuplicateCheck_whenUpdateAndSameEmailIgnoreCase() {
        UserRequestDto request = UserRequestDto.builder().name("U").email("Same@Test.com").build();
        User user = sampleUser(4L, "same@test.com");
        when(userRepository.findById(4L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(sampleResponse(4L, "Same@Test.com"));

        userService.update(4L, request);

        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void shouldThrowDuplicateEmailException_whenUpdateAndEmailTakenByAnother() {
        UserRequestDto request = UserRequestDto.builder().name("U").email("taken@test.com").build();
        User user = sampleUser(5L, "mine@test.com");
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("taken@test.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.update(5L, request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowResourceNotFoundException_whenUpdateAndUserMissing() {
        when(userRepository.findById(6L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.update(6L, sampleRequest("x@y.com")));
        verify(userMapper, never()).updateEntity(any(), any());
    }

    @Test
    void shouldDelete_whenDeleteAndUserExists() {
        when(userRepository.existsById(7L)).thenReturn(true);

        userService.delete(7L);

        verify(userRepository).deleteById(7L);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenDeleteAndUserMissing() {
        when(userRepository.existsById(8L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> userService.delete(8L));
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void shouldReturnUser_whenGetUserAndExists() {
        User user = sampleUser(1L, "g@test.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThat(userService.getUser(1L)).isEqualTo(user);
    }

    @Test
    void shouldThrowResourceNotFoundException_whenGetUserAndMissing() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUser(1L));
    }

    private static User sampleUser(Long id, String email) {
        User u = new User();
        u.setId(id);
        u.setName("N");
        u.setEmail(email);
        return u;
    }

    private static UserResponseDto sampleResponse(Long id, String email) {
        return UserResponseDto.builder().id(id).name("N").email(email).build();
    }

    private static UserRequestDto sampleRequest(String email) {
        return UserRequestDto.builder().name("N").email(email).build();
    }
}

package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddressMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.Addressrepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.util.SecurityUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddressServiceImplTest {

    @Mock
    private Addressrepository addressrepository;

    @Mock
    private AddressMapper addressMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtil securityUtil;

    @InjectMocks
    private AddressServiceImpl addressService;

    private User user;
    private User otherUser;
    private User adminUser;
    private Addresses sampleAddress;
    private AddressDto sampleDto;
    private UUID addressId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        addressId = UUID.randomUUID();

        user = User.builder()
                .id(userId)
                .email("tola@example.com")
                .phoneNumber("012345678")
                .firstName("Tola")
                .lastName("Nam")
                .role(Role.ROLE_USER)
                .build();

        otherUser = User.builder()
                .id(UUID.randomUUID())
                .email("other@example.com")
                .role(Role.ROLE_USER)
                .build();

        adminUser = User.builder()
                .id(UUID.randomUUID())
                .email("admin@example.com")
                .role(Role.ROLE_ADMIN)
                .build();

        sampleAddress = Addresses.builder()
                .id(addressId)
                .recipientName("Tola Nam")
                .phoneNumber("012345678")
                .address("St 271, Phnom Penh")
                .isDefault(false)
                .user(user)
                .build();
        sampleAddress.setIsActive(true);

        sampleDto = AddressDto.builder()
                .id(addressId)
                .recipientName("Tola Nam")
                .phoneNumber("012345678")
                .address("St 271, Phnom Penh")
                .isDefault(false)
                .build();
    }

    @Test
    @DisplayName("Create address - First address automatically becomes default")
    void create_firstAddress_automaticallyDefault() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressMapper.toEntity(any(AddressDto.class))).thenReturn(new Addresses());
        when(addressrepository.countByUser_IdAndIsActiveTrue(userId)).thenReturn(0L);
        when(addressrepository.save(any(Addresses.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Addresses result = addressService.created(sampleDto);

        assertThat(result.getUser()).isEqualTo(user);
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getIsDefault()).isTrue();
        verify(addressrepository).resetDefaultByUserId(userId);
        verify(addressrepository).save(any(Addresses.class));
    }

    @Test
    @DisplayName("Create address - Second address with isDefault=false stays non-default")
    void create_secondAddress_staysNonDefault() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressMapper.toEntity(any(AddressDto.class))).thenReturn(new Addresses());
        when(addressrepository.countByUser_IdAndIsActiveTrue(userId)).thenReturn(1L);
        when(addressrepository.save(any(Addresses.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Addresses result = addressService.created(sampleDto);

        assertThat(result.getIsDefault()).isFalse();
        verify(addressrepository, never()).resetDefaultByUserId(any());
        verify(addressrepository).save(any(Addresses.class));
    }

    @Test
    @DisplayName("Create address - Autofills recipient name and phone from user if omitted")
    void create_autofillsRecipientDetails() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        Addresses entityWithEmptyFields = Addresses.builder().address("St 2004, Phnom Penh").build();
        when(addressMapper.toEntity(any(AddressDto.class))).thenReturn(entityWithEmptyFields);
        when(addressrepository.countByUser_IdAndIsActiveTrue(userId)).thenReturn(1L);
        when(addressrepository.save(any(Addresses.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AddressDto dto = AddressDto.builder().address("St 2004, Phnom Penh").build();
        Addresses result = addressService.created(dto);

        assertThat(result.getRecipientName()).isEqualTo("Tola Nam");
        assertThat(result.getPhoneNumber()).isEqualTo("012345678");
    }

    @Test
    @DisplayName("Create address - Unauthenticated and no userId in DTO throws AccessDeniedException")
    void create_unauthenticated_throwsAccessDenied() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.created(AddressDto.builder().address("Phnom Penh").build()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Update address - Successfully updates fields")
    void update_success() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressrepository.findById(addressId)).thenReturn(Optional.of(sampleAddress));
        when(addressrepository.save(any(Addresses.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AddressDto updateDto = AddressDto.builder()
                .address("New Address 123")
                .recipientName("New Name")
                .phoneNumber("099887766")
                .isDefault(true)
                .build();

        Addresses updated = addressService.updated(addressId, updateDto);

        assertThat(updated.getAddress()).isEqualTo("New Address 123");
        assertThat(updated.getRecipientName()).isEqualTo("New Name");
        assertThat(updated.getPhoneNumber()).isEqualTo("099887766");
        assertThat(updated.getIsDefault()).isTrue();
        verify(addressrepository).resetDefaultByUserId(userId);
    }

    @Test
    @DisplayName("Update address - Other user attempting update throws AccessDeniedException")
    void update_otherUserAttempt_throwsAccessDenied() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(otherUser));
        when(addressrepository.findById(addressId)).thenReturn(Optional.of(sampleAddress));

        AddressDto updateDto = AddressDto.builder().address("Hacked Address").build();

        assertThatThrownBy(() -> addressService.updated(addressId, updateDto))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("permission");
    }

    @Test
    @DisplayName("Get by ID - Returns address for owner")
    void getById_owner_returnsAddress() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressrepository.findById(addressId)).thenReturn(Optional.of(sampleAddress));

        Addresses result = addressService.getById(addressId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(addressId);
    }

    @Test
    @DisplayName("Get by ID - Non-existent ID throws ResourceNotFoundException")
    void getById_notFound_throwsNotFound() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressrepository.findById(addressId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.getById(addressId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Delete address - Performs soft delete (sets isActive=false)")
    void delete_softDeletes() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressrepository.findById(addressId)).thenReturn(Optional.of(sampleAddress));

        addressService.delete(addressId);

        assertThat(sampleAddress.getIsActive()).isFalse();
        assertThat(sampleAddress.getIsDefault()).isFalse();
        verify(addressrepository).save(sampleAddress);
    }

    @Test
    @DisplayName("Set default - Unsets previous defaults and marks address as default")
    void setDefault_success() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressrepository.findById(addressId)).thenReturn(Optional.of(sampleAddress));
        when(addressrepository.save(any(Addresses.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Addresses result = addressService.setDefault(addressId);

        assertThat(result.getIsDefault()).isTrue();
        assertThat(result.getIsActive()).isTrue();
        verify(addressrepository).resetDefaultByUserId(userId);
        verify(addressrepository).save(sampleAddress);
    }

    @Test
    @DisplayName("Address list - Returns active addresses for current user")
    void addressList_returnsUserAddresses() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));
        when(addressrepository.findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(userId))
                .thenReturn(List.of(sampleAddress));

        List<Addresses> result = addressService.addressList();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(addressId);
    }

    @Test
    @DisplayName("Address list by user - Non-admin querying another user's addresses throws AccessDeniedException")
    void addressListByUser_nonAdmin_throwsAccessDenied() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(user));

        UUID targetUserId = UUID.randomUUID();

        assertThatThrownBy(() -> addressService.addressListByUser(targetUserId))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("cannot view addresses");
    }

    @Test
    @DisplayName("Address list by user - Admin can view any user's addresses")
    void addressListByUser_admin_allowsViewing() {
        when(securityUtil.getCurrentUser()).thenReturn(Optional.of(adminUser));
        when(addressrepository.findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(userId))
                .thenReturn(List.of(sampleAddress));

        List<Addresses> result = addressService.addressListByUser(userId);

        assertThat(result).hasSize(1);
    }
}

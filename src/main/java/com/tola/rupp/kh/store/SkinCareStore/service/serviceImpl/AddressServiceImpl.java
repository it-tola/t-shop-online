package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddressMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.Addressrepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.AddressService;
import com.tola.rupp.kh.store.SkinCareStore.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AddressServiceImpl implements AddressService {

    private final Addressrepository addressrepository;
    private final AddressMapper addressMapper;
    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public Addresses created(AddressDto addressDto) {
        User user = resolveTargetUser(addressDto != null ? addressDto.getUserId() : null);

        Addresses entity = addressMapper.toEntity(addressDto);
        entity.setUser(user);
        entity.setIsActive(true);
        entity.setCreatedAt(LocalDate.now());
        entity.setUpdatedAt(LocalDate.now());

        // Autofill recipient name if blank
        if (entity.getRecipientName() == null || entity.getRecipientName().isBlank()) {
            entity.setRecipientName(resolveDefaultRecipientName(user));
        }

        // Autofill phone number if blank
        if (entity.getPhoneNumber() == null || entity.getPhoneNumber().isBlank()) {
            entity.setPhoneNumber(user.getPhoneNumber());
        }

        // If this is the user's first address, or isDefault was explicitly requested
        long activeCount = addressrepository.countByUser_IdAndIsActiveTrue(user.getId());
        if (activeCount == 0 || (addressDto != null && Boolean.TRUE.equals(addressDto.getIsDefault()))) {
            addressrepository.resetDefaultByUserId(user.getId());
            entity.setIsDefault(true);
        } else {
            entity.setIsDefault(false);
        }

        return addressrepository.save(entity);
    }

    @Override
    @Transactional
    public Addresses updated(AddressDto addressDto) {
        if (addressDto == null || addressDto.getId() == null) {
            throw new IllegalArgumentException("Address ID is required for update");
        }
        return updated(addressDto.getId(), addressDto);
    }

    @Override
    @Transactional
    public Addresses updated(UUID id, AddressDto addressDto) {
        User currentUser = resolveTargetUser(addressDto != null ? addressDto.getUserId() : null);

        Addresses existing = addressrepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        verifyAddressOwnership(existing, currentUser);

        if (addressDto != null) {
            if (addressDto.getAddress() != null && !addressDto.getAddress().isBlank()) {
                existing.setAddress(addressDto.getAddress());
            }
            if (addressDto.getRecipientName() != null && !addressDto.getRecipientName().isBlank()) {
                existing.setRecipientName(addressDto.getRecipientName());
            }
            if (addressDto.getPhoneNumber() != null && !addressDto.getPhoneNumber().isBlank()) {
                existing.setPhoneNumber(addressDto.getPhoneNumber());
            }
            if (addressDto.getIsActive() != null) {
                existing.setIsActive(addressDto.getIsActive());
            }
            if (Boolean.TRUE.equals(addressDto.getIsDefault())) {
                addressrepository.resetDefaultByUserId(currentUser.getId());
                existing.setIsDefault(true);
            } else if (Boolean.FALSE.equals(addressDto.getIsDefault())) {
                existing.setIsDefault(false);
            }
        }
        existing.setUpdatedAt(LocalDate.now());

        return addressrepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Addresses getById(UUID id) {
        User currentUser = resolveTargetUser(null);
        Addresses address = addressrepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        verifyAddressOwnership(address, currentUser);
        return address;
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        User currentUser = resolveTargetUser(null);
        Addresses existing = addressrepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        verifyAddressOwnership(existing, currentUser);

        // Soft delete
        existing.setIsActive(false);
        existing.setIsDefault(false);
        existing.setUpdatedAt(LocalDate.now());
        addressrepository.save(existing);
    }

    @Override
    @Transactional
    public Addresses setDefault(UUID id) {
        User currentUser = resolveTargetUser(null);
        Addresses target = addressrepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + id));

        verifyAddressOwnership(target, currentUser);

        addressrepository.resetDefaultByUserId(currentUser.getId());
        target.setIsDefault(true);
        target.setIsActive(true);
        target.setUpdatedAt(LocalDate.now());
        return addressrepository.save(target);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Addresses> addressList() {
        User currentUser = resolveTargetUser(null);
        return addressrepository.findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(currentUser.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Addresses> addressListByUser(UUID userId) {
        if (userId == null) {
            return addressList();
        }
        User currentUser = resolveTargetUser(null);
        if (!currentUser.getId().equals(userId) && !isAdmin(currentUser)) {
            throw new AccessDeniedException("You cannot view addresses of another user");
        }
        return addressrepository.findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(userId);
    }

    private User resolveTargetUser(UUID requestUserId) {
        return securityUtil.getCurrentUser()
                .orElseGet(() -> {
                    if (requestUserId != null) {
                        return userRepository.findById(requestUserId)
                                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + requestUserId));
                    }
                    throw new AccessDeniedException("User is not authenticated");
                });
    }

    private void verifyAddressOwnership(Addresses address, User currentUser) {
        if (address.getUser() == null || !address.getUser().getId().equals(currentUser.getId())) {
            if (!isAdmin(currentUser)) {
                throw new AccessDeniedException("You don't have permission to modify this address");
            }
        }
    }

    private boolean isAdmin(User user) {
        if (user.getRole() == null) return false;
        return user.getRole() == Role.ROLE_ADMIN || user.getRole() == Role.ROLE_SUPER_ADMIN;
    }

    private String resolveDefaultRecipientName(User user) {
        StringBuilder sb = new StringBuilder();
        if (user.getFirstName() != null && !user.getFirstName().isBlank()) {
            sb.append(user.getFirstName());
        }
        if (user.getLastName() != null && !user.getLastName().isBlank()) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(user.getLastName());
        }
        if (sb.isEmpty()) {
            return user.getUsername();
        }
        return sb.toString();
    }
}

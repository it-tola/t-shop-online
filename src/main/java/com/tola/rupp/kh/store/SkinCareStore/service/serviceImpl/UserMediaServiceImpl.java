package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.UserMediaRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.UserMedia;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.CloudinaryService;
import com.tola.rupp.kh.store.SkinCareStore.service.UserMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserMediaServiceImpl implements UserMediaService {
    private final UserMediaRepository userMediaRepository;
    private final CloudinaryService cloudinaryService;
    private final UserRepository userRepository;
    @Override
    public UserMedia create(UserMedia userMedia ,MultipartFile multipartFile) {

        User user = userRepository.findById(userMedia.getUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("user not found with id" + userMedia.getUser().getId()));

        if (multipartFile == null || multipartFile.isEmpty()) {
            throw new ResourceNotFoundException("image is not found");
        }
        String uploadImage = cloudinaryService.uploadImage(multipartFile);
        userMedia.setUrl(uploadImage);
        userMedia.setUser(user);
        userMedia.setIsActive(true);
        userMedia.setCreatedAt(LocalDate.now());
        userMedia.setMediaType(userMedia.getMediaType());
        userMedia.setUpdatedAt(LocalDate.now());
        return userMediaRepository.save(userMedia);
    }

    @Override
    public UserMedia update(UserMedia userMedia ,UUID id) {

        UserMedia isNotFound = userMediaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("user media is not found"));
        userRepository.findById(userMedia.getUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("User is not foound"));
        isNotFound.setMediaType(userMedia.getMediaType());
        isNotFound.setUrl(userMedia.getUrl());
        isNotFound.setUpdatedAt(LocalDate.now());
        isNotFound.setIsActive(userMedia.getIsActive());

        return userMediaRepository.save(isNotFound);

    }

    @Override
    public void deleted(UserMedia userMedia) {

    }

    @Override
    public Optional<UserMedia> findFirstByUserIdOrderByUpdatedAtDesc(UUID userId) {
        return Optional.empty();
    }
}

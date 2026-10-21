package com.tola.rupp.kh.store.SkinCareStore.service;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.UserMedia;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.UUID;

public interface UserMediaService {
    UserMedia create(UserMedia userMedia , MultipartFile multipartFile);

    UserMedia update(UserMedia userMedia ,UUID id);

    void deleted(UserMedia userMedia);

    Optional<UserMedia> findFirstByUserIdOrderByUpdatedAtDesc(UUID userId);
}

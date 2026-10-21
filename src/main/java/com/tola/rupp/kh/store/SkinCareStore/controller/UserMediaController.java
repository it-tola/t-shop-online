package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.UserMediaMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.UserMedia;
import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.UserMediaDto;
import com.tola.rupp.kh.store.SkinCareStore.service.UserMediaService;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("user-media")
@RequiredArgsConstructor
public class UserMediaController {

    private final UserMediaService userMediaService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SingleResponse<UserMediaDto>> createProfile(
            @Valid @RequestPart("data")
            @NonNull UserMediaDto userMediaDto ,
            @RequestParam("image") MultipartFile image)
    {

        UserMedia entity = UserMediaMapper.INSTANCE.toEntity(userMediaDto);
        UserMedia userMedia = userMediaService.create(entity, image);
        UserMediaDto response = UserMediaMapper.INSTANCE.toResponse(userMedia);

        return ResponseEntity.ok(SingleResponse.success("create profile successfully",response));
    }

}

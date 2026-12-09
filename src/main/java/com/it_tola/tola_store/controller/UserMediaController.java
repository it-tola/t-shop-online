package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Mapper.UserMediaMapper;
import com.it_tola.tola_store.common.entity.UserMedia;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.UserMediaDto;
import com.it_tola.tola_store.service.UserMediaService;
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

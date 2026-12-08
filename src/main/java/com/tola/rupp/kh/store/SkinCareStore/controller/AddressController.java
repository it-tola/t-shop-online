package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddressMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import com.tola.rupp.kh.store.SkinCareStore.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;
    private final AddressMapper addressMapper;

    @PostMapping
    public ResponseEntity<SingleResponse<AddressDto>> create(@Valid @RequestBody AddressDto addressDto) {
        Addresses created = addressService.created(addressDto);
        AddressDto response = addressMapper.toresponse(created);
        return ResponseEntity.ok(SingleResponse.success("បញ្ចូលទីតាំងបានជោគជ័យ", response));
    }

    @GetMapping
    public ResponseEntity<SingleResponse<List<AddressDto>>> addressList(
            @RequestParam(required = false) UUID userId) {
        List<Addresses> addresses = (userId != null)
                ? addressService.addressListByUser(userId)
                : addressService.addressList();
        List<AddressDto> addressDtos = addresses.stream().map(addressMapper::toresponse).toList();
        return ResponseEntity.ok(SingleResponse.success("ទាញយកទីតាំងបានជោគជ័យ", addressDtos));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SingleResponse<AddressDto>> getById(@PathVariable UUID id) {
        Addresses address = addressService.getById(id);
        return ResponseEntity.ok(SingleResponse.success("ទាញយកទីតាំងបានជោគជ័យ", addressMapper.toresponse(address)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SingleResponse<AddressDto>> update(
            @PathVariable UUID id,
            @Valid @RequestBody AddressDto addressDto) {
        Addresses updated = addressService.updated(id, addressDto);
        return ResponseEntity.ok(SingleResponse.success("កែប្រែទីតាំងបានជោគជ័យ", addressMapper.toresponse(updated)));
    }

    @PutMapping
    public ResponseEntity<SingleResponse<AddressDto>> updateWithoutPathId(
            @Valid @RequestBody AddressDto addressDto) {
        Addresses updated = addressService.updated(addressDto);
        return ResponseEntity.ok(SingleResponse.success("កែប្រែទីតាំងបានជោគជ័យ", addressMapper.toresponse(updated)));
    }

    @PatchMapping("/{id}/default")
    public ResponseEntity<SingleResponse<AddressDto>> setDefault(@PathVariable UUID id) {
        Addresses updated = addressService.setDefault(id);
        return ResponseEntity.ok(SingleResponse.success("កំណត់ជាទីតាំងលំនាំដើមបានជោគជ័យ", addressMapper.toresponse(updated)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<SingleResponse<Void>> delete(@PathVariable UUID id) {
        addressService.delete(id);
        return ResponseEntity.ok(SingleResponse.success("លុបទីតាំងបានជោគជ័យ", null));
    }
}

package com.tola.rupp.kh.store.SkinCareStore.common.entity;

import com.tola.rupp.kh.store.SkinCareStore.common.enums.MediaType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.persistence.Id;
import java.util.UUID;

@Entity
@Table(name = "tbl_user_media")
@EqualsAndHashCode(callSuper = true)
@Data
public class UserMedia extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MediaType mediaType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String url;
}

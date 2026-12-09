package com.it_tola.tola_store.common.entity;

import com.it_tola.tola_store.common.enums.AuditActions;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tbl_audits")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "audit_id")
    private UUID id;

    @Enumerated(EnumType.STRING)
    private AuditActions auditActions;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "user_name")
    private String userName;

    @Column(name = "modules")
    private String module;

    @Column(name = "description")
    private String description;

    @Column(name = "entity_id")
    private UUID entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_data")
    private String newData;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_data")
    private String oldData;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

}

package com.it_tola.tola_store.common.entity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "tbl_payment_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "payment_transaction_id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @Column(nullable = false)
    private String eventType;

    @Column(columnDefinition = "TEXT",name = "request_payload")
    private String requestPayload;

    @Column(columnDefinition = "TEXT",name = "response_payload")
    private String responsePayload;

    private Integer httpStatus;

}

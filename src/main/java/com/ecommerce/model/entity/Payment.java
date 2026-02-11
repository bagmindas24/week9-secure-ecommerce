package com.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.Data;
import com.ecommerce.model.enums.PaymentStatus;

@Entity
@Data
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    private Order order;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status = PaymentStatus.PENDING;

    private String transactionId;
}
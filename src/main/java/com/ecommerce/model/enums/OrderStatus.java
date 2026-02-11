package com.ecommerce.model.enums;

public enum OrderStatus {

    CREATED,        // customer placed order
    PAID,           // payment completed
    APPROVED,       // vendor approved
    REJECTED,       // vendor rejected
    SHIPPED,        // vendor shipped
    DELIVERED       // completed
}
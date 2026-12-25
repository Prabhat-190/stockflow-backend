package com.stockflow.event;
public record OrderCreatedEvent(Long orderId,Long userId,String details){}

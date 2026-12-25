package com.stockflow.event;
public record OrderConfirmedEvent(Long orderId,Long userId,String details){}

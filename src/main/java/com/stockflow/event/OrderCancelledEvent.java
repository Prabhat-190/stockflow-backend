package com.stockflow.event;
public record OrderCancelledEvent(Long orderId,Long userId,String details){}

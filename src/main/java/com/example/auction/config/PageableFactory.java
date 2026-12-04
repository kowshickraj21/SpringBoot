package com.example.auction.config;

import com.example.auction.exception.ApiException;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class PageableFactory {
    public Pageable create(int page, int size, String sortBy, String direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100");
        }
        String property = switch (sortBy) {
            case "price" -> "currentHighestPrice";
            case "endingTime" -> "endAt";
            case "createdAt" -> "createdAt";
            case "title" -> "productTitle";
            case "id" -> "id";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST,
                    "sortBy must be one of: price, endingTime, createdAt, title, id");
        };
        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "direction must be asc or desc");
        }
        return PageRequest.of(page, size, Sort.by(sortDirection, property));
    }
}

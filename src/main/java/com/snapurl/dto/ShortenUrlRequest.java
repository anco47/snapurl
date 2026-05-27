package com.snapurl.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ShortenUrlRequest {

    @NotBlank(message = "URL cannot be empty")
    @Pattern(regexp = "^https?://.+", message = "Invalid URL format")
    private String longUrl;

    @Size(min = 4, max = 10, message = "Custom alias must be 4-10 characters")
    @Pattern(regexp = "^[a-zA-Z0-9]*$", message = "Custom alias can only contain alphanumeric characters")
    private String customAlias;

    private Integer expiryDays;

    private String tags;  // Comma-separated tags: "social,personal,work"
}

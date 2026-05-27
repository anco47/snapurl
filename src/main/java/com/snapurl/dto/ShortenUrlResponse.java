package com.snapurl.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ShortenUrlResponse {
    private String shortUrl;
    private String shortCode;
    private String longUrl;
}

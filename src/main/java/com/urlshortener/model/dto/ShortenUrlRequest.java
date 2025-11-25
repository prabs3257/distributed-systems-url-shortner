package com.urlshortener.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShortenUrlRequest {

    @NotBlank(message = "URL cannot be blank")
    @URL(message = "Invalid URL format")
    private String url;

    @Pattern(regexp = "^[a-zA-Z0-9-_]*$", message = "Custom alias can only contain alphanumeric characters, hyphens, and underscores")
    @jakarta.validation.constraints.Size(max = 7, message = "Custom alias must be maximum 7 characters")
    private String customAlias;

    private LocalDateTime expiresAt;
}

package com.ecommerce.project.dto;

import com.ecommerce.project.entity.GameKeyStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GameKeyDTO {
    private Long gameKeyId;
    private String keyCode;
    private GameKeyStatus status;
    private Long productId;
}

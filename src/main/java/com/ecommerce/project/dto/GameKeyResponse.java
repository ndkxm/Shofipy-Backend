package com.ecommerce.project.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GameKeyResponse {
    private List<GameKeyDTO> content;
    private int pageNumber;
    private int pageSize;
    private long totalElements;
    private int totalPages;
    private boolean lastPage;

    // Summary stats
    private long totalKeys;
    private long availableKeys;
    private long soldKeys;
    private long reservedKeys;
}

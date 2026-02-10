package com.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComparisonDetail {
    
    private String fieldName;
    private String specDefinition;
    private String postmanDefinition;
    private ComparisonResult result;
    private String explanation;
    
    public String getResultClass() {
        return switch (result) {
            case PASS -> "pass";
            case WARNING -> "warning";
            case ERROR -> "error";
        };
    }
}

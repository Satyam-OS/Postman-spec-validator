package com.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiValidationResult {
    
    private String apiName;
    private String path;
    private String method;
    private ValidationStatus status;
    
    @Builder.Default
    private List<ComparisonDetail> pathComparisons = new ArrayList<>();
    
    @Builder.Default
    private List<ComparisonDetail> methodComparisons = new ArrayList<>();
    
    @Builder.Default
    private List<ComparisonDetail> headerDiscrepancies = new ArrayList<>();
    
    @Builder.Default
    private List<ComparisonDetail> matchedHeaders = new ArrayList<>();
    
    @Builder.Default
    private List<ComparisonDetail> queryParamComparisons = new ArrayList<>();
    
    @Builder.Default
    private List<ComparisonDetail> requestBodyComparisons = new ArrayList<>();
    
    private int errorCount;
    private int warningCount;
    
    public enum ValidationStatus {
        PASS, WARNING, ERROR
    }
    
    public void calculateStatus() {
        this.errorCount = 0;
        this.warningCount = 0;
        
        List<List<ComparisonDetail>> allComparisons = List.of(
            pathComparisons, methodComparisons, headerDiscrepancies,
            matchedHeaders, queryParamComparisons, requestBodyComparisons
        );
        
        for (List<ComparisonDetail> comparisons : allComparisons) {
            for (ComparisonDetail detail : comparisons) {
                if (detail.getResult() == ComparisonResult.ERROR) {
                    errorCount++;
                } else if (detail.getResult() == ComparisonResult.WARNING) {
                    warningCount++;
                }
            }
        }
        
        if (errorCount > 0) {
            this.status = ValidationStatus.ERROR;
        } else if (warningCount > 0) {
            this.status = ValidationStatus.WARNING;
        } else {
            this.status = ValidationStatus.PASS;
        }
    }
}

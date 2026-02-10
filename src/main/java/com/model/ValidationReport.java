package com.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationReport {
    
    private String reportId;
    private LocalDateTime generatedAt;
    private String openApiSpecFile;
    private String postmanCollectionFile;
    private String collectionType;
    private boolean specValid;
    private String specValidationMessage;
    
    @Builder.Default
    private List<ApiValidationResult> results = new ArrayList<>();
    
    private ReportSummary summary;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReportSummary {
        private int totalApis;
        private int apisPassed;
        private int apisWithWarnings;
        private int apisFailed;
        private int totalErrors;
        private int totalWarnings;
    }
    
    public void calculateSummary() {
        int passed = 0;
        int warnings = 0;
        int failed = 0;
        int totalErrors = 0;
        int totalWarnings = 0;
        
        for (ApiValidationResult result : results) {
            switch (result.getStatus()) {
                case PASS:
                    passed++;
                    break;
                case WARNING:
                    warnings++;
                    totalWarnings += result.getWarningCount();
                    break;
                case ERROR:
                    failed++;
                    totalErrors += result.getErrorCount();
                    totalWarnings += result.getWarningCount();
                    break;
            }
        }
        
        this.summary = ReportSummary.builder()
                .totalApis(results.size())
                .apisPassed(passed)
                .apisWithWarnings(warnings)
                .apisFailed(failed)
                .totalErrors(totalErrors)
                .totalWarnings(totalWarnings)
                .build();
    }
}

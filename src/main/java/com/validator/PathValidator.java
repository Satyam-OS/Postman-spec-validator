package com.validator;

import com.model.ApiValidationResult;
import com.model.ComparisonDetail;
import com.model.ComparisonResult;
import com.model.PostmanCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PathValidator {
    
    private static final Logger log = LoggerFactory.getLogger(PathValidator.class);
    
    public void validatePath(String specPath, PostmanCollection.Item postmanItem, 
                            ApiValidationResult result) {
        
        String postmanPath = postmanItem.getRequest().getUrl().getFullPath();
        
        String normalizedSpec = normalizePath(specPath);
        String normalizedPostman = normalizePath(postmanPath);
        
        if (pathsMatch(normalizedSpec, normalizedPostman)) {
            result.getPathComparisons().add(ComparisonDetail.builder()
                    .fieldName("Path Structure")
                    .specDefinition(specPath)
                    .postmanDefinition(postmanPath)
                    .result(ComparisonResult.PASS)
                    .explanation("Path structures match correctly")
                    .build());
        } else {
            result.getPathComparisons().add(ComparisonDetail.builder()
                    .fieldName("Path Structure")
                    .specDefinition(specPath)
                    .postmanDefinition(postmanPath)
                    .result(ComparisonResult.ERROR)
                    .explanation("Path structure mismatch between spec and Postman")
                    .build());
        }
    }
    
    private String normalizePath(String path) {
        return path.replaceAll("\\{[^}]+\\}", "*")
                   .replaceAll("/[A-Z0-9_-]+(?=/|$)", "/*");
    }
    
    private boolean pathsMatch(String specPath, String postmanPath) {
        String[] specSegments = specPath.split("/");
        String[] postmanSegments = postmanPath.split("/");
        
        if (specSegments.length != postmanSegments.length) {
            return false;
        }
        
        for (int i = 0; i < specSegments.length; i++) {
            if (!specSegments[i].equals("*") && !postmanSegments[i].equals("*") && 
                !specSegments[i].equals(postmanSegments[i])) {
                return false;
            }
        }
        
        return true;
    }
}

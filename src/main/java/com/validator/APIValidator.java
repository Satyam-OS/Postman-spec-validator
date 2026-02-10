package com.validator;

import com.model.ApiValidationResult;
import com.model.ComparisonDetail;
import com.model.ComparisonResult;
import com.model.PostmanCollection;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class APIValidator {
    
    private static final Logger log = LoggerFactory.getLogger(APIValidator.class);
    
    @Autowired
    private PathValidator pathValidator;
    
    @Autowired
    private HeaderValidator headerValidator;
    
    @Autowired
    private BodyValidator bodyValidator;
    
    public ApiValidationResult validate(String apiName, OpenAPI openAPI, String specPath,
                                        String method, PostmanCollection.Item postmanItem) {
        
        log.debug("Validating API: {} - {} {}", apiName, method, specPath);
        
        ApiValidationResult result = ApiValidationResult.builder()
                .apiName(apiName)
                .path(specPath)
                .method(method.toUpperCase())
                .build();
        
        PathItem pathItem = openAPI.getPaths().get(specPath);
        Operation operation = getOperation(pathItem, method);
        
        if (operation == null) {
            result.getPathComparisons().add(ComparisonDetail.builder()
                    .fieldName("API Path")
                    .specDefinition(specPath)
                    .postmanDefinition("Not found")
                    .result(ComparisonResult.ERROR)
                    .explanation("Operation not found in OpenAPI spec")
                    .build());
            result.calculateStatus();
            return result;
        }
        
        pathValidator.validatePath(specPath, postmanItem, result);
        validateMethod(method, postmanItem, result);
        headerValidator.validateHeaders(operation, pathItem, postmanItem, openAPI, result);
        validateQueryParams(operation, pathItem, postmanItem, openAPI, result);
        bodyValidator.validateRequestBody(operation, postmanItem, result);
        
        result.calculateStatus();
        
        log.debug("Validation completed for {}: Status = {}, Errors = {}, Warnings = {}",
                apiName, result.getStatus(), result.getErrorCount(), result.getWarningCount());
        
        return result;
    }
    
    private Operation getOperation(PathItem pathItem, String method) {
        return switch (method.toUpperCase()) {
            case "GET" -> pathItem.getGet();
            case "POST" -> pathItem.getPost();
            case "PUT" -> pathItem.getPut();
            case "DELETE" -> pathItem.getDelete();
            case "PATCH" -> pathItem.getPatch();
            case "HEAD" -> pathItem.getHead();
            case "OPTIONS" -> pathItem.getOptions();
            default -> null;
        };
    }
    
    private void validateMethod(String specMethod, PostmanCollection.Item postmanItem,
                               ApiValidationResult result) {
        String postmanMethod = postmanItem.getRequest().getMethod();
        
        if (postmanMethod == null) {
            result.getMethodComparisons().add(ComparisonDetail.builder()
                    .fieldName("HTTP Method")
                    .specDefinition(specMethod.toUpperCase())
                    .postmanDefinition("Missing")
                    .result(ComparisonResult.ERROR)
                    .explanation("HTTP method missing in Postman request")
                    .build());
            return;
        }
        
        if (specMethod.equalsIgnoreCase(postmanMethod)) {
            result.getMethodComparisons().add(ComparisonDetail.builder()
                    .fieldName("HTTP Method")
                    .specDefinition(specMethod.toUpperCase())
                    .postmanDefinition(postmanMethod.toUpperCase())
                    .result(ComparisonResult.PASS)
                    .explanation("HTTP methods match")
                    .build());
        } else {
            result.getMethodComparisons().add(ComparisonDetail.builder()
                    .fieldName("HTTP Method")
                    .specDefinition(specMethod.toUpperCase())
                    .postmanDefinition(postmanMethod.toUpperCase())
                    .result(ComparisonResult.ERROR)
                    .explanation("HTTP method mismatch")
                    .build());
        }
    }
    
    private void validateQueryParams(Operation operation, PathItem pathItem,
                                     PostmanCollection.Item postmanItem, OpenAPI openAPI,
                                     ApiValidationResult result) {
        var specParams = headerValidator.extractSpecQueryParams(operation, pathItem, openAPI);
        var postmanParams = extractPostmanQueryParams(postmanItem);
        
        for (var entry : specParams.entrySet()) {
            String paramName = entry.getKey();
            var param = entry.getValue();
            String postmanValue = postmanParams.get(paramName);
            
            String specDef = buildParamDef(param);
            
            if (postmanValue != null) {
                result.getQueryParamComparisons().add(ComparisonDetail.builder()
                        .fieldName(paramName)
                        .specDefinition(specDef)
                        .postmanDefinition(postmanValue)
                        .result(ComparisonResult.PASS)
                        .explanation("Query parameter present in both spec and Postman")
                        .build());
            } else {
                if (param.getRequired() != null && param.getRequired()) {
                    result.getQueryParamComparisons().add(ComparisonDetail.builder()
                            .fieldName(paramName)
                            .specDefinition(specDef)
                            .postmanDefinition("Missing")
                            .result(ComparisonResult.ERROR)
                            .explanation("Required query parameter missing in Postman")
                            .build());
                } else {
                    result.getQueryParamComparisons().add(ComparisonDetail.builder()
                            .fieldName(paramName)
                            .specDefinition(specDef)
                            .postmanDefinition("Not provided (optional)")
                            .result(ComparisonResult.PASS)
                            .explanation("Optional parameter not provided")
                            .build());
                }
            }
        }
        
        for (var entry : postmanParams.entrySet()) {
            if (!specParams.containsKey(entry.getKey())) {
                result.getQueryParamComparisons().add(ComparisonDetail.builder()
                        .fieldName(entry.getKey())
                        .specDefinition("Not defined")
                        .postmanDefinition(entry.getValue())
                        .result(ComparisonResult.WARNING)
                        .explanation("Query parameter in Postman but not in spec")
                        .build());
            }
        }
    }
    
    private Map<String, String> extractPostmanQueryParams(PostmanCollection.Item item) {
        Map<String, String> params = new HashMap<>();
        
        if (item.getRequest() != null && item.getRequest().getUrl() != null &&
            item.getRequest().getUrl().getQuery() != null) {
            for (var param : item.getRequest().getUrl().getQuery()) {
                if (param.getDisabled() == null || !param.getDisabled()) {
                    params.put(param.getKey(), param.getValue());
                }
            }
        }
        
        return params;
    }
    
    private String buildParamDef(Parameter param) {
        StringBuilder def = new StringBuilder();
        if (param.getSchema() != null && param.getSchema().getType() != null) {
            def.append("Type: ").append(param.getSchema().getType());
        }
        if (param.getRequired() != null && param.getRequired()) {
            if (!def.isEmpty()) def.append(", ");
            def.append("Required");
        } else {
            if (!def.isEmpty()) def.append(", ");
            def.append("Optional");
        }
        return !def.isEmpty() ? def.toString() : "Defined";
    }
}

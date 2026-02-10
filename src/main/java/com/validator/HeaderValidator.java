package com.validator;

import com.model.ApiValidationResult;
import com.model.ComparisonDetail;
import com.model.ComparisonResult;
import com.model.PostmanCollection;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class HeaderValidator {
    
    private static final Logger log = LoggerFactory.getLogger(HeaderValidator.class);
    private static final Set<String> EXCLUDED_HEADERS = Set.of(
        "apikey", "content-type", "authorization", "x-env"
    );
    
    public void validateHeaders(Operation operation, PathItem pathItem, 
                               PostmanCollection.Item postmanItem, OpenAPI openAPI,
                               ApiValidationResult result) {
        
        Map<String, Parameter> specHeaders = extractSpecHeaders(operation, pathItem, openAPI);
        Map<String, String> postmanHeaders = extractPostmanHeaders(postmanItem);
        
        Set<String> allHeaders = new HashSet<>();
        allHeaders.addAll(specHeaders.keySet());
        allHeaders.addAll(postmanHeaders.keySet());
        
        for (String headerName : allHeaders) {
            if (EXCLUDED_HEADERS.contains(headerName.toLowerCase())) {
                continue;
            }
            
            Parameter specHeader = specHeaders.get(headerName);
            String postmanValue = postmanHeaders.get(headerName);
            
            if (specHeader != null && postmanValue != null) {
                String specDef = buildHeaderDef(specHeader);
                ComparisonDetail detail = ComparisonDetail.builder()
                        .fieldName(headerName)
                        .specDefinition(specDef)
                        .postmanDefinition(postmanValue)
                        .result(ComparisonResult.PASS)
                        .explanation("Header present in both spec and Postman")
                        .build();
                
                String typeError = validateHeaderType(specHeader, postmanValue);
                if (typeError != null) {
                    detail.setResult(ComparisonResult.ERROR);
                    detail.setExplanation(typeError);
                    result.getHeaderDiscrepancies().add(detail);
                } else {
                    result.getMatchedHeaders().add(detail);
                }
            } else if (specHeader != null && postmanValue == null) {
                result.getHeaderDiscrepancies().add(ComparisonDetail.builder()
                        .fieldName(headerName)
                        .specDefinition(buildHeaderDef(specHeader))
                        .postmanDefinition("Missing")
                        .result(ComparisonResult.ERROR)
                        .explanation("Header defined in spec but missing in Postman")
                        .build());
            } else {
                result.getHeaderDiscrepancies().add(ComparisonDetail.builder()
                        .fieldName(headerName)
                        .specDefinition("Not defined")
                        .postmanDefinition(postmanValue)
                        .result(ComparisonResult.WARNING)
                        .explanation("Header in Postman but not defined in spec")
                        .build());
            }
        }
    }
    
    private Map<String, Parameter> extractSpecHeaders(Operation operation, PathItem pathItem, 
                                                      OpenAPI openAPI) {
        Map<String, Parameter> headers = new HashMap<>();
        
        List<Parameter> allParams = new ArrayList<>();
        if (operation.getParameters() != null) {
            allParams.addAll(operation.getParameters());
        }
        if (pathItem.getParameters() != null) {
            allParams.addAll(pathItem.getParameters());
        }
        
        for (Parameter param : allParams) {
            Parameter resolved = resolveParameter(param, openAPI);
            if ("header".equalsIgnoreCase(resolved.getIn())) {
                headers.put(resolved.getName(), resolved);
            }
        }
        
        return headers;
    }
    
    public Map<String, Parameter> extractSpecQueryParams(Operation operation, PathItem pathItem, 
                                                         OpenAPI openAPI) {
        Map<String, Parameter> params = new HashMap<>();
        
        List<Parameter> allParams = new ArrayList<>();
        if (operation.getParameters() != null) {
            allParams.addAll(operation.getParameters());
        }
        if (pathItem.getParameters() != null) {
            allParams.addAll(pathItem.getParameters());
        }
        
        for (Parameter param : allParams) {
            Parameter resolved = resolveParameter(param, openAPI);
            if ("query".equalsIgnoreCase(resolved.getIn())) {
                params.put(resolved.getName(), resolved);
            }
        }
        
        return params;
    }
    
    private Parameter resolveParameter(Parameter param, OpenAPI openAPI) {
        if (param.get$ref() != null) {
            String ref = param.get$ref();
            String paramName = ref.substring(ref.lastIndexOf("/") + 1);
            if (openAPI.getComponents() != null && 
                openAPI.getComponents().getParameters() != null) {
                Parameter resolved = openAPI.getComponents().getParameters().get(paramName);
                if (resolved != null) {
                    return resolved;
                }
            }
        }
        return param;
    }
    
    private Map<String, String> extractPostmanHeaders(PostmanCollection.Item item) {
        Map<String, String> headers = new HashMap<>();
        
        if (item.getRequest() != null && item.getRequest().getHeader() != null) {
            for (var header : item.getRequest().getHeader()) {
                if (header.getDisabled() == null || !header.getDisabled()) {
                    headers.put(header.getKey(), header.getValue());
                }
            }
        }
        
        return headers;
    }
    
    private String buildHeaderDef(Parameter param) {
        StringBuilder def = new StringBuilder();
        if (param.getSchema() != null) {
            Schema schema = param.getSchema();
            if (schema.getType() != null) {
                def.append("Type: ").append(schema.getType());
            }
            if (schema.getFormat() != null) {
                def.append(", Format: ").append(schema.getFormat());
            }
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
    
    private String validateHeaderType(Parameter specHeader, String postmanValue) {
        if (specHeader.getSchema() == null || specHeader.getSchema().getType() == null) {
            return null;
        }
        
        String expectedType = specHeader.getSchema().getType();
        
        return switch (expectedType.toLowerCase()) {
            case "integer" -> {
                try {
                    Long.parseLong(postmanValue);
                    yield null;
                } catch (NumberFormatException e) {
                    yield "Type mismatch: Expected integer but got '" + postmanValue + "'";
                }
            }
            case "number" -> {
                try {
                    Double.parseDouble(postmanValue);
                    yield null;
                } catch (NumberFormatException e) {
                    yield "Type mismatch: Expected number but got '" + postmanValue + "'";
                }
            }
            case "boolean" -> {
                if (!"true".equalsIgnoreCase(postmanValue) && 
                    !"false".equalsIgnoreCase(postmanValue)) {
                    yield "Type mismatch: Expected boolean but got '" + postmanValue + "'";
                }
                yield null;
            }
            default -> null;
        };
    }
}

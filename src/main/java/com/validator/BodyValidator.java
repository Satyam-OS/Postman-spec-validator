package com.validator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.model.ApiValidationResult;
import com.model.ComparisonDetail;
import com.model.ComparisonResult;
import com.model.PostmanCollection;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class BodyValidator {
    
    private static final Logger log = LoggerFactory.getLogger(BodyValidator.class);
    private final ObjectMapper objectMapper;
    
    public BodyValidator() {
        this.objectMapper = new ObjectMapper();
    }
    
    public void validateRequestBody(Operation operation, PostmanCollection.Item postmanItem,
                                   ApiValidationResult result) {
        
        if (operation.getRequestBody() == null) {
            return;
        }
        
        Content content = operation.getRequestBody().getContent();
        if (content == null || content.isEmpty()) {
            return;
        }
        
        MediaType mediaType = content.get("application/json");
        if (mediaType == null) {
            mediaType = content.values().iterator().next();
        }
        
        if (mediaType == null || mediaType.getSchema() == null) {
            return;
        }
        
        Schema schema = mediaType.getSchema();
        JsonNode postmanBody = extractPostmanBody(postmanItem);
        
        if (postmanBody == null || postmanBody.isNull()) {
            if (operation.getRequestBody().getRequired() != null && 
                operation.getRequestBody().getRequired()) {
                result.getRequestBodyComparisons().add(ComparisonDetail.builder()
                        .fieldName("Request Body")
                        .specDefinition("Required")
                        .postmanDefinition("Missing")
                        .result(ComparisonResult.ERROR)
                        .explanation("Request body is required but missing in Postman")
                        .build());
            }
            return;
        }
        
        compareSchemaFields(schema, postmanBody, "", result.getRequestBodyComparisons());
    }
    
    private JsonNode extractPostmanBody(PostmanCollection.Item item) {
        if (item.getRequest() == null || item.getRequest().getBody() == null) {
            return null;
        }
        
        var body = item.getRequest().getBody();
        if (body.getRaw() != null) {
            try {
                return objectMapper.readTree(body.getRaw());
            } catch (Exception e) {
                log.warn("Failed to parse Postman body", e);
                return null;
            }
        }
        
        return null;
    }
    
    private void compareSchemaFields(Schema schema, JsonNode jsonNode, String prefix,
                                    List<ComparisonDetail> comparisons) {
        if (schema.getProperties() == null) {
            return;
        }
        
        Map<String, Schema> properties = schema.getProperties();
        List<String> required = schema.getRequired() != null ? 
                               schema.getRequired() : new ArrayList<>();
        
        for (var entry : properties.entrySet()) {
            String fieldName = entry.getKey();
            Schema fieldSchema = entry.getValue();
            String fullName = prefix.isEmpty() ? fieldName : prefix + "." + fieldName;
            
            boolean isRequired = required.contains(fieldName);
            boolean isPresent = jsonNode.has(fieldName);
            
            if (isRequired && !isPresent) {
                comparisons.add(ComparisonDetail.builder()
                        .fieldName(fullName)
                        .specDefinition("Required, Type: " + 
                                      (fieldSchema.getType() != null ? fieldSchema.getType() : "object"))
                        .postmanDefinition("Missing")
                        .result(ComparisonResult.ERROR)
                        .explanation("Required field missing in Postman request body")
                        .build());
            } else if (isPresent) {
                JsonNode fieldValue = jsonNode.get(fieldName);
                String expectedType = fieldSchema.getType();
                String actualType = getJsonNodeType(fieldValue);
                
                if (expectedType != null && !typesMatch(expectedType, actualType)) {
                    comparisons.add(ComparisonDetail.builder()
                            .fieldName(fullName)
                            .specDefinition("Type: " + expectedType)
                            .postmanDefinition("Type: " + actualType)
                            .result(ComparisonResult.ERROR)
                            .explanation("Field type mismatch")
                            .build());
                } else {
                    comparisons.add(ComparisonDetail.builder()
                            .fieldName(fullName)
                            .specDefinition("Type: " + (expectedType != null ? expectedType : "any") +
                                          (isRequired ? ", Required" : ", Optional"))
                            .postmanDefinition("Present, Type: " + actualType)
                            .result(ComparisonResult.PASS)
                            .explanation("Field matches specification")
                            .build());
                }
                
                if ("object".equals(expectedType) && fieldValue.isObject() && 
                    fieldSchema.getProperties() != null) {
                    compareSchemaFields(fieldSchema, fieldValue, fullName, comparisons);
                }
            }
        }
    }
    
    private String getJsonNodeType(JsonNode node) {
        if (node.isTextual()) return "string";
        if (node.isInt() || node.isLong()) return "integer";
        if (node.isDouble() || node.isFloat()) return "number";
        if (node.isBoolean()) return "boolean";
        if (node.isArray()) return "array";
        if (node.isObject()) return "object";
        if (node.isNull()) return "null";
        return "unknown";
    }
    
    private boolean typesMatch(String expectedType, String actualType) {
        if (expectedType.equals(actualType)) {
            return true;
        }
        return "number".equals(expectedType) && "integer".equals(actualType);
    }
}

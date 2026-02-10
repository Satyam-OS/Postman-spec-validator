package com.service;

import com.model.ApiValidationResult;
import com.model.PostmanCollection;
import com.model.ValidationReport;
import com.parser.OpenAPIParser;
import com.parser.PostmanParser;
import com.validator.APIValidator;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ValidationService {
    
    private static final Logger log = LoggerFactory.getLogger(ValidationService.class);
    
    @Autowired
    private OpenAPIParser openAPIParser;
    
    @Autowired
    private PostmanParser postmanParser;
    
    @Autowired
    private APIValidator apiValidator;
    
    private final Map<String, ValidationReport> mainReports = new HashMap<>();
    private final Map<String, ValidationReport> mockReports = new HashMap<>();
    
    public Map<String, String> executeValidation(MultipartFile openApiFile, 
                                                 MultipartFile mainCollection,
                                                 MultipartFile mockCollection) throws Exception {
        log.info("Starting validation process for MAIN and MOCK collections");
        
        File tempOpenApiFile = saveToTempFile(openApiFile, "openapi", ".yaml");
        File tempMainFile = saveToTempFile(mainCollection, "main", ".json");
        File tempMockFile = saveToTempFile(mockCollection, "mock", ".json");
        
        try {
            SwaggerParseResult parseResult = openAPIParser.parseWithResult(tempOpenApiFile);
            boolean specValid = openAPIParser.isValid(parseResult);
            String validationMessage = openAPIParser.getValidationMessage(parseResult);
            
            OpenAPI openAPI = parseResult.getOpenAPI();
            PostmanCollection mainColl = postmanParser.parse(tempMainFile);
            PostmanCollection mockColl = postmanParser.parse(tempMockFile);
            
            String mainReportId = UUID.randomUUID().toString();
            String mockReportId = UUID.randomUUID().toString();
            
            ValidationReport mainReport = createReport(
                mainReportId, openApiFile.getOriginalFilename(),
                mainCollection.getOriginalFilename(), "MAIN",
                specValid, validationMessage
            );
            
            ValidationReport mockReport = createReport(
                mockReportId, openApiFile.getOriginalFilename(),
                mockCollection.getOriginalFilename(), "MOCK",
                specValid, validationMessage
            );
            
            if (specValid) {
                mainReport.setResults(performValidation(openAPI, mainColl));
                mockReport.setResults(performValidation(openAPI, mockColl));
            }
            
            mainReport.calculateSummary();
            mockReport.calculateSummary();
            
            mainReports.put(mainReportId, mainReport);
            mockReports.put(mockReportId, mockReport);
            
            log.info("Validation completed. MAIN Report ID: {}, MOCK Report ID: {}", 
                    mainReportId, mockReportId);
            
            Map<String, String> result = new HashMap<>();
            result.put("mainReportId", mainReportId);
            result.put("mockReportId", mockReportId);
            result.put("specValid", String.valueOf(specValid));
            
            return result;
            
        } finally {
            tempOpenApiFile.delete();
            tempMainFile.delete();
            tempMockFile.delete();
        }
    }
    
    private ValidationReport createReport(String id, String specFile, String collFile,
                                         String type, boolean valid, String message) {
        return ValidationReport.builder()
                .reportId(id)
                .generatedAt(LocalDateTime.now())
                .openApiSpecFile(specFile)
                .postmanCollectionFile(collFile)
                .collectionType(type)
                .specValid(valid)
                .specValidationMessage(message)
                .build();
    }
    
    private List<ApiValidationResult> performValidation(OpenAPI openAPI, 
                                                        PostmanCollection collection) {
        List<ApiValidationResult> results = new ArrayList<>();
        List<PostmanCollection.Item> requests = collection.getAllRequests();
        Map<String, PathItem> specPaths = openAPI.getPaths();
        
        log.info("Validating {} Postman requests against {} spec paths",
                requests.size(), specPaths.size());
        
        for (PostmanCollection.Item item : requests) {
            if (item.getRequest() == null) continue;
            
            String postmanPath = item.getRequest().getUrl().getFullPath();
            String postmanMethod = item.getRequest().getMethod();
            
            MatchResult match = findBestMatchingSpec(postmanPath, postmanMethod, specPaths);
            
            if (match != null) {
                ApiValidationResult result = apiValidator.validate(
                    item.getName(), openAPI, match.specPath, match.method, item
                );
                results.add(result);
            } else {
                ApiValidationResult result = ApiValidationResult.builder()
                        .apiName(item.getName())
                        .path(postmanPath)
                        .method(postmanMethod != null ? postmanMethod.toUpperCase() : "UNKNOWN")
                        .status(ApiValidationResult.ValidationStatus.ERROR)
                        .build();
                results.add(result);
            }
        }
        
        return results;
    }
    
    private MatchResult findBestMatchingSpec(String postmanPath, String postmanMethod,
                                            Map<String, PathItem> specPaths) {
        for (var entry : specPaths.entrySet()) {
            String specPath = entry.getKey();
            PathItem pathItem = entry.getValue();
            
            if (pathsMatch(specPath, postmanPath)) {
                String method = findMethodInPathItem(pathItem, postmanMethod);
                if (method != null) {
                    return new MatchResult(specPath, method);
                }
            }
        }
        return null;
    }
    
    private boolean pathsMatch(String specPath, String postmanPath) {
        String normSpec = specPath.replaceAll("\\{[^}]+\\}", "{var}");
        String normPostman = postmanPath.replaceAll("/[A-Z0-9_-]+(?=/|$)", "/{var}");
        return normSpec.equals(normPostman);
    }
    
    private String findMethodInPathItem(PathItem pathItem, String postmanMethod) {
        if (postmanMethod == null) return null;
        
        return switch (postmanMethod.toUpperCase()) {
            case "GET" -> pathItem.getGet() != null ? "GET" : null;
            case "POST" -> pathItem.getPost() != null ? "POST" : null;
            case "PUT" -> pathItem.getPut() != null ? "PUT" : null;
            case "DELETE" -> pathItem.getDelete() != null ? "DELETE" : null;
            case "PATCH" -> pathItem.getPatch() != null ? "PATCH" : null;
            case "HEAD" -> pathItem.getHead() != null ? "HEAD" : null;
            case "OPTIONS" -> pathItem.getOptions() != null ? "OPTIONS" : null;
            default -> null;
        };
    }
    
    private File saveToTempFile(MultipartFile file, String prefix, String suffix) throws Exception {
        Path tempFile = Files.createTempFile(prefix, suffix);
        Files.copy(file.getInputStream(), tempFile, StandardCopyOption.REPLACE_EXISTING);
        return tempFile.toFile();
    }
    
    public ValidationReport getMainReport(String reportId) {
        return mainReports.get(reportId);
    }
    
    public ValidationReport getMockReport(String reportId) {
        return mockReports.get(reportId);
    }
    
    private static class MatchResult {
        String specPath;
        String method;
        
        MatchResult(String specPath, String method) {
            this.specPath = specPath;
            this.method = method;
        }
    }
}

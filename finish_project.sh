#!/bin/bash

# Controller
cat > src/main/java/com/controller/ApiValidatorController.java << 'EOFCTRL'
package com.controller;

import com.model.ValidationReport;
import com.report.HtmlReportGenerator;
import com.service.ValidationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "OpenAPI Postman Validator")
public class ApiValidatorController {
    private static final Logger log = LoggerFactory.getLogger(ApiValidatorController.class);
    
    @Autowired private ValidationService validationService;
    @Autowired private HtmlReportGenerator reportGenerator;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and Validate", description = "Upload spec and both collections")
    public ResponseEntity<Map<String, Object>> uploadAndValidate(
            @Parameter(required = true) @RequestParam("specFile") MultipartFile specFile,
            @Parameter(required = true) @RequestParam("mainCollection") MultipartFile mainCollection,
            @Parameter(required = true) @RequestParam("mockCollection") MultipartFile mockCollection) {
        
        log.info("Upload request: {}, {}, {}", specFile.getOriginalFilename(), 
                mainCollection.getOriginalFilename(), mockCollection.getOriginalFilename());
        
        try {
            if (specFile.isEmpty() || mainCollection.isEmpty() || mockCollection.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "All files required"));
            }
            
            Map<String, String> result = validationService.executeValidation(specFile, mainCollection, mockCollection);
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Validation completed for MAIN and MOCK collections");
            response.put("mainReportId", result.get("mainReportId"));
            response.put("mockReportId", result.get("mockReportId"));
            response.put("downloadLinks", Map.of(
                "mainReport", "/api/v1/report/main/" + result.get("mainReportId"),
                "mockReport", "/api/v1/report/mock/" + result.get("mockReportId")
            ));
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Validation failed", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/report/main/{reportId}")
    @Operation(summary = "Download MAIN Report")
    public ResponseEntity<String> downloadMainReport(@PathVariable String reportId) {
        ValidationReport report = validationService.getMainReport(reportId);
        if (report == null) return ResponseEntity.notFound().build();
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_HTML);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=spec-vs-main-" + reportId + ".html");
        
        return ResponseEntity.ok().headers(headers).body(reportGenerator.generateReport(report));
    }

    @GetMapping("/report/mock/{reportId}")
    @Operation(summary = "Download MOCK Report")
    public ResponseEntity<String> downloadMockReport(@PathVariable String reportId) {
        ValidationReport report = validationService.getMockReport(reportId);
        if (report == null) return ResponseEntity.notFound().build();
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_HTML);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=spec-vs-mock-" + reportId + ".html");
        
        return ResponseEntity.ok().headers(headers).body(reportGenerator.generateReport(report));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "OpenAPI Postman Validator", "version", "1.0.0"));
    }
}
EOFCTRL

# Swagger Config
cat > src/main/java/com/config/SwaggerConfig.java << 'EOFCFG'
package com.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("OpenAPI Postman Validator")
                .version("1.0.0")
                .description("Validates OpenAPI specs against MAIN and MOCK Postman collections"));
    }
}
EOFCFG

# HTML Generator
cat > src/main/java/com/report/HtmlReportGenerator.java << 'EOFRPT'
package com.report;

import com.model.ValidationReport;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import java.time.format.DateTimeFormatter;

@Component
public class HtmlReportGenerator {
    private final TemplateEngine templateEngine;

    public HtmlReportGenerator() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(false);
        
        this.templateEngine = new TemplateEngine();
        this.templateEngine.setTemplateResolver(resolver);
    }

    public String generateReport(ValidationReport report) {
        Context context = new Context();
        context.setVariable("report", report);
        context.setVariable("dateFormatter", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return templateEngine.process("validation-report", context);
    }
}
EOFRPT

echo "All Java files created successfully!"

package com.parser;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;

@Component
public class OpenAPIParser {
    
    private static final Logger log = LoggerFactory.getLogger(OpenAPIParser.class);
    
    public SwaggerParseResult parseWithResult(File specFile) {
        log.info("Parsing OpenAPI spec file: {}", specFile.getName());
        
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        options.setResolveFully(true);
        
        SwaggerParseResult result = new OpenAPIV3Parser().readLocation(
            specFile.getAbsolutePath(), null, options
        );
        
        if (result.getOpenAPI() != null) {
            log.info("OpenAPI spec parsed successfully");
        } else {
            log.warn("OpenAPI spec parsing failed");
            if (result.getMessages() != null && !result.getMessages().isEmpty()) {
                result.getMessages().forEach(msg -> log.warn("Parse message: {}", msg));
            }
        }
        
        return result;
    }
    
    public OpenAPI parse(File specFile) {
        SwaggerParseResult result = parseWithResult(specFile);
        return result.getOpenAPI();
    }
    
    public boolean isValid(SwaggerParseResult parseResult) {
        return parseResult != null && parseResult.getOpenAPI() != null;
    }
    
    public String getValidationMessage(SwaggerParseResult parseResult) {
        if (isValid(parseResult)) {
            return "✅ Given OpenAPI spec file is according to OpenAPI 3.x standards";
        } else {
            StringBuilder sb = new StringBuilder(
                "❌ Given OpenAPI spec file is NOT according to OpenAPI 3.x standards"
            );
            if (parseResult != null && parseResult.getMessages() != null && 
                !parseResult.getMessages().isEmpty()) {
                sb.append(". Issues found:");
                for (String msg : parseResult.getMessages()) {
                    sb.append("\n- ").append(msg);
                }
            }
            return sb.toString();
        }
    }
}

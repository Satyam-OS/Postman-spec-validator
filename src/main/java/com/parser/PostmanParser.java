package com.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.model.PostmanCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;

@Component
public class PostmanParser {
    
    private static final Logger log = LoggerFactory.getLogger(PostmanParser.class);
    private final ObjectMapper objectMapper;
    
    public PostmanParser() {
        this.objectMapper = new ObjectMapper();
    }
    
    public PostmanCollection parse(File collectionFile) throws Exception {
        log.info("Parsing Postman collection file: {}", collectionFile.getName());
        
        PostmanCollection collection = objectMapper.readValue(collectionFile, PostmanCollection.class);
        
        int requestCount = collection.getAllRequests().size();
        log.info("Postman collection parsed successfully. Found {} requests", requestCount);
        
        return collection;
    }
}

package com.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class PostmanCollection {
    
    private Info info;
    
    @Builder.Default
    private List<Item> item = new ArrayList<>();
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Info {
        private String name;
        private String schema;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Item {
        private String name;
        private Request request;
        private List<Item> item;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Request {
        private String method;
        private Url url;
        private List<Header> header;
        private Body body;
    }
    
    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Url {
        private String raw;
        private List<String> path;
        private List<QueryParam> query;
        
        // Handle both string URLs and object URLs
        @JsonCreator
        public static Url create(Object value) {
            Url url = new Url();
            
            if (value instanceof String) {
                // URL is a plain string
                url.raw = (String) value;
                url.path = new ArrayList<>();
                url.query = new ArrayList<>();
            } else if (value instanceof com.fasterxml.jackson.databind.JsonNode) {
                // URL is an object - Jackson will handle normal deserialization
                JsonNode node = (JsonNode) value;
                if (node.has("raw")) {
                    url.raw = node.get("raw").asText();
                }
                // path and query will be set by normal deserialization
                url.path = new ArrayList<>();
                url.query = new ArrayList<>();
            }
            
            return url;
        }
        
        public String getFullPath() {
            if (path != null && !path.isEmpty()) {
                return "/" + String.join("/", path);
            }
            
            if (raw != null) {
                String url = raw;
                if (url.contains("?")) {
                    url = url.substring(0, url.indexOf("?"));
                }
                if (url.contains("://")) {
                    url = url.substring(url.indexOf("://") + 3);
                }
                if (url.contains("/")) {
                    return url.substring(url.indexOf("/"));
                }
            }
            
            return "/";
        }
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Header {
        private String key;
        private String value;
        private Boolean disabled;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QueryParam {
        private String key;
        private String value;
        private Boolean disabled;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Body {
        private String mode;
        private String raw;
        private JsonNode formdata;
        private JsonNode urlencoded;
    }
    
    public List<Item> getAllRequests() {
        List<Item> requests = new ArrayList<>();
        collectRequests(this.item, requests);
        return requests;
    }
    
    private void collectRequests(List<Item> items, List<Item> requests) {
        if (items == null) {
            return;
        }
        
        for (Item item : items) {
            if (item.getRequest() != null) {
                requests.add(item);
            }
            if (item.getItem() != null) {
                collectRequests(item.getItem(), requests);
            }
        }
    }
}

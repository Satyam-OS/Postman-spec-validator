#!/bin/bash
echo "=========================================="
echo "OpenAPI Postman Validator (Java 21)"
echo "=========================================="
echo ""

if ! command -v java &> /dev/null; then
    echo "ERROR: Java not installed!"
    exit 1
fi

echo "Starting application..."
echo ""
mvn spring-boot:run

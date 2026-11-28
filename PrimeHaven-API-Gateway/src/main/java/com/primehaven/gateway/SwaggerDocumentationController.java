package com.primehaven.gateway;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class SwaggerDocumentationController {

    private static final String SWAGGER_HTML = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>PrimeHaven Real Estate Platform - Swagger UI</title>
              <link rel="stylesheet" type="text/css" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css" />
              <link rel="icon" type="image/png" href="https://unpkg.com/swagger-ui-dist@5/favicon-32x32.png" sizes="32x32" />
              <link rel="icon" type="image/png" href="https://unpkg.com/swagger-ui-dist@5/favicon-16x16.png" sizes="16x16" />
              <style>
                html { box-sizing: border-box; overflow-y: scroll; }
                *, *:before, *:after { box-sizing: inherit; }
                body { margin: 0; background: #fafafa; font-family: sans-serif; }
                .topbar { background-color: #1a365d !important; }
                .topbar .download-url-wrapper { display: none !important; }
                .prime-header {
                  background: linear-gradient(135deg, #1e3a8a 0%, #0f172a 100%);
                  color: white;
                  padding: 16px 28px;
                  box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);
                  display: flex;
                  align-items: center;
                  justify-content: space-between;
                }
                .prime-header h1 { margin: 0; font-size: 20px; font-weight: 700; letter-spacing: 0.5px; }
                .prime-badge {
                  background: #10b981;
                  color: white;
                  padding: 4px 10px;
                  border-radius: 9999px;
                  font-size: 12px;
                  font-weight: 600;
                }
              </style>
            </head>
            <body>
              <div class="prime-header">
                <h1>PrimeHaven Real Estate Microservices API</h1>
                <span class="prime-badge">Gateway Port 8080</span>
              </div>
              <div id="swagger-ui"></div>
              <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
              <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-standalone-preset.js"></script>
              <script>
                window.onload = function() {
                  window.ui = SwaggerUIBundle({
                    url: '/v3/api-docs',
                    dom_id: '#swagger-ui',
                    deepLinking: true,
                    presets: [
                      SwaggerUIBundle.presets.apis,
                      SwaggerUIStandalonePreset
                    ],
                    plugins: [
                      SwaggerUIBundle.plugins.DownloadUrl
                    ],
                    layout: "StandaloneLayout",
                    persistAuthorization: true
                  });
                };
              </script>
            </body>
            </html>
            """;

    private static final String OPENAPI_JSON = """
            {
              "openapi": "3.0.1",
              "info": {
                "title": "PrimeHaven Real Estate Microservices API",
                "description": "Comprehensive API Documentation for PrimeHaven Real Estate Platform routed via API Gateway.",
                "version": "1.0.0"
              },
              "servers": [
                {
                  "url": "http://localhost:8080",
                  "description": "PrimeHaven API Gateway (Port 8080)"
                }
              ],
              "tags": [
                { "name": "Authentication", "description": "User registration, login, and token validation" },
                { "name": "Properties", "description": "Property listings, search, and management" },
                { "name": "Inquiries", "description": "Buyer/client inquiries on properties" },
                { "name": "Visits", "description": "Scheduling and viewing property visits" },
                { "name": "Payments", "description": "Simulated payment processing with automated Gmail receipts" },
                { "name": "Actuator", "description": "System health and gateway routes" }
              ],
              "paths": {
                "/auth/login": {
                  "post": {
                    "tags": ["Authentication"],
                    "summary": "Authenticate user and generate JWT token",
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "username": { "type": "string", "example": "admin" },
                              "password": { "type": "string", "example": "admin123" }
                            },
                            "required": ["username", "password"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "200": { "description": "Login successful - returns JWT token" },
                      "401": { "description": "Invalid credentials" }
                    }
                  }
                },
                "/auth/register": {
                  "post": {
                    "tags": ["Authentication"],
                    "summary": "Register a new user account",
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "username": { "type": "string", "example": "admin" },
                              "password": { "type": "string", "example": "admin123" },
                              "role": { "type": "string", "example": "ADMIN" }
                            },
                            "required": ["username", "password"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "201": { "description": "User registered successfully" },
                      "400": { "description": "Validation error or username/email already exists" }
                    }
                  }
                },
                "/auth/validate": {
                  "get": {
                    "tags": ["Authentication"],
                    "summary": "Validate an existing JWT token",
                    "security": [{ "bearerAuth": [] }],
                    "responses": {
                      "200": { "description": "Token is valid" },
                      "401": { "description": "Token is invalid or expired" }
                    }
                  }
                },
                "/properties": {
                  "get": {
                    "tags": ["Properties"],
                    "summary": "List all properties (Public)",
                    "responses": {
                      "200": { "description": "List of available properties" }
                    }
                  },
                  "post": {
                    "tags": ["Properties"],
                    "summary": "Create a new property listing (Requires ADMIN JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "title": { "type": "string", "example": "Mythili Villa" },
                              "description": { "type": "string", "example": "3 BHK sea-facing villa with private pool" },
                              "location": { "type": "string", "example": "Goa Beach Road" },
                              "price": { "type": "number", "example": 9500000.00 },
                              "status": { "type": "string", "example": "AVAILABLE" }
                            },
                            "required": ["title", "location", "price"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "201": { "description": "Property created" },
                      "400": { "description": "Validation error" },
                      "401": { "description": "Unauthorized" },
                      "403": { "description": "Forbidden (ADMIN role required)" }
                    }
                  }
                },
                "/properties/{id}": {
                  "get": {
                    "tags": ["Properties"],
                    "summary": "Get property details by ID (Public)",
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "responses": {
                      "200": { "description": "Property details" },
                      "404": { "description": "Property not found" }
                    }
                  },
                  "put": {
                    "tags": ["Properties"],
                    "summary": "Update an existing property (Requires ADMIN JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "title": { "type": "string", "example": "Updated Villa Title" },
                              "description": { "type": "string", "example": "Updated description" },
                              "location": { "type": "string", "example": "Goa" },
                              "price": { "type": "number", "example": 10500000.00 },
                              "status": { "type": "string", "example": "AVAILABLE" }
                            },
                            "required": ["title", "location", "price"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "200": { "description": "Property updated" },
                      "404": { "description": "Property not found" }
                    }
                  },
                  "delete": {
                    "tags": ["Properties"],
                    "summary": "Delete property by ID (Requires ADMIN JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "responses": {
                      "204": { "description": "Property deleted" },
                      "404": { "description": "Property not found" }
                    }
                  }
                },
                "/properties/instance-info": {
                  "get": {
                    "tags": ["Properties"],
                    "summary": "Get load-balanced instance port info (Load Balancing Demo)",
                    "responses": {
                      "200": { "description": "Server instance port (e.g. 8081 or 8085)" }
                    }
                  }
                },
                "/inquiries": {
                  "get": {
                    "tags": ["Inquiries"],
                    "summary": "List inquiries (ADMIN sees all; USER sees own inquiries)",
                    "security": [{ "bearerAuth": [] }],
                    "responses": {
                      "200": { "description": "List of inquiries" }
                    }
                  },
                  "post": {
                    "tags": ["Inquiries"],
                    "summary": "Submit a new property inquiry (Requires JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "propertyId": { "type": "integer", "example": 1 },
                              "userId": { "type": "integer", "example": 1 },
                              "message": { "type": "string", "example": "I am interested in scheduling a walkthrough." }
                            },
                            "required": ["propertyId", "message"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "201": { "description": "Inquiry submitted" }
                    }
                  }
                },
                "/inquiries/my": {
                  "get": {
                    "tags": ["Inquiries"],
                    "summary": "Get inquiries submitted by the authenticated user (Requires JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "responses": {
                      "200": { "description": "User inquiries" }
                    }
                  }
                },
                "/inquiries/{id}": {
                  "get": {
                    "tags": ["Inquiries"],
                    "summary": "Get inquiry by ID (Owner or ADMIN)",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "responses": {
                      "200": { "description": "Inquiry details" },
                      "403": { "description": "Forbidden" },
                      "404": { "description": "Not found" }
                    }
                  },
                  "delete": {
                    "tags": ["Inquiries"],
                    "summary": "Delete inquiry by ID (Owner or ADMIN)",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "responses": {
                      "204": { "description": "Inquiry deleted" }
                    }
                  }
                },
                "/visits": {
                  "get": {
                    "tags": ["Visits"],
                    "summary": "List visits (ADMIN sees all; USER sees own visits)",
                    "security": [{ "bearerAuth": [] }],
                    "responses": {
                      "200": { "description": "List of scheduled visits" }
                    }
                  },
                  "post": {
                    "tags": ["Visits"],
                    "summary": "Schedule a property visit (Requires JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "propertyId": { "type": "integer", "example": 1 },
                              "userId": { "type": "integer", "example": 1 },
                              "visitDate": { "type": "string", "format": "date", "example": "2026-12-05" },
                              "notes": { "type": "string", "example": "Please arrange entry key at security." }
                            },
                            "required": ["propertyId", "visitDate"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "201": { "description": "Visit scheduled" }
                    }
                  }
                },
                "/visits/my": {
                  "get": {
                    "tags": ["Visits"],
                    "summary": "Get visits scheduled by the authenticated user (Requires JWT)",
                    "security": [{ "bearerAuth": [] }],
                    "responses": {
                      "200": { "description": "User visits" }
                    }
                  }
                },
                "/visits/{id}/status": {
                  "patch": {
                    "tags": ["Visits"],
                    "summary": "Update visit status (USER may CANCELLED; ADMIN may CONFIRMED/COMPLETED)",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "status": { "type": "string", "example": "CONFIRMED" },
                              "notes": { "type": "string", "example": "Confirmed by property agent" }
                            },
                            "required": ["status"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "200": { "description": "Visit status updated" },
                      "403": { "description": "Forbidden" }
                    }
                  }
                },
                "/payments/process": {
                  "post": {
                    "tags": ["Payments"],
                    "summary": "Process simulated property payment and send real email receipt",
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "properties": {
                              "propertyId": { "type": "integer", "example": 1 },
                              "payerUserId": { "type": "integer", "example": 1 },
                              "payerEmail": { "type": "string", "example": "2400032271cse1@gmail.com" },
                              "payerName": { "type": "string", "example": "Sudheeshna" },
                              "amount": { "type": "number", "example": 50000.00 },
                              "paymentMethod": { "type": "string", "example": "UPI" }
                            },
                            "required": ["propertyId", "payerUserId", "payerEmail", "payerName", "amount", "paymentMethod"]
                          }
                        }
                      }
                    },
                    "responses": {
                      "201": { "description": "Payment successful and email receipt sent" }
                    }
                  }
                },
                "/payments": {
                  "get": {
                    "tags": ["Payments"],
                    "summary": "Get all payment transactions",
                    "responses": {
                      "200": { "description": "List of payments" }
                    }
                  }
                },
                "/payments/{id}": {
                  "get": {
                    "tags": ["Payments"],
                    "summary": "Get payment receipt by ID",
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "responses": {
                      "200": { "description": "Payment details" }
                    }
                  }
                },
                "/payments/transaction/{transactionId}": {
                  "get": {
                    "tags": ["Payments"],
                    "summary": "Get payment receipt by transaction ID",
                    "parameters": [
                      { "name": "transactionId", "in": "path", "required": true, "schema": { "type": "string" }, "example": "TXN-20261129-A1B2C3D4" }
                    ],
                    "responses": {
                      "200": { "description": "Payment details" },
                      "404": { "description": "Transaction not found" }
                    }
                  }
                },
                "/payments/user/{userId}": {
                  "get": {
                    "tags": ["Payments"],
                    "summary": "Get payment history for a specific user",
                    "parameters": [
                      { "name": "userId", "in": "path", "required": true, "schema": { "type": "integer" }, "example": 1 }
                    ],
                    "responses": {
                      "200": { "description": "User payments" }
                    }
                  }
                },
                "/actuator/health": {
                  "get": {
                    "tags": ["Actuator"],
                    "summary": "Check API Gateway health status",
                    "responses": {
                      "200": { "description": "Service UP status" }
                    }
                  }
                }
              },
              "components": {
                "securitySchemes": {
                  "bearerAuth": {
                    "type": "http",
                    "scheme": "bearer",
                    "bearerFormat": "JWT"
                  }
                }
              }
            }
            """;

    @GetMapping(value = {"/swagger-ui.html", "/swagger-ui", "/swagger-ui/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public Mono<String> swaggerUi() {
        return Mono.just(SWAGGER_HTML);
    }

    @GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<String> apiDocs() {
        return Mono.just(OPENAPI_JSON);
    }
}

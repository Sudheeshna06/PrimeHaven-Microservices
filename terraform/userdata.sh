#!/bin/bash
set -e
exec > /var/log/primehaven-setup.log 2>&1

echo "=== PrimeHaven Setup Starting ==="

# Install Docker
dnf update -y
dnf install -y docker
systemctl start docker
systemctl enable docker
usermod -aG docker ec2-user

# Install Docker Compose v2
mkdir -p /usr/local/lib/docker/cli-plugins
curl -fsSL "https://github.com/docker/compose/releases/download/v2.29.7/docker-compose-linux-x86_64" -o /usr/local/bin/docker-compose
chmod +x /usr/local/bin/docker-compose

# Create app directory
mkdir -p /opt/primehaven
cd /opt/primehaven

# Write MySQL init script (creates all 5 databases)
cat > init.sql << 'SQL'
CREATE DATABASE IF NOT EXISTS primehaven_auth_db;
CREATE DATABASE IF NOT EXISTS primehaven_property_db;
CREATE DATABASE IF NOT EXISTS primehaven_inquiry_db;
CREATE DATABASE IF NOT EXISTS primehaven_visit_db;
CREATE DATABASE IF NOT EXISTS primehaven_payment_db;
GRANT ALL PRIVILEGES ON primehaven_auth_db.* TO 'primehaven'@'%';
GRANT ALL PRIVILEGES ON primehaven_property_db.* TO 'primehaven'@'%';
GRANT ALL PRIVILEGES ON primehaven_inquiry_db.* TO 'primehaven'@'%';
GRANT ALL PRIVILEGES ON primehaven_visit_db.* TO 'primehaven'@'%';
GRANT ALL PRIVILEGES ON primehaven_payment_db.* TO 'primehaven'@'%';
FLUSH PRIVILEGES;
SQL

# Write docker-compose.yml
cat > docker-compose.yml << 'COMPOSE'
networks:
  primehaven-network:
    driver: bridge

volumes:
  mysql-data:

services:
  mysql:
    image: mysql:8.0
    container_name: primehaven-mysql
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_USER: primehaven
      MYSQL_PASSWORD: primehaven123
      MYSQL_DATABASE: primehaven_auth_db
    volumes:
      - mysql-data:/var/lib/mysql
      - /opt/primehaven/init.sql:/docker-entrypoint-initdb.d/init.sql
    networks:
      - primehaven-network
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-u", "root", "-proot"]
      interval: 10s
      timeout: 5s
      retries: 15
    restart: unless-stopped

  eureka-server:
    image: sudheeshnakodumuru/primehaven-eureka-server:latest
    container_name: primehaven-eureka
    ports:
      - "8761:8761"
    networks:
      - primehaven-network
    restart: unless-stopped

  auth-service:
    image: sudheeshnakodumuru/primehaven-auth-service:latest
    container_name: primehaven-auth
    networks:
      - primehaven-network
    depends_on:
      mysql:
        condition: service_healthy
      eureka-server:
        condition: service_started
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/primehaven_auth_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      - SPRING_DATASOURCE_USERNAME=primehaven
      - SPRING_DATASOURCE_PASSWORD=primehaven123
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - JWT_SECRET=${jwt_secret}
      - SPRING_JPA_HIBERNATE_DDL_AUTO=update
    restart: unless-stopped

  property-service:
    image: sudheeshnakodumuru/primehaven-property-service:latest
    container_name: primehaven-property
    networks:
      - primehaven-network
    depends_on:
      mysql:
        condition: service_healthy
      eureka-server:
        condition: service_started
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/primehaven_property_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      - SPRING_DATASOURCE_USERNAME=primehaven
      - SPRING_DATASOURCE_PASSWORD=primehaven123
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - JWT_SECRET=${jwt_secret}
      - SPRING_JPA_HIBERNATE_DDL_AUTO=update
    restart: unless-stopped

  inquiry-service:
    image: sudheeshnakodumuru/primehaven-inquiry-service:latest
    container_name: primehaven-inquiry
    networks:
      - primehaven-network
    depends_on:
      mysql:
        condition: service_healthy
      eureka-server:
        condition: service_started
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/primehaven_inquiry_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      - SPRING_DATASOURCE_USERNAME=primehaven
      - SPRING_DATASOURCE_PASSWORD=primehaven123
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - JWT_SECRET=${jwt_secret}
      - SPRING_JPA_HIBERNATE_DDL_AUTO=update
    restart: unless-stopped

  visit-service:
    image: sudheeshnakodumuru/primehaven-visit-service:latest
    container_name: primehaven-visit
    networks:
      - primehaven-network
    depends_on:
      mysql:
        condition: service_healthy
      eureka-server:
        condition: service_started
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/primehaven_visit_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      - SPRING_DATASOURCE_USERNAME=primehaven
      - SPRING_DATASOURCE_PASSWORD=primehaven123
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - JWT_SECRET=${jwt_secret}
      - SPRING_JPA_HIBERNATE_DDL_AUTO=update
    restart: unless-stopped

  payment-service:
    image: sudheeshnakodumuru/primehaven-payment-service:latest
    container_name: primehaven-payment
    networks:
      - primehaven-network
    depends_on:
      mysql:
        condition: service_healthy
      eureka-server:
        condition: service_started
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/primehaven_payment_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
      - SPRING_DATASOURCE_USERNAME=primehaven
      - SPRING_DATASOURCE_PASSWORD=primehaven123
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - JWT_SECRET=${jwt_secret}
      - MAIL_USERNAME=2400032271cse1@gmail.com
      - SPRING_JPA_HIBERNATE_DDL_AUTO=update
    restart: unless-stopped

  api-gateway:
    image: sudheeshnakodumuru/primehaven-api-gateway:latest
    container_name: primehaven-gateway
    ports:
      - "80:8080"
      - "8080:8080"
    networks:
      - primehaven-network
    depends_on:
      - eureka-server
    environment:
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - JWT_SECRET=${jwt_secret}
    restart: unless-stopped
COMPOSE

# Pull and start all containers
docker-compose pull
docker-compose up -d

echo "=== PrimeHaven Setup Complete ==="

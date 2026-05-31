# ==========================================
# ETAPA 1: Construcción (Build)
# Usamos una imagen pesada con Maven para compilar el código
# ==========================================
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /build

# TRUCO DE EXAMEN: Copiamos PRIMERO solo el pom.xml
COPY pom.xml .

# Descargamos las dependencias. Gracias a copiar solo el pom.xml antes,
# Docker guardará en caché este paso. Si luego cambias el código Java, 
# no tendrás que volver a descargar todo internet.
RUN mvn dependency:go-offline

# AHORA copiamos el código fuente y compilamos
COPY src ./src
RUN mvn clean package -DskipTests

# ==========================================
# ETAPA 2: Producción (Runtime)
# Usamos una imagen súper ligera solo con lo necesario para correr
# ==========================================
FROM eclipse-temurin:17-jre-alpine

# Instalamos Nginx y Supervisord en la imagen de Alpine Linux
RUN apk add --no-cache nginx supervisor

WORKDIR /app

# Copiamos el archivo .jar desde la "ETAPA 1" (builder) a esta nueva imagen
COPY --from=builder /build/target/inventario-0.0.1-SNAPSHOT.jar /app/inventario.jar

# Copiamos nuestros archivos de configuración
COPY nginx.conf /etc/nginx/nginx.conf
COPY supervisord.conf /etc/supervisord.conf

# Creamos la carpeta donde H2 guardará el archivo de base de datos
RUN mkdir -p /app/data

# Exponemos el puerto 80 (el de Nginx) al mundo exterior
EXPOSE 80

# Le decimos a Docker que ejecute Supervisord como proceso principal (PID 1)
CMD ["/usr/bin/supervisord", "-c", "/etc/supervisord.conf"]
package com.distribuidos.inventario.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.distribuidos.inventario.model.Producto;
import com.distribuidos.inventario.repository.ProductoRepository;

@RestController
@RequestMapping("/productos")
public class ProductoController {

    @Autowired
    private ProductoRepository repository;

    @GetMapping
    public List<Producto> listarProductos() {
        return repository.findAll();
    }

    @PostMapping
    public Producto crearProducto(@RequestBody Producto producto) {
        return repository.save(producto);
    }
}
/*
¿Por qué esa imagen base?
Se eligió eclipse-temurin:17-jre-alpine para la etapa de producción. Al usar la versión jre (Java Runtime Environment) en lugar del JDK completo, y montarla sobre alpine (una distribución de Linux de apenas ~5MB), reducimos drásticamente el tamaño final de la imagen y minimizamos la superficie de ataque para vulnerabilidades de seguridad.

¿Por qué esa estrategia de build?
Se utilizó una construcción multi-etapa (multi-stage build). Esto permite usar una imagen pesada con Maven en la "Etapa 1" para compilar el código y descargar dependencias, pero luego extraer únicamente el archivo .jar resultante para meterlo en la imagen ligera de la "Etapa 2". Así, el código fuente y las herramientas de compilación nunca llegan al entorno de producción.

¿Qué gestor de procesos usa y por qué?
Se utiliza Supervisord. Docker está diseñado para rastrear un único proceso principal (PID 1). Como la rúbrica exige ejecutar simultáneamente Nginx y Spring Boot en un solo contenedor, Supervisord asume el rol de PID 1, encargándose de levantar ambos servicios en segundo plano, redirigir sus logs a la consola (/dev/stdout) y reiniciarlos automáticamente (autorestart=true) si alguno colapsa.

¿Qué motor de base de datos eligió y qué implicaciones tiene esa elección?
Dado que todo debe correr en una imagen única sin dependencias externas, se asume una base de datos embebida basada en archivos como H2 (en modo file) o SQLite. La implicación positiva es la nula latencia de red (todo está en el mismo disco virtual), pero la implicación negativa es que imposibilita el escalado horizontal: si levantamos dos contenedores iguales, cada uno tendría su propia base de datos aislada e inconsistente con la del otro.

¿Cómo persisten los datos si el contenedor se reinicia?
Para evitar que la base de datos se borre al destruir el contenedor, se configuró la creación del directorio /app/data en el Dockerfile. En producción, esto se debe mapear a un Volumen de Docker mediante el comando de ejecución (ej. -v mi_volumen_local:/app/data), asegurando que el archivo de la base de datos resida físicamente en la máquina host.

¿Qué ventaja concreta ofrece el orden en que copió los archivos dentro del Dockerfile? ¿Qué pasaría si lo hiciera en orden inverso?
La ventaja es aprovechar el caché de capas de Docker. Al copiar solo el pom.xml y ejecutar la descarga de dependencias (mvn dependency:go-offline) antes de copiar el código fuente (src), Docker guarda esas dependencias pesadas en memoria. Si modificamos una sola línea de código Java y hacemos un nuevo build, Docker reutilizará la caché de las dependencias y compilará en segundos. Si se hiciera en orden inverso (copiar todo junto al principio), cualquier mínimo cambio en el código invalidaría la caché, obligando a descargar "todo internet" en cada build.

¿Qué información debería agregar en Docker Hub para que otro desarrollador pueda usar su imagen sin necesitar acceso al código fuente?
La documentación (README) en Docker Hub debe incluir obligatoriamente:

El comando exacto para ejecutarla (docker run -d -p 80:80 -v mi_data:/app/data tu_usuario/tu_imagen:tag).

Qué puertos expone el contenedor (en este caso el 80 para Nginx).

Las rutas de los volúmenes necesarios para persistir datos (/app/data).

Cualquier variable de entorno requerida para configurar la base de datos o la API.

Parte 4 — Verificación Funcional
Si al ejecutar el contenedor la aplicación Spring Boot tarda 15 segundos en arrancar pero Nginx arranca en 1 segundo, ¿qué problema podría ocurrir y cómo lo resolvería?
El problema: Nginx estará listo inmediatamente y empezará a aceptar peticiones HTTP, pero al intentar enviarlas por el proxy_pass hacia Spring Boot (que aún se está inicializando), Nginx no encontrará respuesta y devolverá un error 502 Bad Gateway al usuario durante esos 15 segundos.
La solución: A nivel de infraestructura, se puede implementar un script como wait-for-it.sh en el comando de inicio para que Nginx no arranque hasta que el puerto 5000 responda. A nivel de Nginx, se pueden configurar directivas como proxy_connect_timeout y una página de error personalizada que indique al usuario "Servicio iniciando, recargue en unos segundos" en lugar de un 502 genérico.

*/


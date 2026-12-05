# SweetSpirits

Plataforma compuesta por varios servicios backend (Spring Boot + MySQL) levantados con Docker Compose, un **API Gateway** que es el punto de entrada único al backend, y un frontend aparte.

El repositorio `SweetSpirits-Backend` contiene los microservicios, el `docker-compose.yml`, el `.env` y `mysql-init`. El **frontend** es un repositorio aparte que se clona **dentro** de esta carpeta.

## Arquitectura

```
Frontend (5173) ──► Gateway (8080) ──┬──► Usuarios  (8082)  [usuarios, comentarios]
                                     ├──► Productos (8081)  [productos, categorías]
                                     ├──► Compras   (8083)
                                     └──► Blogs     (8084)
```

## Estructura de carpetas

```
SweetSpirits-Backend/
├── docker-compose.yml
├── .env
├── README.md
├── mysql-init/
├── Usuarios/
├── Productos/
├── Blogs/
├── Compras/
├── Gateway/
└── SweetSpirits-Frontend/     ← se clona aquí (repo aparte)
```

## Requisitos

- [Docker](https://www.docker.com/) y Docker Compose v2
- [Node.js](https://nodejs.org/) (LTS) y npm, para el frontend
- Puertos libres: `3307`, `8080`, `8081`, `8082`, `8083`, `8084` y `5173`

## 1. Clonar los repositorios

Primero el backend (incluye microservicios, gateway, docker, `.env` y `mysql-init`):

```bash
git clone <url-repo-SweetSpirits-Backend>
cd SweetSpirits-Backend
```

Luego el frontend, **dentro** de la carpeta del backend:

```bash
git clone <url-repo-frontend> SweetSpirits-Frontend
```

## 2. Configurar variables de entorno

Crea (si no existe en el repositorio) un archivo `.env` en la raíz de `SweetSpirits-Backend`:

```env
MYSQL_ROOT_PASSWORD=<password-root>
MYSQL_USER=sweetspirits
MYSQL_PASSWORD=<password-usuario>
JWT_SECRET=<secreto-jwt-en-base64>
```

Para generar un `JWT_SECRET` seguro:

```bash
openssl rand -base64 32
```

> ⚠️ El `JWT_SECRET` debe estar en **Base64** y ser **el mismo** para el servicio de Usuarios (que firma los tokens) y para el Gateway (que los valida). Si difieren, el Gateway rechazará todos los tokens con `401`.

## 3. Levantar el backend (Docker Compose)

Desde `SweetSpirits-Backend`:

```bash
docker compose up -d --build
```

Esto levanta MySQL, los cuatro microservicios y el Gateway. MySQL arranca primero y los demás esperan a que esté saludable (healthcheck).

| Servicio  | Contenedor  | Puerto | Base de datos           |
|-----------|-------------|--------|-------------------------|
| MySQL     | `mysql`     | 3307   | —                       |
| Usuarios  | `Usuarios`  | 8082   | `sweetspirits_usuarios` |
| Productos | `Productos` | 8081   | `sweetspirits_productos`|
| Blogs     | `Blogs`     | 8084   | `sweetspirits_blogs`    |
| Compras   | `Compras`   | 8083   | `sweetspirits_compras`  |
| Gateway   | `Gateway`   | 8080   | —                       |

MySQL se expone en el puerto **3307** del host (internamente es 3306) para no chocar con un MySQL local.

> Los scripts de `mysql-init` solo se ejecutan la **primera vez** que se crea el volumen. Si cambias los nombres de las bases de datos, ejecuta `docker compose down -v` y vuelve a levantar.

### Comandos útiles

```bash
docker compose ps                       # ver estado de los contenedores
docker compose logs -f                  # ver logs de todos los servicios
docker compose logs -f usuarios         # logs de un servicio puntual
docker compose logs -f gateway          # logs del gateway
docker compose down                     # detener y eliminar contenedores
docker compose down -v                  # además borra volúmenes (¡borra la base de datos!)
docker compose up -d --build usuarios   # reconstruir un solo servicio
docker compose up -d --build gateway    # reconstruir solo el gateway
docker compose stop                     # apagar los contenedores
```

## 4. Levantar el frontend

En otra terminal, desde `SweetSpirits-Backend`:

```bash
cd SweetSpirits-Frontend
npm install
npm run dev
```

Por defecto se abre en `http://localhost:5173` (o la URL que indique la consola).

# 2. Credenciales de prueba (ambiente de integración)
- Código de comercio: 597055555532
- API Key: ya viene incluida en el SDK como IntegrationApiKeys.WEBPAY
- Tarjeta de prueba VISA: 4051 8856 0044 6623, CVV 123, cualquier fecha futura
- En el login de prueba: RUT 11.111.111-1, clave 123
# E-commerce con microservicios

Proyecto de arquitectura de microservicios para un e-commerce, con Java 21 y Spring Boot 4.2. Cada servicio tiene su propia base de datos.

## Servicios

| Servicio | Base de datos | Estado |
|---|---|---|
| `product-service` | MongoDB 7.0 | CRUD de productos |
| `inventory-service` | MySQL 8.4 | Inventario por SKU |
| `order-service` | PostgreSQL 17 | Órdenes de compra |
| `discovery-server` | — | Servidor Eureka; los servicios aún no se registran en él |
| `notification-service` | — | Solo el proyecto base |

## Requisitos

- Docker con Docker Compose y BuildKit
- GNU Make
- Linux, para acceder desde el host a las IPs de los contenedores

No hace falta instalar Java ni Maven para desplegar: la compilación ocurre dentro de Docker.

## Puesta en marcha

1. Crea el archivo de variables y cambia las contraseñas:

   ```bash
   cp docs/deployment/.env.example docs/deployment/.env
   ```

   Si `.env` ya existe, no lo sobrescribas. Git lo ignora.

2. Despliega todo:

   ```bash
   make up
   ```

3. Comprueba el estado:

   ```bash
   make ps
   ```

## Red y direcciones

El compose no publica puertos en `localhost`. Cada contenedor tiene una IP fija en la red `ecommerce_net` (`10.50.0.0/24`).

| Servicio | API | Base de datos |
|---|---|---|
| product | `http://10.50.0.11:8080/api/v1/product` | `10.50.0.10:27017` |
| inventory | `http://10.50.0.21:8081/api/v1/inventory` | `10.50.0.20:3306` |
| order | `http://10.50.0.31:8082/api/v1/order` | `10.50.0.30:5432` |
| discovery (panel Eureka) | `http://10.50.0.40:8761` | — |

## Comandos

`make help` muestra la lista completa. `<s>` es `product`, `inventory` u `order`.

| Comando | Acción |
|---|---|
| `make up` | Despliega todos los servicios y bases de datos |
| `make down` | Elimina contenedores y red, conserva los datos |
| `make destroy` | Elimina contenedores, red, imágenes y carpetas de datos |
| `make build` / `make ps` / `make logs` | Construye, lista o muestra logs |
| `make up-<s>` | Despliega la base de datos y la aplicación |
| `make db-<s>` | Despliega solo la base de datos |
| `make app-<s>` | Despliega solo la aplicación; la base de datos debe estar en marcha |
| `make down-<s>` | Elimina la aplicación y su base de datos |
| `make down-db-<s>` / `make down-app-<s>` | Elimina solo una de las dos |
| `make logs-<s>` | Sigue los logs del servicio |
| `make clean-<s>` | Elimina el servicio y su carpeta de datos |

El servidor Eureka se gestiona con `make up-discovery`, `make down-discovery` y `make logs-discovery`.

`destroy` y `clean-<s>` piden confirmación; con `CONFIRM=1` se omite.

## API

Todas las rutas parten de las direcciones de la tabla anterior.

| Servicio | Método y ruta | Acción |
|---|---|---|
| product | `GET /product`, `GET /product/{id}` | Consultar |
| product | `POST /product`, `PUT /product/{id}`, `DELETE /product/{id}` | Crear, actualizar, eliminar |
| inventory | `GET /inventory`, `GET /inventory/{id}` | Consultar |
| inventory | `POST /inventory`, `PUT /inventory/{id}`, `DELETE /inventory/{id}` | Crear, actualizar, eliminar |
| order | `GET /order`, `GET /order/{id}`, `POST /order`, `DELETE /order/{id}` | Consultar, crear, eliminar |

Ejemplos:

```bash
curl -X POST http://10.50.0.11:8080/api/v1/product \
  -H 'Content-Type: application/json' \
  -d '{"name":"Teclado","description":"Mecánico","price":59.90}'

curl -X POST http://10.50.0.21:8081/api/v1/inventory \
  -H 'Content-Type: application/json' \
  -d '{"sku":"TEC-001","quantity":10}'

curl -X POST http://10.50.0.31:8082/api/v1/order \
  -H 'Content-Type: application/json' \
  -d '{"orderLineItemsList":[{"sku":"TEC-001","price":59.90,"quantity":1}]}'
```

## Datos

Las bases de datos guardan sus datos en el host:

| Base de datos | Carpeta |
|---|---|
| MongoDB | `/opt/lab/product-service-db` |
| MySQL | `/opt/lab/inventory-service-mysql` |
| PostgreSQL | `/opt/lab/order-service-db` |

Las contraseñas del `.env` se aplican solo al inicializar una carpeta vacía. Cambiarlas después no actualiza la base de datos existente.

## Estructura

```
.
├── Makefile
├── docs/deployment/          # Despliegue conjunto: compose, Dockerfile y variables
├── product-service/
├── inventory-service/
├── order-service/
├── discovery-server/
└── notification-service/
```

`product-service`, `inventory-service` y `order-service` conservan además un compose individual en su carpeta `docs/deployment`, con su propio `.env`. No lo levantes a la vez que el conjunto: comparten nombres de contenedor y carpetas de datos.

## Problemas conocidos

- `GET /inventory/{id}` y la consulta de stock `GET /inventory/{sku}` usan la misma ruta, por lo que Spring responde con un error de mapeo ambiguo.
- Las rutas inexistentes devuelven 500 en lugar de 404.

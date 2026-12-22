# E-commerce con microservicios

Proyecto de arquitectura de microservicios para un e-commerce, con Java 21 y Spring Boot 4.2. Cada servicio tiene su propia base de datos.

## Servicios

| Servicio | Puerto | Base de datos | Función |
|---|---|---|---|
| `api-gateway` | 9000 | — | Punto de entrada a product, order e inventory |
| `discovery-server` | 8761 | — | Registro de servicios (Eureka) |
| `config-server` | 8888 | — | Configuración centralizada desde Git (`config-data/`) |
| `product-service` | aleatorio | MongoDB 7.0 | CRUD de productos |
| `inventory-service` | aleatorio | MySQL 8.4 | Inventario por SKU |
| `order-service` | aleatorio | PostgreSQL 17 | Órdenes de compra |
| `notification-service` | — | — | Solo el proyecto base |

`product-service`, `inventory-service` y `order-service` se registran en Eureka. El gateway usa ese registro para repartir las peticiones, y `order-service` hace lo mismo al llamar a `inventory-service` para descontar stock.

Su puerto es `${SERVER_PORT:0}`: aleatorio en local, lo que permite levantar varias instancias del mismo servicio, y fijo en el compose (product 8080, inventory 8081, order 8082).

## Requisitos

- Docker con Docker Compose y BuildKit
- GNU Make
- Linux, para acceder desde el host a las IPs de los contenedores
- Java 21, para la ejecución local

El despliegue con Docker no necesita Java ni Maven: la compilación ocurre dentro de la imagen.

## Ejecución local

Las bases de datos corren en Docker y las aplicaciones en el host. Es la forma de usar el sistema completo, porque el compose conjunto todavía no incluye `config-server` ni `api-gateway`.

1. Crea el archivo de variables y cambia las contraseñas:

   ```bash
   cp docs/deployment/.env.example docs/deployment/.env
   ```

   Si `.env` ya existe, no lo sobrescribas. Git lo ignora.

2. Levanta las bases de datos:

   ```bash
   make db
   ```

3. `config-server` lee `config-data/` desde un repositorio Git. Define estas variables en la terminal o en `.env`:

   ```bash
   export CONFIG_GIT_URI=<url-https-del-repositorio>
   export CONFIG_GIT_LABEL=main
   export CONFIG_GIT_USERNAME=<usuario>
   export CONFIG_GIT_TOKEN=<token>
   ```

4. Arranca las aplicaciones en este orden, cada una en su propia terminal:

   ```bash
   make run-config
   make run-discovery
   make run-product
   make run-inventory
   make run-order
   make run-gateway
   ```

El panel de Eureka está en `http://localhost:8761`.

## Despliegue con Docker

El compose conjunto levanta `discovery-server`, los tres servicios de negocio y sus bases de datos. Lee antes [Problemas conocidos](#problemas-conocidos): así como está, los servicios de negocio no reciben su configuración.

```bash
make up
make ps
```

## Red y direcciones

El compose no publica puertos en `localhost`. Cada contenedor tiene una IP fija en la red `ecommerce_net` (`10.50.0.0/24`).

| Servicio | Contenedor | Base de datos |
|---|---|---|
| product | `10.50.0.11` | `10.50.0.10:27017` |
| inventory | `10.50.0.21` | `10.50.0.20:3306` |
| order | `10.50.0.31` | `10.50.0.30:5432` |
| discovery (panel Eureka) | `http://10.50.0.2:8761` | — |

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

En ejecución local, todas las rutas se consumen a través del gateway, en `http://localhost:9000/api/v1`.

| Servicio | Método y ruta | Acción |
|---|---|---|
| product | `GET /product`, `GET /product/{id}` | Consultar |
| product | `POST /product`, `PUT /product/{id}`, `DELETE /product/{id}` | Crear, actualizar, eliminar |
| inventory | `GET /inventory`, `GET /inventory/{id}` | Consultar |
| inventory | `POST /inventory`, `PUT /inventory/{id}`, `DELETE /inventory/{id}` | Crear, actualizar, eliminar |
| inventory | `GET /inventory/sku/{sku}?quantity=n` | Consultar disponibilidad |
| inventory | `PUT /inventory/reduce/{sku}?quantity=n` | Descontar stock |
| order | `GET /order`, `GET /order/{id}`, `POST /order`, `DELETE /order/{id}` | Consultar, crear, eliminar |

Ejemplos:

```bash
curl -X POST http://localhost:9000/api/v1/product \
  -H 'Content-Type: application/json' \
  -d '{"name":"Teclado","description":"Mecánico","price":59.90}'

curl -X POST http://localhost:9000/api/v1/inventory \
  -H 'Content-Type: application/json' \
  -d '{"sku":"TEC-001","quantity":10}'

curl -X POST http://localhost:9000/api/v1/order \
  -H 'Content-Type: application/json' \
  -d '{"orderLineItemsList":[{"sku":"TEC-001","price":59.90,"quantity":1}]}'
```

## Configuración centralizada

La configuración de los servicios de negocio y del gateway está en `config-data/`. `config-server` la lee del repositorio remoto, así que un cambio solo se aplica después de hacer commit y push a la rama indicada en `CONFIG_GIT_LABEL`.

Para recargar sin reiniciar, en `inventory-service` y `order-service`:

```bash
# <puerto>: el de la instancia, visible en el panel de Eureka
curl -X POST http://localhost:<puerto>/api/v1/actuator/refresh
```

| Propiedad | Servicio | Efecto |
|---|---|---|
| `app.maintenance.message` | product | Valor del header `X-Maintenance-Message` |
| `order.enabled` | order | Sin efecto por ahora: la validación está comentada |
| `inventory.allow-backorders` | inventory | Sin efecto por ahora: el campo no lee la propiedad |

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
├── config-data/              # Configuración que sirve config-server
├── docs/deployment/          # Despliegue conjunto: compose, Dockerfile y variables
├── api-gateway/
├── config-server/
├── product-service/
├── inventory-service/
├── order-service/
├── discovery-server/
└── notification-service/
```

`product-service`, `inventory-service` y `order-service` conservan además un compose individual en su carpeta `docs/deployment`, con su propio `.env`. No lo levantes a la vez que el conjunto: comparten nombres de contenedor y carpetas de datos.

## Problemas conocidos

- El compose conjunto no incluye `config-server` ni `api-gateway`. Los servicios buscan la configuración en `localhost:8888`, que dentro de un contenedor es el propio contenedor.
- `docs/deployment/.env.example` no define `EUREKA_URL`.
- `order.enabled` no bloquea pedidos: la validación en `OrderServiceImpl` está comentada.
- `inventory.allow-backorders` se ignora: en `InventoryServiceImpl` falta `@Value`, así que siempre vale `false`.
- `product-service` no expone `/actuator/refresh`: en `config-data/product-service.yml`, `management` está anidado bajo `app`.
- Las rutas inexistentes devuelven 500 en lugar de 404.

# E-commerce con microservicios

Proyecto de arquitectura de microservicios para un e-commerce, con Java 21 y Spring Boot 4.2. Cada servicio de negocio tiene su propia base de datos, Keycloak se encarga de la autenticación y las órdenes se comunican con inventario y notificaciones mediante eventos en RabbitMQ.

## Servicios

| Servicio | Puerto | Base de datos | Función |
|---|---|---|---|
| `api-gateway` | 9000 | — | Punto de entrada a product, order e inventory |
| `keycloak` | 8181 | PostgreSQL 17 | Usuarios, roles y emisión de tokens JWT |
| `rabbitmq` | 5672, 15672 | — | Mensajería AMQP y consola de gestión |
| `discovery-server` | 8761 | — | Registro de servicios (Eureka) |
| `config-server` | 8888 | — | Configuración centralizada desde Git (`config-data/`) |
| `product-service` | aleatorio | MongoDB 7.0 | CRUD de productos |
| `inventory-service` | aleatorio | MySQL 8.4 | Inventario por SKU |
| `order-service` | aleatorio | PostgreSQL 17 | Órdenes de compra |
| `notification-service` | aleatorio | — | Consume los pedidos y simula el correo de confirmación (solo lo registra en el log) |

`product-service`, `inventory-service`, `order-service` y `notification-service` se registran en Eureka. El gateway usa ese registro para repartir las peticiones a los tres primeros.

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

2. Levanta las bases de datos, Keycloak y RabbitMQ:

   ```bash
   make db
   make up-keycloak
   make up-rabbitmq
   ```

   La primera vez, [configura Keycloak](#configurar-keycloak) y copia el client secret en `.env`.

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

   `notification-service` no tiene comando en el Makefile:

   ```bash
   cd notification-service
   EUREKA_URL=http://localhost:8761/eureka/ ./mvnw spring-boot:run
   ```

El panel de Eureka está en `http://localhost:8761`.

La consola de RabbitMQ está en `http://localhost:15672`, con el usuario y la contraseña de `RABBITMQ_DEFAULT_USER` y `RABBITMQ_DEFAULT_PASS`. Si tu `.env` es anterior a estas variables, añádelas desde `.env.example`.

Las aplicaciones se conectan a `localhost:5672` con `guest` / `guest`. Si usas otras credenciales en RabbitMQ, define además `SPRING_RABBITMQ_USERNAME` y `SPRING_RABBITMQ_PASSWORD`.

## Eventos

Al crear una orden, `order-service` la guarda y publica `order.placed` en el exchange `order-events`, de tipo topic. El evento lleva el número de orden, el email y los items.

| Cola | Consumidor | Acción |
|---|---|---|
| `inventory-queue` | `inventory-service` | Descuenta el stock de cada item |
| `notification-queue` | `notification-service` | Registra en el log el correo de confirmación |

La orden se acepta sin comprobar antes el stock.

## Resiliencia

El circuit breaker y el retry `inventory` de `order-service` están desactivados: la creación de órdenes ya no llama a `inventory-service` por HTTP. Su configuración sigue en `config-data/order-service.yml`.

## Seguridad

El gateway valida el token JWT de Keycloak y aplica las reglas según los roles de realm (`realm_access.roles`):

| Ruta (bajo `/api/v1`) | Método | Acceso |
|---|---|---|
| `/product/**`, `/inventory/**` | `GET` | Público |
| `/product/**`, `/inventory/**` | Resto | `ADMIN` |
| `/order/**` | `GET` | `ADMIN` o `USER` |
| `/order/**` | `POST` | `USER` |
| `/order/**` | `PUT`, `DELETE` | `ADMIN` |

`order-service` además valida el token por su cuenta y guarda en cada orden el usuario que la creó. Al listar, `ADMIN` ve todas las órdenes y el resto solo las suyas.

`product-service` e `inventory-service` no validan tokens: quien llegue a ellos sin pasar por el gateway no necesita autenticarse.

### Configurar Keycloak

En `http://localhost:8181` (usuario `admin`, contraseña `admin`, solo para desarrollo):

1. Crea el realm `ecommerce-realm`.
2. Crea los roles de realm `ADMIN` y `USER`, en mayúsculas.
3. Crea el cliente `api-gateway-client` con **Client authentication** activado y, para pedir tokens con `curl`, **Direct access grants**. Como URI de redirección usa `http://localhost:9000/login/oauth2/code/keycloak`.
4. Copia el secret de la pestaña **Credentials** a `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_API_GATEWAY_CLIENT_CLIENT_SECRET` en `docs/deployment/.env`.
5. Crea los usuarios, con su contraseña, y asígnales un rol.

### Obtener un token

```bash
TOKEN=$(curl -s http://localhost:8181/realms/ecommerce-realm/protocol/openid-connect/token \
  -d grant_type=password -d scope=openid \
  -d client_id=api-gateway-client -d client_secret=<secret> \
  -d username=<usuario> -d password=<contraseña> | jq -r .access_token)
```

## Despliegue con Docker

El compose conjunto levanta `discovery-server`, Keycloak, RabbitMQ, los tres servicios de negocio y sus bases de datos. Lee antes [Problemas conocidos](#problemas-conocidos): así como está, los servicios de negocio no reciben su configuración.

```bash
make up
make ps
```

## Red y direcciones

Solo Keycloak (`8181`), su base de datos (`5433`) y RabbitMQ (`5672` y `15672`) publican puertos en `localhost`. Cada contenedor tiene una IP fija en la red `ecommerce_net` (`10.50.0.0/24`).

| Servicio | Contenedor | Base de datos |
|---|---|---|
| product | `10.50.0.11` | `10.50.0.10:27017` |
| inventory | `10.50.0.21` | `10.50.0.20:3306` |
| order | `10.50.0.31` | `10.50.0.30:5432` |
| discovery (panel Eureka) | `http://10.50.0.2:8761` | — |
| keycloak | `10.50.0.40:8080` | `10.50.0.41:5432` |
| rabbitmq | `10.50.0.50:5672` | — |

## Comandos

`make help` muestra la lista completa. `<s>` es `product`, `inventory` u `order`.

| Comando | Acción |
|---|---|
| `make up` | Despliega todos los servicios y bases de datos |
| `make down` | Elimina contenedores y red, conserva los datos |
| `make destroy` | Elimina contenedores, red, imágenes, volúmenes y carpetas de datos |
| `make build` / `make ps` / `make logs` | Construye, lista o muestra logs |
| `make up-<s>` | Despliega la base de datos y la aplicación |
| `make db-<s>` | Despliega solo la base de datos |
| `make app-<s>` | Despliega solo la aplicación; la base de datos debe estar en marcha |
| `make down-<s>` | Elimina la aplicación y su base de datos |
| `make down-db-<s>` / `make down-app-<s>` | Elimina solo una de las dos |
| `make logs-<s>` | Sigue los logs del servicio |
| `make clean-<s>` | Elimina el servicio y su carpeta de datos |

El servidor Eureka se gestiona con `make up-discovery`, `make down-discovery` y `make logs-discovery`.

Keycloak se gestiona con `make up-keycloak`, `make down-keycloak`, `make logs-keycloak` y `make clean-keycloak`; este último borra sus datos.

RabbitMQ se gestiona con `make up-rabbitmq`, `make down-rabbitmq`, `make logs-rabbitmq` y `make clean-rabbitmq`; este último borra sus datos.

`destroy`, `clean-<s>`, `clean-keycloak` y `clean-rabbitmq` piden confirmación; con `CONFIRM=1` se omite.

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

Ejemplos (los `POST` de product e inventory necesitan un token de `ADMIN`; el de order, uno de `USER`):

```bash
curl -X POST http://localhost:9000/api/v1/product \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Teclado","description":"Mecánico","price":59.90}'

curl -X POST http://localhost:9000/api/v1/inventory \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"sku":"TEC-001","quantity":10}'

curl -X POST http://localhost:9000/api/v1/order \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"orderLineItemsList":[{"sku":"TEC-001","price":59.90,"quantity":1}],"email":"cliente@example.com"}'
```

## Configuración centralizada

La configuración de los servicios de negocio y del gateway está en `config-data/`. `config-server` la lee del repositorio remoto, así que un cambio solo se aplica después de hacer commit y push a la rama indicada en `CONFIG_GIT_LABEL`.

Para recargar sin reiniciar, en `inventory-service` y `order-service`:

```bash
# <puerto>: el de la instancia, visible en el panel de Eureka
curl -X POST http://localhost:<puerto>/api/v1/actuator/refresh
# order-service exige además: -H "Authorization: Bearer $TOKEN"
```

| Propiedad | Servicio | Efecto |
|---|---|---|
| `app.maintenance.message` | product | Valor del header `X-Maintenance-Message` |
| `order.enabled` | order | Con `false` se rechazan los pedidos nuevos |
| `inventory.allow-backorders` | inventory | Sin efecto por ahora: el campo no lee la propiedad |

## Datos

Las bases de datos y RabbitMQ guardan sus datos en el host:

| Almacén | Carpeta |
|---|---|
| MongoDB | `/opt/lab/product-service-db` |
| MySQL | `/opt/lab/inventory-service-mysql` |
| PostgreSQL | `/opt/lab/order-service-db` |
| PostgreSQL (Keycloak) | `/opt/lab/keycloak/postgres` |
| RabbitMQ | `/opt/lab/rabbitmq` |

Keycloak usa además el volumen `ecommerce_keycloak-data`.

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
- `GET /order/{id}` no comprueba el propietario: un `USER` puede leer órdenes ajenas.
- Las órdenes creadas antes de guardar el usuario no tienen propietario y solo aparecen en el listado de `ADMIN`.
- Un pedido rechazado por `order.enabled` devuelve 500.
- En el compose conjunto, `order-service` busca Keycloak en `localhost:8181`, que dentro del contenedor no es Keycloak.
- `inventory.allow-backorders` se ignora: en `InventoryServiceImpl` falta `@Value`, así que siempre vale `false`.
- `product-service` no expone `/actuator/refresh`: en `config-data/product-service.yml`, `management` está anidado bajo `app`.
- Las rutas inexistentes devuelven 500 en lugar de 404.
- Si no hay stock suficiente, la orden se guarda igualmente: `inventory-service` solo registra el error y no hay compensación.
- El evento se publica antes de confirmar la transacción de la orden, así que puede salir aunque la orden no llegue a guardarse.
- En el compose conjunto, las aplicaciones buscan RabbitMQ en `localhost`, y `notification-service` no está incluido.

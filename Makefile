COMPOSE := docker compose -f docs/deployment/docker-compose.yml

SERVICES := product inventory order

# Ejecucion local: aplicaciones en el host (mvnw) y bases de datos en Docker
ENV_FILE   := docs/deployment/.env
EUREKA_URL ?= http://localhost:8761/eureka/
# Carga el .env en la shell de la receta
load_env = test -f $(ENV_FILE) || { echo "Falta $(ENV_FILE); copialo de $(ENV_FILE).example"; exit 1; }; set -a; . ./$(ENV_FILE); set +a
# Arranca el proyecto de la carpeta indicada
mvn_run = cd $(1) && ./mvnw spring-boot:run

# Carpeta del host con los volumenes (debe coincidir con docker-compose.yml)
LAB_DIR := /opt/lab
DATA_product   := product-service-db
# inventory-service-mysql; si no existe, inventory-service-db
DATA_inventory := $(if $(wildcard $(LAB_DIR)/inventory-service-mysql),inventory-service-mysql,inventory-service-db)
DATA_order     := order-service-db
DATA_keycloak  := keycloak/postgres
DATA_rabbitmq  := rabbitmq
# Volumen con nombre de Keycloak (<proyecto>_<volumen> segun docker-compose.yml)
KC_VOLUME      := ecommerce_keycloak-data

# Borra carpetas de LAB_DIR desde un contenedor: pertenecen a root y asi no se necesita sudo
wipe = docker run --rm -v $(LAB_DIR):/lab alpine:3 rm -rf $(addprefix /lab/,$(1))

# Pide confirmacion antes de borrar datos (se omite con CONFIRM=1)
confirm = @if [ "$(CONFIRM)" != "1" ]; then \
	printf 'Se borraran los datos de: %s. Escribe "si" para continuar: ' "$(1)"; \
	read r; [ "$$r" = "si" ] || { echo "Cancelado"; exit 1; }; \
	fi

# Colores de "make help" (se desactivan con NO_COLOR=1)
ifndef NO_COLOR
ESC    := $(shell printf '\033')
BOLD   := $(ESC)[1m
YELLOW := $(ESC)[33m
CYAN   := $(ESC)[36m
RED    := $(ESC)[31m
RESET  := $(ESC)[0m
endif

# Formatos de printf: titulo de seccion, comando y comando que borra datos
TITLE  := "$(BOLD)$(YELLOW)%s$(RESET)\n"
ROW    := "  $(CYAN)%-24s$(RESET) %s\n"
DANGER := "  $(RED)%-24s$(RESET) %s\n"

.DEFAULT_GOAL := help

.PHONY: help up down destroy build ps logs \
	$(foreach s,$(SERVICES),up-$(s) db-$(s) app-$(s) down-$(s) down-db-$(s) down-app-$(s) logs-$(s) clean-$(s)) \
	up-discovery down-discovery logs-discovery \
	up-keycloak down-keycloak logs-keycloak clean-keycloak \
	up-rabbitmq down-rabbitmq logs-rabbitmq clean-rabbitmq \
	db run-config run-discovery run-gateway $(SERVICES:%=run-%)

help:
	@printf $(TITLE) "Ejecucion local (cada run-* en su terminal, en este orden):"
	@printf $(ROW) "make db" "Levanta las tres bases de datos"
	@printf $(ROW) "make up-keycloak" "Levanta Keycloak (antes de run-order y run-gateway)"
	@printf $(ROW) "make run-config" "Config server (requiere variables CONFIG_GIT_*)"
	@printf $(ROW) "make run-discovery" "Discovery server"
	@printf $(ROW) "make run-<s>" "Servicio de negocio (<s> = $(SERVICES))"
	@printf $(ROW) "make run-gateway" "API gateway (requiere el client secret de Keycloak)"
	@echo ""
	@printf $(TITLE) "Todo el entorno en Docker (sin config-server ni gateway):"
	@printf $(ROW) "make up" "Despliega todos los servicios y bases de datos"
	@printf $(ROW) "make down" "Elimina contenedores y red (conserva los datos)"
	@printf $(DANGER) "make destroy" "Elimina contenedores, red, imagenes, volumenes y datos"
	@printf $(ROW) "make build | ps | logs" "Construye imagenes, lista contenedores o sigue los logs"
	@echo ""
	@printf $(TITLE) "Discovery server (Eureka):"
	@printf $(ROW) "make up-discovery" "Levanta el discovery server"
	@printf $(ROW) "make down-discovery" "Elimina el discovery server"
	@printf $(ROW) "make logs-discovery" "Sigue sus logs"
	@echo ""
	@printf $(TITLE) "Keycloak (consola en http://localhost:8181):"
	@printf $(ROW) "make up-keycloak" "Levanta Keycloak y su base de datos"
	@printf $(ROW) "make down-keycloak" "Elimina ambos (conserva los datos)"
	@printf $(ROW) "make logs-keycloak" "Sigue sus logs"
	@printf $(DANGER) "make clean-keycloak" "Elimina ambos, su volumen y su carpeta de datos"
	@echo ""
	@printf $(TITLE) "RabbitMQ (consola en http://localhost:15672):"
	@printf $(ROW) "make up-rabbitmq" "Levanta RabbitMQ"
	@printf $(ROW) "make down-rabbitmq" "Elimina el contenedor (conserva los datos)"
	@printf $(ROW) "make logs-rabbitmq" "Sigue sus logs"
	@printf $(DANGER) "make clean-rabbitmq" "Elimina el contenedor y su carpeta de datos"
	@echo ""
	@printf $(TITLE) "Por servicio (<s> = $(SERVICES)):"
	@printf $(ROW) "make up-<s>" "Base de datos y contenedor"
	@printf $(ROW) "make db-<s>" "Solo la base de datos"
	@printf $(ROW) "make app-<s>" "Solo el contenedor (no levanta la base de datos)"
	@printf $(ROW) "make down-<s>" "Elimina ambos"
	@printf $(ROW) "make down-db-<s>" "Elimina solo la base de datos"
	@printf $(ROW) "make down-app-<s>" "Elimina solo el contenedor"
	@printf $(ROW) "make logs-<s>" "Sigue los logs"
	@printf $(DANGER) "make clean-<s>" "Elimina ambos y su carpeta de datos"

up:
	$(COMPOSE) up -d --build

down:
	$(COMPOSE) down --remove-orphans

destroy:
	$(call confirm,$(foreach s,$(SERVICES) keycloak rabbitmq,$(LAB_DIR)/$(DATA_$(s))))
	$(COMPOSE) down --remove-orphans --rmi local --volumes
	$(call wipe,$(foreach s,$(SERVICES) keycloak rabbitmq,$(DATA_$(s))))

build:
	$(COMPOSE) build

ps:
	$(COMPOSE) ps -a

logs:
	$(COMPOSE) logs -f

$(SERVICES:%=up-%): up-%:
	$(COMPOSE) up -d --build $*-service

$(SERVICES:%=db-%): db-%:
	$(COMPOSE) up -d $*-service-db

$(SERVICES:%=app-%): app-%:
	$(COMPOSE) up -d --build --no-deps $*-service

$(SERVICES:%=down-%): down-%:
	$(COMPOSE) rm -sf $*-service $*-service-db

$(SERVICES:%=down-db-%): down-db-%:
	$(COMPOSE) rm -sf $*-service-db

$(SERVICES:%=down-app-%): down-app-%:
	$(COMPOSE) rm -sf $*-service

$(SERVICES:%=logs-%): logs-%:
	$(COMPOSE) logs -f $*-service $*-service-db

$(SERVICES:%=clean-%): clean-%:
	$(call confirm,$(LAB_DIR)/$(DATA_$*))
	$(COMPOSE) rm -sf $*-service $*-service-db
	$(call wipe,$(DATA_$*))

up-discovery:
	$(COMPOSE) up -d --build discovery-server

down-discovery:
	$(COMPOSE) rm -sf discovery-server

logs-discovery:
	$(COMPOSE) logs -f discovery-server

up-keycloak:
	$(COMPOSE) up -d keycloak

down-keycloak:
	$(COMPOSE) rm -sf keycloak postgres-kc

logs-keycloak:
	$(COMPOSE) logs -f keycloak postgres-kc

clean-keycloak:
	$(call confirm,$(LAB_DIR)/$(DATA_keycloak) y el volumen $(KC_VOLUME))
	$(COMPOSE) rm -sf keycloak postgres-kc
	docker volume rm -f $(KC_VOLUME)
	$(call wipe,$(DATA_keycloak))

up-rabbitmq:
	$(COMPOSE) up -d rabbitmq

down-rabbitmq:
	$(COMPOSE) rm -sf rabbitmq

logs-rabbitmq:
	$(COMPOSE) logs -f rabbitmq

clean-rabbitmq:
	$(call confirm,$(LAB_DIR)/$(DATA_rabbitmq))
	$(COMPOSE) rm -sf rabbitmq
	$(call wipe,$(DATA_rabbitmq))

db:
	$(COMPOSE) up -d $(SERVICES:%=%-service-db)

# Las variables CONFIG_GIT_* pueden venir de la shell o del .env
run-config:
	@if [ -f $(ENV_FILE) ]; then set -a; . ./$(ENV_FILE); set +a; fi; \
	for v in CONFIG_GIT_URI CONFIG_GIT_LABEL CONFIG_GIT_USERNAME CONFIG_GIT_TOKEN; do \
		printenv $$v >/dev/null || { echo "Falta la variable $$v"; exit 1; }; \
	done; \
	$(call mvn_run,config-server)

run-discovery:
	$(call mvn_run,discovery-server)

# El client secret de Keycloak puede venir de la shell o del .env
GATEWAY_SECRET := SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_API_GATEWAY_CLIENT_CLIENT_SECRET

run-gateway:
	@if [ -f $(ENV_FILE) ]; then set -a; . ./$(ENV_FILE); set +a; fi; \
	printenv $(GATEWAY_SECRET) >/dev/null || { echo "Falta la variable $(GATEWAY_SECRET)"; exit 1; }; \
	$(call mvn_run,api-gateway)

# Las bases de datos se alcanzan por la IP fija de cada contenedor
run-product: DB_ENV = MONGO_HOST=10.50.0.10
run-inventory: DB_ENV = INVENTORY_DATASOURCE_URL="jdbc:mysql://10.50.0.20:3306/$$MYSQL_DATABASE"
run-order: DB_ENV = ORDER_DATASOURCE_URL="jdbc:postgresql://10.50.0.30:5432/$$POSTGRES_DB"

$(SERVICES:%=run-%): run-%:
	@$(load_env); \
	export $(DB_ENV) EUREKA_URL="$(EUREKA_URL)"; \
	$(call mvn_run,$*-service)

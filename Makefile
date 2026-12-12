COMPOSE := docker compose -f docs/deployment/docker-compose.yml

SERVICES := product inventory order

# Carpeta del host con los volumenes (debe coincidir con docker-compose.yml)
LAB_DIR := /opt/lab
DATA_product   := product-service-db
# inventory-service-mysql; si no existe, inventory-service-db
DATA_inventory := $(if $(wildcard $(LAB_DIR)/inventory-service-mysql),inventory-service-mysql,inventory-service-db)
DATA_order     := order-service-db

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
	up-discovery down-discovery logs-discovery

help:
	@printf $(TITLE) "Todo el entorno:"
	@printf $(ROW) "make up" "Despliega todos los servicios y bases de datos"
	@printf $(ROW) "make down" "Elimina contenedores y red (conserva los datos)"
	@printf $(DANGER) "make destroy" "Elimina contenedores, red, imagenes y carpetas de datos"
	@printf $(ROW) "make build | ps | logs" "Construye imagenes, lista contenedores o sigue los logs"
	@echo ""
	@printf $(TITLE) "Discovery server (Eureka):"
	@printf $(ROW) "make up-discovery" "Levanta el discovery server"
	@printf $(ROW) "make down-discovery" "Elimina el discovery server"
	@printf $(ROW) "make logs-discovery" "Sigue sus logs"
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
	$(call confirm,$(foreach s,$(SERVICES),$(LAB_DIR)/$(DATA_$(s))))
	$(COMPOSE) down --remove-orphans --rmi local
	$(call wipe,$(foreach s,$(SERVICES),$(DATA_$(s))))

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

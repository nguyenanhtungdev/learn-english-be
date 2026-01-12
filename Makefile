SHELL := /bin/sh

COMPOSE ?= docker compose
PROJECT ?= learn-english-be

# --- Postgres ---
POSTGRES_SERVICE ?= postgres
POSTGRES_DB ?= learn-english-db
POSTGRES_USER ?= postgres

# --- App service (must match docker-compose.yml service name) ---
APP_SERVICE ?= learn-english-service

# --- Paths ---
BACKUP_DIR ?= ./db/backup
BACKUP_SQL ?= $(BACKUP_DIR)/$(POSTGRES_DB).sql

# Postgres init script (inside container)
INIT_SQL_IN_CONTAINER ?= /docker-entrypoint-initdb.d/01-init.sql

.PHONY: help build rebuild up up-log down restart ps logs logs-db logs-app \
        db-wait db-shell db-init db-reset \
        db-backup db-restore

help:
	@echo "Targets:"
	@echo "  make build           Build images"
	@echo "  make rebuild         Build images (no cache)"
	@echo "  make up              Start all services (detached)"
	@echo "  make up-log          Start all services (foreground)"
	@echo "  make down            Stop services"
	@echo "  make restart         Restart services"
	@echo "  make ps              Show containers"
	@echo "  make logs            Tail all logs"
	@echo "  make logs-db         Tail postgres logs"
	@echo "  make logs-app        Tail learn-english-service logs"
	@echo "  make db-shell        Open psql inside postgres container"
	@echo "  make db-init         Execute init.sql manually inside container"
	@echo "  make db-backup       Backup DB to $(BACKUP_SQL)"
	@echo "  make db-restore      Restore DB from $(BACKUP_SQL)"
	@echo "  make db-reset        DANGEROUS: remove DB volume + recreate (will re-run init.sql)"

build:
	$(COMPOSE) build

rebuild:
	$(COMPOSE) build --no-cache

up:
	$(COMPOSE) down
	$(COMPOSE) up -d --build

up-log:
	$(COMPOSE) down
	$(COMPOSE) up --build

down:
	$(COMPOSE) down

restart: down up

ps:
	$(COMPOSE) ps

logs:
	$(COMPOSE) logs -f --tail=200

logs-db:
	$(COMPOSE) logs -f --tail=200 $(POSTGRES_SERVICE)

logs-app:
	$(COMPOSE) logs -f --tail=200 $(APP_SERVICE)

# Wait until postgres is ready
db-wait:
	@echo "Waiting for Postgres to be ready..."
	@until $(COMPOSE) exec -T $(POSTGRES_SERVICE) pg_isready -U $(POSTGRES_USER) -d $(POSTGRES_DB) >/dev/null 2>&1; do \
		sleep 1; \
	done
	@echo "Postgres is ready."

db-shell: db-wait
	$(COMPOSE) exec $(POSTGRES_SERVICE) psql -U $(POSTGRES_USER) -d $(POSTGRES_DB)

# Re-run init.sql manually (does not recreate volume)
db-init: db-wait
	$(COMPOSE) exec -T $(POSTGRES_SERVICE) psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -f $(INIT_SQL_IN_CONTAINER)
	@echo "Đã chạy xong init SQL."

# Remove Postgres volume so init.sql will run again on next up
# NOTE: volume name is "pgdata" in your docker-compose.yml
db-reset: down
	@echo "Xóa volume Postgres (dữ liệu hiện tại sẽ mất!)"
	$(COMPOSE) down -v
	@echo "Volume đã xóa. Chạy 'make up' để tạo lại container và chạy init.sql."

# --------------------------
# BACKUP
# --------------------------

db-backup: db-wait
	@mkdir -p $(BACKUP_DIR)
	@echo "Backing up $(POSTGRES_DB) to $(BACKUP_SQL)..."
	$(COMPOSE) exec -T $(POSTGRES_SERVICE) pg_dump -U $(POSTGRES_USER) -d $(POSTGRES_DB) --clean --if-exists > $(BACKUP_SQL)
	@echo "Done."

# --------------------------
# RESTORE
# --------------------------

db-restore: db-wait
	@if [ ! -f "$(BACKUP_SQL)" ]; then echo "Not found: $(BACKUP_SQL)"; exit 1; fi
	@echo "Restoring $(BACKUP_SQL) into $(POSTGRES_DB)..."
	$(COMPOSE) exec -T $(POSTGRES_SERVICE) psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) < $(BACKUP_SQL)
	@echo "Done."

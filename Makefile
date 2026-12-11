# Atalhos para rodar, testar e empacotar o serviço Gente & Gestão.
# Uso: make <alvo>   ·   make help lista todos.

MVN     := $(if $(wildcard ./mvnw),./mvnw,mvn)
PROFILE ?= local
PORT    ?= 8080

.DEFAULT_GOAL := help
.PHONY: help check run run-prod up down logs test verify build clean docker-build api-test

help: ## Lista os alvos disponíveis
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*## "} {printf "  \033[36m%-13s\033[0m %s\n", $$1, $$2}'

check: ## Verifica se o projeto e o JDK estão prontos
	@test -f pom.xml || { echo "pom.xml não encontrado: o código do serviço entra na Fase 2."; exit 1; }
	@command -v java >/dev/null || { echo "JDK não encontrado: instale o JDK 21."; exit 1; }

run: check ## Sobe o servidor local (H2 + eventos in-process), sem Docker
	$(MVN) spring-boot:run -Dspring-boot.run.profiles=$(PROFILE) -Dspring-boot.run.arguments=--server.port=$(PORT)

run-prod: up ## Alias para "up"

up: ## Sobe app + PostgreSQL + Kafka com Docker Compose
	@test -f docker-compose.yml || { echo "docker-compose.yml ainda não existe (Fase 5)."; exit 1; }
	docker compose up -d --build
	@echo "Health: http://localhost:8080/health (make logs para acompanhar)"

down: ## Derruba os containers
	docker compose down

logs: ## Acompanha os logs da aplicação no Compose
	docker compose logs -f app

test: check ## Testes unitários
	$(MVN) test

verify: check ## Todos os testes (inclui Testcontainers) + ArchUnit + cobertura
	$(MVN) verify

build: check ## Gera o jar sem rodar testes
	$(MVN) -DskipTests package

docker-build: ## Gera a imagem Docker da aplicação
	@test -f Dockerfile || { echo "Dockerfile ainda não existe (Fase 5)."; exit 1; }
	docker build -t gente-gestao:local .

clean: check ## Limpa artefatos de build
	$(MVN) clean

api-test: ## Bateria de testes de aceite com curl contra o servidor rodando (BASE_URL=...)
	@scripts/api-test.sh

## API Gateway & Microservices Lab

Projet de démonstration d'une architecture microservices en Java/Spring Boot, orchestrée via Docker Compose. Il illustre des patterns de résilience courants : **Circuit Breaker**, **Bulkhead**, **Load Balancing**, et reverse proxy **HTTPS** avec NGINX.

---

## Architecture

```
Client (HTTPS)
    │
    ▼
┌─────────────────────────────┐
│  NGINX  (reverse proxy)     │  :8080 (HTTP → redirect)
│  nginx/nginx.conf           │  :8443 (HTTPS, TLS termination)
└────────────┬────────────────┘
             │
             ▼
┌─────────────────────────────┐
│  API Gateway                │  :8085 (interne)
│  Spring Cloud Gateway MVC   │
│  + Token Auth Filter        │
│  + Bulkhead Filter          │
│  + Circuit Breaker          │
└────────────┬────────────────┘
             │
             ▼
┌─────────────────────────────┐
│  NGINX Load Balancer        │  :80 (interne)
│  nginx/product-lb.conf      │  round-robin
└──────┬──────────────────────┘
       │
  ┌────┴────┐
  ▼         ▼
product-  product-
service-1 service-2
  :8081     :8081
```

---

## Services

| Service | Technologie | Port interne | Description |
|---|---|---|---|
| `nginx` | NGINX Alpine | 8080 / 8443 | Reverse proxy, TLS, redirect HTTP→HTTPS |
| `api-gateway` | Spring Boot 3.5 + Spring Cloud Gateway | 8085 | Routage, auth token, circuit breaker, bulkhead |
| `product-load-balancer` | NGINX Alpine | 80 | Load balancer round-robin entre les deux instances |
| `product-service-1` | Spring Boot 3.5 | 8081 | Instance 1 du microservice produits |
| `product-service-2` | Spring Boot 3.5 | 8081 | Instance 2 du microservice produits |

---

## Patterns de résilience implémentés

### Token Authentication
Toutes les requêtes vers `/api/**` doivent porter un header `Authorization: Bearer <token>`. Le token est configuré via la variable d'environnement `API_TOKEN` (défaut : `real-engineering-token`).

Chemins publics exemptés : `/actuator/health`, `/actuator/info`, `/swagger-ui`, `/v3/api-docs`, `/fallback`.

### Circuit Breaker (Resilience4j)
Appliqué sur la route `/api/products/**`. Si le product-service est indisponible, le gateway retourne automatiquement une réponse de fallback `503 Service Unavailable` sans propager l'erreur au client.

### Bulkhead (concurrence limitée)
Appliqué uniquement sur `/api/products/slow`. Maximum **2 requêtes simultanées** autorisées. Au-delà, retourne `429 Too Many Requests` immédiatement, sans mise en attente.

### Load Balancing
NGINX distribue les requêtes en round-robin entre `product-service-1` et `product-service-2`. L'endpoint `/api/products/ping` permet de vérifier quelle instance répond.

---

## Endpoints

### Product Service (via gateway)

| Méthode | Chemin | Description | Patterns actifs |
|---|---|---|---|
| GET | `/api/products/ping` | Santé + nom d'instance | Auth, Circuit Breaker |
| GET | `/api/products` | Liste des produits | Auth, Circuit Breaker |
| GET | `/api/products/slow` | Réponse lente (10s) — test bulkhead | Auth, Bulkhead |

### Fallback

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/fallback/products` | Réponse de secours quand le service est down |

### Monitoring (publics)

| Chemin | Description |
|---|---|
| `/actuator/health` | Santé du service |
| `/actuator/info` | Informations de l'application |
| `/swagger-ui/index.html` | Documentation OpenAPI |
| `/v3/api-docs` | Spec OpenAPI JSON |

---

## Lancement

### Prérequis
- Docker & Docker Compose

### Certificats TLS (auto-signés pour localhost)

```bash
mkdir -p nginx/certs
openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
  -keyout nginx/certs/localhost.key \
  -out nginx/certs/localhost.crt \
  -subj "/CN=localhost"
```

### Démarrage

```bash
docker compose up --build
```

### Arrêt

```bash
docker compose down
```

---

## Tests rapides

```bash
# Ping (vérifie quelle instance répond — relancer pour voir le load balancing)
curl -k -H "Authorization: Bearer real-engineering-token" \
  https://localhost:8443/api/products/ping

# Liste des produits
curl -k -H "Authorization: Bearer real-engineering-token" \
  https://localhost:8443/api/products

# Sans token → 401
curl -k https://localhost:8443/api/products

# Test bulkhead : lancer 3 appels simultanés, le 3e reçoit 429
curl -k -H "Authorization: Bearer real-engineering-token" \
  https://localhost:8443/api/products/slow &
curl -k -H "Authorization: Bearer real-engineering-token" \
  https://localhost:8443/api/products/slow &
curl -k -H "Authorization: Bearer real-engineering-token" \
  https://localhost:8443/api/products/slow

# Santé (public, sans token)
curl -k https://localhost:8443/actuator/health
```

---

## Configuration

### Variables d'environnement

| Variable | Défaut | Description |
|---|---|---|
| `API_TOKEN` | `real-engineering-token` | Token Bearer attendu par le gateway |
| `SERVER_PORT` | `8081` | Port du product-service |
| `INSTANCE_NAME` | `product-service-1` | Nom de l'instance (visible dans `/ping`) |

### Changer le token

Dans `docker-compose.yml` :

```yaml
api-gateway:
  environment:
    API_TOKEN: mon-token-secret
```

---

## Structure du projet

```
.
├── api-gateway/
│   └── src/main/java/
│       ├── config/
│       │   ├── GatewayRoutesConfig.java   # Routes + circuit breaker
│       │   └── OpenApiConfig.java
│       ├── controller/
│       │   └── FallbackController.java    # Réponse 503 de secours
│       └── security/
│           ├── TokenAuthenticationFilter.java  # Auth Bearer (Order 1)
│           └── ProductBulkheadFilter.java      # Bulkhead /slow (Order 2)
│
├── product-service/
│   └── src/main/java/
│       ├── controller/ProductController.java
│       ├── service/ProductService.java
│       ├── dto/ProductResponse.java
│       └── config/OpenApiConfig.java
│
├── nginx/
│   ├── nginx.conf          # Reverse proxy HTTPS + redirect HTTP
│   └── product-lb.conf     # Load balancer round-robin
│
└── docker-compose.yml
```

---

## Stack technique

| Composant | Version |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.x |
| Spring Cloud | 2025.0.0 |
| Spring Cloud Gateway (MVC) | — |
| Resilience4j | — |
| springdoc-openapi | 2.8.17 |
| NGINX | Alpine |
| Docker Compose | v2+ |

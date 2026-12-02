# eBank – Application Micro-services avec Agent IA (Spring AI + MCP)

Application bancaire construite avec une **architecture micro-services** Spring Cloud, enrichie d'un **agent conversationnel IA** (Spring AI + OpenAI) qui interroge les micro-services via le protocole **MCP (Model Context Protocol)**. Le chatbot est accessible par une API REST et par un bot Discord.

## Ressources du projet

| Ressource | Lien |
|---|---|
| Présentation du projet | https://www.youtube.com/watch?v=ua5XHtSPI3Y |
| Concepts de base des architectures micro-services | https://www.youtube.com/watch?v=o2hUBJXkRgo |
| Partie 1 : micro-services, Feign, Gateway, Discovery | https://www.youtube.com/watch?v=cdFz3VemT1Q |
| Partie 2 : Agent IA, MCP, chatbot | https://www.youtube.com/watch?v=JHvxSZTWSsY |

## Objectifs

### Partie 1 : socle micro-services
- Développer le service **Customer-Service**
- Développer le service **EBank-Service**
- Faire communiquer les deux services avec **OpenFeign**
- Assurer la tolérance aux pannes avec **Circuit Breaker (Resilience4J)**
- Développer la **Gateway**
- Développer le **Discovery Service** (Eureka)
- Tester les services backend avec un client REST (**Postman**) et **Swagger-UI**

### Partie 2 : agent IA et MCP
- Développer l'**agent IA** basé sur **Spring AI**
- Exposer les fonctionnalités des micro-services via **MCP**
- Tester les micro-services via un **client MCP**
- Connecter le chatbot aux micro-services avec MCP
- Tester le chatbot avec un client REST
- Tester le chatbot avec un client **Telegram**
- Tester le chatbot avec un client **Discord**

## Architecture

```
                      ┌────────────────────┐
                      │  discovery-service │  Eureka  :8761
                      └─────────▲──────────┘
                                │ enregistrement / découverte
   ┌──────────────┬─────────────┼──────────────┬──────────────┐
   │              │             │              │              │
┌──┴───────────┐ ┌┴────────────┴─┐  OpenFeign ┌┴─────────────┐ ┌┴────────────┐
│gateway-service│ │ebank-service  ├───────────►│customer-service│ │ ebank-bot   │
│    :9999      │ │    :8057      │            │    :8056       │ │   :8058     │
└───────────────┘ │ REST + MCP    │            │ REST + MCP     │ │ Agent IA    │
                  └───────────────┘            └────────▲───────┘ └──┬──────────┘
                                                        │  MCP       │
                                                        └────────────┘
                                                   OpenAI (gpt-4o) ◄─┘
                                                   Discord / REST ──►
```

## Modules

| Module | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Serveur Eureka (registre des services) |
| `gateway-service` | 9999 | Point d'entrée unique (Spring Cloud Gateway, WebFlux) |
| `customer-service` | 8056 | Gestion des clients, base H2 `customer-db`, outils MCP |
| `ebank-service` | 8057 | Gestion des comptes bancaires, base H2 `account-db`, appelle `customer-service` via OpenFeign, outils MCP |
| `ebank-bot` | 8058 | Agent IA Spring AI + OpenAI, client MCP, endpoint `/chat`, bot Discord |

## Stack technique

- **Java 25**, **Spring Boot 4.1.2**, Maven (wrapper inclus dans chaque module)
- **Spring Cloud 2025.1.4** : Eureka, Gateway, OpenFeign, Config
- **Spring AI** : `spring-ai-starter-model-openai` (modèle `gpt-4o`), serveur et client MCP (`streamable-http`)
- **Spring Data JPA** + **H2** (bases en mémoire)
- **springdoc-openapi** (Swagger-UI)
- **Lombok**
- **Discord** : `spring-boot-starter-discord` (JDA)

## Prérequis

- JDK 25
- Maven (ou le wrapper `mvnw` / `mvnw.cmd` fourni)
- Une clé API OpenAI
- (Optionnel) un bot Discord créé sur le portail développeur Discord

## Configuration

### Clé OpenAI

La clé n'est **jamais écrite dans le code**. `ebank-bot` la lit dans la variable d'environnement `OPENAI_API_KEY` :

```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
```

Sous Windows (PowerShell) :

```powershell
# pour la session courante
$env:OPENAI_API_KEY = "votre-cle-openai"

# ou de façon permanente
setx OPENAI_API_KEY "votre-cle-openai"
```

Sous Linux / macOS :

```bash
export OPENAI_API_KEY="votre-cle-openai"
```

> Ne commitez jamais une clé dans Git. Si une clé a été exposée (chat, capture, dépôt public), révoquez-la sur https://platform.openai.com/api-keys et générez-en une nouvelle.

### Token Discord

Le bot Discord a besoin du token de votre application Discord. Passez-le aussi par variable d'environnement ou par un fichier `application-local.properties` ajouté au `.gitignore` (consultez la documentation de `spring-boot-starter-discord` pour le nom exact de la propriété).

## Démarrage

Lancez les services **dans cet ordre**, chacun dans un terminal séparé :

```powershell
# 1. Discovery Service
cd discovery-service
.\mvnw.cmd spring-boot:run

# 2. Customer Service
cd customer-service
.\mvnw.cmd spring-boot:run

# 3. EBank Service
cd ebank-service
.\mvnw.cmd spring-boot:run

# 4. Gateway
cd gateway-service
.\mvnw.cmd spring-boot:run

# 5. Chatbot (nécessite OPENAI_API_KEY)
cd ebank-bot
.\mvnw.cmd spring-boot:run
```

Sous Linux / macOS, remplacez `.\mvnw.cmd` par `./mvnw`.

Vérifiez ensuite que tous les services apparaissent sur le dashboard Eureka : http://localhost:8761

## Données de démonstration

Au démarrage, des données sont insérées automatiquement :
- **customer-service** : 3 clients (Mohamed, Imane, Yassine)
- **ebank-service** : 5 comptes par client (type `CURRENT-ACCOUNT` ou `SAVING-ACCOUNT`, solde aléatoire)

## API REST

### Customer-Service (`:8056`)

| Méthode | URL | Description |
|---|---|---|
| GET | `/customers` | Liste des clients |
| GET | `/customers/{id}` | Client par identifiant |
| POST | `/customers` | Création d'un client |

### EBank-Service (`:8057`)

| Méthode | URL | Description |
|---|---|---|
| GET | `/accounts` | Liste des comptes |
| GET | `/accounts/{id}` | Compte par identifiant (avec les infos du client récupérées via Feign) |
| POST | `/accounts` | Création d'un compte (`balance`, `type`, `customerId`) |

### Chatbot (`:8058`)

| Méthode | URL | Description |
|---|---|---|
| GET | `/chat?query=...` | Pose une question à l'agent IA (réponse en texte brut) |

Exemple :

```
http://localhost:8058/chat?query=Donne moi la liste des clients
```

## Documentation Swagger-UI

Disponible sur chaque service qui embarque springdoc :

- http://localhost:8056/swagger-ui/index.html (customer-service)
- http://localhost:8057/swagger-ui/index.html (ebank-service)
- http://localhost:8058/swagger-ui/index.html (ebank-bot)

Consoles H2 : `http://localhost:8056/h2-console` et `http://localhost:8057/h2-console` (JDBC URL `jdbc:h2:mem:customer-db` / `jdbc:h2:mem:account-db`).

## Communication inter-services (OpenFeign)

`ebank-service` récupère les informations d'un client grâce à une interface déclarative résolue via Eureka :

```java
@FeignClient(name = "customer-service")
public interface CustomerRestClient {
    @GetMapping("/customers/{id}")
    Customer getCustomerById(@PathVariable Long id);
}
```

## Gateway

`gateway-service` (port 9999) est enregistré dans Eureka avec la découverte activée (`spring.cloud.discovery.enabled=true`). Le fichier `application.yml` contient des routes statiques d'exemple (commentées) :

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: r1
              uri: http://localhost:8056
              predicates:
                - Path=/customers/**
            - id: r2
              uri: http://localhost:8057
              predicates:
                - Path=/accounts/**
```

Pour un routage dynamique via Eureka, utilisez des URI de type `lb://customer-service` et `lb://ebank-service`, ou activez le *discovery locator* de Spring Cloud Gateway.

## Agent IA et MCP

### Exposition des outils (serveur MCP)

`customer-service` et `ebank-service` exposent leurs méthodes de service comme **outils MCP** grâce aux annotations `@McpTool` / `@McpToolParam`, avec le protocole `streamable-http` (endpoint `/mcp`) :

| Service | Outils MCP |
|---|---|
| customer-service | `getAllCustomers`, `findCustomerById`, `saveCustomer` |
| ebank-service | `getAllBankAccounts`, `getBankAccountById`, `save` |

### Agent (client MCP)

`ebank-bot` se connecte aux serveurs MCP (`spring.ai.mcp.client.streamable-http.connections.*`) et met les outils à disposition du modèle OpenAI via `ChatClient` :

- un **prompt système** limite l'assistant aux questions sur les clients et les comptes (réponse « JE NE SAIS PAS » sans contexte)
- une **mémoire de conversation** (`MessageChatMemoryAdvisor`) garde l'historique
- les outils MCP sont injectés avec `defaultTools(...)`

### Canaux d'accès au chatbot

- **REST** : `GET /chat?query=...` (testable avec Postman ou le navigateur)
- **Discord** : `DiscordBot` répond aux messages reçus dans les salons où le bot est présent (les messages d'autres bots sont ignorés)
- **Telegram** : la dépendance `telegrambots-spring-boot-starter` est déjà dans le `pom.xml` de `ebank-bot`, le contrôleur Telegram reste à implémenter

## État d'avancement

| Élément | État |
|---|---|
| Customer-Service | Fait |
| EBank-Service | Fait |
| Communication OpenFeign | Fait |
| Discovery Service (Eureka) | Fait |
| Gateway | Service créé, routes à activer |
| Circuit Breaker (Resilience4J) | À ajouter (dépendance et configuration absentes) |
| Swagger-UI | Fait |
| Outils MCP (customer + ebank) | Fait |
| Agent IA Spring AI | Fait |
| Client MCP du chatbot | Connecté à `customer` ; ajouter la connexion `ebank` pour accéder aussi aux comptes |
| Chatbot via REST | Fait |
| Chatbot via Discord | Fait |
| Chatbot via Telegram | À implémenter |

## Structure du dépôt

```
eBank_ms_app/
├── discovery-service/    # Eureka Server
├── gateway-service/      # Spring Cloud Gateway
├── customer-service/     # Clients + MCP
├── ebank-service/        # Comptes + Feign + MCP
├── ebank-bot/            # Agent IA + REST + Discord
└── pom.xml
```

## Sécurité

- Gardez les secrets (clé OpenAI, token Discord/Telegram) hors du code et du dépôt : variables d'environnement ou fichiers locaux ignorés par Git.
- Ajoutez au `.gitignore` : `.env`, `application-local.properties`.

## Auteur

Houssini Abdelmoniim – projet réalisé dans le cadre d'un apprentissage des architectures micro-services avec Spring Cloud et Spring AI.

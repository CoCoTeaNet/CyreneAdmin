<div align="center">

# CyreneAdmin

</div>


<p align="center">
  <img src="https://img.shields.io/badge/Java-17+-ED8B00?style=for-the-badge&logo=java&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Spring_Boot-3.5+-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/Vue.js-3.5+-4FC08D?style=for-the-badge&logo=vue.js&logoColor=white" alt="Vue.js">
  <img src="https://img.shields.io/badge/Solon-3.7+-FF6600?style=for-the-badge" alt="Solon">
</p>

<p align="center">
  <a href="readme.md">简体中文</a> •
  <a href="README.en.md">English</a>
</p>

<p align="center">
  <a href="#introduction">Introduction</a> •
  <a href="#features">Features</a> •
  <a href="#tech-architecture">Tech Architecture</a> •
  <a href="#requirements">Requirements</a> •
  <a href="#quick-start">Quick Start</a> •
  <a href="#project-structure">Project Structure</a> •
  <a href="#license">License</a>
</p>

## Introduction

CyreneAdmin is a modern admin management system with dual-framework support (Spring Boot and Solon). It integrates complete permission management, user management, menu management, operation logs, and other core features. The project adopts a front-end/back-end separated architecture: the front-end is built on Vue3 + Element Plus, and the back-end offers a choice between two frameworks to meet the needs of different teams.

## Features

- 🔧 Dual-framework support: Both Spring Boot and Solon frameworks are supported
- 👤 RBAC permission control: Role-based access control with flexible configuration of menu and button permissions
- 📝 Operation logs: Records user operation behaviors
- 🔐 Security authentication: Integrated with the Sa-Token authentication framework
- 🛠️ Code standards: Follows mainstream coding conventions, easy to maintain and extend

## Default Account

- Administrator account: `admin` / `123456`

## Docker Deployment Demo

`docker-compose.yml` starts two separate app containers — `cyrene-ui` (Nginx + static build) and `cyrene-server` (API) — plus MySQL and Redis.

The backend image supports both the **Spring Boot** and **Solon** starters. It builds the Spring Boot module by default; switch with `CYRENE_STARTER`:

```shell
docker compose up -d --build

# Solon starter instead
CYRENE_STARTER=solon docker compose up -d --build
```

| Entry | Address |
| --- | --- |
| Frontend (Nginx) | http://localhost:8080 |
| Backend API | http://localhost:9000/api |

Images built locally: `cocotea/cyrene-ui:latest`, `cocotea/cyrene-server:springboot`, `cocotea/cyrene-server:solon` (one tag per starter, so the two variants don't overwrite each other).

Both starters use the `docker` profile: Spring Boot reads `application-docker.yml` via `SPRING_PROFILES_ACTIVE=docker`, Solon reads `app-docker.yml` via `--env=docker` passed by the entrypoint.

## Screenshots

<table>
  <tr>
    <td align="center">
      <img src="doc-img/1.png" alt="Main Interface" width="400"/>
      <br/>
    </td>
    <td align="center">
      <img src="doc-img/2.png" alt="Permission Management" width="400"/>
      <br/>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="doc-img/3.png" alt="Operation Logs" width="400"/>
      <br/>
    </td>
    <td align="center">
      <img src="doc-img/4.png" alt="System Architecture" width="400"/>
      <br/>
    </td>
  </tr>
</table>

## Tech Architecture

### Back-end Tech Stack

| Technology | Description | Version |
| --- | --- | --- |
| Java | Programming language | 17+ |
| Spring Boot | Application framework | 3.5.8 |
| Solon | Lightweight application framework | 3.7.2 |
| SQLToy | ORM framework | 5.6.56 |
| Sa-Token | Authentication framework | 1.44.0 |
| RedisX | Redis client | 1.4.7 |
| MySQL | Relational database | 8.x |
| Maven | Project build tool | 3.x |

### Front-end Tech Stack

| Technology | Description | Version |
| --- | --- | --- |
| Vue | Front-end framework | 3.5.13 |
| Element Plus | UI component library | 2.6.3 |
| Vue Router | Routing management | 4.x |
| Pinia | State management | 2.x |
| Axios | HTTP client | 1.7.8 |
| Vite | Build tool | 5.x |

## Requirements

- JDK 17+
- Maven 3.6+
- MySQL 8.0+
- Redis 5.0+
- Node.js 20+ (front-end)
- npm or yarn

## Project Structure

```
CyreneAdmin/
├── cyrene-common/              # Common module
│   ├── annotation/             # Custom annotations
│   ├── constant/               # Constants
│   ├── enums/                  # Enum types
│   ├── model/                  # Common models
│   ├── service/                # Common service interfaces and implementations
│   └── util/                   # Utility classes
├── cyrene-service-system/      # System service module
│   ├── model/                  # System models (dto/po/vo)
│   ├── service/                # System service interfaces and implementations
│   └── resources/
│       ├── db/                 # DDL and seed data scripts (auto-ddl)
│       │   └── DATABASE.md     # ER diagram & database docs
│       └── sqltoy/             # SQL files
├── cyrene-starter-solon/       # Solon starter module (README: cyrene-starter-solon/README.md)
├── cyrene-starter-springboot/  # Spring Boot starter module (README: cyrene-starter-springboot/README.md)
└── cyrene-ui/                  # Front-end UI module
```

## Documentation

- System module README: [cyrene-service-system/README.md](cyrene-service-system/README.md)
- Solon starter README: [cyrene-starter-solon/README.md](cyrene-starter-solon/README.md)
- Spring Boot starter README: [cyrene-starter-springboot/README.md](cyrene-starter-springboot/README.md)
- ER diagram & database docs: [cyrene-service-system/src/main/resources/db/DATABASE.md](cyrene-service-system/src/main/resources/db/DATABASE.md)
- Common module README: [cyrene-common/README.md](cyrene-common/README.md)
- API docs: [doc-api/](doc-api/)

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.

## Acknowledgements

Thanks to the following open-source projects for their contributions:

- [Solon](https://solon.noear.org/)
- [Spring Boot](https://spring.io/projects/spring-boot)
- [SQLToy](https://github.com/sagframe/sagacity-sqltoy)
- [Sa-Token](https://sa-token.cc/)
- [Hutools](https://hutool.cn/)
- [Vue.js](https://vuejs.org/)
- [Element Plus](https://element-plus.org/)
- [Vite](https://vitejs.dev/)
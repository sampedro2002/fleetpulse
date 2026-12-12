# Jenkins Multibranch + MCP Setup Guide

Guía paso a paso para replicar el pipeline local de **Jenkins Multibranch** (`http://localhost:8080`) y la integración con **Antigravity MCP** en este repositorio.

---

## 1. Requisitos previos

- **Docker** instalado y corriendo (Jenkins ejecuta los builds dentro de contenedores usando el socket de Docker del host).
- **Jenkins** corriendo en `http://localhost:8080` con los plugins:
  - *Pipeline* y *Pipeline: Multibranch*
  - *Docker Pipeline*
  - *GitHub Branch Source*
  - *MCP Server* (para conectar Antigravity por MCP)
- **Nota sobre el puerto `8080`:** los servicios backend (`api-gateway`, `gps-gateway`, `assistant`) también usan el puerto `8080` dentro de contenedores. Los tests unitarios y Playwright mockeado no chocan, pero si levantas `infra/compose.yaml` en la misma máquina, evita exponer el puerto `8080` al host mientras Jenkins lo esté usando.

---

## 2. Qué hace el `Jenkinsfile` del repositorio

El archivo [Jenkinsfile](../../Jenkinsfile) en la raíz del proyecto replica las validaciones de CI para cualquier rama que lo incluya:

1. **Agente Docker:** usa `mcr.microsoft.com/playwright:v1.65.2-noble` con `args '-u root'`.
2. **Setup Toolchain:** instala `openjdk-21-jdk-headless` (si falta) y `pnpm@11.25.0` vía `npm install -g pnpm@11.25.0` (`corepack` no viene incluido en esa imagen).
3. **Install Dependencies:** ejecuta `pnpm install --frozen-lockfile` y `pnpm --filter @fleetpulse/e2e exec playwright install chromium`.
4. **Build, Lint, Typecheck & Test:** ejecuta:
   ```bash
   pnpm turbo run build lint check-types test --env-mode=loose --concurrency=2
   ```
   - `--env-mode=loose` conserva `PLAYWRIGHT_BROWSERS_PATH` de la imagen Docker dentro de Turborepo.
   - `--concurrency=2` evita picos de memoria en `esbuild` al construir `@fleetpulse/cms` junto con el resto del monorepo.
5. **SonarQube:** ejecuta `npx -y @sonar/scan` usando la credencial `sonar_token` y los reportes JaCoCo XML del backend (`-Dsonar.qualitygate.wait=true`). Si la credencial `sonar_token` aún no existe en Jenkins, la etapa se salta sin fallar el build.
6. **Post Actions:** archiva los reportes en `apps/e2e/playwright-report/**` y `apps/backend/**/build/reports/**`.

---

## 3. Credenciales en Jenkins

En `http://localhost:8080/manage/credentials` (Store *System* → *Global credentials*):

| ID | Tipo | Uso |
| --- | --- | --- |
| `github-token` | *Username with password* (usuario de GitHub + Personal Access Token) | Clonar el repositorio y notificar el estado del build a GitHub |
| `sonar_token` | *Secret text* (token de SonarCloud o SonarQube) | Autenticar `npx @sonar/scan` en la etapa `SonarQube` |

> **Opcional (SonarQube local):** si usas un servidor SonarQube local en Docker en lugar de SonarCloud (`https://sonarcloud.io`), agrega la variable de entorno global `SONAR_HOST_URL` (ej. `http://host.docker.internal:9000`) en **Manage Jenkins → System → Global properties → Environment variables**.
> Además, recuerda que el Free Plan de SonarCloud restringe análisis por `push` a la rama `main` (en otras ramas devuelve `403` y solo analiza Pull Requests).

---

## 4. Crear el Multibranch Pipeline en Jenkins

1. En `http://localhost:8080`, haz clic en **Nueva tarea (New Item)** en el menú izquierdo *(no uses "Nueva vista")*.
2. Nombre: `fleetpulse-multibranch` → selecciona **Multibranch Pipeline** → **OK**.
3. En **Branch Sources → Add source → GitHub**:
   - **Credentials:** selecciona `github-token`.
   - **Repository HTTPS URL:** pega la URL completa del repo (ej. `https://github.com/sampedro2002/fleetpulse.git`). *Si se deja vacía, Jenkins lanzará `Repository URL must not be empty` al guardar.*
4. En **Build Configuration**:
   - **Mode:** `by Jenkinsfile`
   - **Script Path:** `Jenkinsfile`
5. En **Scan Multibranch Pipeline Triggers**:
   - Marca **Periodically if not otherwise run** y elige `1 minute` o `5 minutes` (al correr en `localhost:8080`, GitHub no puede enviar webhooks sin un túnel).
6. Haz clic en **Save**. Jenkins escaneará automáticamente todas las ramas que contengan `Jenkinsfile`.

---

## 5. Conectar Antigravity a Jenkins por MCP

1. En Jenkins, entra a tu perfil de usuario (arriba a la derecha) → **Security** → **Add new Token**, genera un API Token y cópialo.
2. En PowerShell, genera el valor Base64 de `TU_USUARIO:TU_API_TOKEN`:
   ```powershell
   [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("TU_USUARIO:TU_API_TOKEN"))
   ```
3. Agrega el servidor `jenkins` en `C:\Users\<TU_USUARIO>\.gemini\config\mcp_config.json` usando `mcp-remote` (necesario para enviar el header `Authorization`):
   ```json
   {
     "mcpServers": {
       "jenkins": {
         "command": "npx",
         "args": [
           "-y",
           "mcp-remote",
           "http://localhost:8080/mcp-server/mcp",
           "--header",
           "Authorization: Basic ${AUTH_TOKEN}"
         ],
         "env": {
           "AUTH_TOKEN": "<PEGA_AQUI_EL_BASE64>"
         }
       }
     }
   }
   ```
4. Abre una **nueva sesión/conversación** en Antigravity para que cargue las herramientas MCP de `jenkins`.

---

## 6. Flujo diario con múltiples ramas

1. Crea tu rama desde `refactor`:
   ```powershell
   git checkout -b feature/FTW-xxx-mi-cambio origin/refactor
   ```
2. Haz commits siguiendo Conventional Commits (`<type>(FTW-<n>): ...`) y sube tu rama con `git push -u origin feature/FTW-xxx-mi-cambio`.
3. Jenkins detectará la rama automáticamente en `fleetpulse-multibranch` y ejecutará el pipeline completo en un workspace aislado.
4. Una vez en verde en Jenkins (y GitHub Actions), abre el Pull Request hacia `refactor`.

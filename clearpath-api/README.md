# ClearPath API

Java 17 Maven WAR for Tomcat **10.1** (Jakarta Servlet — `jakarta.servlet`, not `javax.servlet`).

## Package layout

```
et.clearpath
├── config
├── filter
├── servlet     ← HealthServlet
├── service     ← HealthService
├── dao
├── model       ← ApiResponse, HealthStatus
└── util        ← JsonWriter
```

## Prerequisites

- JDK **17+**
- Apache Maven **3.9+**
- (Optional) a local Tomcat 10.1 if you prefer deploying the WAR yourself

## Build the WAR

```bash
cd clearpath-api
mvn package
```

Artifact: `target/clearpath-api.war`

## Run locally (embedded Tomcat 10.x)

```bash
cd clearpath-api
mvn package cargo:run
```

Then open:

[http://localhost:8080/api/health](http://localhost:8080/api/health)

Expected JSON:

```json
{"success":true,"data":{"status":"ok"}}
```

Stop with `Ctrl+C`.

## Deploy to an installed Tomcat 10.1

1. Build: `mvn package`
2. Copy `target/clearpath-api.war` into Tomcat’s `webapps/`
3. For `/api/health` at port 8080 **without** a context path prefix, either:
   - rename the WAR to `ROOT.war`, or
   - set the app context path to `/` in Tomcat
4. Start Tomcat and hit `http://localhost:8080/api/health`

## Quick check with curl

```bash
curl -s http://localhost:8080/api/health
```

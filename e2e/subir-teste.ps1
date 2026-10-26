# Sobe uma cópia do sistema em http://localhost:8082 usando o schema "teste" do banco (os dados reais ficam no schema "public").
# Antes: mvn package. Depois: cd e2e; npx playwright test
$pgRoot = Join-Path $env:USERPROFILE 'estoque-pg'
$env:DB_URL = 'jdbc:postgresql://localhost:5433/estoque?currentSchema=teste'
$env:DB_USER = 'estoque_app'
$env:DB_PASSWORD = Get-Content (Join-Path $pgRoot 'app-password.txt') -Raw
$env:SERVER_PORT = '8082'
$env:SPRING_FLYWAY_SCHEMAS = 'teste'; $env:SPRING_FLYWAY_DEFAULT_SCHEMA = 'teste'; $env:SPRING_FLYWAY_CREATE_SCHEMAS = 'true'
$env:SPRING_FLYWAY_OUT_OF_ORDER = 'true'; $env:SPRING_FLYWAY_LOCATIONS = 'classpath:db/migration,filesystem:e2e/seed'
$env:ARQUIVOS_DIR = Join-Path $env:TEMP 'estoque-e2e-arquivos'
Set-Location (Split-Path $PSScriptRoot)
& 'C:\jdk\jdk-21.0.12.1+1\bin\java.exe' -jar target\estoque-0.0.1-SNAPSHOT.jar *> (Join-Path $env:TEMP 'estoque-e2e.log')

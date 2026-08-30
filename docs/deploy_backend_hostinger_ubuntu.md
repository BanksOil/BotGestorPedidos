# Despliegue del backend en Ubuntu VPS de Hostinger

Guia pensada para este backend Spring Boot + MySQL al **30 de julio de 2026**.

Fuentes oficiales consultadas:

- [How to connect to your Hostinger VPS via SSH](https://www.hostinger.com/support/5723772-how-to-connect-to-your-vps-via-ssh-at-hostinger/)
- [How to point a domain to your VPS at Hostinger](https://www.hostinger.com/support/1583227-how-to-point-a-domain-to-your-vps-at-hostinger/)
- [How to install SSL on VPS using Certbot at Hostinger](https://www.hostinger.com/support/6865487-how-to-install-ssl-on-vps-using-certbot-at-hostinger/)

## 1. Lo que ocupas antes de empezar

- Un VPS Ubuntu activo en Hostinger
- Acceso SSH al VPS
- Un dominio o subdominio, por ejemplo `api.tudominio.com`
- MySQL instalado en el VPS o una base MySQL externa
- Java 17 en el servidor

## 2. Construir el JAR en tu maquina

Desde la carpeta [backend](C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/backend):

```powershell
mvn clean package -DskipTests
```

El artefacto esperado quedara en:

```text
backend/target/backend-1.0.0.jar
```

## 3. Conectarte por SSH al VPS

Hostinger documenta el acceso por SSH desde `hPanel -> VPS -> Manage`.

Ejemplo:

```bash
ssh root@TU_IP_DEL_VPS
```

## 4. Preparar Ubuntu

```bash
sudo apt update
sudo apt install -y openjdk-17-jre-headless nginx mysql-server
```

Verifica Java:

```bash
java -version
```

## 5. Crear usuario y carpetas del backend

```bash
sudo useradd --system --home /opt/pedidos-backend --shell /usr/sbin/nologin pedidos
sudo mkdir -p /opt/pedidos-backend/current
sudo mkdir -p /opt/pedidos-backend/shared
sudo chown -R pedidos:pedidos /opt/pedidos-backend
```

## 6. Crear la base de datos MySQL

En el VPS:

```bash
sudo mysql
```

Y dentro de MySQL:

```sql
CREATE DATABASE IF NOT EXISTS db_orders CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'pedidos_user'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_PASSWORD';
GRANT ALL PRIVILEGES ON db_orders.* TO 'pedidos_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

Tambien puedes usar esta plantilla ya lista:

- [deploy/hostinger/mysql_setup.sql](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/deploy/hostinger/mysql_setup.sql)

## 7. Preparar variables del backend

Usa como base este archivo:

- [deploy/hostinger/backend.env.example](C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/deploy/hostinger/backend.env.example)

En el servidor debe quedar asi:

```bash
sudo nano /opt/pedidos-backend/shared/backend.env
```

Puntos importantes:

- `SPRING_DATASOURCE_URL` debe apuntar a `db_orders`
- `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD` deben ser del usuario real de MySQL
- `ENABLE_MOCK_WHATSAPP=false` solo si ya usaras Meta real
- `ENABLE_MOCK_NOTIFICATIONS=false` solo si ya configuraste Firebase
- `JWT_SECRET_BASE64` debe ser distinto al de ejemplo

## 8. Subir el JAR al VPS

Desde tu computadora:

```powershell
scp C:\Users\zarco\OneDrive\Documents\App Pedidos Android\backend\target\backend-1.0.0.jar root@TU_IP_DEL_VPS:/opt/pedidos-backend/current/backend.jar
```

Despues en el servidor:

```bash
sudo chown pedidos:pedidos /opt/pedidos-backend/current/backend.jar
```

## 9. Crear el servicio systemd

Usa esta plantilla:

- [deploy/hostinger/pedidos-backend.service](C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/deploy/hostinger/pedidos-backend.service)

En el servidor:

```bash
sudo cp /ruta/al/archivo/pedidos-backend.service /etc/systemd/system/pedidos-backend.service
sudo systemctl daemon-reload
sudo systemctl enable pedidos-backend
sudo systemctl start pedidos-backend
```

Verifica estado:

```bash
sudo systemctl status pedidos-backend
sudo journalctl -u pedidos-backend -f
```

## 10. Configurar Nginx como reverse proxy

Usa esta plantilla:

- [deploy/hostinger/pedidos-backend.nginx.conf](C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/deploy/hostinger/pedidos-backend.nginx.conf)

Reemplaza:

- `api.tudominio.com` por tu dominio real

En el VPS:

```bash
sudo cp /ruta/al/archivo/pedidos-backend.nginx.conf /etc/nginx/sites-available/pedidos-backend
sudo ln -s /etc/nginx/sites-available/pedidos-backend /etc/nginx/sites-enabled/pedidos-backend
sudo nginx -t
sudo systemctl restart nginx
```

## 11. Apuntar el dominio al VPS

Hostinger indica crear registros `A` para:

- `@ -> IP del VPS`
- `www -> IP del VPS`

Para un subdominio de API, normalmente seria:

- `api -> IP del VPS`

Referencia oficial:

- [How to point a domain to your VPS at Hostinger](https://www.hostinger.com/support/1583227-how-to-point-a-domain-to-your-vps-at-hostinger/)

## 12. Instalar SSL con Certbot en Hostinger

Hostinger indica que en sus VPS Linux no se recomienda `snapd` para esto y propone Certbot con Python.

Instala dependencias:

```bash
sudo apt update
sudo apt install -y python3 python3-venv libaugeas0
sudo python3 -m venv /opt/certbot
sudo /opt/certbot/bin/pip install --upgrade pip
sudo /opt/certbot/bin/pip install certbot certbot-nginx
sudo ln -s /opt/certbot/bin/certbot /usr/bin/certbot
```

Genera el certificado:

```bash
sudo certbot --nginx -d api.tudominio.com
```

## 13. Verificaciones finales

Backend vivo:

```text
http://TU_IP_DEL_VPS:3000/actuator/health
```

Detras de Nginx:

```text
https://api.tudominio.com/actuator/health
https://api.tudominio.com/docs
```

## 14. Variables recomendadas para produccion

- `ENABLE_MOCK_WHATSAPP=false` cuando ya conectes Meta real
- `ENABLE_MOCK_NOTIFICATIONS=false` cuando ya subas Firebase
- `ADMIN_EMAIL` y `ADMIN_PASSWORD` deben cambiarse
- `JWT_SECRET_BASE64` debe ser privado y fuerte

## 15. Si algo falla

Revisa en este orden:

1. `sudo systemctl status pedidos-backend`
2. `sudo journalctl -u pedidos-backend -f`
3. `sudo nginx -t`
4. `sudo systemctl status nginx`
5. `mysql -u pedidos_user -p -e "USE db_orders; SHOW TABLES;"`

## 16. Comandos utiles para redeploy

Cuando subas un nuevo JAR:

```bash
sudo systemctl stop pedidos-backend
sudo mv /opt/pedidos-backend/current/backend.jar /opt/pedidos-backend/current/backend.jar.bak
sudo mv /tmp/backend-1.0.0.jar /opt/pedidos-backend/current/backend.jar
sudo chown pedidos:pedidos /opt/pedidos-backend/current/backend.jar
sudo systemctl start pedidos-backend
sudo journalctl -u pedidos-backend -n 100 --no-pager
```

O puedes usar este script:

- [deploy/hostinger/redeploy_backend.sh](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/deploy/hostinger/redeploy_backend.sh)

Para la preparacion inicial del VPS tambien deje este apoyo:

- [deploy/hostinger/install_backend.sh](/C:/Users/zarco/OneDrive/Documents/App%20Pedidos%20Android/deploy/hostinger/install_backend.sh)

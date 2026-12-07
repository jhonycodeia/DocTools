# Docker

Guía rápida para repasar imágenes, contenedores, volúmenes y redes desde la terminal. Los ejemplos usan **Bash**; cambia los valores de ejemplo por los de tu proyecto.

> **Idea clave:** una imagen es la plantilla; un contenedor es una instancia en ejecución; los volúmenes conservan datos; las redes conectan contenedores.

## Índice

1. [Imágenes](#1-imágenes)
2. [Contenedores](#2-contenedores)
3. [Volúmenes](#3-volúmenes)
4. [Redes](#4-redes)

## 1. Imágenes

Una **imagen** empaqueta el sistema base, las dependencias y la aplicación. Docker la crea leyendo un archivo `Dockerfile`; al ejecutar esa imagen, Docker crea un contenedor.

### Parte 1: Dockerfile

El `Dockerfile` es una receta de construcción. Las instrucciones se procesan de arriba hacia abajo. Se suele llamar exactamente `Dockerfile` (sin extensión) y guardarlo en la raíz del contexto de construcción.

```dockerfile
# Primera etapa: prepara un archivo de ejemplo.
FROM alpine:3.22 AS builder
RUN mkdir -p /salida && echo '<h1>Hola Docker</h1>' > /salida/index.html

# Segunda etapa: la imagen final solo contiene Nginx y el archivo generado.
FROM nginx:alpine
COPY --from=builder /salida/index.html /usr/share/nginx/html/index.html
LABEL version="1.0"
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

| Instrucción | Para qué sirve |
|---|---|
| `FROM imagen[:tag] AS alias` | Elige la imagen base y, opcionalmente, nombra una etapa. Un Dockerfile puede tener varios `FROM`; cada uno comienza una etapa nueva. |
| `RUN comando` | Ejecuta una instrucción **durante la construcción** y guarda el resultado en una capa de la imagen. Combina comandos relacionados con `&&` cuando tenga sentido. |
| `COPY origen destino` | Copia archivos del contexto de construcción a la imagen. `COPY --from=builder origen destino` copia desde la etapa llamada `builder`; el alias debe coincidir con el de `FROM`. |
| `ADD origen destino` | También añade archivos, pero incluye funciones especiales como extraer ciertos archivos comprimidos y obtener recursos remotos. Para una copia normal, prefiere `COPY`. |
| `ARG nombre=valor` | Declara una variable disponible al construir la imagen. Se pasa con `--build-arg`; no es una variable de ejecución. No lo uses para guardar secretos. |
| `ENV nombre=valor` | Define una variable que queda en la configuración de la imagen y está disponible al ejecutar sus contenedores. Puede reemplazarse con `docker run -e`. |
| `WORKDIR /ruta` | Fija el directorio de trabajo para los `RUN`, `COPY`, `CMD` y otras instrucciones posteriores. Lo crea si no existe. |
| `EXPOSE 80` | Documenta el puerto en que escucha la aplicación. **No publica** el puerto en el host; para eso se usa `docker run -p`. |
| `LABEL clave="valor"` | Añade metadatos consultables con `docker image inspect`, por ejemplo versión, equipo o descripción. |
| `USER usuario` | Define el usuario de las siguientes instrucciones y del proceso en ejecución. Es preferible ejecutar la aplicación como usuario no privilegiado. |
| `VOLUME ["/var/html"]` | Declara una ruta destinada a persistencia. No define por sí sola un volumen con nombre ni sustituye el montaje explícito al ejecutar el contenedor. |
| `CMD ["ejecutable", "argumento"]` | Define el comando predeterminado al **ejecutar** un contenedor. `docker run imagen otro-comando` lo reemplaza. Si hay varios `CMD`, solo se aplica el último. |
| `ENTRYPOINT ["ejecutable"]` | Define el proceso principal de la imagen. Se combina habitualmente con `CMD` para ofrecer argumentos predeterminados que se pueden cambiar. |
| `HEALTHCHECK ...` | Indica cómo Docker comprueba si la aplicación dentro del contenedor responde. |

`RUN` y `CMD` no son intercambiables: `RUN` ocurre al construir la imagen; `CMD` indica qué ejecutar cuando se inicia un contenedor. Para `CMD` y `ENTRYPOINT`, la forma JSON (exec) evita depender de un shell:

```dockerfile
# Opción 1: el comando completo predeterminado.
CMD ["python", "app.py"]

# Opción 2: ENTRYPOINT fija el ejecutable y CMD aporta argumentos por defecto.
ENTRYPOINT ["python"]
CMD ["app.py"]
```

Crear un usuario no privilegiado y asignarle una carpeta (ajusta las rutas a tu aplicación):

```dockerfile
WORKDIR /var/www
RUN useradd --create-home ricardo \
    && chown -R ricardo:ricardo /var/www
USER ricardo
```

`useradd` crea al usuario, `chown -R` cambia recursivamente el propietario de la carpeta y `USER` ejecuta las instrucciones posteriores y el proceso del contenedor con ese usuario.

#### `.dockerignore`

Este archivo excluye elementos del **contexto de construcción** y evita enviar archivos innecesarios al constructor. Por ejemplo:

```gitignore
.git
node_modules
target
.env
*.log
```

No incluir `.env`, credenciales, carpetas generadas ni repositorios completos reduce el tamaño del contexto y evita copiar accidentalmente archivos privados a una imagen.

### Parte 2: crear y administrar imágenes

En Bash puedes definir los valores una vez y reutilizarlos. En estos ejemplos, `$name`, `$tag` y `$dockerfile` son variables de shell:

```bash
name=mi-app
tag=1.0
dockerfile=./Dockerfile
```

#### Construir una imagen

```bash
docker build -t "$name:$tag" .
```

- `docker build`: construye una imagen leyendo el `Dockerfile`.
- `-t "$name:$tag"`: asigna nombre y etiqueta; `-t` significa *tag*. Si se omite `:tag`, Docker usa `latest` como etiqueta por defecto.
- `.`: contexto de construcción, es decir, la carpeta cuyos archivos pueden usarse con `COPY` y `ADD`. `.dockerignore` filtra su contenido.

Si el archivo tiene otro nombre o está en otra ruta:

```bash
docker build -t "$name:$tag" -f "$dockerfile" .
```

- `-f "$dockerfile"`: selecciona el archivo Dockerfile.
- El `.` final sigue siendo el contexto; puede ser distinto de la carpeta donde está el Dockerfile.

Para reconstruir sin usar la caché:

```bash
docker build --no-cache -t "$name:$tag" .
```

`--no-cache` vuelve a ejecutar las instrucciones en vez de reutilizar capas almacenadas; suele hacer la construcción más lenta.

#### Ver, descargar, etiquetar y publicar

```bash
docker image ls
docker images
docker image inspect "$name:$tag"
docker pull nginx:alpine
```

- `docker image ls` o `docker images`: lista las imágenes locales; son formas equivalentes.
- `docker image inspect`: muestra detalles de la imagen, como su configuración, etiquetas y capas.
- `docker pull`: descarga una imagen de un registro, por ejemplo Docker Hub.

Para etiquetar una imagen con el nombre de una cuenta o registro antes de publicarla:

```bash
registry_user=miusuario
docker tag "$name:$tag" "$registry_user/$name:$tag"
docker login
docker push "$registry_user/$name:$tag"
```

- `docker tag origen destino`: crea otra referencia a la misma imagen; no duplica sus capas.
- `docker login`: autentica con el registro.
- `docker push`: publica la imagen etiquetada. El usuario o proyecto debe tener permiso en ese registro.

#### Limpiar imágenes

```bash
docker images -f dangling=true -q
docker images -f dangling=true -q | xargs -r docker rmi
image_id=$(docker image inspect --format '{{.Id}}' "$name:$tag")
docker rmi "$image_id"
```

- `-f dangling=true`: filtra imágenes huérfanas, normalmente sin etiqueta.
- `-q`: imprime solo los ID, útiles para pasarlos a otro comando.
- `xargs -r`: ejecuta `docker rmi` para esos ID y no lo ejecuta si la lista está vacía (`-r` está disponible en GNU `xargs`).
- `docker rmi`: elimina una imagen por nombre, etiqueta o ID. No se puede borrar una imagen que aún usa un contenedor.

La alternativa directa para borrar solo imágenes huérfanas es:

```bash
docker image prune -f
```

`prune` limpia recursos no utilizados; `-f` confirma sin preguntar. Revisa el alcance antes de usar variantes como `docker image prune -a`, que también puede borrar imágenes sin contenedores asociados.

**Documentación oficial:** [Dockerfile](https://docs.docker.com/reference/dockerfile/), [instrucciones recomendadas](https://docs.docker.com/build/building/best-practices/) y [comandos de imágenes](https://docs.docker.com/reference/cli/docker/image/).

## 2. Contenedores

Un **contenedor** es un proceso aislado creado desde una imagen. Su sistema de archivos escribible pertenece al contenedor; si lo eliminas, esos cambios no sustituyen la imagen y pueden perderse. Guarda los datos importantes en un volumen.

### Crear y ejecutar

```bash
name=web
image=nginx:alpine

docker run -d -p 8080:80 -e "APP_ENV=production" --name "$name" "$image"
```

| Opción / argumento | Función |
|---|---|
| `docker run` | Crea un contenedor a partir de una imagen y lo inicia. |
| `-d` | Lo ejecuta en segundo plano (*detached*). Sin `-d`, el proceso queda conectado a la terminal. |
| `-p 8080:80` | Publica el puerto `80` del contenedor en el puerto `8080` del host, en el formato `host:contenedor`. |
| `-e "APP_ENV=production"` | Define una variable de entorno en el contenedor. Repite `-e` para cada variable. Evita pasar secretos sensibles de esta forma en producción. |
| `--name "$name"` | Asigna un nombre legible. Si se omite, Docker genera uno. |
| `"$image"` | Imagen que se ejecutará; Docker intenta descargarla si no está localmente. |

**Resultado esperado:** Docker imprime un ID largo y el servicio queda accesible en `http://localhost:8080`. El mapeo permite entrar al puerto desde el host; otro contenedor en la misma red puede comunicarse directamente por el puerto interno.

La forma del curso para una aplicación que escucha en `8080` dentro del contenedor es:

```bash
docker run -d -p 8080:8080 -e "prueba2=46464" --name "${name}-api" "$image"
```

Aquí ambos puertos son `8080`; cambia `prueba2` por el nombre real de la variable que espera tu aplicación.

Límites de memoria y CPU:

```bash
docker run -d -p 8080:80 -m 500m --cpuset-cpus 0-1 --name "$name" "$image"
```

- `-m 500m`: limita la memoria a 500 MB (también se puede usar `500mb`).
- `--cpuset-cpus 0-1`: permite usar los CPU lógicos numerados `0` y `1`; no significa “dos CPU garantizados”.

Para que Docker reinicie el contenedor según una política:

```bash
docker run -d --restart unless-stopped --name "$name" "$image"
```

`--restart unless-stopped` lo reinicia si termina o si Docker se reinicia, excepto cuando se detuvo manualmente.

### Consultar estado, logs y procesos

```bash
docker ps
docker ps -a
docker ps -q
docker logs "$name"
docker logs -f --tail 100 "$name"
docker stats "$name"
docker top "$name"
docker inspect "$name"
```

- `docker ps`: muestra contenedores en ejecución; `-a` incluye también los detenidos; `-q` imprime solo sus ID.
- `docker logs`: muestra lo que el proceso principal escribió en salida estándar y error.
- `-f`: sigue los logs en tiempo real; `--tail 100` limita la salida inicial a las últimas 100 líneas.
- `docker stats`: presenta uso de CPU, memoria, red e I/O. Sin nombre muestra todos los contenedores activos.
- `docker top`: muestra los procesos del contenedor.
- `docker inspect`: entrega detalles en JSON; admite también el ID de un contenedor.

### Iniciar, detener, entrar y eliminar

```bash
docker stop "$name"
docker start "$name"
docker restart "$name"
new_name=web-v2
docker rename "$name" "$new_name"
docker exec -u root -it "$new_name" bash
```

- `stop`: detiene con una señal de cierre y espera el período de gracia; se puede cambiar con `-t segundos`.
- `start`: inicia un contenedor ya creado.
- `restart`: lo detiene y vuelve a iniciar.
- `rename`: cambia el nombre; define antes `new_name=web-v2`.
- `exec`: ejecuta un proceso dentro de un contenedor que está corriendo.
- `-u root`: ejecuta el proceso como el usuario `root` dentro del contenedor; requiere cuidado.
- `-i`: mantiene la entrada interactiva; `-t`: asigna una terminal. Juntos suelen escribirse `-it`.
- `bash`: abre Bash si está instalado; en imágenes pequeñas usa `sh`, por ejemplo `docker exec -it "$name" sh`.

Para eliminar contenedores:

```bash
docker rm "$name"
docker rm -f "$name"
```

- `docker rm`: elimina un contenedor detenido.
- `-f`: fuerza la detención y eliminación de un contenedor activo.
- La eliminación del contenedor no equivale a borrar la imagen.

> **Cuidado:** este comando elimina *todos* los contenedores, activos o detenidos. Comprueba primero `docker ps -a`.

```bash
docker ps -aq | xargs -r docker rm -f
```

`-a` incluye los detenidos y `-q` devuelve únicamente los ID. El `-r` evita ejecutar `docker rm -f` cuando no hay resultados.

### Copiar archivos y guardar una imagen desde un contenedor

```bash
docker cp ./index.html "$name:/tmp/index.html"
docker cp "$name:/tmp/index.html" ./index.html
```

`docker cp origen destino` copia entre el host y el contenedor. La primera línea copia del host al contenedor; la segunda, del contenedor al host. `docker cp` funciona aunque el contenedor esté detenido.

```bash
new_image=mi-copia:1.0
docker commit "$name" "$new_image"
docker run -dti --name centos "$new_image" /bin/bash
```

- `docker commit contenedor imagen[:tag]`: crea una imagen con los cambios del sistema de archivos escribible del contenedor. No incluye los datos de volúmenes.
- `docker run ... /bin/bash`: inicia la imagen y reemplaza su comando predeterminado con `/bin/bash`.
- Para aprender y depurar sirve `commit`; para una imagen reproducible, documenta los cambios en un `Dockerfile`.

Un contenedor temporal que se elimina al salir:

```bash
docker run --rm -it --name shell-temporal alpine:3.22 /bin/sh
```

- `--rm`: elimina automáticamente el contenedor cuando termina.
- `-it`: permite interactuar con la terminal.
- `--name`: asigna un nombre al contenedor temporal.
- `/bin/sh`: proceso que mantiene abierta la sesión hasta escribir `exit`.

**Documentación oficial:** [comandos de contenedores](https://docs.docker.com/reference/cli/docker/container/) y [`docker run`](https://docs.docker.com/reference/cli/docker/container/run/).

## 3. Volúmenes

Los montajes ponen archivos o directorios a disposición de un contenedor. El sistema de archivos escribible del contenedor desaparece al eliminarlo; los volúmenes y las rutas montadas permiten conservar o compartir datos fuera de esa capa.

### Parte 1: declarar una ruta de volumen en Dockerfile

```dockerfile
FROM nginx:alpine
VOLUME ["/var/html"]
```

`VOLUME` marca `/var/html` como punto de montaje. Docker puede crear un volumen **anónimo** si no se proporciona un volumen con nombre o una ruta del host al iniciar el contenedor. Para elegir y reconocer el almacenamiento, suele ser más claro montarlo explícitamente con `docker run -v` o `--mount`.

### Parte 2: elegir y administrar almacenamiento

| Tipo | Sintaxis de ejemplo | Uso típico |
|---|---|---|
| **Volumen con nombre** | `mysql-data:/var/lib/mysql` | Datos persistentes administrados por Docker; es la opción habitual para bases de datos. |
| **Volumen anónimo** | `/var/lib/mysql` | Docker asigna un nombre automático. Menos cómodo para encontrar y reutilizar. |
| **Bind mount** | `"$PWD/html:/usr/share/nginx/html"` | Vincula una ruta concreta del host con una ruta del contenedor; útil para desarrollar o compartir archivos. |
| **tmpfs** | `type=tmpfs,dst=/tmp` | Datos temporales en memoria; desaparecen al detener el contenedor o reiniciar el host. |

Un volumen con nombre persiste aunque se elimine el contenedor. Un *bind mount* refleja una ruta concreta del host. Evita editar directamente los archivos internos del directorio donde Docker almacena sus volúmenes.

#### Crear y revisar volúmenes

```bash
volume=mysql-data
docker volume create "$volume"
docker volume ls
docker volume inspect "$volume"
docker volume ls -f dangling=true -q
```

- `docker volume create`: crea un volumen con nombre; si no se indica nombre, Docker crea uno anónimo.
- `docker volume ls`: lista los volúmenes; `-f dangling=true` filtra los que no están asociados a un contenedor; `-q` muestra solo sus nombres.
- `docker volume inspect`: muestra configuración e información del volumen.

Ejemplo de resultado de `docker volume ls`:

```text
DRIVER    VOLUME NAME
local     mysql-data
```

`docker info` muestra la configuración del daemon; `docker info | grep -i root` busca líneas que contengan “root” (en PowerShell, usa `Select-String root`). Para imprimir solo la carpeta raíz configurada:

```bash
docker info --format '{{.DockerRootDir}}'
```

Esa carpeta corresponde al almacenamiento del daemon, no a una ruta que debas modificar manualmente. Con Docker Desktop puede estar dentro de su entorno Linux.

Con un contenedor existente, por ejemplo `name=mysql`, `docker inspect "$name"` permite consultar sus montajes. Para mostrar solo esa parte:

```bash
name=mysql
docker inspect --format '{{json .Mounts}}' "$name"
```

El resultado es JSON y muestra datos como tipo, nombre del volumen y ruta de destino.

#### Montar volumen con nombre o bind mount

```bash
docker run -d --name "$name" \
  --mount type=volume,src="$volume",dst=/var/lib/mysql \
  "$image"
```

- `--mount`: opción explícita para declarar un montaje.
- `type=volume`: usa un volumen administrado por Docker.
- `src="$volume"`: volumen de origen; se crea primero con `docker volume create` o Docker lo crea al usar `-v`.
- `dst=/var/lib/mysql`: directorio que verá la aplicación dentro del contenedor.

La forma corta equivalente para un volumen con nombre es `-v "$volume:/var/lib/mysql"`. Para un bind mount:

```bash
mkdir -p "$PWD/html"
docker run -d --name web-local \
  --mount type=bind,source="$PWD/html",target=/usr/share/nginx/html,readonly \
  -p 8080:80 nginx:alpine
```

`source` señala una carpeta del host, `target` el destino en el contenedor y `readonly` (`ro` en la sintaxis corta `-v`) impide que el contenedor escriba en ella. En la sintaxis corta de un bind mount, el lado izquierdo es la ruta del host y el derecho es la ruta del contenedor.

El ejemplo del curso con carpeta del host (se corrigió el `-e` que faltaba):

```bash
MYSQL_ROOT_PASSWORD='cambia-esta-clave'
docker run -d --name db \
  -p 3306:3306 \
  -e "MYSQL_ROOT_PASSWORD=$MYSQL_ROOT_PASSWORD" \
  -v /opt/mysql:/var/lib/mysql \
  mysql:5.7
```

`/opt/mysql` es la carpeta del host y `/var/lib/mysql` la ruta de datos dentro del contenedor. La opción `-v` usa `ruta-host:ruta-contenedor`; asegúrate de que la carpeta del host exista y Docker tenga permiso para leerla y escribirla.

#### Ejemplo completo: MySQL con volumen persistente

```bash
MYSQL_ROOT_PASSWORD='cambia-esta-clave'
database=curso_db
volume=mysql-data

docker volume create "$volume"
docker run -d --name mysql \
  -v "$volume:/var/lib/mysql" \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD="$MYSQL_ROOT_PASSWORD" \
  -e MYSQL_DATABASE="$database" \
  mysql:8.4
```

Qué hace cada opción:

- `-d`: ejecuta MySQL en segundo plano.
- `--name mysql`: asigna el nombre `mysql` al contenedor.
- `-v "$volume:/var/lib/mysql"`: monta el volumen con nombre en la carpeta donde MySQL guarda sus datos.
- `-p 3306:3306`: publica el puerto de MySQL del contenedor en el host.
- `-e MYSQL_ROOT_PASSWORD=...`: define la contraseña inicial de `root` de MySQL.
- `-e MYSQL_DATABASE=...`: solicita crear la base de datos inicial indicada.
- `mysql:8.4`: imagen y etiqueta que se ejecutan.

Una salida aproximada de `docker volume create` y `docker volume ls`:

```text
mysql-data

DRIVER    VOLUME NAME
local     mysql-data
```

La ejecución de `docker run -d` imprime el ID del contenedor. Confirma que arrancó y que usa el volumen:

```bash
docker ps --filter name=mysql
docker inspect --format '{{json .Mounts}}' mysql
```

> Cambia la contraseña de ejemplo. Para producción, no guardes credenciales en el historial de la terminal ni en el Dockerfile; usa un mecanismo de secretos apropiado.

#### Eliminar volúmenes huérfanos

```bash
docker volume rm "$volume"
docker volume ls -f dangling=true -q | xargs -r docker volume rm
docker volume prune
```

- `docker volume rm`: elimina el volumen indicado; Docker rechaza la operación si un contenedor lo usa.
- `docker volume ls -f dangling=true -q | xargs -r ...`: elimina en lote volúmenes no asociados a contenedores; `xargs -r` evita ejecutar el comando con una lista vacía.
- `docker volume prune`: elimina volúmenes no utilizados y pide confirmación; inspecciona antes, porque el borrado de sus datos no se puede deshacer.

**Documentación oficial:** [almacenamiento en Docker](https://docs.docker.com/engine/storage/) y [comandos de volúmenes](https://docs.docker.com/reference/cli/docker/volume/).

## 4. Redes

Una red Docker permite que los contenedores se comuniquen entre sí y, según el modo, con el host o con otras redes.

| Controlador | Qué ofrece | Cuándo usarlo |
|---|---|---|
| `bridge` | Red virtual local. La red `bridge` predeterminada conecta contenedores sin otra red especificada; una bridge creada por el usuario añade resolución DNS por nombre y aislamiento entre grupos. | Opción habitual para conectar servicios en un mismo host. |
| `host` | Comparte la red del host; no se publica un puerto con `-p`. | Casos en que se necesita usar directamente la red del host. El soporte depende de la plataforma. |
| `none` | Desactiva la conectividad de red del contenedor, salvo loopback. | Procesos que no necesitan red. |
| `overlay` | Conecta servicios a través de varios hosts Docker en un clúster. | Entornos Docker Swarm. |

En la red `bridge` predeterminada, no dependas de que un contenedor encuentre otro por nombre. Crea una bridge propia para que los contenedores conectados puedan descubrirse por nombre o alias.

### Ver y crear redes

```bash
docker network ls
docker network inspect bridge
network=app-network
docker network create --driver bridge "$network"
docker network inspect "$network"
```

- `docker network ls`: lista las redes disponibles (`docket` en los apuntes originales era un error tipográfico).
- `docker network inspect`: muestra configuración y contenedores conectados. `bridge` es la red predeterminada integrada.
- `docker network create`: crea una red.
- `--driver bridge`: selecciona el controlador bridge; es el predeterminado, pero se escribe aquí para dejar claro el tipo.
- `"$network"`: nombre definido previamente en Bash.

Ejemplo de resultado de `docker network ls`:

```text
NETWORK ID     NAME          DRIVER    SCOPE
...            app-network   bridge    local
...            bridge        bridge    local
...            host          host      local
...            none          null      local
```

### Conectar contenedores

```bash
image=nginx:alpine
container=web

docker run -d --name "$container" --network "$network" "$image"
```

- `docker run`: crea y arranca el contenedor con la imagen indicada.
- `--network "$network"`: conecta el contenedor nuevo a esa red desde el inicio.

Para conectar y después desconectar un contenedor que ya existe y aún no pertenece a esa red:

```bash
existing_container=worker
docker network connect "$network" "$existing_container"
docker network disconnect "$network" "$existing_container"
```

- `docker network connect red contenedor`: conecta el contenedor existente a una red adicional.
- `docker network disconnect red contenedor`: lo desconecta de esa red sin eliminarlo.
- Los comandos `connect` y `disconnect` reciben primero la red y luego el nombre o ID del contenedor.

Dos contenedores en la misma red bridge creada por el usuario pueden comunicarse usando el nombre del contenedor como host y el puerto interno de la aplicación. Por ejemplo, un backend podría conectarse a `mysql:3306` sin publicar el puerto de MySQL en el host.

Para que un servicio en el contenedor sea accesible desde el host, publica su puerto:

```bash
docker run -d --name "$container" -p 127.0.0.1:8080:80 "$image"
```

`-p 127.0.0.1:8080:80` vincula el puerto `80` del contenedor al `8080` del host y solo lo expone por la interfaz local `127.0.0.1`. Con `-p 8080:80`, Docker normalmente publica en las interfaces del host.

### Usar modos especiales y limpiar

```bash
docker run --rm --network none alpine:3.22 ip addr
docker run --rm --network host nginx:alpine
docker network rm "$network"
docker network prune
```

- `--network none`: ejecuta sin red externa.
- `--network host`: comparte la red del host; su disponibilidad y comportamiento dependen del sistema donde corre Docker.
- `docker network rm`: elimina una red; primero hay que desconectar o eliminar los contenedores que aún la usan.
- `docker network prune`: elimina redes personalizadas que no usa ningún contenedor. Revisa la confirmación antes de continuar.

**Documentación oficial:** [controladores de red](https://docs.docker.com/engine/network/drivers/), [bridge y sus diferencias](https://docs.docker.com/engine/network/drivers/bridge/) y [comandos de red](https://docs.docker.com/reference/cli/docker/network/).

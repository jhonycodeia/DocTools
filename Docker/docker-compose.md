# Docker Compose desde cero

Guía de consulta para escribir archivos Compose, manejar proyectos de varios contenedores y diagnosticar errores desde PowerShell. Los fragmentos YAML también sirven en Linux y macOS. La sintaxis de la guía usa `docker compose`, el complemento actual. El comando histórico `docker-compose` puede corresponder a Compose v1 o a un ejecutable de compatibilidad. Comprueba qué versión ejecutas con `docker compose version`.

## Índice

- [Empezar en cinco minutos](#empezar-en-cinco-minutos)
- [Correcciones a los apuntes del repositorio](#correcciones-a-los-apuntes-del-repositorio)
- [Estructura del archivo YAML](#estructura-del-archivo-yaml)
- [Opciones de un servicio](#opciones-de-un-servicio)
- [Redes, volúmenes, configuraciones y secretos](#redes-volúmenes-configuraciones-y-secretos)
- [Construcción, despliegue y desarrollo](#construcción-despliegue-y-desarrollo)
- [Variables, perfiles y archivos combinados](#variables-perfiles-y-archivos-combinados)
- [Referencia de comandos](#referencia-de-comandos)
- [Validar con docker compose config](#validar-con-docker-compose-config)
- [Diagnóstico rápido](#diagnóstico-rápido)

## Empezar en cinco minutos

Primero ejecuta `docker compose version` para comprobar el cliente y `docker info` para comprobar la conexión al motor. En Windows, los ejemplos usan el motor de contenedores Linux de Docker Desktop.

En una carpeta de práctica separada, guarda este bloque como `compose.yaml`. Se usará como base para los comandos y resultados de la guía. Nginx responde por HTTP, Redis sirve para practicar redes y persistencia, y `worker` se activa con un perfil.

```yaml
name: compose-lab
services:
  web:
    image: nginx:alpine
    ports:
      - "127.0.0.1:${WEB_PORT:-8080}:80"
    environment:
      APP_MODE: "${APP_MODE:-dev}"
    depends_on:
      cache:
        condition: service_healthy
    networks: [frente, datos]

  cache:
    image: redis:7-alpine
    command: ["redis-server", "--appendonly", "yes"]
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 3s
      timeout: 2s
      retries: 5
    volumes:
      - cache-data:/data
    networks: [datos]

  worker:
    image: alpine:3.22
    command: ["sleep", "3600"]
    profiles: [tools]

networks:
  frente: {}
  datos:
    internal: true

volumes:
  cache-data: {}
```

```powershell
docker compose config -q
docker compose up -d --wait --wait-timeout 60
docker compose ps
(Invoke-WebRequest -Uri 'http://127.0.0.1:8080/').StatusCode
docker compose exec -T cache redis-cli ping
docker compose logs --tail 5 web
docker compose stop
docker compose start --wait
docker compose down
```

Con el motor iniciado y el puerto libre, `ps` debe mostrar `web` en ejecución, `cache` como saludable y el puerto `127.0.0.1:8080->80/tcp`. La consulta HTTP debe devolver `200` y Redis debe responder `PONG`. `down` retira los contenedores y las redes del proyecto y conserva el volumen nombrado.

La validación del laboratorio con `config -q` devolvió código `0` sin imprimir el modelo en Compose v5.7.1. Docker Desktop aceptó la solicitud de inicio, pero el motor local siguió sin responder. Los comandos que requieren contenedores incluyen el resultado esperado.

| Término | Qué significa |
| --- | --- |
| Proyecto | Conjunto de recursos gestionados con el mismo nombre, aquí `compose-lab`. |
| Servicio | Plantilla de uno o varios contenedores, como `web`. |
| Imagen | Paquete que se descarga o construye, como `nginx:alpine`. |
| Contenedor | Instancia creada a partir de la imagen, como `compose-lab-web-1`. |
| Puerto publicado | Entrada desde el host. Entre servicios en una red compartida se usa el nombre del servicio y su puerto interno. |
| Volumen | Almacenamiento administrado por Docker que puede sobrevivir a la recreación del contenedor. |

## Correcciones a los apuntes del repositorio

El archivo presente en esta carpeta es [docker-compose.yml](docker-compose.yml). Los comandos de partida están en [composable.md](composable.md).

| Apunte o línea del YAML | Cómo se usa en Compose |
| --- | --- |
| `version:#obligatorio` / `version: '3'` | `version` es una clave obsoleta, conservada por compatibilidad. Compose actual interpreta la especificación disponible en su versión. Puedes quitarla. |
| `services:` | Mapa de servicios; debajo se escriben nombres como `web:`. Para arrancar el laboratorio necesitas al menos un servicio con `image` o `build`. |
| `volume:` / `network:` | Las claves correctas son `volumes:` y `networks:` en plural. Son opcionales según lo que uses. |
| `-"8080:80"` | Escribe `- "8080:80"` con espacio. El primer puerto es del host y el segundo es del contenedor. Para acceso local usa `"127.0.0.1:8080:80"`. |
| `networks:` seguido de `net-test` | En la raíz escribe `net-test: {}` como entrada del mapa. Dentro del servicio usa `networks: [net-test]` o un mapa con opciones. |
| `container_name: nginx` | Fija el nombre global del contenedor en ese motor. Docker rechaza duplicados y Compose impide escalar ese servicio a más de una réplica. |
| `image: nginx` con `command: python -m SimpleHTTPServer 8080` | Para Nginx conserva el comando predeterminado y usa su puerto 80. Para Python moderno usa una imagen como `python:3.12-alpine` con `command: ["python", "-m", "http.server", "8080", "--bind", "0.0.0.0"]` y publica el puerto interno 8080. `SimpleHTTPServer` corresponde a Python 2. |
| `mem_limit: 20m`, `cpuset: "0"` | Limita memoria y fija afinidad a la CPU lógica 0. `20m` es un ejemplo de configuración. El servicio debe probarse con su consumo real. |
| `restart: always \| unless-stopped \| on-failure \| no` | Elige una política, por ejemplo `restart: unless-stopped`. Escribe `"no"` entre comillas. |
| `build.context: .` y `build.dockerfile: dockerfile1` | `.` es el contexto de construcción y `dockerfile1` debe existir dentro de ese contexto para este ejemplo. Si también defines `image`, esa referencia nombra la imagen y `pull_policy` influye en si se descarga o construye. |
| `environment: ["DB=db"]` | Define la variable `DB` en el contenedor con valor `db`. Si la aplicación usa ese valor como hostname, debe existir un destino resoluble en su red. |
| `env_file: [common.env]` | Lee variables de `common.env` para el servicio. El archivo debe existir salvo si usas la sintaxis larga con `required: false`. |
| Dos volúmenes hacia `/usr/share/nginx/html` | Elige una fuente para ese destino. Monta `vol2:/usr/share/nginx/html` para datos gestionados por Docker o `./html:/usr/share/nginx/html:ro` para servir archivos de tu carpeta. |
| `docker-compose stop \| start \| kill \| restart` | Son cuatro subcomandos independientes. La barra vertical es un operador de tubería de la terminal. |
| `watch -d docker ps` | Es un comando GNU/Linux que repite `docker ps` y resalta cambios. Para este proyecto, en Linux puedes usar `watch -d docker compose ps`. En PowerShell prueba `while ($true) { Clear-Host; docker compose ps; Start-Sleep -Seconds 2 }` y sal con Ctrl+C. `docker compose watch` vigila archivos de código. |

### Variante corregida del YAML original

Este ejemplo conserva el propósito de servir HTML con Nginx. Usa un volumen nombrado como fuente; para servir tus archivos reemplaza el montaje por `./html:/usr/share/nginx/html:ro` y crea `html/index.html`.

```yaml
name: nginx-lab
services:
  web:
    image: nginx:alpine
    ports:
      - "127.0.0.1:8080:80"
    restart: unless-stopped
    mem_limit: 64m
    cpuset: "0"
    volumes:
      - vol2:/usr/share/nginx/html
    networks: [net-test]
volumes:
  vol2: {}
networks:
  net-test: {}
```

## Estructura del archivo YAML

Usa espacios para indentar. Un mapa usa `clave: valor`. Una lista usa `- elemento`. `{}` es un mapa vacío. Pon entre comillas los mapeos de puertos, valores que deban ser texto (`"true"`, `"no"`, `"0"`) y cadenas que puedan confundirse con sintaxis YAML. La selección predeterminada empieza por `compose.yaml`, seguida por `compose.yml`, con los nombres históricos `docker-compose.yaml` y `docker-compose.yml` admitidos. Usa `-f` para seleccionar un archivo concreto.

| Clave raíz | Forma | Para qué sirve |
| --- | --- | --- |
| `name` | Cadena, p. ej. `mi-app` | Nombre predeterminado del proyecto. |
| `version` | Cadena heredada | Informativa y obsoleta. |
| `services` | Mapa nombre → definición | Describe los contenedores de la aplicación. |
| `networks` | Mapa nombre → definición | Crea o referencia redes. Docker crea una red `default` del proyecto cuando hace falta. |
| `volumes` | Mapa nombre → definición | Crea o referencia volúmenes nombrados. |
| `configs` | Mapa nombre → origen | Declara archivos o contenido de configuración. Cada servicio solicita acceso. |
| `secrets` | Mapa nombre → origen | Declara datos sensibles que el servicio recibe como archivo. |
| `include` | Lista de rutas o mapas | Incorpora subproyectos con sus propias rutas. |
| `models` | Mapa nombre → modelo | Referencias a modelos para Docker Model Runner. |
| `jobs` | Mapa nombre → tarea | Trabajos que terminan, bajo demanda o con calendario. Función experimental dependiente de la versión. |
| `x-*` | Valor YAML arbitrario | Extensiones que puedes reutilizar mediante anclas. |

La ruta `services.web.ports[0]` indica el primer elemento de la lista `ports` del servicio `web`. Para duraciones, escribe valores como `500ms`, `10s` o `1m30s`. Para tamaños, usa bytes o unidades como `64m` y `1g` donde el campo las admita. Los tiempos de las opciones CLI que indican `SEG` se escriben como enteros en segundos. [Referencia del archivo Compose](https://docs.docker.com/reference/compose-file/)

## Opciones de un servicio

### Imagen, proceso y ciclo de vida

| Clave | Tipo, valores y comportamiento |
| --- | --- |
| `image` | Cadena `[registro/]repositorio[:tag]` o `repositorio@sha256:…`. Si omites el tag se usa `latest`. Un digest fija el contenido. |
| `build` | Ruta corta `.` o mapa con contexto, Dockerfile y opciones de construcción. |
| `pull_policy` | `always`, `never`, `missing` (`if_not_present`), `build`, `daily`, `weekly`, `every_<duración>` como `every_12h`. `missing` usa la imagen local cuando está disponible, con la excepción documentada para `latest`. |
| `platform` | `SO/arquitectura[/variante]`, p. ej. `linux/amd64` o `linux/arm64`. Afecta qué imagen se selecciona y cómo se construye. |
| `command` | Cadena o lista de argumentos que reemplaza el CMD de la imagen. `null` hereda, `[]` y `""` lo vacían. Para tuberías o expansión dentro del contenedor usa un shell explícito. |
| `entrypoint` | Cadena o lista que reemplaza el ENTRYPOINT. `null` hereda y `[]` o `""` lo vacían. Al reemplazarlo, declara también `command` si necesitas argumentos predeterminados. |
| `working_dir`, `user` | Directorio interno y usuario, p. ej. `/app` y `"1000:1000"`. El usuario también admite nombre y grupo. |
| `container_name`, `hostname`, `domainname` | Nombre fijo del contenedor, nombre de host interno y dominio interno respectivamente. El DNS entre servicios suele usar el nombre bajo `services`. |
| `init` | Booleano. `true` inserta un proceso init que reenvía señales y recoge procesos hijos. |
| `stdin_open`, `tty` | Booleanos equivalentes a mantener STDIN abierto y asignar una terminal. |
| `attach` | Booleano. `false` evita que Compose se adjunte automáticamente al flujo del servicio al iniciarlo. |
| `restart` | `"no"` por defecto; `on-failure[:N]` reinicia en error, con máximo opcional; `always` vuelve a arrancar tras reiniciar el motor; `unless-stopped` respeta que lo hayas detenido manualmente. |
| `stop_signal`, `stop_grace_period` | Señal inicial, normalmente `SIGTERM`, y tiempo de espera antes de forzar la parada, `10s` por defecto. |
| `scale` | Entero con número de contenedores. Debe coincidir con `deploy.replicas` si están ambos. `up --scale worker=2` puede sustituir el valor para esa ejecución. |
| `depends_on` | Lista corta de servicios o mapa. La lista equivale a `service_started`. En el mapa, `condition` admite `service_started`, `service_healthy` y `service_completed_successfully`. `required: false` permite advertir cuando falta una dependencia. `restart: true` reinicia el dependiente cuando Compose actualiza la dependencia explícitamente. |
| `healthcheck` | Mapa con `test`, `interval`, `timeout`, `retries`, `start_period`, `start_interval`, `disable`. `test` puede ser cadena de shell o lista iniciada por `CMD`, `CMD-SHELL` o `NONE`. `disable: true` desactiva el chequeo heredado. |
| `pre_start`, `post_start`, `pre_stop` | `pre_start` ejecuta contenedores de inicialización en orden, cada uno debe salir con código 0. Los otros dos ejecutan comandos en el contenedor del servicio tras arrancar o antes de una parada gestionada. Admiten `command`, `user`, `working_dir`, `environment`, `privileged`. El momento exacto de `post_start` puede variar. |
| `provider` | Delega el servicio a un proveedor externo con `type` y `options`. El proveedor debe estar disponible en el cliente y define sus opciones. |
| `profiles`, `extends` | Lista de perfiles de activación y reutilización de otro servicio mediante `service` y, opcionalmente, `file`. |
| `deploy`, `develop` | Mapas de despliegue y desarrollo. Consulta sus secciones respectivas para saber qué admite tu plataforma. |

El comando `command: ["/bin/sh", "-c", "echo \"$$APP_MODE\""]` imprime la variable del contenedor. El prefijo `$$` entrega un dólar literal al proceso para que lo interprete el shell interno. `service_started` espera a que el contenedor arranque. `service_healthy` espera un chequeo de salud exitoso. `service_completed_successfully` espera la salida con código 0 y sirve para tareas finitas. En `pre_start` puedes elegir `image`, `command` y otros atributos del contenedor para cada paso, y usar `per_replica` para controlar si un paso corre por réplica. [Servicios](https://docs.docker.com/reference/compose-file/services/) · [Contenedores](https://docs.docker.com/reference/compose-file/container-spec/) · [Workloads](https://docs.docker.com/reference/compose-file/workload-spec/)

### Variables, etiquetas y registros

| Clave | Tipo, valores y comportamiento |
| --- | --- |
| `environment` | Mapa `APP_MODE: "dev"` o lista `["APP_MODE=dev"]`. Un valor explícito aquí prevalece sobre `env_file`, incluso si es vacío. |
| `env_file` | Ruta, lista de rutas o elementos con `path`, `required` (por defecto `true`) y `format: raw` para preservar literalmente valores con comillas o dólares. El último archivo gana si hay claves repetidas. |
| `labels`, `label_file` | Etiquetas en mapa o lista `clave=valor`. `label_file` admite ruta o lista de archivos. Las etiquetas explícitas prevalecen. El espacio `com.docker.compose.*` está reservado. |
| `annotations` | Metadatos del contenedor como mapa o lista `clave=valor`. |
| `logging` | Mapa con `driver` y `options`, por ejemplo `json-file` con `max-size: "10m"` y `max-file: "3"`. Otros drivers incluyen `local`, `syslog`, `journald` y `none`, según el motor. |
| `configs`, `secrets` | Lista de nombres o de mapas con permisos y destino. Véase la sección de recursos compartidos. |
| `models` | Lista de claves de modelos o mapa para personalizar `endpoint_var` y `model_var`. |

### Conectividad del servicio

| Clave | Tipo, valores y comportamiento |
| --- | --- |
| `ports` | Lista en formato corto `"[IP_HOST:]PUERTO_HOST:PUERTO_CONTENEDOR[/PROTOCOLO]"` o largo. Sin IP del host la publicación suele escuchar en todas las interfaces. Un único puerto como `"80"` permite asignación del puerto del host. |
| `expose` | Lista de puertos internos, p. ej. `["6379"]` o `["9000-9002/udp"]`. Documenta puertos accesibles en la red; entre contenedores de una red compartida un proceso puede escuchar aunque no declares `expose`. |
| `networks` | Lista de redes o mapa por red. Opciones por conexión: `aliases`, `use_service_name_alias`, `ipv4_address`, `ipv6_address`, `link_local_ips`, `mac_address`, `driver_opts`, `interface_name`, `priority`, `gw_priority`. La IP fija requiere una subred apropiada en `ipam`. `use_service_name_alias: false` deshabilita el alias automático del servicio en esa red. `gw_priority` elige la puerta de enlace, `interface_name` fija el nombre de interfaz y `priority` influye en qué red recibe una MAC configurada a nivel de servicio si el motor la admite. |
| `network_mode` | `none`, `host`, `service:NOMBRE`, `container:NOMBRE_O_ID` o un modo que admita el motor, como `bridge`. Es incompatible con `networks`. Con `host`, el contenedor comparte la red del host y el mapeo `ports` es incompatible. |
| `dns`, `dns_opt`, `dns_search` | Servidores DNS (valor único o lista), lista de opciones de resolución como `use-vc` y dominios de búsqueda (valor único o lista). |
| `driver_opts` | Opciones del driver para el servicio con soporte de la versión y de la red. También existen opciones por conexión bajo `networks`. |
| `extra_hosts` | Mapa nombre → IP o lista `["api.local=192.0.2.10"]`. `host.docker.internal: host-gateway` puede usarse cuando el motor admite ese alias. |
| `mac_address` | Dirección MAC. Algunos motores rechazan la opción global del contenedor y admiten la opción por red. |
| `links`, `external_links` | Enlaces heredados `["servicio:alias"]` o referencias a contenedores externos. Las redes compartidas y sus alias cubren normalmente ese uso. |

```yaml
services:
  web:
    image: nginx:alpine
    ports:
      - name: http
        target: 80
        published: "8080"
        host_ip: 127.0.0.1
        protocol: tcp
        app_protocol: http
        mode: ingress
```

`target` es el puerto interno. `published` es un puerto o rango del host en forma de cadena. `protocol` suele ser `tcp` o `udp`. `name` identifica el mapeo y `app_protocol` describe el protocolo de aplicación. `mode: ingress` y `mode: host` expresan el modo de publicación de la plataforma de despliegue, especialmente Swarm. El soporte de una IP concreta depende del motor. [Puertos y atributos de workloads](https://docs.docker.com/reference/compose-file/workload-spec/#ports)

### CPU, memoria, dispositivos y aislamiento

| Clave | Tipo, valores y comportamiento |
| --- | --- |
| `cpus` | Fracción de CPU, p. ej. `0.50` para medio núcleo de tiempo de CPU. |
| `cpuset` | Cadena con lista o rangos, p. ej. `"0,2-3"`. Fija en qué CPUs lógicas puede ejecutarse. |
| `cpu_shares`, `cpu_period`, `cpu_quota` | Peso relativo de CPU y periodo/cuota de planificación en microsegundos. |
| `cpu_rt_period`, `cpu_rt_runtime` | Periodo y cuota de tiempo real en microsegundos o duración, sujetos al kernel. |
| `cpu_count`, `cpu_percent` | Recuento y porcentaje de CPU, principalmente para contenedores Windows. |
| `mem_limit`, `mem_reservation` | Límite y reserva de memoria, p. ej. `256m`, `128m`. Si también usas límites de `deploy`, conserva valores coherentes. |
| `memswap_limit`, `mem_swappiness` | Límite combinado de memoria y swap (`-1` permite swap ilimitado si existe) y propensión a usar swap de 0 a 100. Fijar el límite combinado igual a `mem_limit` impide usar swap. |
| `pids_limit`, `oom_score_adj`, `oom_kill_disable` | Máximo de procesos (`-1` ilimitado), prioridad para el OOM killer (`-1000` a `1000`) y booleano que controla el OOM killer del contenedor. |
| `blkio_config` | `weight` y `weight_device` para prioridad de E/S. `device_read_bps`, `device_write_bps`, `device_read_iops`, `device_write_iops` limitan por dispositivo mediante `path` y `rate`. |
| `shm_size`, `tmpfs` | Tamaño de `/dev/shm` y montajes temporales en memoria, p. ej. `tmpfs: ["/tmp:mode=1777"]`. |
| `ulimits` | Mapa, p. ej. `nproc: 1024` o `nofile: {soft: 1024, hard: 4096}`. |
| `sysctls` | Parámetros del kernel con espacio de nombres, en mapa o lista `clave=valor`. |
| `cap_add`, `cap_drop` | Listas de capacidades Linux a agregar o quitar, p. ej. `cap_drop: [ALL]`. |
| `privileged`, `security_opt`, `read_only` | Privilegios ampliados, opciones como `no-new-privileges:true` y raíz de solo lectura. Puedes montar destinos concretos con escritura. |
| `group_add`, `userns_mode` | Grupos suplementarios por nombre o GID y modo del espacio de nombres de usuario, p. ej. `host`. |
| `pid`, `ipc`, `uts` | Modos de los espacios de nombres de procesos, IPC y hostname. Ejemplos: `pid: host`, `ipc: shareable`, `ipc: service:otro`, `uts: host`. Su soporte depende del motor. |
| `cgroup`, `cgroup_parent` | Espacio de nombres cgroup (`host` o `private`) y nombre del cgroup padre. |
| `runtime`, `isolation` | Runtime OCI configurado en el motor y tecnología de aislamiento. En Windows, `process` y `hyperv` dependen de la imagen y el host. |
| `devices`, `device_cgroup_rules` | Dispositivos en forma `HOST:CONTENEDOR[:PERMISOS]` o selector CDI, y reglas del cgroup para el acceso. |
| `gpus` | `all` o lista de solicitudes con `driver`, `count`, `device_ids` u opciones; depende del runtime y de los dispositivos disponibles. |
| `storage_opt` | Opciones de almacenamiento del contenedor, p. ej. `size: "1G"`, sujetas al driver. |
| `credential_spec` | Especificación gMSA para Windows mediante `file`, `registry` o una referencia `config`. |
| `use_api_socket` | Booleano. Otorga al contenedor acceso a la API y las credenciales que Compose delega. Úsalo solo con servicios de confianza. |

Ejemplo combinable dentro de un servicio Linux. Los límites se aplican al contenedor en ejecución y el motor puede rechazar una opción que el host no admita. [Especificación de contenedores](https://docs.docker.com/reference/compose-file/container-spec/)

```yaml
cpus: 0.50
cpuset: "0"
mem_limit: 256m
mem_reservation: 128m
pids_limit: 100
init: true
logging:
  driver: json-file
  options:
    max-size: "10m"
    max-file: "3"
```

## Redes, volúmenes, configuraciones y secretos

### Redes

| Clave bajo `networks.NOMBRE` | Valores y efecto |
| --- | --- |
| `driver` | Nombre del driver. `bridge` es típico en un host, `overlay` requiere la infraestructura de Swarm y `macvlan` o `ipvlan` tienen requisitos de red propios. |
| `driver_opts` | Mapa de opciones específicas del driver, p. ej. `com.docker.network.bridge.host_binding_ipv4: "127.0.0.1"` en un bridge. |
| `attachable`, `internal` | Booleanos. Permiten conexión de contenedores independientes y aíslan la red del exterior, respectivamente. |
| `enable_ipv4`, `enable_ipv6` | Booleanos que controlan la asignación de IPv4 e IPv6, sujetos al motor. |
| `ipam` | Configuración de direcciones: `driver`, `options` y `config`. Cada elemento de `config` admite `subnet`, `ip_range`, `gateway`, `aux_addresses`. |
| `external` | Con `true`, la red debe existir. En esa declaración puedes especificar `name` para buscar su nombre real. |
| `name`, `labels` | Nombre real sin prefijo del proyecto y etiquetas en mapa o lista. |

En una red compartida, el laboratorio permite que `web` contacte a `cache:6379`. Los clientes del host usan el puerto publicado. Puedes redefinir la red automática con `networks.default`. [Opciones de redes](https://docs.docker.com/reference/compose-file/networks/)

```yaml
services:
  api:
    image: nginx:alpine
    networks:
      privada:
        aliases: [api-interna]
        ipv4_address: 172.29.20.10
networks:
  privada:
    driver: bridge
    ipam:
      config:
        - subnet: 172.29.20.0/24
          gateway: 172.29.20.1
```

Elige una subred libre si vas a ejecutar el ejemplo. Para usar una red compartida ya creada, la declaración puede ser `privada: {external: true, name: red-compartida}`.

### Volúmenes y montajes

Un volumen nombrado como `cache-data:/data` persiste hasta que se elimina. Un bind mount como `./html:/usr/share/nginx/html:ro` muestra archivos del host dentro del contenedor. Un destino sin fuente, p. ej. `/cache`, pide un volumen anónimo. Un `tmpfs` guarda datos temporales en memoria y se pierde al detener el contenedor.

| Clave bajo `volumes.NOMBRE` | Valores y efecto |
| --- | --- |
| `driver`, `driver_opts` | Driver, normalmente `local`, y sus parámetros. Las claves y el acceso dependen del driver y del motor. |
| `external` | Booleano. Con `true`, Compose usa un volumen existente y su ciclo de vida queda a cargo de quien lo creó. Solo se admite el atributo adicional `name`. |
| `name` | Nombre real del volumen. Por defecto se deriva del proyecto y la clave. |
| `labels` | Etiquetas en mapa o lista. |

La forma corta es `FUENTE:DESTINO[:OPCIONES]`. `rw` permite escritura, `ro` restringe a lectura. En Linux con SELinux, `z` indica contenido compartido y `Z` etiquetado privado. Prefija con `./` tus rutas relativas para distinguirlas de volúmenes nombrados. En Windows, la forma larga con `source: C:/datos/html` evita ambigüedades con los dos puntos de la unidad.

| Clave bajo `services.SERVICIO.volumes[]` | Valores y efecto |
| --- | --- |
| `type` | `bind`, `volume`, `tmpfs`, `image`, `npipe` o `cluster`, según motor y plataforma. |
| `source`, `target`, `read_only` | Origen (se omite para `tmpfs`), ruta dentro del contenedor y booleano de solo lectura. |
| `bind` | `propagation` como `rprivate` o `rslave`, `create_host_path` y `selinux: z` o `Z`. `create_host_path: false` detecta orígenes faltantes en lugar de crear una carpeta. |
| `volume` | `nocopy: true` evita copiar datos iniciales de la imagen a un volumen vacío. `subpath` monta un subdirectorio existente del volumen. |
| `tmpfs`, `image`, `consistency` | `tmpfs.size` y `tmpfs.mode` controlan tamaño y permisos octales. `image.subpath` monta un subdirectorio de la imagen. `consistency` es específica de la plataforma. |

`volumes_from` importa montajes de otro servicio o de un contenedor con `container:NOMBRE`. Admite sufijos `:ro` y `:rw`. Un bind mount oculta el contenido original en la ruta montada. Para publicar HTML desde el host, crea primero `html/index.html`. [Volúmenes nombrados](https://docs.docker.com/reference/compose-file/volumes/) · [Sintaxis de montajes](https://docs.docker.com/reference/compose-file/container-spec/#volumes)

```yaml
services:
  web:
    image: nginx:alpine
    volumes:
      - type: bind
        source: ./html
        target: /usr/share/nginx/html
        read_only: true
        bind:
          create_host_path: false
```

### Configuraciones y secretos

| Tipo | Fuentes en la raíz | Destino corto en Linux |
| --- | --- | --- |
| `configs` | `file`, `content`, `environment` o `external: true`. `name` define el nombre real. | `/NOMBRE_CONFIG`. En Windows, `C:\NOMBRE_CONFIG`. |
| `secrets` | `file`, `environment` o `external: true`. `name` define el nombre real. | `/run/secrets/NOMBRE_SECRETO`. |

La definición raíz identifica el origen. Cada servicio pide acceso con el nombre o un mapa `source`, `target`, `uid`, `gid`, `mode`. En Compose local, los montajes desde archivo tienen limitaciones de propietario y modo por implementarse como bind mounts. Un secreto se lee desde su archivo de destino. La aplicación debe aceptar esa ruta, por ejemplo con una variable `*_FILE` si la imagen ofrece esa convención. Guarda el archivo fuente fuera del control de versiones si contiene credenciales. [Configs](https://docs.docker.com/reference/compose-file/configs/) · [Secrets](https://docs.docker.com/reference/compose-file/secrets/) · [Uso de secretos](https://docs.docker.com/compose/how-tos/use-secrets/)

Ejemplo de forma larga. Para ejecutar el ejemplo, crea un archivo `./secrets/demo.txt` con un valor de prueba. El comando muestra la configuración y comprueba que el secreto se puede leer sin imprimirlo.

```yaml
services:
  demo:
    image: alpine:3.22
    command: ["sh", "-c", "cat /etc/demo.conf && test -r /run/secrets/demo"]
    configs:
      - source: texto
        target: /etc/demo.conf
    secrets:
      - source: demo
        target: demo
configs:
  texto:
    content: |
      modo=dev
secrets:
  demo:
    file: ./secrets/demo.txt
```

## Construcción, despliegue y desarrollo

### Build

`build: .` lee el `Dockerfile` del contexto local. En forma larga, `context` fija qué archivos puede leer `COPY` y `dockerfile` se resuelve desde ese contexto si es relativo. Si se definen `build` e `image`, revisa `pull_policy`. Sin política explícita, Compose intenta obtener la imagen y construye desde el contexto si no está disponible según sus reglas. Utiliza `.dockerignore` para excluir archivos innecesarios del contexto. [Especificación de construcción](https://docs.docker.com/reference/compose-file/build/)

| Clave bajo `build` | Forma y efecto |
| --- | --- |
| `context`, `dockerfile`, `dockerfile_inline` | Ruta o fuente Git del contexto y Dockerfile por ruta o contenido. Usa solo una de las formas de Dockerfile. |
| `args`, `target` | Variables de construcción `ARG` en mapa o lista, y etapa final elegida en un Dockerfile multietapa. |
| `additional_contexts` | Mapa o lista de contextos adicionales, p. ej. `base: service:base` para depender de otra imagen construida por Compose. |
| `cache_from`, `cache_to` | Importa y exporta caché, p. ej. `type=local,src=./cache` o `type=registry,ref=registro/imagen:cache`. El builder determina los backends. |
| `no_cache`, `pull` | Booleanos que desactivan caché de capas y fuerzan consultar imágenes base, respectivamente. |
| `platforms`, `tags`, `labels` | Plataformas objetivo como `linux/amd64`, etiquetas adicionales de imagen y metadatos de imagen. |
| `network`, `extra_hosts` | Red usada durante `RUN`, p. ej. `none`, y entradas adicionales de hosts para el build. |
| `secrets`, `ssh` | Acceso durante la construcción a un secreto declarado o a un agente/clave SSH. `secrets` admite una lista de nombres o mapas con `source`, `target`, `uid`, `gid` y `mode`. `ssh` acepta `default` o identificadores con ruta, p. ej. `ssh: ["git=./clave-de-prueba"]`. El Dockerfile solicita estos recursos con `RUN --mount=type=secret` o `RUN --mount=type=ssh`. |
| `provenance`, `sbom` | Booleano o configuración de atestación de procedencia y lista de componentes, p. ej. `provenance: mode=max` o `sbom: true`. |
| `privileged`, `entitlements` | Permisos adicionales para el build, sujetos a la configuración del builder. |
| `isolation`, `shm_size`, `ulimits` | Aislamiento, tamaño de memoria compartida y límites del proceso durante el build. |

Ejemplo independiente para practicar `build`. Guárdalo como `compose.build.yaml` en la carpeta del laboratorio. Usa `docker compose -f compose.build.yaml build web` para construir `compose-demo-web:local`, y `docker compose -f compose.build.yaml up -d` para servir el HTML en el puerto 8081. El resultado esperado de una petición es el texto `Hola desde Compose`.

```yaml
name: compose-build
services:
  web:
    image: compose-demo-web:local
    build:
      context: .
      dockerfile_inline: |
        FROM nginx:alpine
        RUN printf '%s\n' 'Hola desde Compose' > /usr/share/nginx/html/index.html
    ports:
      - "127.0.0.1:8081:80"
```

### Deploy

El bloque `deploy` describe cómo ejecutar y distribuir un servicio. En Compose local se aplican opciones como el número de réplicas y varios límites de recursos. Las garantías de colocación multinodo y actualización progresiva dependen de un orquestador compatible. Una validación YAML exitosa solo comprueba el modelo, y la aplicación de cada opción se comprueba en la plataforma. [Especificación de despliegue](https://docs.docker.com/reference/compose-file/deploy/)

| Clave bajo `deploy` | Forma y opciones |
| --- | --- |
| `mode`, `replicas` | `replicated`, `global`, `replicated-job`, `global-job`. `replicas` fija la cantidad en modos replicados. Los modos globales corresponden a nodos de una plataforma de clúster. |
| `endpoint_mode`, `labels` | `vip` o `dnsrr` para descubrimiento en la plataforma y etiquetas para el objeto del servicio. |
| `placement` | `constraints` como `node.labels.tipo == app`, `preferences` como `spread: node.labels.zona` y `max_replicas_per_node` donde se admita. |
| `resources.limits`, `resources.reservations` | Ambos admiten `cpus` y `memory`. Los límites admiten `pids`. Las reservas admiten `devices` y, en plataformas compatibles, `generic_resources` para recursos anunciados por nodos. |
| `resources.reservations.devices[]` | `capabilities` obligatorias (p. ej. `[gpu]`), `driver`, `count` (entero o `all`), `device_ids` y `options`. Elige `count` o `device_ids`. |
| `restart_policy` | `condition: none\|on-failure\|any`, `delay`, `max_attempts` y `window`. |
| `update_config`, `rollback_config` | `parallelism`, `delay`, `failure_action`, `monitor`, `max_failure_ratio`, `order: stop-first\|start-first`. En actualización, las acciones son `pause`, `continue` y `rollback`; en reversión, `pause` y `continue`. |

```yaml
services:
  worker:
    image: alpine:3.22
    command: ["sleep", "3600"]
    deploy:
      mode: replicated
      replicas: 2
      resources:
        limits:
          cpus: "0.50"
          memory: 128m
          pids: 100
        reservations:
          memory: 32m
      restart_policy:
        condition: on-failure
        delay: 5s
        max_attempts: 3
```

### Develop y Watch

Agrega `develop.watch` como lista de reglas dentro del servicio. Arranca con `docker compose watch` o `docker compose up --watch`. `path` es lo que se vigila en el host. `target` es la ruta dentro del contenedor para sincronización. `ignore` e `include` seleccionan archivos con patrones según la versión, e `initial_sync: true` sincroniza archivos al comenzar en acciones compatibles. [Especificación de desarrollo](https://docs.docker.com/reference/compose-file/develop/) · [Guía de Watch](https://docs.docker.com/compose/how-tos/file-watch/)

| `action` | Efecto |
| --- | --- |
| `sync` | Copia cambios al destino. |
| `rebuild` | Reconstruye la imagen y recrea el contenedor. Configura `build`. |
| `restart` | Reinicia el servicio. |
| `sync+restart` | Copia y luego reinicia. |
| `sync+exec` | Copia y luego ejecuta `exec.command`. El mapa `exec` admite `user`, `working_dir`, `environment` y `privileged`. |

```yaml
develop:
  watch:
    - action: sync
      path: ./html
      target: /usr/share/nginx/html
      initial_sync: true
      ignore: ["*.tmp"]
```

Al agregar este fragmento a un servicio Nginx con una carpeta local `html` y un destino escribible, Watch copia los cambios del HTML. Luego una nueva petición al servidor muestra el archivo actualizado.

### Modelos y jobs

`models` requiere Compose compatible con Docker Model Runner. En la raíz, `model` identifica el artefacto, `context_size` fija el tamaño de contexto y `runtime_flags` pasa opciones al runtime. La lista `models: [llm]` en un servicio solicita el modelo; la forma de mapa permite configurar `endpoint_var` y `model_var` para los nombres de variables que consume la aplicación. [Modelos en Compose](https://docs.docker.com/reference/compose-file/models/) · [Model Runner](https://docs.docker.com/ai/model-runner/)

```yaml
services:
  app:
    image: alpine:3.22
    command: ["sh", "-c", "echo \"$$LLM_URL\""]
    models:
      llm:
        endpoint_var: LLM_URL
        model_var: LLM_MODEL
models:
  llm:
    model: ai/smollm2
```

`jobs` es experimental. Docker documenta el soporte a partir de Compose 5.8.0 y Engine 29.10.0 con la extensión de jobs habilitada. `triggers.manual: true` define un job solo manual. Los jobs programados también se pueden ejecutar con `docker compose run NOMBRE` salvo si declaran `manual: false`. `triggers.schedule` acepta una entrada por job, como cron de cinco campos o un mapa con `cron`, `timezone` IANA (UTC por defecto), `concurrency: forbid\|queue` y `missed_fires: one\|skip`. El motor registra el trabajo programado al arrancar el proyecto. Los jobs admiten `profiles`, `extends` entre jobs y dependencias según la especificación de workloads. Para una tarea puntual en versiones anteriores usa un servicio con perfil y `docker compose run --rm NOMBRE`. Para una inicialización que debe completarse antes de arrancar el servicio, usa `pre_start` en versiones compatibles o una dependencia con `service_completed_successfully`. [Referencia de jobs](https://docs.docker.com/reference/compose-file/jobs/) · [Ejecutar jobs](https://docs.docker.com/compose/how-tos/jobs/)

```yaml
jobs:
  informe:
    image: alpine:3.22
    command: ["echo", "informe generado"]
    triggers:
      schedule:
        - cron: "0 3 * * *"
          timezone: America/Bogota
          concurrency: queue
          missed_fires: skip
```

## Variables, perfiles y archivos combinados

### Cuándo se usa cada variable

| Lugar | Quién lo lee | Ejemplo |
| --- | --- | --- |
| Terminal, `.env`, opción global `--env-file` | Compose al interpolar el YAML. Exportar una variable en PowerShell se hace con `$env:WEB_PORT = '8088'`. | `ports: ["127.0.0.1:${WEB_PORT:-8080}:80"]`. |
| `services.*.environment`, `services.*.env_file` | El contenedor al arrancar. El mapa explícito prevalece sobre el archivo del servicio. | `environment: {APP_MODE: "dev"}`. |
| `build.args` y `build --build-arg` | El constructor al procesar `ARG` en el Dockerfile. | `docker compose build --build-arg APP_VERSION=1.2.0 web`. |
| `run -e`, `exec -e` | El contenedor puntual o el proceso ejecutado. | `docker compose run --rm -e APP_MODE=test worker env`. |

Para interpolar el YAML, la variable de la terminal tiene precedencia. Si omites `--env-file`, Compose puede cargar el `.env` local y el del directorio de proyecto según cómo se resuelva el proyecto. Si pasas varios `--env-file`, se leen en orden y el último prevalece sobre los anteriores. Una variable del `.env` se transmite al contenedor cuando se referencia o se declara para ello. Dentro del contenedor, una variable explícita de `run -e` prevalece para esa ejecución, el YAML del servicio puede sobreescribir las variables de la imagen, y las formas sin valor dependen de si Compose puede resolverlas. [Interpolación y precedencia](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/) · [Precedencia dentro del contenedor](https://docs.docker.com/compose/how-tos/environment-variables/envvars-precedence/)

| Expresión | Interpretación |
| --- | --- |
| `$VAR`, `${VAR}` | Sustituye por el valor de `VAR`. Si falta, Compose avisa y sustituye por una cadena vacía. |
| `${VAR:-dev}`, `${VAR-dev}` | Usa `dev` si falta o está vacía (con `:`), o solo si falta (sin `:`). |
| `${VAR:?mensaje}`, `${VAR?mensaje}` | Error si falta o está vacía (con `:`), o solo si falta (sin `:`). |
| `${VAR:+alternativa}`, `${VAR+alternativa}` | Usa la alternativa si está definida y contiene texto (con `:`), o si está definida aunque esté vacía (sin `:`). |
| `$$` | Dólar literal, útil para dejar que el shell del contenedor expanda `$$VAR`. |

Compose interpola los valores de cada archivo antes de combinarlos. Si necesitas interpolar claves libres como etiquetas, escribe la forma de lista `"clave=${VAR}"`. Las expresiones se pueden anidar. Guarda archivos `.env` de práctica con pares `CLAVE=valor` y evita publicar salidas de `config --environment` que contengan credenciales. [Reglas de interpolación](https://docs.docker.com/reference/compose-file/interpolation/)

| Variable de Compose | Efecto |
| --- | --- |
| `COMPOSE_PROJECT_NAME`, `COMPOSE_FILE`, `COMPOSE_PROFILES` | Equivalentes de entorno a `-p`, `-f` y `--profile`. Varios perfiles se separan por comas. |
| `COMPOSE_PATH_SEPARATOR`, `COMPOSE_CONVERT_WINDOWS_PATHS` | Separador de `COMPOSE_FILE` (`;` en Windows, `:` en Linux/macOS por defecto) y conversión de rutas de Windows en montajes con `1`. |
| `COMPOSE_ENV_FILES`, `COMPOSE_DISABLE_ENV_FILE` | Archivos alternativos separados por comas cuando falta `--env-file`, y desactivación de la lectura predeterminada de `.env`. |
| `COMPOSE_IGNORE_ORPHANS`, `COMPOSE_REMOVE_ORPHANS` | Ignorar contenedores huérfanos al detectar cambios o quitarlos automáticamente, respectivamente. |
| `COMPOSE_PARALLEL_LIMIT` | Límite de paralelismo, equivalente a `--parallel`. |
| `COMPOSE_ANSI`, `COMPOSE_PROGRESS`, `COMPOSE_STATUS_STDOUT` | Modo ANSI, formato de progreso y redirección de mensajes de estado a stdout al configurarse en `1`. |
| `COMPOSE_MENU`, `COMPOSE_EXPERIMENTAL` | Control de menú interactivo y funcionalidades experimentales según versión. |

[Variables predefinidas de Compose](https://docs.docker.com/compose/how-tos/environment-variables/envvars/)

### Perfiles y nombre de proyecto

Un servicio sin `profiles` se activa por defecto. Con `profiles: [tools]`, el laboratorio deja `worker` fuera del grupo habitual. `docker compose --profile tools up -d` activa `worker` además de los servicios normales. `docker compose run --rm worker echo listo` activa directamente ese servicio y, si aplica, sus dependencias, dejando fuera a otros servicios del perfil. `--profile "*"` activa todos los perfiles. Un servicio activo que depende de otro disponible únicamente mediante un perfil desactivado puede tener un modelo inválido. [Perfiles](https://docs.docker.com/compose/how-tos/profiles/)

La precedencia del nombre de proyecto es `-p` → `COMPOSE_PROJECT_NAME` → `name:` (la última si combinas archivos) → nombre del directorio del proyecto o del primer archivo → nombre del directorio actual cuando no hay archivo explícito. Usa minúsculas, dígitos, guiones o guiones bajos, empezando con letra minúscula o dígito. Repite las opciones de proyecto y archivos al consultar, detener o eliminar el mismo proyecto. [Nombre de proyecto](https://docs.docker.com/compose/how-tos/project-name/)

### Overrides, include y extends

| Mecanismo | Uso |
| --- | --- |
| `compose.override.yaml` | Override que Compose busca junto al archivo base por defecto. |
| `-f base.yaml -f local.yaml` | Combina en orden. Las rutas relativas se interpretan con la base del primer archivo salvo que se cambie el directorio de proyecto. `-f -` lee desde stdin y usa el directorio actual para las rutas. |
| `include` | Importa proyectos completos. Cada inclusión resuelve sus rutas desde su directorio de proyecto. Forma corta con ruta o larga con `path` (ruta o lista), `project_directory` y `env_file`. Los nombres en conflicto requieren revisión. |
| `extends` | Reutiliza atributos de un servicio mediante `service` y `file` opcional. Declara los recursos que el servicio nuevo necesita, como redes y volúmenes. |
| Anclas YAML | `&base` define un ancla, `*base` la reutiliza y `<<: *base` combina mapas. Funcionan dentro del mismo archivo y antes de la interpolación. |

Al combinar archivos, los mapas se fusionan por clave y las listas suelen concatenarse. `command`, `entrypoint` y `healthcheck.test` se sustituyen. Para puertos se identifica cada mapeo por `ip`, `target`, `published`, `protocol`; para volúmenes, secretos y configuraciones, por destino. Usa `!reset []` para restablecer una lista y `!override` para sustituirla completa (Compose 2.24.4 o posterior). Revisa el resultado con `config`. [Reglas de combinación](https://docs.docker.com/reference/compose-file/merge/) · [Include](https://docs.docker.com/reference/compose-file/include/) · [Anclas y fragmentos](https://docs.docker.com/reference/compose-file/fragments/) · [Extends](https://docs.docker.com/compose/how-tos/multiple-compose-files/extends/)

Guarda este bloque como `compose.local.yaml` junto al laboratorio. Cambia el puerto original a 8081, el modo a `test` y agrega una etiqueta mediante un ancla reutilizable.

```yaml
x-modo-local: &modo-local
  APP_MODE: test
services:
  web:
    environment:
      <<: *modo-local
    labels:
      guia.entorno: local
    ports: !override
      - "127.0.0.1:8081:80"
```

```powershell
docker compose -f compose.yaml -f compose.local.yaml config web
docker compose -p web-local -f compose.yaml -f compose.local.yaml up -d
docker compose -p web-local -f compose.yaml -f compose.local.yaml down
```

## Referencia de comandos

La forma general es `docker compose [OPCIONES_GLOBALES] COMANDO [OPCIONES] [ARGUMENTOS]`. Los corchetes indican elementos opcionales y `...` indica que pueden repetirse. `SERVICIO` es la clave del YAML, por ejemplo `web`, y las opciones del comando van antes del servicio y de su comando interno. Una misma abreviatura puede tener otro significado según su posición, por ejemplo `-p web up` selecciona proyecto y `run -p 8082:80 web` publica un puerto. Consulta `docker compose COMANDO --help` para tu versión. [Referencia de la CLI](https://docs.docker.com/reference/cli/docker/compose/)

### Opciones globales

| Opción | Argumento y ejemplo | Efecto |
| --- | --- | --- |
| `-f`, `--file` | `-f compose.yaml -f compose.local.yaml` | Selecciona archivos y orden de combinación. |
| `-p`, `--project-name` | `-p web` | Usa `web` como nombre de proyecto, no como nombre de servicio. |
| `--project-directory` | `--project-directory ./demo` | Directorio base alternativo para resolver el proyecto. |
| `--env-file` | `--env-file .env.local` | Archivo alternativo para interpolación. Se puede repetir. |
| `--profile` | `--profile tools` | Activa un perfil. Se puede repetir. |
| `--all-resources` | `docker compose --all-resources config` | Incluye recursos aunque no los use un servicio activo. |
| `--parallel` | `--parallel 1 pull` | Limita operaciones simultáneas del motor. `-1` indica sin límite. |
| `--ansi` | `--ansi never` | `auto`, `never`, `always`; controla las secuencias ANSI. |
| `--progress` | `--progress plain build` | `auto`, `tty`, `plain`, `json`, `quiet`; controla el formato del progreso. |
| `--compatibility` | `docker compose --compatibility up -d` | Activa comportamientos de compatibilidad que ofrece esa versión. Mantén el mismo modo en comandos sucesivos. |
| `--dry-run` | `docker compose --dry-run up -d` | Simula qué pasos aplicaría Compose en operaciones compatibles. Puede necesitar conexión al motor; los comandos de lectura se ejecutan directamente. |

Los apuntes usan un archivo llamado `docker-compose-cmd.yml`. Para reproducir la sintaxis en el laboratorio usa `docker compose -f compose.yaml up -d` y `docker compose -p web -f compose.yaml up -d`. Si en tu proyecto existe ese nombre, conserva `-f docker-compose-cmd.yml`. La segunda forma crea recursos de un proyecto distinto, así que evita publicar en ambos el mismo puerto del host al mismo tiempo.

### Preparar, iniciar, detener y borrar

Cada ejemplo usa el servicio del laboratorio salvo cuando indica el archivo de construcción. Las salidas de operaciones con contenedores son esperadas y dependen del estado previo. [Subcomandos de Compose](https://docs.docker.com/reference/cli/docker/compose/#subcommands)

| Comando y argumentos | Opciones y comportamiento | Ejemplo y resultado esperado |
| --- | --- | --- |
| `up [SERVICIO...]` | Crea, inicia y recrea servicios cuando cambia su configuración o imagen. `-d/--detach` deja contenedores en segundo plano; `--wait` espera estado running/healthy e implica modo separado; `--wait-timeout SEG` fija el máximo. `--build` construye antes y `--no-build` impide construir. `--pull always\|missing\|never` controla las descargas. | `docker compose up -d --wait --wait-timeout 60` deja `cache` saludable y `web` listo para recibir tráfico. |
| `up`, recreación | `--force-recreate` recrea aun sin cambios; `--no-recreate` reutiliza existentes; `--always-recreate-deps` recrea dependencias; `--no-deps` omite iniciar dependencias; `--no-start` solo prepara recursos; `-V/--renew-anon-volumes` renueva volúmenes anónimos; `--remove-orphans` retira contenedores del mismo proyecto sin servicio vigente. | `docker compose up -d --force-recreate web` reemplaza el contenedor web aunque su configuración coincida. Sus montajes nombrados se reutilizan. |
| `up`, salida y control | `--abort-on-container-exit` o `--abort-on-container-failure` detienen el conjunto cuando sale un contenedor o cuando falla, respectivamente; se usan en modo adjunto. `--exit-code-from SERVICIO` devuelve su código e implica aborto al salir. `--attach SERVICIO`, `--attach-dependencies`, `--no-attach SERVICIO` controlan qué logs se adjuntan; `--no-color`, `--no-log-prefix` y `--timestamps` cambian su formato. | `docker compose up --attach web --timestamps` muestra logs de web con hora; Ctrl+C detiene los contenedores gestionados por el comando. |
| `up`, otras opciones | `--scale SERVICIO=N` cambia réplicas; `-t/--timeout SEG` controla espera de apagado cuando aplica; `-w/--watch` activa Watch; `--menu` activa accesos interactivos en modo adjunto; `--quiet-build` y `--quiet-pull` silencian progreso; `-y/--yes` acepta preguntas. | `docker compose --profile tools up -d --scale worker=2` inicia dos contenedores del worker además de los servicios normales. |
| `create [SERVICIO...]` | Crea contenedores sin iniciarlos. Admite `--build`, `--no-build`, `--pull`, `--quiet-pull`, `--force-recreate`, `--no-recreate`, `--remove-orphans`, `--scale SERVICIO=N` y `-y/--yes`. | `docker compose create` prepara contenedores en estado `Created`; `ps -a` permite verlos. |
| `start [SERVICIO...]` | Arranca contenedores existentes. `--wait` espera running/healthy, `--wait-timeout SEG` limita la espera. | `docker compose start --wait` arranca lo creado con `create` o detenido con `stop`. |
| `stop [SERVICIO...]` | Detiene y conserva los contenedores. `-t/--timeout SEG` fija la espera antes de forzar salida. | `docker compose stop -t 20 web` deja `web` visible como `Exited` en `ps -a`. |
| `restart [SERVICIO...]` | Detiene e inicia los contenedores existentes con su configuración original. `--no-deps` excluye reinicios de servicios dependientes; `-t/--timeout SEG` configura el apagado. Para aplicar un cambio al YAML usa `up -d`. | `docker compose restart --no-deps web` vuelve a iniciar web. |
| `kill [SERVICIO...]` | Envía `SIGKILL` por defecto; `-s/--signal SEÑAL` elige otra y `--remove-orphans` también quita huérfanos. | `docker compose kill web` fuerza la parada de web. Usa `ps -a` para revisar el estado. |
| `pause [SERVICIO...]`, `unpause [SERVICIO...]` | Suspenden y reanudan procesos de los contenedores. Dependen del motor. | `docker compose pause web` muestra `Paused`. `docker compose unpause web` vuelve a habilitar el servicio. |
| `scale SERVICIO=N [SERVICIO=N...]` | Ajusta el número de contenedores. `--no-deps` omite iniciar dependencias. Los nombres de contenedor fijos y los puertos fijos del host limitan el escalado. | `docker compose --profile tools scale worker=2` deja dos réplicas de `worker`. |
| `wait [SERVICIO...]` | Espera la terminación de los servicios seleccionados. `--down-project` baja el proyecto cuando sale el primer contenedor. | `docker compose wait web` bloquea hasta que salga web. Puedes detener web desde otra terminal para probarlo. |
| `rm [SERVICIO...]` | Retira contenedores detenidos del servicio, incluidas las ejecuciones puntuales aplicables. `-f/--force` omite confirmación, `-s/--stop` detiene primero y `-v/--volumes` quita volúmenes anónimos asociados. | Tras `docker compose stop web`, `docker compose rm -f web` elimina ese contenedor. `up -d web` puede recrearlo. |
| `down [SERVICIO...]` | Sin argumentos, detiene y quita los contenedores y las redes del proyecto. `--remove-orphans` incluye huérfanos; `-t/--timeout SEG` ajusta espera; `--rmi local\|all` retira imágenes sin tags personalizados (`local`) o todas las usadas (`all`); `-v/--volumes` borra volúmenes nombrados del proyecto y anónimos asociados. Los recursos externos conservan su ciclo de vida. | `docker compose down` desmonta el laboratorio y preserva los datos de Redis. `down -v` elimina esos datos. |

Cuando uses perfiles, pasa los mismos perfiles en el cierre. Para cerrar el laboratorio con `worker` activo ejecuta `docker compose --profile tools down`.

### Ver estado y diagnosticar

| Comando y argumentos | Opciones y comportamiento | Ejemplo y resultado esperado |
| --- | --- | --- |
| `ps [SERVICIO...]` | `-a/--all` incluye detenidos y contenedores puntuales; `-q/--quiet` solo IDs; `--services` solo servicios; `--status paused\|restarting\|removing\|running\|dead\|created\|exited` se puede repetir; `--filter status=…` filtra por estado; `--orphans=false` excluye huérfanos; `--no-trunc` evita truncar. `--format` acepta tabla, JSON o plantilla Go. | `docker compose ps --status running --services` lista `cache` y `web` si están en ejecución. |
| `logs [SERVICIO...]` | `-f/--follow` sigue el flujo; `-n/--tail N` muestra últimas N líneas (o `all`); `--since`, `--until` aceptan fechas o duraciones; `-t/--timestamps`, `--no-color` y `--no-log-prefix` modifican salida; `--index N` elige réplica. | `docker compose logs --since 10m --tail 20 web` muestra hasta 20 líneas recientes del servidor. |
| `events [SERVICIO...]` | Flujo de eventos de contenedores. `--json` emite un objeto por evento; `--since`, `--until` delimitan el intervalo. | `docker compose events --json web` queda escuchando. Al reiniciar web desde otra terminal aparecen sus acciones y metadatos. |
| `stats [SERVICIO]` | `--no-stream` toma una muestra; `-a/--all` incluye detenidos; `--all-projects` cambia el alcance, `--aggregate` suma por proyecto; `--format` acepta formatos de salida y plantillas del comando, `--no-trunc` conserva campos completos. | `docker compose stats --no-stream web` muestra CPU, memoria, E/S y PIDs. |
| `top [SERVICIO...]` | Muestra los procesos en ejecución dentro de los contenedores. | `docker compose top web` muestra el proceso principal de Nginx y sus workers. |
| `port SERVICIO [PUERTO_INTERNO]` | Lista mapeos o, indicando el puerto, devuelve su publicación. `--protocol tcp\|udp`, `--index N` eligen protocolo y réplica. | `docker compose port web 80` devuelve `127.0.0.1:8080` con la configuración base. |
| `ls` | Proyectos del motor. `-a/--all` incluye detenidos; `--filter` aplica condiciones; `--format table\|json` elige formato; `-q/--quiet` lista nombres. | `docker compose ls --format json` incluye un objeto de `compose-lab` cuando está ejecutándose. |
| `images [SERVICIO...]` | Imágenes usadas por contenedores creados. `--format table\|json` o `-q/--quiet` para IDs. | `docker compose images web` tras `up` identifica la imagen Nginx utilizada. |
| `volumes [SERVICIO...]` | Volúmenes asociados al proyecto o servicios. `--format` acepta tabla, JSON o plantilla; `-q/--quiet` solo nombres. | `docker compose volumes -q` muestra `compose-lab_cache-data` cuando está creado. |
| `version` | `--short` devuelve la versión y `-f/--format pretty\|json` cambia el formato. | `docker compose version --format json` devolvió `{"version":"v5.7.1"}` en la revisión. |

### Ejecutar comandos y copiar archivos

| Comando y argumentos | Opciones y comportamiento | Ejemplo y resultado esperado |
| --- | --- | --- |
| `exec SERVICIO COMANDO [ARGUMENTO...]` | Ejecuta un proceso en un contenedor existente. `-T/--no-tty` sirve para scripts; `--interactive=false` desactiva STDIN en versiones que lo ofrecen; `-d/--detach` lo ejecuta en segundo plano; `-e/--env CLAVE=valor`, `-u/--user USUARIO`, `-w/--workdir RUTA`, `--privileged` y `--index N` ajustan el proceso. | `docker compose exec -T cache redis-cli ping` devuelve `PONG`. `docker compose exec web sh` abre una terminal interactiva. |
| `run SERVICIO [COMANDO] [ARGUMENTO...]` | Crea un contenedor puntual. `--rm` lo elimina al salir; `--no-deps` omite dependencias; `--no-recreate` reutiliza dependencias existentes; `--build`, `--pull always\|missing\|never`, `--quiet-build`, `--quiet-pull` controlan imágenes; `-q/--quiet` silencia stdout; `-d/--detach` lo deja en segundo plano; `-i/--interactive` mantiene STDIN; `-T/--no-tty` desactiva TTY. | `docker compose run --rm --no-deps worker echo listo` escribe `listo` y luego elimina el contenedor puntual. |
| `run`, identidad y conexiones | `--entrypoint`, `-u/--user`, `-w/--workdir`, `-e/--env`, `--env-from-file`, `-l/--label`, `-v/--volume`, `--name`, `--cap-add`, `--cap-drop` ajustan el contenedor; `--use-aliases` usa los alias de red del servicio; `--remove-orphans` quita huérfanos. Los puertos del servicio se publican con `-P/--service-ports` o se especifican con `-p/--publish`. | `docker compose run --rm -T -e APP_MODE=test worker printenv APP_MODE` imprime `test`. |
| `attach SERVICIO` | Adjunta la terminal al proceso principal existente. `--index N`, `--no-stdin`, `--sig-proxy`, `--detach-keys SECUENCIA` ajustan réplica, entrada, señales y secuencia de salida. | `docker compose attach --no-stdin web` conecta a su flujo. En una sesión interactiva, la secuencia predeterminada suele ser Ctrl+P, Ctrl+Q. |
| `cp ORIGEN DESTINO` | Un lado puede ser `SERVICIO:RUTA`. `--index N` elige réplica; `-a/--archive` preserva UID/GID; `-L/--follow-link` sigue enlaces de origen; `--all` incluye contenedores de `run`. Usa `-` para entrada/salida de un TAR. | `docker compose cp web:/usr/share/nginx/html/index.html ./index-copiado.html` copia el archivo al host. |
| `export SERVICIO` | Exporta el sistema de archivos del contenedor a TAR, sin datos de volúmenes montados. `--index N` elige réplica y `-o/--output ARCHIVO` escribe el TAR en archivo. | `docker compose export -o web.tar web` genera `web.tar`. |
| `commit SERVICIO [REPOSITORIO[:TAG]]` | Crea una imagen a partir de los cambios del contenedor. `--index N`, `-a/--author`, `-c/--change`, `-m/--message`, `-p/--pause` ajustan réplica, autor, instrucciones de imagen, comentario y pausa durante el commit. | `docker compose commit -m "prueba local" web web-demo:snapshot` devuelve un ID de imagen. Un Dockerfile permite reproducir cambios. |

`exec` usa el contenedor existente. `run` sirve para tareas puntuales con un contenedor nuevo. `attach` se conecta al proceso principal sin lanzar otro. [Exec](https://docs.docker.com/reference/cli/docker/compose/exec/) · [Run](https://docs.docker.com/reference/cli/docker/compose/run/) · [Attach](https://docs.docker.com/reference/cli/docker/compose/attach/)

### Imágenes, registros y herramientas adicionales

| Comando y argumentos | Opciones y comportamiento | Ejemplo y resultado esperado |
| --- | --- | --- |
| `build [SERVICIO...]` | `--build-arg CLAVE=VALOR` envía un `ARG`; `--builder NOMBRE` elige constructor; `--check` revisa configuración de construcción; `--no-cache` evita caché; `--pull` consulta bases recientes; `--with-dependencies` construye dependencias transitivas; `--print` muestra el equivalente Bake; `--push` publica; `-q/--quiet` reduce salida; `--provenance`, `--sbom`, `--ssh` configuran atestaciones y autenticación. `-m/--memory` es heredado y carece de soporte con BuildKit. | `docker compose -f compose.build.yaml build --no-cache web` construye `compose-demo-web:local`. |
| `pull [SERVICIO...]` | `--policy missing\|always` controla cuándo descargar; `--include-deps` incluye dependencias; `--ignore-buildable` omite servicios construibles; `--ignore-pull-failures` continúa si alguna descarga falla; `-q/--quiet` reduce progreso. | `docker compose pull --include-deps web` descarga Nginx y Redis si corresponde. |
| `push [SERVICIO...]` | Publica las imágenes con la referencia de `image`. `--include-deps`, `--ignore-missing`, `-q/--quiet` incluyen dependencias, omiten imágenes ausentes o silencian progreso. Requiere repositorio de destino y permisos. | Con `image: registry.example.com/equipo/web:1.0` en tu registro, `docker compose push web` publica esa etiqueta. |
| `publish REPOSITORIO[:TAG]` | Publica la definición Compose como artefacto OCI. `--app` incluye contenido de aplicación compatible; `--oci-version` elige versión del formato, `--resolve-image-digests` fija imágenes por digest y `-y/--yes` acepta preguntas. `--with-env` incluye variables, por lo que conviene inspeccionar su contenido. | `docker compose publish registry.example.com/equipo/compose-lab:1.0` produce una referencia reproducible del proyecto en un registro propio preparado para el ejemplo. |
| `watch [SERVICIO...]` | Aplica reglas `develop.watch`. `--no-up` vigila sin arrancar previamente los servicios; `--prune=false` conserva imágenes colgantes tras reconstrucción; `--quiet` oculta salida del build. | Con la regla `sync` de la guía, `docker compose watch web` detecta una edición de `html/index.html` y la copia. |
| `config [SERVICIO...]` | Valida y muestra el modelo. La referencia de Docker también enumera `convert` como alias histórico. La instalación v5.7.1 de esta revisión devuelve comando desconocido para ese alias. Usa `config`. | `docker compose config --services` devuelve servicios habilitados. |
| `bridge convert` | Transforma el modelo hacia Kubernetes, Helm u otras salidas según transformación disponible. `-o/--output RUTA`, `-t/--transformation NOMBRE` repetible, `--templates RUTA`, `-y/--yes`. | `docker compose bridge convert -o ./salida-bridge` genera archivos con la transformación disponible, por defecto la de Kubernetes donde esté instalada. |
| `bridge transformations list` (`ls`) | Lista imágenes de transformación. `--format table\|json`, `-q/--quiet`. | `docker compose bridge transformations list --format json` lista transformaciones reconocidas. |
| `bridge transformations create RUTA` | Crea archivos base para una transformación. `-f/--from NOMBRE` selecciona una existente. | `docker compose bridge transformations create ./mi-transformacion` prepara una plantilla en esa ruta si Bridge está disponible. |
| `alpha generate [CONTENEDOR...]` | Genera YAML/JSON de contenedores existentes. `--format yaml\|json`, `--name` fija nombre y `--project-dir` su directorio. Experimental. | `docker compose alpha generate compose-lab-web-1` imprime una definición derivada del contenedor. |
| `alpha viz` | Devuelve un grafo Graphviz. `--image`, `--networks`, `--ports` agregan datos y `--indentation-size`, `--spaces` cambian la indentación. Experimental. | `docker compose alpha viz --networks --ports` imprime texto DOT para visualizar dependencias. |

[Compilar imágenes](https://docs.docker.com/reference/cli/docker/compose/build/) · [Publicar proyectos OCI](https://docs.docker.com/reference/cli/docker/compose/publish/) · [Compose Bridge](https://docs.docker.com/compose/bridge/)

## Validar con docker compose config

`config` combina los YAML, sustituye variables, comprueba el esquema y las referencias del modelo y lo muestra en una forma canónica. `config -q` se puede ejecutar con el motor apagado y sirve como primer paso. Un código `0` confirma la validación del modelo con esos archivos y variables. Para comprobar disponibilidad de imágenes, permisos de montajes, puertos, salud y comportamiento de la aplicación, usa el motor. [Referencia de config](https://docs.docker.com/reference/cli/docker/compose/config/)

Las filas usan el laboratorio inicial. Cada comando empieza con `docker compose`. Las opciones globales, como `--env-file` y `-f`, van antes de `config`. Los resultados resumidos vienen de Compose v5.7.1 cuando se indica que fueron observados.

| Opción de `config` | Ejemplo | Resultado |
| --- | --- | --- |
| Sin opciones y con `[SERVICIO...]` | `docker compose config web` | YAML normalizado de `web` y de su dependencia `cache`, con sus recursos. |
| `-q`, `--quiet` | `docker compose config -q` | Observado: código 0 sin salida para el laboratorio. |
| `--format yaml\|json` | `docker compose config --format json web` | Observado: JSON con proyecto, servicios y recursos. `yaml` es el formato predeterminado. |
| `-o`, `--output ARCHIVO` | `docker compose config -o compose.resolved.yaml` | Observado: escribe el modelo resuelto en un archivo. |
| `--services` | `docker compose --profile tools config --services` | Observado: `cache`, `web`, `worker`. Sin perfil devuelve `cache`, `web`. |
| `--images` | `docker compose config --images` | Observado: `redis:7-alpine`, `nginx:alpine`. |
| `--networks` | `docker compose config --networks` | Observado: `frente`, `datos`, claves del modelo. |
| `--volumes` | `docker compose config --volumes` | Observado: `cache-data`, clave del modelo. |
| `--profiles` | `docker compose config --profiles` | Observado: `tools`, perfil declarado aunque esté inactivo. |
| `--models` | `docker compose config --models` | Observado: salida vacía para este YAML, que carece de modelos. |
| `--hash SERVICIOS` | `docker compose config --hash=web` | Observado: `web` seguido de un hash de configuración. `--hash='*'` solicita todos. |
| `--variables` | `docker compose config --variables` | Observado: variables y valores predeterminados, `WEB_PORT=8080` y `APP_MODE=dev` en la tabla. |
| `--environment` | `docker compose --env-file lab.env config --environment` | Observado con las variables de terminal sin definir: `APP_MODE=prueba` y `WEB_PORT=8082` entre las variables de interpolación. |
| `--no-interpolate` | `docker compose config --no-interpolate` | Observado: conserva `${WEB_PORT:-8080}` y `${APP_MODE:-dev}`. |
| `--no-env-resolution` | `docker compose -f compose.yaml -f compose.env.yaml config --no-env-resolution` | Observado: conserva el archivo `service.env` en el mapa sin resolver su contenido. |
| `--no-path-resolution` | `docker compose -f compose.yaml -f compose.env.yaml config --no-path-resolution` | Observado: mantiene `source: ./html` en el bind mount. |
| `--no-normalize` | `docker compose config --no-normalize` | Observado: conserva `frente: {}` y `cache-data: {}` sin añadir sus nombres derivados. Todavía puede convertir parte de la sintaxis. |
| `--no-consistency` | `docker compose -f compose.error.yaml config --no-consistency` | Observado: imprime el modelo y conserva una referencia a una red inexistente. Sirve para investigar. |
| `--resolve-image-digests` | `docker compose config --resolve-image-digests` | Con acceso a las imágenes, emite el modelo fijado por digest. |
| `--lock-image-digests` | `docker compose config --lock-image-digests -o compose.lock.yaml` | Con acceso a las imágenes, escribe un override con referencias fijadas. Úsalo con `-f compose.yaml -f compose.lock.yaml`. |

Un digest es el identificador del contenido de la imagen. Un tag como `nginx:alpine` puede apuntar a contenido diferente con el tiempo. En este equipo, ambos intentos de fijar digests devolvieron código 1 con `error getting credentials`. La simulación `docker compose --dry-run up -d` también devolvió código 1, por falta de conexión al motor. Para comprobar el YAML con el motor apagado usa `config -q`.

### Reproducir las salidas de validación

Trabaja en la carpeta que contiene el laboratorio. Los bloques siguientes omiten el indicador de la terminal donde no es necesario. En PowerShell, `$LASTEXITCODE` se lee justo después del comando para ver el estado devuelto por Compose.

```powershell
docker compose config -q
$LASTEXITCODE
docker compose config --services
docker compose --profile tools config --services
docker compose config --profiles
```

Salida observada en ese orden.

```text
0
cache
web
cache
web
worker
tools
```

La consulta siguiente extrae únicamente el primer puerto del resultado de la combinación. Guárdate `compose.local.yaml` de la sección de overrides.

```powershell
$model = docker compose -f compose.yaml -f compose.local.yaml config --format json web | ConvertFrom-Json
$model.services.web.ports[0] | ConvertTo-Json -Compress
```

Salida observada, con el puerto que reemplaza al original.

```json
{"mode":"ingress","host_ip":"127.0.0.1","target":80,"published":"8081","protocol":"tcp"}
```

Para reproducir las pruebas de variables, guarda `lab.env` y `service.env` con el contenido correspondiente. Si ya tienes `APP_MODE` o `WEB_PORT` definidos en PowerShell, esos valores prevalecerán sobre `lab.env`.

```dotenv
WEB_PORT=8082
APP_MODE=prueba
```

```dotenv
FROM_FILE=demo
```

Guarda el siguiente override como `compose.env.yaml`.

```yaml
services:
  web:
    env_file: [service.env]
    volumes:
      - ./html:/usr/share/nginx/html:ro
```

```powershell
docker compose --env-file lab.env config --environment |
  Select-String '^(APP_MODE|WEB_PORT)='
docker compose -f compose.yaml -f compose.env.yaml config --no-env-resolution
docker compose -f compose.yaml -f compose.env.yaml config --no-path-resolution
```

En la primera salida filtrada se observó `APP_MODE=prueba` y `WEB_PORT=8082`. En la segunda, el modelo conserva `service.env` y omite `FROM_FILE: demo`. En la tercera se observa `source: ./html`.

Para practicar un error, guarda este bloque como `compose.error.yaml`.

```yaml
services:
  web:
    image: nginx:alpine
    networks: [inexistente]
```

```powershell
docker compose -f compose.error.yaml config -q
$LASTEXITCODE
```

```text
service "web" refers to undefined network inexistente: invalid compose project
1
```

Agrégale en la raíz `networks: {inexistente: {}}` y vuelve a validar. Si el problema está en el YAML original del repositorio, `docker compose -f docker-compose.yml config -q` devuelve el diagnóstico `services.web.ports must be a array` en esa versión. La variante corregida de la guía usa la lista con guion y espacio.

## Diagnóstico rápido

| Síntoma | Qué comprobar | Comando práctico |
| --- | --- | --- |
| `no configuration file provided` | Directorio actual, nombre y ruta del archivo. | `docker compose -f ./compose.yaml config -q` |
| `ports must be a array` | Usa lista e indentación correcta. | `docker compose config -q` |
| `undefined network`, volumen o secreto | El nombre bajo el servicio debe tener definición raíz cuando se referencia un recurso nombrado. | `docker compose config` |
| Variable vacía o inesperada | Revisa la interpolación y el entorno final del servicio. | `docker compose config --variables`, luego `docker compose config web` |
| Puerto en uso | Revisa la IP y el puerto publicado. Cambia `WEB_PORT` o libera el puerto. | `docker compose ps` y `Get-NetTCPConnection -LocalPort 8080 -State Listen` |
| Otro servicio rechaza la conexión | Comprueba nombre DNS, redes comunes, puerto interno y readiness. `localhost` dentro de un contenedor apunta a ese mismo contenedor. | `docker compose exec -T web getent hosts cache` |
| `unhealthy` o reinicios | Comprueba la prueba de salud, logs, código de salida y recursos. | `docker compose ps -a`, `docker compose logs --tail 100 cache` |
| El YAML cambió, pero el contenedor sigue igual | Reconcílialo con `up`. Si el cambio es de Dockerfile, agrega `--build`. | `docker compose up -d --build` |
| Archivos del host ausentes en el contenedor | Revisa origen, destino, permisos y si el bind está ocultando archivos de la imagen. | `docker compose config web`, luego `docker compose exec -T web ls -l /usr/share/nginx/html` |
| Error al conectar con la API del motor | En Docker Desktop, verifica que esté iniciado y que el contexto apunte al motor correcto. | `docker context ls` y `docker info` |
| Una opción reciente es desconocida | Comprueba la versión mínima, el motor y el soporte del sistema operativo. | `docker compose version` y `docker compose COMANDO --help` |

La [especificación de Compose](https://github.com/compose-spec/compose-spec/blob/main/spec.md) y su [esquema JSON](https://github.com/compose-spec/compose-spec/blob/main/schema/compose-spec.json) sirven para consultar atributos poco comunes y autocompletar en un editor. El soporte exacto depende de la versión instalada, del motor y de la plataforma de ejecución.

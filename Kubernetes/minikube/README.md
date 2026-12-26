# Minikube · clúster local de Kubernetes

[Inicio](../README.md) · [kubectl](../kubectl/README.md) · [Laboratorio](../laboratorios/README.md)

Minikube crea clústeres locales con perfiles independientes. El **driver** ejecuta el nodo como contenedor, VM o servicio nativo. El **runtime** del nodo ejecuta los contenedores de tus Pods. Puedes usar el driver Docker con el runtime containerd. Planea al menos dos CPU, 2 GB libres para el clúster y acceso a Internet para la primera descarga. En esta guía las salidas son ilustrativas y están abreviadas.

## 1. Instalar y verificar

En Windows con Docker Desktop, actívalo en modo de contenedores Linux. Si usas WSL2, sigue la guía del driver para tu instalación de Docker. En PowerShell puedes buscar los paquetes con `winget search` antes de instalarlos. Docker Desktop puede requerir reinicio en una instalación nueva.

```powershell
winget install --id Docker.DockerDesktop -e
winget install --id Kubernetes.minikube -e
winget install --id Kubernetes.kubectl -e
docker info --format '{{.OSType}}'
minikube version
kubectl version --client
```

```text
Successfully installed                         (cada instalación nueva)
linux                                          (docker info)
minikube version: v1.39.0                      (minikube version)
Client Version: v1.36.1                        (kubectl version --client)
```

En Linux, instala Docker Engine y los binarios según las páginas oficiales. Para el driver Docker rootful, si hay un grupo `docker`, puedes habilitar acceso al socket con el comando de las notas corregido:

```bash
sudo usermod -aG docker "$USER"
# Cierra sesión y vuelve a entrar antes de verificar, o abre una shell con newgrp docker.
id -nG
docker info --format '{{.OSType}}'
```

```text
                                                (usermod: sin salida si funciona)
jhony docker                                    (id: ejemplo de grupos)
linux                                           (docker info)
```

Pertenecer al grupo `docker` da privilegios equivalentes a root en un host Docker rootful. En macOS, con Docker Desktop abierto, `brew install minikube kubectl` es otra opción. Si omites la instalación separada de kubectl, usa `minikube -p minikube kubectl -- get nodes`, que descarga un cliente compatible cuando hace falta.

[Instalación de Minikube](https://minikube.sigs.k8s.io/docs/start/) · [Driver Docker](https://minikube.sigs.k8s.io/docs/reference/drivers/docker/) · [WSL2](https://minikube.sigs.k8s.io/docs/tutorials/wsl_docker_driver/) · [Instalación de kubectl](https://kubernetes.io/docs/tasks/tools/) · [Grupo docker](https://docs.docker.com/engine/install/linux-postinstall/).

## 2. Crear un perfil

```powershell
minikube start -p minikube --driver=docker --kubernetes-version=v1.36.1 --cpus=2 --memory=4096 --wait=apiserver,system_pods,node_ready --wait-timeout=6m
minikube status -p minikube
kubectl config current-context
minikube -p minikube kubectl -- get nodes -o wide
```

```text
Done! kubectl is now configured to use "minikube" cluster ...
minikube
type: Control Plane
host: Running
kubelet: Running
apiserver: Running
kubeconfig: Configured
minikube
NAME       STATUS   ROLES           AGE   VERSION
minikube   Ready    control-plane   1m    v1.36.1
```

`--kubernetes-version=stable` sigue el valor del binario de Minikube. Para reproducir estas guías se fija `v1.36.1`. Si tu edición de Minikube no admite esa versión, consulta la compatibilidad y elige una edición admisible o usa `stable` con su kubectl correspondiente. Kubeadm configura RBAC en el arranque habitual. En un perfil específico para estudiar autorización, `--extra-config='apiserver.authorization-mode=Node,RBAC'` expresa explícitamente ambos modos. `--vm-driver` se sustituyó por `--driver`, y `--driver=none` ejecuta componentes en el host Linux.

| Argumento de `start` | Qué controla |
| --- | --- |
| `-p, --profile` | Nombre del clúster y su configuración, útil para aislar laboratorios |
| `--driver=docker` / `--driver=hyperv` | Entorno del nodo. Consulta los drivers de tu sistema |
| `--container-runtime=containerd` | Runtime de Pods en el nodo |
| `--cpus=2`, `--memory=4096`, `--disk-size=20g` | Capacidad solicitada. Disk size se destina a drivers VM compatibles |
| `--nodes=2` | Crea un clúster multinodo |
| `--kubernetes-version=v1.36.1` | Versión del API server y demás componentes |
| `--cni=calico` | Plugin CNI para prácticas de NetworkPolicy |
| `--addons=metrics-server` | Complementos para activar al arrancar |
| `--wait`, `--wait-timeout` | Componentes que se comprueban y tiempo por etapa |
| `--keep-context` | Mantiene el contexto anterior al crear el perfil |
| `--namespace=default` | Namespace que queda en el contexto del perfil |
| `--extra-config=COMPONENTE.OPCIÓN=VALOR` | Valores repetibles para kubeadm y componentes |
| `--feature-gates=Nombre=true` | Habilita funciones según la versión y sus componentes |
| `--download-only` | Descarga dependencias para el arranque posterior |
| `--image-repository=registro`, `--registry-mirror=URL` | Fuentes alternativas según imágenes y runtime |
| `--static-ip=192.168.200.200` | IP privada en drivers Docker/Podman compatibles |
| `--mount-string=origen:destino` | Montaje al arrancar. La referencia actual indica que `--mount` se conserva por compatibilidad |
| `--alsologtostderr -v=1` | Aumenta el registro para diagnosticar arranque |

[Opciones completas de start](https://minikube.sigs.k8s.io/docs/commands/start/) · [Configuración y versiones](https://minikube.sigs.k8s.io/docs/handbook/config/) · [Drivers](https://minikube.sigs.k8s.io/docs/drivers/).

## 3. Controlar estado y perfiles

Los comandos de la tabla se ejecutan individualmente. Crea `qa-local` antes de borrarlo y ejecuta las operaciones de diagnóstico con `minikube` activo.

| Comando | Salida orientativa y argumentos |
| --- | --- |
| `minikube profile` | `minikube`. `profile NOMBRE` selecciona el perfil por defecto para Minikube |
| `minikube profile list` | Tabla con perfil, driver, runtime, versión y estado. `-o json` para automatizar |
| `minikube status -p minikube --format='{{.APIServer}}'` | `Running`. `-n minikube` elige el nodo. `-o json` cambia el formato |
| `minikube ip -p minikube` | `192.168.49.2`. `--node=minikube-m02` selecciona otro nodo en un perfil multinodo |
| `minikube config set driver docker` | Confirmación de que el valor se guardó para próximos arranques |
| `minikube config get driver` | `docker` |
| `minikube config view` | `- driver: docker`. `-o json` o `-o yaml` para lectura estructurada |
| `minikube config unset driver` | Confirmación breve o salida vacía. Retira el valor persistente |
| `minikube -p minikube pause -A` | Mensaje de pausa de contenedores. `-n default` acota por namespace |
| `minikube -p minikube unpause -A` | Mensaje de reanudación |
| `minikube stop -p minikube` | Confirmación de que se detuvo el perfil. Conserva sus objetos |
| `minikube start -p minikube` | Informa del arranque del perfil existente |
| `minikube update-context -p minikube` | Confirma si `kubeconfig` está al día o lo actualiza al cambiar IP o puerto |
| `minikube start -p qa-local --driver=docker --cpus=2 --memory=3072` | Crea el perfil `qa-local` y configura su contexto |
| `minikube delete -p qa-local` | Confirma la eliminación del perfil y su clúster. `--all` amplía el borrado a todos los perfiles y `--purge` borra también el directorio de Minikube |
| `minikube update-check` | Informa versión actual y última conocida |
| `minikube options` | Lista opciones globales, entre ellas `-p` y opciones de registro |
| `minikube help start` | Muestra `Usage: minikube start [flags]` y opciones |
| `minikube completion powershell` | Imprime el script de autocompletado. También admite Bash, Zsh y Fish |
| `minikube license` | Exporta las licencias de dependencias a un directorio. Consulta `license --help` para el destino |

Para un perfil multinodo, empieza con `minikube start -p multinodo --driver=docker --nodes=2`. La salida indicará los nombres de los nodos; usa esos nombres en `node`. El comando `minikube -p multinodo node list` muestra dos nodos y `minikube -p multinodo node add` informa del tercero. `node stop NOMBRE` detiene ese nodo, `node start NOMBRE` lo vuelve a arrancar y `node delete NOMBRE` lo elimina de ese perfil. Inspecciona el resultado con `kubectl --context=multinodo get nodes`.

## 4. Acceder a una aplicación

```powershell
kubectl --context=minikube create deployment demo-minikube --image=nginx:alpine
kubectl --context=minikube rollout status deployment/demo-minikube --timeout=120s
kubectl --context=minikube expose deployment demo-minikube --type=NodePort --port=80
minikube -p minikube service list -n default
minikube -p minikube service demo-minikube --url -n default
```

```text
deployment.apps/demo-minikube created
deployment "demo-minikube" successfully rolled out
service/demo-minikube exposed
| NAMESPACE | NAME          | TARGET PORT | URL                       |
| default   | demo-minikube | 80          | http://192.168.49.2:31024 |
http://127.0.0.1:54211
```

`service NOMBRE` abre el navegador. `--url` devuelve la dirección y `--all` selecciona los servicios del namespace. Con Docker en Windows/macOS conserva la terminal de `service --url` abierta si creó un túnel. El comando correcto está en singular. Desde otra terminal, consulta la URL impresa como en este ejemplo:

```powershell
curl.exe http://127.0.0.1:54211
kubectl --context=minikube expose deployment demo-minikube --name=demo-lb --type=LoadBalancer --port=80
minikube -p minikube tunnel
```

```text
<!DOCTYPE html> ... Welcome to nginx!
service/demo-lb exposed
Status:
  machine: minikube
  services: [demo-lb]
```

`tunnel` se deja activo para conectar a Services `LoadBalancer` y puede pedir privilegios para las rutas. `--cleanup=true` limpia rutas antiguas. En otra terminal, `kubectl --context=minikube get svc demo-lb -w` muestra `EXTERNAL-IP` al quedar disponible. Para acceso sencillo e independiente del driver utiliza `kubectl --context=minikube port-forward svc/demo-minikube 8080:80`, cuya salida incluye `Forwarding from 127.0.0.1:8080 -> 80`. Detén los procesos con `Ctrl+C` y borra los objetos con `kubectl --context=minikube delete deploy/demo-minikube svc/demo-minikube svc/demo-lb --ignore-not-found`. La salida identifica los tres objetos eliminados.

[Acceso a aplicaciones](https://minikube.sigs.k8s.io/docs/handbook/accessing/) · [Service](../service/README.md) · [Ingress](../ingress/README.md).

## 5. Complementos e imágenes

| Comando | Ejemplo de salida y opciones |
| --- | --- |
| `minikube -p minikube addons list` | Tabla con `metrics-server` habilitado o deshabilitado. `-o json` cambia el formato |
| `minikube -p minikube addons enable metrics-server` | Confirma que se habilitó. `--refresh` puede reiniciar Pods del addon |
| `kubectl --context=minikube top nodes` | Tabla `CPU(cores) MEMORY(bytes)` una vez recibidas las primeras métricas |
| `minikube -p minikube addons disable metrics-server` | Confirma que se deshabilitó. Déjalo habilitado si vas a practicar HPA |
| `minikube addons configure registry-creds` | Preguntas de configuración. `--config-file` admite un archivo cuando el addon lo soporta |
| `minikube -p minikube dashboard --url` | `http://127.0.0.1:PUERTO/api/v1/namespaces/kubernetes-dashboard/services/.../proxy/` |
| `minikube -p minikube image build -t lab-web:v1 laboratorios/aplicacion/frontend` | Registro del build y nombre `lab-web:v1`. `-f` permite otro Dockerfile |
| `minikube -p minikube image pull nginx:alpine` | Progreso de descarga desde el registro hacia el nodo |
| `minikube -p minikube image save lab-web:v1 lab-web.tar` | Crea el archivo `lab-web.tar`. `--daemon` y `--remote` cambian el destino según la referencia |
| `minikube -p minikube image push REGISTRO/PROYECTO/lab-web:v1` | Progreso y digest del push si tienes un registro autorizado y el tag ya existe en el nodo |
| `minikube -p minikube image load nginx:alpine` | Salida vacía o progreso de carga. Disponible si la imagen está en Docker, un archivo soportado o un registro accesible |
| `minikube -p minikube image ls` | Lista referencias, por ejemplo `docker.io/library/nginx:alpine`. `--format table` da columnas |
| `minikube -p minikube image tag lab-web:v1 lab-web:v2` | Salida vacía o confirmación del nuevo tag |
| `minikube -p minikube image rm lab-web:v2` | Mensaje de eliminación o salida vacía |
| `minikube cache add busybox:1.37` / `minikube cache list` | Preparación de caché y luego `busybox:1.37`. `cache reload` vuelve a descargar y `cache delete busybox:1.37` retira la entrada |
| `minikube -p minikube docker-env --shell powershell` | Imprime asignaciones como `$Env:DOCKER_HOST="tcp://…"`. Se usa con runtime Docker. `-u` imprime instrucciones para deshacerlo |
| `minikube -p minikube podman-env --shell powershell` | Imprime la configuración para el servicio de Podman si el entorno lo soporta. Examina las variables antes de cargarlas |

Para imágenes locales aplica un tag explícito y configura `imagePullPolicy: IfNotPresent` o `Never` según tu intención. Si prefieres construir con Docker normal, ejecuta `docker build -t lab-web:v1 laboratorios/aplicacion/frontend` y luego `minikube -p minikube image load lab-web:v1`.

## 6. Diagnóstico y archivos del nodo

| Comando | Ejemplo de salida y opciones |
| --- | --- |
| `minikube -p minikube logs --problems` | Diagnóstico resumido. `--file=archivo.log` guarda la salida, `--node` selecciona nodo y `--audit` muestra solo la auditoría |
| `minikube -p minikube ssh` | Abre un prompt como `docker@minikube:~$`. Usa `exit` para salir |
| `minikube -p minikube ssh -- 'uname -s'` | `Linux`. Dentro del nodo se pueden probar IP de Pods del clúster activo |
| `minikube -p minikube ssh-host` | Clave pública de host SSH. `--node` permite seleccionar nodo |
| `minikube -p minikube ssh-key` | Ruta a la clave de identidad de SSH. Trátala como un archivo privado |
| `minikube -p minikube cp info.md /tmp/notas-k8s.txt` | Salida vacía o confirmación. Verifica con `minikube ssh -- 'ls -l /tmp/notas-k8s.txt'` |
| `minikube -p minikube mount './referencia:/mnt/guia'` | El proceso informa que está montando esa carpeta. Déjalo activo y verifica con `minikube ssh -- 'ls /mnt/guia'` |
| `kubectl --context=minikube get pods -A` | Tabla con `coredns`, controladores del sistema y las aplicaciones |
| `kubectl --context=minikube get --raw /readyz` | `ok` cuando el API server está listo |

Para `mount` también hay opciones como `--type` y `--uid`. Un `connection refused` al arrancar con Docker suele requerir comprobar que Docker Desktop está abierto y que `docker info` funciona. Si el API server está vivo y falla el cliente, revisa el contexto con `kubectl config get-contexts`. Si el perfil aparece como activo y el endpoint cambió, usa `minikube update-context`.

## 7. Consultar las opciones de tu versión

`minikube options` muestra opciones globales, como perfil, nivel de registro y parámetros heredados. Cada subcomando ofrece sus opciones completas con `--help`. Las siguientes llamadas solo consultan la ayuda y sirven para contrastar la sintaxis de una versión instalada.

```powershell
minikube --help
minikube start --help
minikube config set --help
minikube addons enable --help
minikube image build --help
minikube image load --help
minikube service --help
minikube tunnel --help
```

Salida abreviada para `minikube image build --help`:

```text
Usage:
  minikube image build PATH | URL | - [flags]
Flags:
  -f, --file string
  -t, --tag string
```

[Índice de todos los comandos de Minikube](https://minikube.sigs.k8s.io/docs/commands/) · [Diagnóstico](https://minikube.sigs.k8s.io/docs/handbook/troubleshooting/) · [Notas auditadas](../referencia/README.md).

# Kubernetes desde cero

Esta guía parte de un clúster local y llega al diagnóstico de aplicaciones, red, almacenamiento y permisos. Los manifiestos están al lado de la guía que explica cómo usarlos. La base técnica es Kubernetes **1.36** y Minikube **1.39.x**. Comprueba las versiones instaladas y usa `kubectl api-resources` cuando el clúster tenga una versión o distribución distinta.

## Primera práctica

1. Instala las herramientas y arranca el perfil `minikube` con la [guía de Minikube](minikube/README.md).
2. En una terminal abierta en esta carpeta, ejecuta lo siguiente. Usa un perfil de pruebas y comprueba el contexto antes de aplicar cada práctica.

```powershell
kubectl config current-context
kubectl config use-context minikube
kubectl get nodes
kubectl create namespace practica
kubectl -n practica apply -f pods/ejemplos/pod.yaml
kubectl -n practica wait --for=condition=Ready pod/podtest2 --timeout=120s
kubectl -n practica get pods -o wide
kubectl -n practica port-forward pod/podtest2 8080:80
```

3. Desde otra terminal, ejecuta `curl.exe http://127.0.0.1:8080` en Windows o `curl http://127.0.0.1:8080` en Linux/macOS. Deberías ver la página de bienvenida de Nginx.
4. Detén el port-forward con `Ctrl+C` y elimina el namespace temporal con `kubectl delete namespace practica`. El borrado elimina los objetos de ese namespace.

## Guía general

| Carpeta | Qué vas a aprender |
| --- | --- |
| [minikube](minikube/README.md) | Instalar, configurar y administrar el clúster local |
| [kubectl](kubectl/README.md) | Descubrir APIs, leer objetos, aplicar cambios y diagnosticar |
| [pods](pods/README.md) | Crear, etiquetar y depurar Pods de uno o varios contenedores |
| [probes](probes/README.md) | Distinguir inicio, salud y disponibilidad |
| [replicaset](replicaset/README.md) | Mantener un número de réplicas y entender selectores y propietarios |
| [deployment](deployment/README.md) | Publicar imágenes, seguir un rollout y revertir una revisión |
| [workloads](workloads/README.md) | Elegir entre StatefulSet, DaemonSet, Job y CronJob |
| [service](service/README.md) | Conectar clientes con Pods mediante DNS, puertos y EndpointSlices |
| [ingress](ingress/README.md) | Enrutar HTTP por host o ruta con un controlador y una clase |
| [networkpolicy](networkpolicy/README.md) | Restringir conexiones con una política de red |
| [volume](volume/README.md) | Montar volúmenes y aprovisionar almacenamiento con PV, PVC y StorageClass |
| [configmaps](configmaps/README.md) | Pasar configuración como variables o archivos |
| [secret](secret/README.md) | Inyectar credenciales y entender la exposición de los Secret |
| [env](env/README.md) | Usar variables, referencias y Downward API |
| [roles](roles/README.md) | Identidades, ServiceAccount, RBAC y comprobación de permisos |
| [namespaces](namespaces/README.md) | Organizar recursos, contextos y DNS entre namespaces |
| [limit](limit/README.md) | Ajustar CPU y memoria, aplicar defaults y fijar cuotas |
| [autoscaling](autoscaling/README.md) | Escalar con HPA y proteger desalojos voluntarios con PDB |
| [nodes](nodes/README.md) | Inspeccionar nodos y entender planificación y mantenimiento |
| [laboratorios](laboratorios/README.md) | Construir una aplicación frontend/backend y recorrer el flujo completo |

## Documentación detallada

Consulta el [árbol de APIs por grupos](detalles/README.md). Incluye alcance, grupo y versión de API, recursos administrados por controladores, estados que conviene observar y ejemplos operativos. La [revisión de las notas originales](referencia/README.md) deja constancia de los cambios de sintaxis y comportamiento.

## Cómo seguir las prácticas

- Los comandos se ejecutan desde la raíz, salvo indicación contraria. Los bloques `powershell` usan sintaxis de Windows y los bloques `bash` corresponden a Bash.
- Los ejemplos de salida son **ilustrativos**. Los hashes, IP, tiempos, nombres generados y mensajes de herramientas varían por entorno.
- Aplica cada práctica por separado y usa su bloque de limpieza. Algunas incluyen cargas que fallan intencionalmente para que puedas identificar el evento asociado. Las que crean namespaces propios o recursos globales lo indican en la guía.
- `kubectl apply --dry-run=server -f archivo.yaml` valida con el API server y sus políticas. Si un archivo contiene un namespace nuevo junto con objetos de ese namespace, crea primero el namespace para probar ese modo. `kubectl diff` devuelve 1 cuando encuentra cambios.
- Un manifiesto expresa estado deseado. El API server lo guarda y los controladores lo reconcilian. Que `apply` termine bien confirma la aceptación del objeto. Usa `wait`, `rollout status` y eventos para comprobar el resultado.

Fuentes oficiales: [conceptos de Kubernetes](https://kubernetes.io/docs/concepts/), [API de Kubernetes 1.36](https://kubernetes.io/docs/reference/generated/kubernetes-api/v1.36/) y [Minikube](https://minikube.sigs.k8s.io/).

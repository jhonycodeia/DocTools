# kubectl desde cero

[Inicio](../README.md) · [Minikube](../minikube/README.md) · [Detalle por grupos de API](../detalles/README.md)

`kubectl` envía solicitudes al API server que indica tu contexto. Un contexto del `kubeconfig` reúne clúster, identidad y namespace por defecto. Si el recurso es global, por ejemplo `Node`, su consulta se hace a nivel de clúster. Mantén el cliente dentro de una versión menor anterior o posterior a la del API server. [Política de compatibilidad](https://kubernetes.io/releases/version-skew-policy/).

## Contexto y ayuda

```powershell
kubectl version --client
kubectl version
kubectl config get-contexts
kubectl config current-context
kubectl config view --minify
kubectl config use-context minikube
kubectl config set-context --current --namespace=default
kubectl config set-context ci-context --cluster=minikube --user=minikube --namespace=ci
kubectl --context=ci-context get pods
kubectl cluster-info
kubectl options
kubectl apply --help
```

| Opción | Uso |
| --- | --- |
| `--context=nombre` | Escoge el contexto para esa invocación |
| `-n, --namespace` | Escoge el namespace para recursos con ese alcance |
| `-A, --all-namespaces` | Lista a través de namespaces en comandos compatibles |
| `--kubeconfig=ruta` | Lee un archivo de configuración específico |
| `--request-timeout=15s` | Limita la espera de una petición individual |
| `-v=6` | Aumenta detalle del cliente para diagnóstico |
| `-o wide / yaml / json / name` | Cambia las columnas o la serialización, según el comando |

`kubectl config get-clusters` y `kubectl config get-users` muestran nombres de entradas locales. `set-cluster` define servidor y CA, `set-credentials` define el mecanismo de autenticación, y `set-context` los relaciona. `delete-context` elimina una entrada local. Evita compartir `kubectl config view --raw` porque puede incluir material de autenticación. La ruta por defecto es `$HOME/.kube/config` y `KUBECONFIG` puede establecer otra lista de archivos.

## Descubrimiento con kubectl api-resources

Se consulta al clúster activo para saber qué nombres REST, alias, grupos y verbos anuncia. Una CRD instalada aparece aquí si su API se sirve. Úsalo antes de copiar un `apiVersion` o asumir que existe un alias.

```powershell
kubectl api-resources
kubectl api-resources -o wide --sort-by=name
kubectl api-resources --sort-by=kind -o name
kubectl api-resources --categories=all -o name
kubectl api-resources --namespaced=true -o name
kubectl api-resources --namespaced=false -o name
kubectl api-resources --api-group=apps -o wide
kubectl api-resources --api-group='' -o wide
kubectl api-resources --verbs=list,watch --namespaced=true
kubectl api-resources --no-headers
kubectl api-resources --cached
kubectl api-versions
kubectl explain deployment.spec.strategy --api-version=apps/v1
kubectl explain pods.spec.containers --recursive
kubectl auth can-i list deployments.apps -n default
```

Salida ilustrativa de `kubectl api-resources --api-group=apps`:

```text
NAME                  SHORTNAMES   APIVERSION   NAMESPACED   KIND
controllerrevisions                apps/v1      true         ControllerRevision
daemonsets            ds           apps/v1      true         DaemonSet
deployments           deploy       apps/v1      true         Deployment
replicasets           rs           apps/v1      true         ReplicaSet
statefulsets          sts          apps/v1      true         StatefulSet
```

| Columna | Cómo leerla |
| --- | --- |
| `NAME` | Nombre plural REST, por ejemplo `deployments` |
| `SHORTNAMES` | Alias, por ejemplo `deploy` |
| `APIVERSION` | Grupo/versión preferido, por ejemplo `apps/v1`. El grupo core se escribe `v1` |
| `NAMESPACED` | Indica si la URL del recurso incluye namespace |
| `KIND` | Tipo que se escribe en el YAML |
| `VERBS` | Operaciones expuestas por el recurso. Aparece con `-o wide` y no sustituye la comprobación de RBAC |

`--verbs=list,watch` exige ambos verbos. `--categories=all` acota a la categoría que usa `kubectl get all`. Para automatización, `-o json` o `-o yaml` devuelve las definiciones anunciadas y `-o name` imprime los nombres. Usa `--cached` para consultar información local que puede estar desactualizada y omítelo para redescubrir. Cuando coincidan nombres entre grupos, especifica el grupo, por ejemplo `events.events.k8s.io`. `api-versions` lista versiones servidas y `explain` consulta campos de un esquema. Para comprobar todas las versiones de un grupo, `kubectl get --raw /apis/apps`. Un `Forbidden` indica una denegación de autorización. Un `NotFound` puede indicar un objeto inexistente o una ruta de API que el clúster no sirve.

## Leer, filtrar y observar

Ejemplo después de `kubectl apply -f pods/ejemplos/labels.yaml`:

```powershell
kubectl get pods
kubectl get pod podtest2 -o yaml
kubectl get pod/podtest2 -o json
kubectl get pods -A -o wide
kubectl get pods -l app=front --show-labels
kubectl get pods -l 'app in (front,backend)' -L app,env
kubectl get pods --field-selector=status.phase=Running
kubectl get pods --sort-by=.metadata.creationTimestamp
kubectl get pods -w
kubectl get pods -o 'custom-columns=NOMBRE:.metadata.name,NODO:.spec.nodeName'
kubectl get pod/podtest2 -o 'jsonpath={.status.podIP}'
kubectl describe pod/podtest2
kubectl events --for=pod/podtest2
kubectl get events --sort-by=.metadata.creationTimestamp
```

`get` devuelve estado y campos estructurados. `describe` compone un resumen humano con condiciones y eventos. `--field-selector` admite campos según el Kind, mientras `-l` filtra etiquetas. Usa `--watch-only` cuando solo interesen cambios futuros. `describe -l app=front` describe los objetos seleccionados. `events --types=Warning --watch` sigue avisos.

## Crear, aplicar, editar y borrar

```powershell
kubectl create namespace practica
kubectl -n practica create deployment web --image=nginx:alpine --replicas=2
kubectl -n practica create service clusterip web --tcp=80:80
kubectl create deployment generado --image=nginx:alpine --dry-run=client -o yaml
kubectl -n practica apply --dry-run=server -f deployment/ejemplos/dep.yaml
kubectl -n practica diff -f deployment/ejemplos/dep.yaml
kubectl -n practica apply -f deployment/ejemplos/dep.yaml
kubectl -n practica wait --for=condition=Available deployment/deployment-test --timeout=120s
kubectl -n practica edit deployment/deployment-test
kubectl -n practica label deployment/deployment-test equipo=demo --overwrite
kubectl -n practica annotate deployment/deployment-test nota='cambio de laboratorio' --overwrite
kubectl -n practica label deployment/deployment-test equipo-
kubectl -n practica delete -f deployment/ejemplos/dep.yaml --ignore-not-found
kubectl delete namespace practica
```

| Comando | Opciones y efectos |
| --- | --- |
| `create` | `-f` envía manifiestos para crear objetos nuevos. Subcomandos como `configmap`, `secret`, `job` o `role` generan recursos. `--dry-run=client -o yaml` permite inspeccionar la plantilla |
| `apply` | `-f archivo`, `-f directorio -R`, `-f -` o `-k directorio`. `--validate=strict` rechaza campos inválidos cuando la validación puede ejecutarse. `--server-side --field-manager=nombre` usa gestión de campos en el servidor. Hazlo con una estrategia coherente por objeto |
| `diff` | Previsualiza el cambio. Código de salida 0 si coincide, 1 si hay diferencias y mayor a 1 si ocurre un error |
| `edit` | Abre el editor definido por `KUBE_EDITOR` o `EDITOR`, `-o yaml/json`. Persiste al guardar y salir |
| `patch` | `--type=merge/strategic/json` y `--patch-file`. Strategic depende del tipo y se excluye para CRD. Usa un archivo para evitar problemas de comillas en Windows |
| `delete` | Por nombre, `-f` o `-l`. `--ignore-not-found` facilita reintentos, `--wait=false` retorna antes, `--cascade=foreground/background/orphan` controla dependientes. Revisa el contexto antes de usar `--all` |
| `label` / `annotate` | `clave=valor` actualiza metadatos, `--overwrite` permite reemplazar y `clave-` elimina |
| `wait` | `--for=condition=Ready`, `--for=delete` o `--for=jsonpath=...` con `--timeout` |
| `replace` | Envía un reemplazo completo usando `-f`. `--force` borra y vuelve a crear el recurso |

## Crear y depurar un Pod

```powershell
kubectl run podtest --image=nginx:alpine --labels=app=demo --port=80
kubectl wait --for=condition=Ready pod/podtest --timeout=90s
kubectl exec -it pod/podtest -- sh
kubectl logs pod/podtest --tail=50 --timestamps
kubectl logs -l app=demo --all-containers=true --prefix=true --since=10m
kubectl attach -it pod/disponible -c contenedor
kubectl port-forward pod/podtest 8080:80
kubectl cp default/podtest:/etc/nginx/nginx.conf ./nginx-copia.conf
kubectl delete pod/podtest --ignore-not-found
```

`attach` requiere un Pod y contenedor adecuados con stdin/TTY si quieres interactuar. `run --command -- sh -c '…'` reemplaza el entrypoint. Los argumentos después de `--` sin `--command` van a `args`. `exec -c` elige contenedor y `--` separa el comando remoto. `logs -f` sigue el log, `-p` consulta la instancia anterior de un contenedor reiniciado y `-c` elige contenedor. `cp` requiere `tar` en la imagen. `port-forward` escucha en localhost por defecto y termina cuando se pierde su Pod de destino.

```powershell
kubectl debug pod/podtest2 -it --image=busybox:1.37 --target=cont1 -- sh
kubectl get --raw /readyz
kubectl top pods -A
kubectl auth can-i --list -n default
kubectl kustomize ./ruta-con-kustomization
```

Ejecuta `debug` con el Pod activo. Los contenedores efímeros requieren autorización para el subrecurso y el soporte del runtime para compartir el espacio de procesos del contenedor de destino. `top` requiere la API de métricas. `kustomize` imprime los tipos declarados por un `kustomization.yaml`.

## Actualizar workloads

```powershell
kubectl set image deployment/deployment-test nginx=nginx:alpine
kubectl scale deployment/deployment-test --replicas=2
kubectl rollout status deployment/deployment-test --timeout=120s
kubectl rollout history deployment/deployment-test
kubectl rollout history deployment/deployment-test --revision=1
kubectl rollout pause deployment/deployment-test
kubectl rollout resume deployment/deployment-test
kubectl rollout restart deployment/deployment-test
kubectl rollout undo deployment/deployment-test --to-revision=1
```

`rollout` se aplica a Deployment, DaemonSet y StatefulSet. `pause` y `resume` se usan con Deployment. El destino de `undo` debe seguir en el historial. `set env` ajusta variables de la plantilla, `set resources` configura requests y limits, y `set serviceaccount` cambia su identidad. `scale` admite Deployment, ReplicaSet, StatefulSet y ReplicationController. Consulta la práctica completa en [Deployment](../deployment/README.md).

## Mapa de diagnóstico

| Síntoma | Primera consulta |
| --- | --- |
| `Pending` | `describe pod` y eventos para CPU, taints o PVC |
| `ImagePullBackOff` | Eventos para imagen, tag, credenciales o conectividad |
| `CrashLoopBackOff` | `logs -p`, estado anterior y sondas |
| `Ready=False` | Readiness probe, condición y EndpointSlices del Service |
| `Forbidden` | `auth can-i` y el namespace del binding |
| Service inaccesible | `get svc`, EndpointSlices, DNS y conexión al `targetPort` |
| API ausente | `api-resources`, `api-versions` y grupo completo |

[Referencia de comandos y flags](https://kubernetes.io/docs/reference/generated/kubectl/kubectl-commands/) · [Referencia de kubectl](https://kubernetes.io/docs/reference/kubectl/).

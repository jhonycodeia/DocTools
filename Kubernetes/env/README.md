# Variables de entorno y Downward API

[Inicio](../README.md) · [Pods](../pods/README.md) · [ConfigMap](../configmaps/README.md) · [Secret](../secret/README.md)

`env` y `envFrom` son campos del contenedor. Puedes fijar un valor, referenciar otro recurso o exponer información del Pod con Downward API. `env` explícito prevalece si hay una colisión con `envFrom`. Usa nombres de variables fáciles de consumir desde una shell.

| Fuente | Ejemplo |
| --- | --- |
| `value` | `MODO=demo` |
| `configMapKeyRef` / `secretKeyRef` | Una clave de un objeto del mismo namespace |
| `configMapRef` / `secretRef` bajo `envFrom` | Importar claves. `prefix` ayuda a evitar colisiones |
| `fieldRef` | `metadata.name`, `metadata.namespace`, `status.podIP`, `spec.nodeName` |
| `resourceFieldRef` | `requests.cpu` o `limits.memory` del contenedor y `divisor` para la unidad |

## Practicar

```powershell
kubectl apply -f env/ejemplos/env.yaml -f env/ejemplos/ref.yaml
kubectl wait --for=condition=Ready pod/envar-demo pod/dapi-envars-fieldref --timeout=120s
kubectl get pods envar-demo dapi-envars-fieldref
kubectl describe pod/dapi-envars-fieldref
kubectl exec pod/envar-demo -- printenv VAR1 VAR2 VAR3
kubectl exec pod/dapi-envars-fieldref -- printenv MY_NODE_NAME MY_POD_NAME MY_POD_NAMESPACE MY_POD_IP
kubectl explain pod.spec.containers.env.valueFrom
kubectl delete -f env/ejemplos/env.yaml -f env/ejemplos/ref.yaml
```

El primer Pod imprime tres valores estáticos y el segundo, datos calculados por el clúster. Evita imprimir el entorno completo de una aplicación que carga credenciales. En un Deployment existente, puedes listar y ajustar valores de la plantilla:

```powershell
kubectl set env deployment/deployment-test --list
kubectl set env deployment/deployment-test -c nginx MODO=demo
kubectl set env deployment/deployment-test --from=configmap/vars --prefix=APP_
kubectl set env deployment/deployment-test MODO-
kubectl rollout status deployment/deployment-test --timeout=120s
```

Aplica primero el Deployment y crea `cm/vars` si usas `--from`. `set env --from` incorpora referencias a claves a la plantilla. Para un Pod creado directamente, vuelve a crear el Pod cuando cambies campos inmutables como su entorno. Kubernetes expande `$(VARIABLE)` en valores dependientes, `command` y `args`. En `env` declara antes la variable referenciada. Shell y Kubernetes tienen mecanismos de expansión distintos.

[Variables para contenedores](https://kubernetes.io/docs/tasks/inject-data-application/define-environment-variable-container/) · [Downward API](https://kubernetes.io/docs/concepts/workloads/pods/downward-api/).

# Pod

[Inicio](../README.md) · [Probes](../probes/README.md) · [ReplicaSet](../replicaset/README.md) · [Detalle de workloads](../detalles/cargas/README.md)

Un Pod (`v1`, namespaced) agrupa uno o más contenedores que comparten IP, red local y los volúmenes declarados. Es la unidad que el scheduler asigna a un nodo. Un Pod tiene un UID y vive en un solo nodo. Para obtener reemplazos y actualizaciones automáticos, usa un Deployment.

| Campo | Qué hace |
| --- | --- |
| `metadata.labels` | Identifica objetos para Services y controladores |
| `spec.containers[]` | Define `name`, `image`, `command`, `args`, puertos y recursos |
| `spec.initContainers[]` | Inicialización previa a los contenedores principales |
| `spec.restartPolicy` | `Always`, `OnFailure` o `Never`. La plantilla de un Deployment requiere `Always` |
| `spec.volumes[]` y `volumeMounts[]` | Definen el volumen y su punto de montaje |
| `status.conditions[]` | Condiciones como `PodScheduled`, `Initialized` y `Ready` |

## Crear, consultar y limpiar

```powershell
kubectl apply -f pods/ejemplos/pod.yaml
kubectl get pods
kubectl get pod/podtest2 -o wide
kubectl get pod/podtest2 -o yaml
kubectl describe pod/podtest2
kubectl wait --for=condition=Ready pod/podtest2 --timeout=90s
kubectl logs pod/podtest2 --tail=20
kubectl exec -it pod/podtest2 -- sh
kubectl events --for=pod/podtest2
kubectl delete -f pods/ejemplos/pod.yaml
```

Si necesitas partir de una plantilla, `kubectl run podtest --image=nginx:alpine --restart=Never --dry-run=client -o yaml` imprime un Pod. `kubectl edit pod/podtest2` y `kubectl set image pod/podtest2 cont1=nginx:alpine` solo permiten cambios compatibles con la inmutabilidad del Pod. Comprueba primero el nombre de contenedor con `kubectl get pod/podtest2 -o 'jsonpath={.spec.containers[*].name}'`.

## Selección, varios contenedores y diagnóstico

```powershell
kubectl apply -f pods/ejemplos/labels.yaml
kubectl get pods -l app=front -o wide
kubectl label pod/podtest2 teclado=demo --overwrite
kubectl annotate pod/podtest2 nota='laboratorio'
kubectl label pod/podtest2 teclado-
kubectl delete -f pods/ejemplos/labels.yaml
kubectl apply -f pods/ejemplos/doscont.yaml
kubectl wait --for=condition=Ready pod/doscont --timeout=120s
kubectl logs pod/doscont -c cont1 --follow
```

En otra terminal, `kubectl exec pod/doscont -c cont1 -- wget -qO- http://127.0.0.1:8083` devuelve `cont2`. `kubectl port-forward pod/doscont 8082:8082 8083:8083` publica ambos puertos en localhost para la práctica. Limpia con `kubectl delete -f pods/ejemplos/doscont.yaml`.

| Estado observado | Cómo investigarlo |
| --- | --- |
| `Pending` | `describe`, eventos del scheduler, requests, PVC y taints |
| `Running` y `0/1` | Condiciones de readiness; aún puede haber contenedores iniciándose |
| `CrashLoopBackOff` | `kubectl logs POD -c CONTENEDOR --previous` y `Last State` en `describe` |
| `ImagePullBackOff` | Image/tag, políticas de pull, DNS y Secret de registro |
| `Terminating` prolongado | Gracia de terminación, finalizers, almacenamiento y estado del nodo |

`CrashLoopBackOff` e `ImagePullBackOff` son razones mostradas por kubectl. Las fases del Pod incluyen `Pending`, `Running`, `Succeeded`, `Failed` y `Unknown`. Un `kubectl debug pod/POD -it --image=busybox:1.37 --target=CONTENEDOR` añade un contenedor efímero cuando existen permisos. `kubectl cp` requiere `tar` en la imagen. Para operaciones comunes y flags adicionales consulta [kubectl](../kubectl/README.md).

[Pods](https://kubernetes.io/docs/concepts/workloads/pods/) · [Ciclo de vida](https://kubernetes.io/docs/concepts/workloads/pods/pod-lifecycle/).

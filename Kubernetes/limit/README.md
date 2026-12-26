# Requests, limits, LimitRange y ResourceQuota

[Inicio](../README.md) · [Nodos](../nodes/README.md) · [Escalado](../autoscaling/README.md) · [Detalle](../detalles/configuracion/README.md)

| Mecanismo | Alcance | Comportamiento |
| --- | --- | --- |
| `resources.requests` | Contenedor | Cantidad que el scheduler usa para ubicar el Pod |
| `resources.limits` | Contenedor | CPU puede sufrir throttling al alcanzar el límite. Superar memoria puede terminar el proceso con `OOMKilled` |
| `LimitRange` (`v1`) | Namespace | Defaults y restricciones de recursos por Container, Pod o PVC |
| `ResourceQuota` (`v1`) | Namespace | Tope agregado de recursos y objetos del namespace |

`1000m` de CPU equivale a 1 CPU. `500m` equivale a media CPU. `256Mi` son 256 × 2²⁰ bytes. `256M` son 256 × 10⁶ bytes y `256m` se interpretaría como una fracción de byte en memoria. Un Pod es `Guaranteed` cuando cada contenedor tiene requests y limits de CPU y memoria, e iguales para cada recurso. Es `BestEffort` cuando ninguno los declara y `Burstable` en los demás casos habituales. El estado y la presión del nodo también influyen en los desalojos.

## CPU y memoria

| Manifiesto bajo `ejemplos/request` | Resultado previsto en un perfil pequeño |
| --- | --- |
| [limit-cpu.yaml](ejemplos/request/limit-cpu.yaml) | Running con CPU limitada a 1 |
| [limit-cpu2.yaml](ejemplos/request/limit-cpu2.yaml) | Pending por solicitar 100 CPU |
| [limit-ram.yaml](ejemplos/request/limit-ram.yaml) | Running con uso menor de 200 MiB |
| [limit-ram2.yaml](ejemplos/request/limit-ram2.yaml) | Reinicios y `OOMKilled` al intentar usar más de 200 MiB |
| [limit-ram3.yaml](ejemplos/request/limit-ram3.yaml) | Pending por solicitar 1000 GiB |

```powershell
kubectl apply -f limit/ejemplos/request -R
kubectl get pods cpu-demo cpu-demo2 memory-demo memory-demo-oom memory-demo-pending
kubectl top pods
kubectl describe pod/cpu-demo2
kubectl describe pod/memory-demo-oom
kubectl describe pod/memory-demo-pending
kubectl get pod/memory-demo -o 'jsonpath={.status.qosClass}'
kubectl delete -f limit/ejemplos/request -R
```

`top` depende de Metrics Server. El throttling puede observarse también con métricas del runtime. `kubectl set resources deployment/OBJETO -c CONTENEDOR --requests=cpu=100m,memory=128Mi --limits=cpu=500m,memory=256Mi` cambia la plantilla y provoca rollout. Los requests, los limits y la disponibilidad del nodo son comprobaciones distintas.

## LimitRange

```powershell
kubectl apply -f limit/ejemplos/limitRange/default-cpu-mem.yaml
kubectl get limitrange -n dev
kubectl describe limitrange/mem-cpu-limit-range -n dev
kubectl get limitrange/mem-cpu-limit-range -n dev -o yaml
kubectl get pod/podtest3 -n dev -o 'jsonpath={.spec.containers[0].resources}'
kubectl apply -f limit/ejemplos/limitRange/min-max-limits.yaml
kubectl describe limitrange/min-max -n prod
kubectl get pods -n prod
```

El primer archivo añade defaults a un Pod que no los declara. En el segundo, es esperable que se creen namespace y LimitRange y el API server rechace el Pod por mínimo insuficiente. Haz la prueba en namespaces limpios para que la admisión evalúe un Pod nuevo. Después de inspeccionar un límite puedes modificarlo con `kubectl edit limitrange/mem-cpu-limit-range -n dev`. Los nuevos defaults actúan al crear Pods. Los campos incluyen `default`, `defaultRequest`, `min`, `max` y `maxLimitRequestRatio`. Limpia los manifiestos solo si `dev` y `prod` pertenecen a esta práctica, ya que los archivos crean esos namespaces.

## ResourceQuota

```powershell
kubectl apply -f limit/ejemplos/resourcequota/pod-quota.yaml -f limit/ejemplos/resourcequota/res-quota.yaml
kubectl get resourcequota -A
kubectl describe resourcequota/pod-demo -n qa
kubectl describe resourcequota/res-quota -n uat
kubectl get pods -n qa
kubectl get pods -n uat
kubectl events -n qa --types=Warning
kubectl events -n uat --types=Warning
kubectl create quota demo --hard='pods=3,requests.cpu=1,requests.memory=1Gi' --dry-run=client -o yaml
```

El Deployment se acepta y su ReplicaSet registra `FailedCreate` cuando intenta crear más Pods de los permitidos. Una cuota puede requerir requests y limits en los Pods. Combínala con defaults de LimitRange. Prueba `kubectl scale deployment/deployment-qa -n qa --replicas=3` y `kubectl scale deployment/deployment-test -n uat --replicas=2` para ajustar los ejemplos a las cuotas. Para editar una cuota puedes usar `kubectl edit resourcequota/res-quota -n uat` y para borrar la práctica completa usa `kubectl delete -f limit/ejemplos/resourcequota/pod-quota.yaml -f limit/ejemplos/resourcequota/res-quota.yaml` si los namespaces son de la práctica.

[Gestión de recursos](https://kubernetes.io/docs/concepts/configuration/manage-resources-containers/) · [LimitRange](https://kubernetes.io/docs/concepts/policy/limit-range/) · [ResourceQuota](https://kubernetes.io/docs/concepts/policy/resource-quotas/) · [QoS](https://kubernetes.io/docs/concepts/workloads/pods/pod-qos/).

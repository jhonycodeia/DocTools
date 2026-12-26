# StatefulSet, DaemonSet, Job y CronJob

[Inicio](../README.md) · [Deployment](../deployment/README.md) · [Detalle de cargas](../detalles/cargas/README.md)

| Recurso | API | Cuándo usarlo |
| --- | --- | --- |
| StatefulSet | `apps/v1` | Identidad ordenada, DNS por réplica y disco por réplica si usas `volumeClaimTemplates` |
| DaemonSet | `apps/v1` | Una instancia por nodo elegible, como un agente local |
| Job | `batch/v1` | Completar trabajo finito con reintentos o paralelismo |
| CronJob | `batch/v1` | Crear Jobs siguiendo un horario |

## StatefulSet y DaemonSet

El [StatefulSet de ejemplo](ejemplos/statefulset.yaml) usa el Service headless `web-estable` para dar nombres de red como `web-estable-0.web-estable.default.svc.cluster.local`. Su `podManagementPolicy` por defecto es `OrderedReady` y `updateStrategy` puede ser `RollingUpdate` u `OnDelete`. Puedes establecer `rollingUpdate.partition` para probar una parte del conjunto. Para almacenamiento por ordinal agrega `volumeClaimTemplates` y comprueba `persistentVolumeClaimRetentionPolicy` antes de borrar o reducir réplicas.

```powershell
kubectl apply -f workloads/ejemplos/statefulset.yaml
kubectl get sts,svc
kubectl describe sts/web-estable
kubectl rollout status sts/web-estable --timeout=120s
kubectl scale sts/web-estable --replicas=3
kubectl get pod -l app=web-estable
kubectl rollout history sts/web-estable
kubectl rollout restart sts/web-estable
kubectl rollout status sts/web-estable --timeout=120s
```

El [DaemonSet](ejemplos/daemonset.yaml) crea un Pod por nodo elegible. El número deseado depende de los nodos, selectores, afinidad y toleraciones. Lee `DESIRED`, `CURRENT`, `READY` y `AVAILABLE`.

```powershell
kubectl apply -f workloads/ejemplos/daemonset.yaml
kubectl get ds -o wide
kubectl describe ds/agente-demo
kubectl logs ds/agente-demo --all-pods=true --prefix=true --tail=5
kubectl rollout status ds/agente-demo --timeout=120s
kubectl rollout history ds/agente-demo
kubectl set image ds/agente-demo agente=busybox:1.36
kubectl rollout status ds/agente-demo --timeout=120s
kubectl rollout undo ds/agente-demo
kubectl rollout status ds/agente-demo --timeout=120s
```

También puedes usar `rollout undo sts/NOMBRE --to-revision=N` con una revisión disponible. Si `OrderedReady` se atasca por una plantilla que nunca llega a Ready, puede ser necesario restaurar la plantilla y borrar los Pods que ya recibieron el cambio defectuoso para que se reconstruyan.

## Job y CronJob

```powershell
kubectl apply -f workloads/ejemplos/job.yaml -f workloads/ejemplos/cronjob.yaml
kubectl get jobs,cronjobs
kubectl describe job/trabajo-demo
kubectl describe cronjob/tarea-programada
kubectl wait --for=condition=Complete job/trabajo-demo --timeout=120s
kubectl logs job/trabajo-demo
kubectl get pods -l batch.kubernetes.io/job-name=trabajo-demo
kubectl create job ejecucion-manual --from=cronjob/tarea-programada
kubectl wait --for=condition=Complete job/ejecucion-manual --timeout=120s
kubectl logs job/ejecucion-manual
kubectl edit cronjob/tarea-programada
kubectl delete job/ejecucion-manual
kubectl delete -f workloads/ejemplos/job.yaml -f workloads/ejemplos/cronjob.yaml -f workloads/ejemplos/statefulset.yaml -f workloads/ejemplos/daemonset.yaml
```

Job usa `completions`, `parallelism`, `backoffLimit`, `activeDeadlineSeconds` y `ttlSecondsAfterFinished`. Los Pods usan `restartPolicy: Never` u `OnFailure`. CronJob usa `schedule`, `timeZone`, `concurrencyPolicy`, `startingDeadlineSeconds`, `suspend` y los límites de historial. Con `suspend: true` se dejan de agendar nuevas ejecuciones. Los jobs existentes continúan y los pendientes pueden dispararse al reanudar según la política aplicada. Diseña tareas idempotentes. En un CronJob puedes generar la plantilla con `kubectl create cronjob demo --image=busybox:1.37 --schedule='*/5 * * * *' --dry-run=client -o yaml -- date`.

[Controladores de workloads](https://kubernetes.io/docs/concepts/workloads/controllers/) · [Operaciones comunes](../kubectl/README.md).

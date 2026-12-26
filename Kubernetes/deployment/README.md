# Deployment

[Inicio](../README.md) · [ReplicaSet](../replicaset/README.md) · [Probes](../probes/README.md) · [Detalle](../detalles/cargas/README.md)

Un Deployment (`apps/v1`, namespaced) crea ReplicaSets y actualiza Pods cuando cambia `spec.template`. La identidad de los Pods puede variar y un Service puede seguir ofreciendo una entrada estable. Escalar réplicas mantiene la misma revisión. Las revisiones persisten hasta el límite de historial y el controlador puede limpiar revisiones antiguas.

| Campo | Uso |
| --- | --- |
| `replicas` | Número base de Pods, coordinado con HPA cuando exista |
| `strategy.type` | `RollingUpdate` gradual, `Recreate` termina la flota anterior primero |
| `maxSurge` / `maxUnavailable` | Réplicas adicionales y no disponibles durante el cambio. Aceptan número o porcentaje |
| `revisionHistoryLimit` | ReplicaSets antiguos a retener para volver atrás |
| `minReadySeconds` | Tiempo en Ready para contar como disponible |
| `progressDeadlineSeconds` | Plazo antes de señalar falta de progreso. No ejecuta rollback automático |

## Aplicar, actualizar y observar

```powershell
kubectl apply -f deployment/ejemplos/dep.yaml
kubectl get deploy --show-labels
kubectl describe deployments.apps deployment-test
kubectl rollout status deployment/deployment-test --timeout=180s
kubectl get rs,pods -l app=deployment-demo -o wide
kubectl annotate deployment/deployment-test kubernetes.io/change-cause='actualizar nginx' --overwrite
kubectl set image deployment/deployment-test nginx=nginx:1.30-alpine
kubectl rollout status deployment/deployment-test --timeout=180s
kubectl rollout history deployment/deployment-test
kubectl rollout history deployment/deployment-test --revision=1
kubectl get deployment/deployment-test -o 'jsonpath={.spec.template.spec.containers[0].image}'
```

Salida ilustrativa:

```text
deployment "deployment-test" successfully rolled out
REVISION  CHANGE-CAUSE
1         despliegue inicial
2         actualizar nginx
nginx:1.30-alpine
```

`history --revision=N` inspecciona una revisión. `status --revision=N` vigila una revisión concreta y puede devolver error si otra la sustituye. `--watch=false` devuelve el estado actual en vez de seguir el progreso. `kubectl get deployment/deployment-test -o yaml | Select-String -Pattern 'imagePullPolicy' -Context 3,3` es la variante PowerShell para buscar esa política.

## Probar fallo y ejecutar rollback

```powershell
kubectl set image deployment/deployment-test nginx=nginx:tag-inexistente-lab
kubectl rollout status deployment/deployment-test --timeout=30s
kubectl get pods -l app=deployment-demo
kubectl events --types=Warning
kubectl rollout history deployment/deployment-test
kubectl rollout undo deployment/deployment-test --to-revision=2 --dry-run=server
kubectl rollout undo deployment/deployment-test --to-revision=2
kubectl rollout status deployment/deployment-test --timeout=180s
kubectl get deployment/deployment-test
```

La espera corta del rollout fallido es intencional. Elige en `history` una revisión sana. `--to-revision=2` aplica si seguiste los pasos en un perfil limpio. `undo` sin revisión usa la anterior. La reversión restaura la plantilla y genera una revisión nueva. Registra los cambios declarativos en el manifiesto si quieres mantener la versión tras el próximo `apply`. Para agrupar cambios, usa `rollout pause`, cambia plantilla con `set image` o `edit` y luego usa `rollout resume`. Un Deployment pausado se reanuda antes de revertir.

```powershell
kubectl scale deployment/deployment-test --replicas=2
kubectl rollout restart deployment/deployment-test
kubectl rollout status deployment/deployment-test --timeout=180s
kubectl logs deployment/deployment-test -c nginx --tail=20
kubectl expose deployment deployment-test --name=web-deployment --port=80 --target-port=80
kubectl delete service/web-deployment
kubectl delete -f deployment/ejemplos/dep.yaml
```

`kubectl create deployment web --image=nginx:alpine --replicas=2 --dry-run=client -o yaml` genera un punto de partida. `kubectl set env deploy/deployment-test MODO=demo` y `kubectl set resources deploy/deployment-test -c nginx --requests=cpu=50m,memory=32Mi` producen cambios de plantilla. `kubectl autoscale deployment/deployment-test` crea un HPA con las opciones descritas en [escalado](../autoscaling/README.md).

[Deployment](https://kubernetes.io/docs/concepts/workloads/controllers/deployment/) · [Referencia de rollout](https://kubernetes.io/docs/reference/generated/kubectl/kubectl-commands/#rollout).

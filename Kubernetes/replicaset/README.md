# ReplicaSet

[Inicio](../README.md) · [Pods](../pods/README.md) · [Deployment](../deployment/README.md) · [Detalle](../detalles/cargas/README.md)

Un ReplicaSet (`apps/v1`, namespaced) reconcilia `spec.replicas` con los Pods que controla. `spec.selector` debe cubrir las etiquetas de `spec.template.metadata.labels`. El selector es inmutable. Los Pods coincidentes sin controlador pueden ser adoptados. Usa etiquetas específicas para evitar que se solapen varios controladores.

| Campo o salida | Qué observar |
| --- | --- |
| `DESIRED` / `CURRENT` / `READY` | Réplicas solicitadas, observadas y listas |
| `ownerReferences` | El Pod apunta al ReplicaSet por UID. Uno creado por Deployment también tiene un propietario |
| `spec.minReadySeconds` | Tiempo mínimo de disponibilidad continua |
| `matchLabels` / `matchExpressions` | Coincidencias exactas o expresiones `In`, `NotIn`, `Exists` y `DoesNotExist` |

```powershell
kubectl apply -f replicaset/ejemplos/rs.yaml
kubectl get rs
kubectl get rs rs-test -o yaml
kubectl describe rs/rs-test
kubectl get pods -l app=pod-label
kubectl wait --for=condition=Ready pod -l app=pod-label --timeout=120s
kubectl scale rs/rs-test --current-replicas=3 --replicas=2
kubectl get rs/rs-test -w
```

Si eliminas un Pod de esa lista con `kubectl delete pod NOMBRE`, aparece otro con un UID diferente. Para practicar un cambio, `kubectl set image rs/rs-test cont1=python:3.13-alpine` o `kubectl edit rs/rs-test` modifica la plantilla que se utilizará para Pods futuros. Para actualizar toda la flota de forma gradual usa Deployment, cuya operación `rollout` se encarga de crear ReplicaSets. Para regresar a la configuración del archivo, `kubectl apply -f replicaset/ejemplos/rs.yaml`. Limpia con `kubectl delete -f replicaset/ejemplos/rs.yaml`. `--cascade=orphan` deja Pods huérfanos si quieres estudiar adopción y requiere limpiar esos Pods por separado.

[ReplicaSet](https://kubernetes.io/docs/concepts/workloads/controllers/replicaset/) · [Operaciones comunes](../kubectl/README.md).

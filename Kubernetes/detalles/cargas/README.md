# Detalles de cargas y controladores

[Inicio](../../README.md) · [Grupos de API](../README.md) · [Guía de cargas](../../workloads/README.md)

| Kind | API 1.36 | Alcance y quién lo crea |
| --- | --- | --- |
| Pod | `v1` | Namespace. Usuario o controlador de workloads |
| PodTemplate | `v1` | Namespace. Almacena una plantilla. Los controladores modernos integran una plantilla en `spec.template` |
| Binding | `v1` | Namespace. El scheduler asigna un Pod mediante el subrecurso `pods/binding` |
| ReplicationController | `v1` | Namespace. Controlador histórico de réplicas con selectores por igualdad |
| ReplicaSet | `apps/v1` | Namespace. Deployment o usuario, mantiene réplicas con selectores más expresivos |
| Deployment | `apps/v1` | Namespace. Publica y revierte plantillas a través de ReplicaSets |
| ControllerRevision | `apps/v1` | Namespace. DaemonSet y StatefulSet guardan revisiones de configuración |
| DaemonSet | `apps/v1` | Namespace. Pod por nodo elegible |
| StatefulSet | `apps/v1` | Namespace. Identidad por ordinal, nombre DNS y almacenamiento opcional por réplica |
| Job | `batch/v1` | Namespace. Trabajo hasta cumplir completions u otra política de éxito |
| CronJob | `batch/v1` | Namespace. Programa Jobs |
| HorizontalPodAutoscaler | `autoscaling/v2` | Namespace. Modifica el subrecurso `scale` |
| PodDisruptionBudget | `policy/v1` | Namespace. Limita desalojos voluntarios que respetan Eviction API |

## Propietarios y condiciones

```powershell
kubectl get deploy,rs,sts,ds,job,cronjob -A
kubectl get controllerrevisions.apps -A
kubectl get replicationcontrollers,podtemplates -A
kubectl get pods -A --field-selector=status.phase=Pending
kubectl explain pod.spec.schedulerName
kubectl explain deployment.status.conditions
kubectl explain cronjob.spec.jobTemplate
kubectl explain statefulset.spec.volumeClaimTemplates
```

En un Pod existente, `kubectl get pod NOMBRE -o 'jsonpath={.metadata.ownerReferences[*].kind}'` revela el tipo de propietario. Si es ReplicaSet, inspecciona también ese ReplicaSet para encontrar el Deployment. `status.observedGeneration` de un controlador permite corroborar que leyó la generación actual cuando el campo existe. Para un Deployment mira las condiciones `Available` y `Progressing`, y para Job examina `Complete` o `Failed`. Un `Binding` es una acción de creación, no un inventario para `get`. Para entender el resultado mira `spec.nodeName` y el evento `Scheduled` del Pod.

## Elegir estrategia y ejemplo

| Necesidad | Ejemplo en el repositorio |
| --- | --- |
| Actualizar una flota paso a paso o revertir | [Deployment con historial](../../deployment/README.md) |
| Confirmar reconciliación al eliminar un Pod | [ReplicaSet](../../replicaset/README.md) |
| Inspeccionar revisiones de StatefulSet o DaemonSet | [Práctica de workloads](../../workloads/README.md#statefulset-y-daemonset) |
| Ejecutar un Job programado bajo demanda | [Práctica Job y CronJob](../../workloads/README.md#job-y-cronjob) |
| Evitar demasiados desalojos simultáneos | [HPA y PDB](../../autoscaling/README.md) |

El formato de controlador cambia el tipo de historial. Un Deployment conserva ReplicaSets con plantillas antiguas. StatefulSet y DaemonSet almacenan ControllerRevisions. En HPA inspecciona métricas y condiciones como `ScalingActive`, y en PDB `disruptionsAllowed` antes de drenar un nodo.

[Workloads](https://kubernetes.io/docs/concepts/workloads/controllers/) · [API v1.36](https://kubernetes.io/docs/reference/generated/kubernetes-api/v1.36/).

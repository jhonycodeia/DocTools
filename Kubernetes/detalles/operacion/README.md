# Detalles de operación del clúster

[Inicio](../../README.md) · [Grupos de API](../README.md) · [Nodos](../../nodes/README.md)

| Kind | API en 1.36 | Alcance y propósito |
| --- | --- | --- |
| Node | `v1` | Global. Capacidad, estado y asignación de Pods |
| Lease | `coordination.k8s.io/v1` | Namespace. Latidos de nodos y elección de líder |
| Event | `events.k8s.io/v1` o `v1` | Namespace. Informe temporal de eventos; se consultan para diagnóstico |
| RuntimeClass | `node.k8s.io/v1` | Global. Selecciona handler de runtime y declara overhead o restricciones de scheduling |
| PriorityClass | `scheduling.k8s.io/v1` | Global. Prioridad de Pods y política de preemption |
| ComponentStatus | `v1` | Global. Consulta heredada y obsoleta desde v1.19 |
| FlowSchema | `flowcontrol.apiserver.k8s.io/v1` | Global. Clasifica solicitudes del API server |
| PriorityLevelConfiguration | `flowcontrol.apiserver.k8s.io/v1` | Global. Ajusta concurrencia, colas y comportamiento ante saturación |

## Estado, eventos y leases

```powershell
kubectl get --raw /readyz?verbose
kubectl get nodes -o wide
kubectl get leases -n kube-node-lease
kubectl describe lease/minikube -n kube-node-lease
kubectl get events.events.k8s.io -A
kubectl events -A --types=Warning
kubectl get pods -n kube-system
```

`Lease.spec.renewTime` ayuda a investigar el latido y `holderIdentity` identifica el titular. `Event` contiene información temporal sobre el objeto, la razón y el mensaje. Un objeto inexistente o un cambio antiguo puede carecer de eventos debido a caducidad. Para el API server usa `/readyz` y `/livez` según el objetivo, y para componentes concretos revisa sus Pods, condiciones y logs. `ComponentStatus` puede entregar estados engañosos cuando esos componentes deshabilitan puertos históricos.

## RuntimeClass y PriorityClass

```powershell
kubectl get runtimeclass,priorityclass
kubectl explain runtimeclass.handler
kubectl explain runtimeclass.overhead
kubectl explain priorityclass.preemptionPolicy
kubectl create priorityclass demo-prioridad --value=1000 --preemption-policy=Never --dry-run=client -o yaml
```

Referencia una clase de runtime en `spec.runtimeClassName`. `handler` necesita un runtime compatible y configurado en el nodo. Puedes declarar `scheduling.nodeSelector`, toleraciones y `overhead.podFixed`. Para prioridad, especifica `spec.priorityClassName` en el Pod. `preemptionPolicy: Never` conserva prioridad de planificación sin desalojar Pods de menor prioridad. Evita modificar clases de sistema para las prácticas.

## Prioridad y equidad de la API

```powershell
kubectl get flowschemas,prioritylevelconfigurations
kubectl describe flowschema/catch-all
kubectl describe prioritylevelconfiguration/catch-all
kubectl explain flowschema.spec
kubectl explain prioritylevelconfiguration.spec.limited
```

El API server compara `matchingPrecedence` y enlaza la FlowSchema con una PriorityLevelConfiguration. `nominalConcurrencyShares` distribuye capacidad relativa, y el comportamiento puede ser `Queue` o `Reject` para niveles limitados. Ante HTTP 429 revisa los patrones de solicitudes y métricas del API server. Cambia las reglas solo en un entorno que administres y con acceso para recuperar el servicio si limitas solicitudes críticas.

[Leases](https://kubernetes.io/docs/concepts/architecture/leases/) · [RuntimeClass](https://kubernetes.io/docs/concepts/containers/runtime-class/) · [Prioridad de Pods](https://kubernetes.io/docs/concepts/scheduling-eviction/pod-priority-preemption/) · [Control de flujo](https://kubernetes.io/docs/concepts/cluster-administration/flow-control/).

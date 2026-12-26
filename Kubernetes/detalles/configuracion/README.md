# Detalles de configuración y límites

[Inicio](../../README.md) · [Grupos de API](../README.md)

| Kind | API / alcance | Qué conviene inspeccionar |
| --- | --- | --- |
| Namespace | `v1`, global | `status.phase`, labels y condiciones durante eliminación |
| ConfigMap | `v1`, namespace | `data`, `binaryData`, `immutable` y consumidor |
| Secret | `v1`, namespace | `type`, claves esperadas y referencias del consumidor. `describe` indica tamaños |
| LimitRange | `v1`, namespace | Tipo de límite, mínimos, máximos y defaults inyectados |
| ResourceQuota | `v1`, namespace | `spec.hard` frente a `status.used` y `status.hard` |

## Secuencia de diagnóstico

```powershell
kubectl get ns
kubectl get cm,secret,limitrange,quota -n dev
kubectl describe resourcequota -n dev
kubectl describe limitrange -n dev
kubectl get pods -n dev -o wide
kubectl events -n dev --types=Warning
kubectl explain resourcequota.spec
kubectl explain limitrange.spec.limits
```

Al crear un Pod, comprueba el namespace, la existencia de fuentes y las claves de configuración. Un `CreateContainerConfigError` puede indicar que falta una clave obligatoria. Un `Forbidden` al crear el Pod también puede venir de admisión por cuota o límites. Identifica el controlador que informa del error y la razón completa. Al borrar un namespace consulta `kubectl describe namespace NOMBRE` para localizar fallos de descubrimiento o finalizers pendientes.

Los límites por objeto se aplican en admisión. Una cuota con `count/deployments.apps`, `requests.cpu` o `persistentvolumeclaims` controla consumos distintos. Las `scopes` y `scopeSelector` permiten criterios como `BestEffort` o `PriorityClass`. Consulta las cantidades en el objeto persistido tras la inyección de defaults. Un Secret o ConfigMap montado puede actualizar archivos sin recrear el Pod según el tipo de montaje, pero el proceso tiene que releerlos.

| Cómo practicar | Ejemplo |
| --- | --- |
| Generar configuración de archivo y definir variables | [ConfigMaps](../../configmaps/README.md) y [env](../../env/README.md) |
| Contrastar volumen y variables para credenciales | [Secret](../../secret/README.md) |
| Leer una denegación por cuota o mínimo | [LimitRange y ResourceQuota](../../limit/README.md) |
| Consultar desde un namespace distinto | [DNS y aislamiento](../../namespaces/README.md) |

[API de recursos core 1.36](https://v1-36.docs.kubernetes.io/docs/reference/kubernetes-api/core/) · [Políticas de Kubernetes](https://kubernetes.io/docs/concepts/policy/).

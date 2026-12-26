# Detalles de asignación dinámica de dispositivos

[Inicio](../../README.md) · [Grupos de API](../README.md) · [Gestión de nodos](../../nodes/README.md)

Dynamic Resource Allocation (DRA) permite pedir dispositivos como GPU o FPGA, escoger una clase y distribuirlos a Pods. Esta práctica requiere un controlador DRA que conozca dispositivos reales o eventos de un driver de ejemplo. Minikube por sí solo no aporta hardware ni un driver DRA para ello.

| Kind | API en 1.36 | Alcance y propietario |
| --- | --- | --- |
| DeviceClass | `resource.k8s.io/v1` | Global. Selección y opciones de una clase de dispositivo, mantenida por administración |
| ResourceClaim | `resource.k8s.io/v1` | Namespace. Solicitud y estado de asignación del dispositivo |
| ResourceClaimTemplate | `resource.k8s.io/v1` | Namespace. Plantilla desde la que se crean claims asociados a Pods |
| ResourceSlice | `resource.k8s.io/v1` | Global. El driver publica inventario y ubicación de dispositivos |
| DeviceTaintRule | `resource.k8s.io/v1beta2` | Global. Aplica taints a dispositivos seleccionados. En 1.36 requiere API beta y `DRADeviceTaintRules` |

## Inspeccionar el camino de asignación

```powershell
kubectl api-resources --api-group=resource.k8s.io
kubectl get deviceclasses,resourceslices
kubectl get resourceclaims,resourceclaimtemplates -A
kubectl get devicetaintrules
kubectl explain resourceclaim.spec.devices
kubectl explain pod.spec.resourceClaims
kubectl explain pod.spec.containers.resources.claims
```

1. El driver publica dispositivos y atributos en ResourceSlices.
2. La DeviceClass preselecciona dispositivos y define configuración compartida del driver.
3. El Pod referencia un claim o plantilla en `spec.resourceClaims`. El contenedor especifica qué claim usa en `resources.claims`.
4. El scheduler y el driver coordinan asignación y preparación. Consulta `status.allocation` y eventos del Pod si permanece `Pending`.

En un entorno con DRA, `kubectl describe resourceclaim NOMBRE -n NS` revela estado y `kubectl get resourceslices -o yaml` permite contrastar el inventario. `kubectl get devicetaintrules` puede fallar por API beta deshabilitada. Los administradores seleccionan de forma acotada los dispositivos afectados y acuerdan toleraciones con los workloads.

[DRA en Kubernetes 1.36](https://v1-36.docs.kubernetes.io/docs/concepts/scheduling-eviction/dynamic-resource-allocation/) · [Feature gates](https://v1-36.docs.kubernetes.io/docs/reference/command-line-tools-reference/feature-gates/).

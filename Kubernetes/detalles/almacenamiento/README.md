# Detalles de almacenamiento y CSI

[Inicio](../../README.md) · [Grupos de API](../README.md) · [Volúmenes](../../volume/README.md)

| Kind | API en 1.36 | Alcance y operador habitual |
| --- | --- | --- |
| PersistentVolume | `v1` | Global. Administrador o provisionador CSI |
| PersistentVolumeClaim | `v1` | Namespace. Aplicación o StatefulSet |
| StorageClass | `storage.k8s.io/v1` | Global. Administrador del almacenamiento |
| VolumeAttributesClass | `storage.k8s.io/v1` | Global. Define atributos modificables de volumen para un CSI que los implemente |
| CSIDriver | `storage.k8s.io/v1` | Global. Describe capacidades de un driver |
| CSINode | `storage.k8s.io/v1` | Global. Registra disponibilidad e identificadores por nodo |
| CSIStorageCapacity | `storage.k8s.io/v1` | Namespace. El provisionador publica capacidad y topología |
| VolumeAttachment | `storage.k8s.io/v1` | Global. Controlador CSI y attach/detach del clúster coordinan el adjunto |

## Seguir PVC, PV y driver

```powershell
kubectl get pvc -A -o wide
kubectl get pv,storageclass
kubectl get csidrivers,csinodes,volumeattachments
kubectl get csistoragecapacities -A
kubectl get volumeattributesclasses
kubectl explain storageclass.volumeBindingMode
kubectl explain pvc.spec.volumeAttributesClassName
kubectl explain pv.spec.persistentVolumeReclaimPolicy
```

Primero ejecuta `describe pvc/NOMBRE -n NS` y revisa los eventos que informan qué provisionador está atendiendo la solicitud. Si está `Bound`, mira `spec.volumeName` y el PV. En CSI, un fallo al adjuntar o montar puede dejar el Pod en `ContainerCreating`. `VolumeAttachment.status` incluye `attached` y, cuando corresponde, errores. Drivers que no requieren adjuntar pueden no crear este objeto.

`StorageClass.parameters` define aprovisionamiento inicial y `allowVolumeExpansion` permite solicitar crecimiento. Para una expansión, aumenta `spec.resources.requests.storage` del PVC y observa `status.capacity`. `VolumeAttributesClass` usa `driverName` y `parameters` y se selecciona en `spec.volumeAttributesClassName` del PVC compatible. Consulta el contrato del driver antes de cambiar características como IOPS. No hay necesidad de crear `CSINode`, `CSIStorageCapacity` o `VolumeAttachment` a mano al trabajar con un provisionador habitual.

[StorageClass](https://kubernetes.io/docs/concepts/storage/storage-classes/) · [VolumeAttributesClass](https://kubernetes.io/docs/concepts/storage/volume-attributes-classes/) · [Capacidad CSI](https://kubernetes.io/docs/concepts/storage/storage-capacity/).

# Volúmenes, PV, PVC y StorageClass

[Inicio](../README.md) · [ConfigMap](../configmaps/README.md) · [Detalle de almacenamiento](../detalles/almacenamiento/README.md)

Un volumen se declara en `spec.volumes[]` y se monta en `volumeMounts[]` por nombre. `Volume` describe un campo del Pod. `PersistentVolume` (PV), `PersistentVolumeClaim` (PVC) y `StorageClass` son recursos del API server.

| Opción | En qué consiste |
| --- | --- |
| `emptyDir` | Datos de trabajo ligados al Pod. Sobrevive al reinicio de un contenedor |
| `hostPath` | Directorio del nodo concreto. Úsalo con cuidado en un laboratorio local |
| `configMap`, `secret`, `projected` | Exponen datos de API como archivos |
| `persistentVolumeClaim` | Pide un volumen a través de un PVC en el mismo namespace |
| PV `v1` | Global. Capacidad, modo de acceso, backend y política de recuperación |
| PVC `v1` | Namespaced. Solicita capacidad, clase, modo de acceso y, opcionalmente, selector |
| StorageClass `storage.k8s.io/v1` | Global. Define provisionador, parámetros, expansión y enlace |

`ReadWriteOnce` permite montaje de escritura en un nodo, `ReadOnlyMany` permite lectura en varios, `ReadWriteMany` permite escritura en varios y `ReadWriteOncePod` limita escritura a un solo Pod y necesita CSI compatible. El backend determina los modos admitidos. `Retain` conserva el volumen y los datos para recuperación manual. `Delete` pide al provisionador eliminar el volumen subyacente cuando corresponda. `Recycle` es una política obsoleta de soporte limitado.

## Probar los volúmenes locales

```powershell
kubectl apply -f volume/ejemplos/empty-dir.yaml
kubectl wait --for=condition=Ready pod/test-pd --timeout=90s
kubectl exec pod/test-pd -- sh -c 'echo ejemplo > /var/log/nginx/demo.txt'
kubectl exec pod/test-pd -- cat /var/log/nginx/demo.txt
kubectl delete -f volume/ejemplos/empty-dir.yaml
kubectl apply -f volume/ejemplos/pv-pvc.yaml
kubectl get pv,pvc
kubectl describe pv/task-pv-volume
kubectl describe pvc/task-pv-claim
kubectl delete -f volume/ejemplos/pv-pvc.yaml
```

`selector.yaml` incluye dos PV y una solicitud con selector para que puedas inspeccionar cuál queda `Bound`. Un PVC con selector no se aprovisiona dinámicamente. Para probarlo, aplica el archivo, ejecuta `kubectl get pv,pvc --show-labels` y al terminar elimina ese mismo archivo. El PV seleccionado es `selector-pv-match`.

## Probar persistencia entre Pods

```powershell
kubectl apply -f volume/ejemplos/pod-pvc.yaml
kubectl rollout status deployment/persistencia-demo --timeout=120s
kubectl exec deployment/persistencia-demo -- sh -c 'echo persiste > /datos/prueba.txt'
kubectl scale deployment/persistencia-demo --replicas=0
kubectl wait --for=delete pod -l app=persistencia-demo --timeout=120s
kubectl scale deployment/persistencia-demo --replicas=1
kubectl rollout status deployment/persistencia-demo --timeout=120s
kubectl exec deployment/persistencia-demo -- cat /datos/prueba.txt
kubectl delete deployment/persistencia-demo
kubectl delete pvc/test-pvc
kubectl get pv/test-pv
kubectl delete pv/test-pv
```

Con `Retain`, el PV debería pasar por `Released` tras borrar el claim. La carpeta física de `hostPath` puede seguir en el nodo. En un backend real revisa la política y su impacto antes de borrar recursos.

## Aprovisionamiento dinámico

```powershell
kubectl get storageclass
kubectl describe storageclass
kubectl apply -f volume/ejemplos/storage-class.yaml
kubectl get pvc/sc-pvc -w
kubectl describe pvc/sc-pvc
kubectl get pv -o wide
kubectl delete -f volume/ejemplos/storage-class.yaml
```

El ejemplo deja `storageClassName` sin especificar para usar la clase por defecto. `storageClassName: ""` solicita un PV sin clase y evita ese default. `WaitForFirstConsumer` demora el enlace hasta que haya un Pod consumidor programable. Un PVC `Pending` también puede indicar capacidad, modo de acceso o clase incompatibles. `kubectl edit pvc/NOMBRE` permite ampliar la solicitud si la clase y el driver lo soportan. `kubectl edit pv/test-pv` sirve para campos editables como la política de recuperación, mientras que el backend suele ser inmutable. Trabaja con `get`, `describe`, `apply`, `diff`, `edit` y `delete` como describe la [guía de kubectl](../kubectl/README.md).

[Volúmenes](https://kubernetes.io/docs/concepts/storage/volumes/) · [Volúmenes persistentes](https://kubernetes.io/docs/concepts/storage/persistent-volumes/) · [StorageClass](https://kubernetes.io/docs/concepts/storage/storage-classes/).

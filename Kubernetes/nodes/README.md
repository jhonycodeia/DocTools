# Node y planificación

[Inicio](../README.md) · [Minikube](../minikube/README.md) · [Detalle de operación](../detalles/operacion/README.md)

Un Node (`v1`, global) representa una máquina o entorno capaz de ejecutar Pods. El scheduler elige nodos para Pods sin asignación. El kubelet ejecuta los Pods asignados y actualiza su estado. Capacity es la capacidad total informada y Allocatable lo disponible para workload según reservas.

```powershell
kubectl get nodes -o wide
kubectl get nodes -L kubernetes.io/os,kubernetes.io/arch
kubectl describe node/minikube
kubectl get node/minikube -o yaml
kubectl get pods -A --field-selector=spec.nodeName=minikube -o wide
kubectl top node/minikube
kubectl get lease -n kube-node-lease
```

| Señal | Cómo interpretarla |
| --- | --- |
| `Ready` | Si el nodo informa que puede ejecutar Pods |
| `DiskPressure`, `MemoryPressure`, `PIDPressure` | Presión de recursos que puede afectar planificación o desalojos |
| `Unschedulable` | `cordon` impide programar nuevos Pods normales |
| Taint | Repele Pods sin toleración compatible |
| Afinidad / `nodeSelector` | Selecciona nodos por etiquetas |
| `allocatable` | Capacidad útil para el scheduler |

## Administración en un perfil de prueba

```powershell
kubectl label node/minikube laboratorio=local --overwrite
kubectl taint nodes minikube laboratorio=local:NoSchedule
kubectl describe node/minikube
kubectl taint nodes minikube laboratorio:NoSchedule-
kubectl label node/minikube laboratorio-
kubectl cordon minikube
kubectl get nodes
kubectl uncordon minikube
```

El nombre `minikube` corresponde al perfil de la guía. Usa el valor real de `kubectl get nodes`. `NoSchedule` impide nuevos Pods incompatibles, `PreferNoSchedule` procura evitarlos y `NoExecute` también puede desalojar Pods existentes. Una toleración permite considerar un nodo, mientras que la afinidad o el selector lo eligen.

`kubectl drain NODO --ignore-daemonsets --timeout=2m` prepara mantenimiento y solicita desalojos. PDB puede bloquearlo. `--delete-emptydir-data` acepta perder datos efímeros del Pod y `--force` permite desalojar Pods sin controlador. Practica `drain` en un perfil con más de un nodo, revisa qué workloads podrían moverse y usa `kubectl uncordon NODO` al terminar. En Minikube se crean y retiran nodos desde el driver, por ejemplo `minikube node list`, en lugar de registrar a mano objetos Node.

[Nodes](https://kubernetes.io/docs/concepts/architecture/nodes/) · [Taints y toleraciones](https://kubernetes.io/docs/concepts/scheduling-eviction/taint-and-toleration/) · [Drain](https://kubernetes.io/docs/tasks/administer-cluster/safely-drain-node/).

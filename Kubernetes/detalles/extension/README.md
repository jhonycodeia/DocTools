# Detalles de extensión de Kubernetes

[Inicio](../../README.md) · [Grupos de API](../README.md)

| Kind | API 1.36 | Rol |
| --- | --- | --- |
| CustomResourceDefinition | `apiextensions.k8s.io/v1`, global | Define un recurso, su grupo, alcance, versiones y esquema OpenAPI |
| APIService | `apiregistration.k8s.io/v1`, global | Registra un grupo/versión que la capa de agregación dirige a otro API server |
| StorageVersionMigration | `storagemigration.k8s.io/v1beta1`, global | Solicita reescribir objetos en la versión vigente de almacenamiento cuando se habilita la API |

Una CRD deja que el API server gestione persistencia y operaciones. Un controlador u operador suele implementar las acciones de negocio. Una API agregada proporciona su propio servidor. Al activar Metrics Server se puede ver `v1beta1.metrics.k8s.io` entre los APIServices.

## Crear un tipo propio y su instancia

```powershell
kubectl apply -f detalles/extension/ejemplos/crd-registro.yaml
kubectl wait --for=condition=Established crd/registros.guiak8s.example --timeout=90s
kubectl api-resources --api-group=guiak8s.example
kubectl explain registro.spec --api-version=guiak8s.example/v1
kubectl apply -f detalles/extension/ejemplos/registro.yaml
kubectl get registros.guiak8s.example
kubectl describe registros.guiak8s.example/demo
kubectl delete -f detalles/extension/ejemplos/registro.yaml
kubectl delete -f detalles/extension/ejemplos/crd-registro.yaml
```

El API server acepta versiones marcadas `served`. Solo una puede tener `storage: true`. Antes de retirar una versión revisa `status.storedVersions` y sigue una migración de almacenamiento. Borrar la CRD elimina sus instancias.

```powershell
kubectl get apiservice
kubectl describe apiservice v1beta1.metrics.k8s.io
kubectl api-resources --api-group=storagemigration.k8s.io
kubectl get storageversionmigrations
```

Las consultas a métricas y migración requieren que sus APIs estén servidas. En 1.36, el migrador implica el gate `StorageVersionMigrator` y configurar `storagemigration.k8s.io/v1beta1` en el API server. Para revisar una migración lee `spec.resource` y las condiciones de estado. Cambiar `served` o una versión preferida no reescribe por sí solo los objetos históricos.

[CRD](https://kubernetes.io/docs/tasks/extend-kubernetes/custom-resources/custom-resource-definitions/) · [Capa de agregación](https://kubernetes.io/docs/concepts/extend-kubernetes/api-extension/apiserver-aggregation/) · [Migración de almacenamiento en 1.36](https://v1-36.docs.kubernetes.io/docs/tasks/manage-kubernetes-objects/storage-version-migration/).

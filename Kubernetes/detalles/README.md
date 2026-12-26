# Detalles · referencia por grupos

[Inicio](../README.md) · [Descubrir APIs con kubectl](../kubectl/README.md#descubrimiento-con-kubectl-api-resources)

Cada grupo indica qué recurso se declara, qué objeto crea un controlador y qué recurso representa una acción puntual. Las versiones de referencia son de Kubernetes 1.36. Una API beta puede requerir habilitación y un objeto de control puede requerir permisos administrativos.

| Grupo | Recursos asociados |
| --- | --- |
| [cargas](cargas/README.md) | Pod, PodTemplate, Binding, ReplicationController, ReplicaSet, Deployment, ControllerRevision, StatefulSet, DaemonSet, Job, CronJob, HorizontalPodAutoscaler, PodDisruptionBudget |
| [configuracion](configuracion/README.md) | Namespace, ConfigMap, Secret, LimitRange, ResourceQuota |
| [red](red/README.md) | Service, EndpointSlice, Endpoints, Ingress, IngressClass, NetworkPolicy, IPAddress, ServiceCIDR |
| [almacenamiento](almacenamiento/README.md) | PersistentVolume, PersistentVolumeClaim, StorageClass, VolumeAttachment, VolumeAttributesClass, CSIDriver, CSINode, CSIStorageCapacity |
| [acceso](acceso/README.md) | ServiceAccount, Role, RoleBinding, ClusterRole, ClusterRoleBinding, SelfSubjectReview, TokenReview, LocalSubjectAccessReview, SelfSubjectAccessReview, SelfSubjectRulesReview, SubjectAccessReview |
| [certificados](certificados/README.md) | CertificateSigningRequest, ClusterTrustBundle, PodCertificateRequest |
| [admision](admision/README.md) | MutatingAdmissionPolicy, MutatingAdmissionPolicyBinding, MutatingWebhookConfiguration, ValidatingAdmissionPolicy, ValidatingAdmissionPolicyBinding, ValidatingWebhookConfiguration |
| [extension](extension/README.md) | CustomResourceDefinition, APIService, StorageVersionMigration |
| [operacion](operacion/README.md) | Node, Lease, Event (`v1` y `events.k8s.io/v1`), RuntimeClass, PriorityClass, ComponentStatus, FlowSchema, PriorityLevelConfiguration |
| [dispositivos](dispositivos/README.md) | DeviceClass, DeviceTaintRule, ResourceClaim, ResourceClaimTemplate, ResourceSlice |

## Cómo usar la referencia

```powershell
kubectl version
kubectl api-resources -o wide
kubectl api-versions
kubectl api-resources --namespaced=false -o name
kubectl api-resources --verbs=create --api-group=authorization.k8s.io
kubectl explain RESOURCE --api-version=GRUPO/VERSION
```

Sustituye `RESOURCE` y `GRUPO/VERSION` por el recurso que estés estudiando. Un tipo como `SubjectAccessReview` expone creación sin listado porque evalúa una solicitud y devuelve un resultado. Para objetos gestionados como `EndpointSlice` o `VolumeAttachment`, empieza por observar el controlador y el recurso propietario. En Kubernetes, un grupo sirve varias versiones como representaciones del mismo objeto. Verifica qué versión admite tu API server antes de aplicarla.

[Referencia API 1.36](https://kubernetes.io/docs/reference/generated/kubernetes-api/v1.36/) · [Conceptos de la API](https://kubernetes.io/docs/reference/using-api/api-concepts/).

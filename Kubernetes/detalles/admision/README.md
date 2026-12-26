# Detalles de control de admisión

[Inicio](../../README.md) · [Grupos de API](../README.md) · [RBAC](../../roles/README.md)

La admisión actúa después de autenticación y autorización en solicitudes de escritura. Las reglas de mutación modifican el objeto y las de validación pueden rechazarlo. Los seis Kinds son globales y usan `admissionregistration.k8s.io/v1` en 1.36.

| Kind | Qué configura |
| --- | --- |
| MutatingAdmissionPolicy | CEL que genera un apply configuration o JSON Patch. Estable desde 1.36 |
| MutatingAdmissionPolicyBinding | Activa una política mutante y la acota a recursos, namespaces o parámetros |
| MutatingWebhookConfiguration | Llama un servicio externo para modificar solicitudes coincidentes |
| ValidatingAdmissionPolicy | Evalúa condiciones CEL dentro del API server |
| ValidatingAdmissionPolicyBinding | Aplica `Deny`, `Warn` o `Audit` tras evaluar la política |
| ValidatingWebhookConfiguration | Llama un servicio externo que acepta o rechaza peticiones |

`matchConstraints` y `matchResources` delimitan operaciones, grupos y namespaces. `matchConditions` afina con CEL. En webhooks también importan `clientConfig`, `caBundle`, `admissionReviewVersions`, `timeoutSeconds`, `failurePolicy` y `sideEffects`. Las peticiones dry-run dependen de que el webhook declare un comportamiento compatible. Una interrupción de un webhook con `failurePolicy: Fail` puede bloquear las operaciones que coincidan.

## Laboratorio de política CEL

El [manifiesto](ejemplos/maximo-replicas.yaml) limita Deployments a tres réplicas solo donde una etiqueta de namespace activa el ejercicio. El segundo dry-run debe mostrar una denegación. Durante los primeros segundos tras aplicar la política, espera que el API server actualice sus cachés y repite la prueba si todavía acepta cuatro.

```powershell
kubectl apply -f detalles/admision/ejemplos/maximo-replicas.yaml
kubectl get validatingadmissionpolicies,validatingadmissionpolicybindings
kubectl describe validatingadmissionpolicy/maximo-replicas-lab
kubectl create deployment aceptado -n admision-lab --image=nginx:alpine --replicas=3 --dry-run=server -o yaml
kubectl create deployment rechazado -n admision-lab --image=nginx:alpine --replicas=4 --dry-run=server
kubectl delete -f detalles/admision/ejemplos/maximo-replicas.yaml
```

Usa `kubectl api-resources --api-group=admissionregistration.k8s.io` para revisar disponibilidad. Para diagnóstico, consulta `status.typeChecking` en la política de validación, `describe` sobre bindings o webhooks y auditoría del API server según la configuración.

[Control de admisión](https://v1-36.docs.kubernetes.io/docs/reference/access-authn-authz/admission-controllers/) · [Validación CEL](https://v1-36.docs.kubernetes.io/docs/reference/access-authn-authz/validating-admission-policy/) · [Mutación CEL](https://v1-36.docs.kubernetes.io/docs/reference/access-authn-authz/mutating-admission-policy/).
